package com.bandassistant.viewmodel

import com.bandassistant.domain.Setlist
import com.bandassistant.domain.SetlistItem
import com.bandassistant.domain.Song
import com.bandassistant.report.ReportConfig
import com.bandassistant.report.ReportGenerator
import com.bandassistant.service.SetlistService
import com.bandassistant.service.SongService
import com.bandassistant.service.StructureService
import com.bandassistant.service.ExportService
import com.bandassistant.service.SettingsService
import com.bandassistant.util.PlatformFileHandler
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class SetlistViewModel(
    private val setlistService: SetlistService,
    private val songService: SongService,
    private val structureService: StructureService,
    private val exportService: ExportService,
    private val settingsService: SettingsService
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    data class SetlistListState(
        val setlists: List<Setlist> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    )

    data class SetlistDetailState(
        val setlist: Setlist? = null,
        val items: List<SetlistItem> = emptyList(),
        val availableSongs: List<Song> = emptyList(),
        val totalDurationSeconds: Long = 0,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    private val _listState = MutableStateFlow(SetlistListState(isLoading = true))
    val listState: StateFlow<SetlistListState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(SetlistDetailState())
    val detailState: StateFlow<SetlistDetailState> = _detailState.asStateFlow()

    init { loadSetlists() }

    fun loadSetlists() {
        scope.launch {
            _listState.update { it.copy(isLoading = true, error = null) }
            runCatching { setlistService.getAllSetlists() }
                .onSuccess { setlists -> 
                    _listState.update { it.copy(setlists = setlists, isLoading = false) } 
                }
                .onFailure { e -> 
                    _listState.update { it.copy(isLoading = false, error = e.message) } 
                }
        }
    }

    fun openSetlist(setlistId: Long) {
        scope.launch {
            _detailState.value = SetlistDetailState(isLoading = true)
            runCatching {
                val setlist = setlistService.getSetlistById(setlistId)
                val items = setlistService.getItems(setlistId).sortedBy { it.orderIndex() }
                val allSongs = songService.getAllSongs()
                
                val totalSec = calculateTotalTime(items, allSongs)
                
                SetlistDetailState(setlist, items, allSongs, totalSec, false)
            }
                .onSuccess { state -> _detailState.value = state }
                .onFailure { e -> 
                    _detailState.value = SetlistDetailState(isLoading = false, error = e.message) 
                }
        }
    }

    private fun calculateTotalTime(items: List<SetlistItem>, allSongs: List<Song>): Long {
        var totalSec = 0L
        for (item in items) {
            val song = allSongs.find { it.id() == item.songId() }
            if (song != null) {
                val bpm = song.bpm()?.toDouble() ?: 120.0
                val sections = structureService.getSectionsForSong(song.id())
                totalSec += sections.sumOf { s ->
                    val bars = s.measureCount() ?: 0
                    val num = s.tsNumerator() ?: 4
                    ((bars * num * 60.0) / bpm).toLong()
                }
            }
            totalSec += (item.transitionSeconds() ?: 0).toLong()
        }
        return totalSec
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        val currentItems = _detailState.value.items.toMutableList()
        if (fromIndex !in currentItems.indices || toIndex !in currentItems.indices) return
        
        val item = currentItems.removeAt(fromIndex)
        currentItems.add(toIndex, item)
        
        _detailState.update { it.copy(items = currentItems) }
    }

    fun commitReorder() {
        val setlistId = _detailState.value.setlist?.id() ?: return
        val itemIds = _detailState.value.items.map { it.id() }
        scope.launch {
            runCatching { setlistService.reorderItems(setlistId, itemIds) }
                .onFailure { e -> _detailState.update { it.copy(error = "Reorder failed: ${e.message}") } }
        }
    }

    fun updateSetlistNotes(notes: String) {
        val current = _detailState.value.setlist ?: return
        scope.launch {
            val updated = current.withNotes(notes)
            runCatching { setlistService.updateSetlist(updated) }
                .onSuccess { _detailState.update { it.copy(setlist = updated) } }
        }
    }

    fun addSongToCurrentSetlist(songId: Long) {
        val current = _detailState.value.setlist ?: return
        scope.launch {
            runCatching { setlistService.addSongToSetlist(current.id(), songId, null) }
                .onSuccess { openSetlist(current.id()) }
                .onFailure { e -> _detailState.update { s -> s.copy(error = e.message) } }
        }
    }

    fun removeItemFromSetlist(itemId: Long) {
        val current = _detailState.value.setlist ?: return
        scope.launch {
            runCatching { setlistService.removeItem(itemId) }
                .onSuccess { openSetlist(current.id()) }
                .onFailure { e -> _detailState.update { s -> s.copy(error = e.message) } }
        }
    }

    fun deleteSetlist(id: Long) {
        scope.launch {
            runCatching { setlistService.deleteSetlist(id) }
                .onSuccess { loadSetlists() }
        }
    }

    fun createSetlist(name: String) {
        if (name.isBlank()) return
        scope.launch {
            _listState.update { it.copy(isLoading = true) }
            runCatching { setlistService.createSetlist(Setlist.create(name, null, null)) }
                .onSuccess { loadSetlists() }
                .onFailure { e -> _listState.update { s -> s.copy(isLoading = false, error = e.message) } }
        }
    }

    private fun getCurrentDateString(): String {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        return "${now.year}-${now.monthNumber.toString().padStart(2, '0')}-${now.dayOfMonth.toString().padStart(2, '0')}"
    }

    private fun getReportConfig(): ReportConfig {
        return ReportConfig(
            showAuthor = settingsService.getBoolean("report.showAuthor", true),
            showBpm = settingsService.getBoolean("report.showBpm", true),
            showKey = settingsService.getBoolean("report.showKey", true),
            showDate = settingsService.getBoolean("report.showDate", true),
            showStructure = settingsService.getBoolean("report.showStructure", true),
            showNotes = settingsService.getBoolean("report.showNotes", true),
            showTotalDuration = settingsService.getBoolean("report.showTotalDuration", true)
        )
    }

    private suspend fun getSetlistReportHtmlSync(setlistId: Long): String? {
        return runCatching {
            val setlist = setlistService.getSetlistById(setlistId)
            val items = setlistService.getItems(setlistId).sortedBy { it.orderIndex() }
            val allSongs = songService.getAllSongs()
            
            // For simplicity, we calculate total time roughly here if not available
            var totalSec = 0L
            for (item in items) {
                val song = allSongs.find { it.id() == item.songId() }
                if (song != null) {
                    val bpm = song.bpm()?.toDouble() ?: 120.0
                    val sections = structureService.getSectionsForSong(song.id())
                    totalSec += sections.sumOf { s ->
                        val bars = s.measureCount() ?: 0
                        val num = s.tsNumerator() ?: 4
                        ((bars * num * 60.0) / bpm).toLong()
                    }
                }
                totalSec += (item.transitionSeconds() ?: 0).toLong()
            }

            ReportGenerator.generateSetlistHtml(
                setlist, items, allSongs, totalSec, getCurrentDateString(), getReportConfig()
            )
        }.getOrNull()
    }

    fun shareSetlistReportById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val html = getSetlistReportHtmlSync(setlistId) ?: return@launch
            val fileName = "Setlist_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.shareFile(fileName, html, "text/html")
        }
    }

    fun saveSetlistReportById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val html = getSetlistReportHtmlSync(setlistId) ?: return@launch
            val fileName = "Setlist_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.saveFile(fileName, html, "text/html")
        }
    }

    fun printSetlistReportById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val html = getSetlistReportHtmlSync(setlistId) ?: return@launch
            fileHandler.printText(setlist.name(), html)
        }
    }

    fun copySetlistReportToClipboardById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val items = setlistService.getItems(setlistId).sortedBy { it.orderIndex() }
            val songs = songService.getAllSongs()
            
            val text = StringBuilder()
            text.append("SETLIST: ${setlist.name().uppercase()}\n")
            items.forEachIndexed { index, item ->
                val song = songs.find { it.id() == item.songId() }
                text.append("${index + 1}. ${song?.title() ?: "Unknown"}\n")
            }
            fileHandler.copyToClipboard(text.toString())
        }
    }

    fun exportSetlistJsonById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            runCatching { exportService.exportSetlistToJson(setlistId) }
                .onSuccess { json -> 
                    val fileName = "Setlist_DATA_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.json"
                    fileHandler.saveFile(fileName, json, "application/json")
                }
        }
    }

    fun getSetlistReportHtml(): String? {
        val setlist = _detailState.value.setlist ?: return null
        return ReportGenerator.generateSetlistHtml(
            setlist, _detailState.value.items, _detailState.value.availableSongs,
            _detailState.value.totalDurationSeconds, getCurrentDateString(), getReportConfig()
        )
    }

    fun getSongReportHtml(songId: Long): String? {
        return try {
            val song = songService.getSongById(songId)
            val sections = structureService.getSectionsForSong(songId)
            ReportGenerator.generateSongHtml(song, sections, getCurrentDateString(), getReportConfig())
        } catch (e: Exception) {
            null
        }
    }

    fun getSetlistJson(): String? {
        val setlist = _detailState.value.setlist ?: return null
        return try { exportService.exportSetlistToJson(setlist.id()) } catch (e: Exception) { null }
    }

    fun shareSetlistReport(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        val html = getSetlistReportHtml() ?: return
        val fileName = "Setlist_Report_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
        fileHandler.shareFile(fileName, html, "text/html")
    }

    fun saveSetlistReport(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        val html = getSetlistReportHtml() ?: return
        val fileName = "Setlist_Report_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
        fileHandler.saveFile(fileName, html, "text/html")
    }

    fun printSetlistReport(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        val html = getSetlistReportHtml() ?: return
        fileHandler.printText(setlist.name(), html)
    }

    fun shareSongReport(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val html = getSongReportHtml(songId) ?: return@launch
            val fileName = "Song_Report_${song.title().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.shareFile(fileName, html, "text/html")
        }
    }

    fun saveSongReport(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val html = getSongReportHtml(songId) ?: return@launch
            val fileName = "Song_Report_${song.title().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.saveFile(fileName, html, "text/html")
        }
    }

    fun printSongReport(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val html = getSongReportHtml(songId) ?: return@launch
            fileHandler.printText(song.title(), html)
        }
    }

    fun copySetlistReportToClipboard(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        val items = _detailState.value.items
        val songs = _detailState.value.availableSongs
        
        val text = StringBuilder()
        text.append("SETLIST: ${setlist.name().uppercase()}\n")
        items.forEachIndexed { index, item ->
            val song = songs.find { it.id() == item.songId() }
            text.append("${index + 1}. ${song?.title() ?: "Unknown"}\n")
        }
        fileHandler.copyToClipboard(text.toString())
    }

    fun copySongReportToClipboard(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val text = "SONG: ${song.title()}\nArtist: ${song.artist() ?: "Unknown"}\nBPM: ${song.bpm()}"
            fileHandler.copyToClipboard(text)
        }
    }

    fun exportSetlistJson(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        scope.launch {
            val json = getSetlistJson() ?: return@launch
            val fileName = "Setlist_DATA_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.json"
            fileHandler.saveFile(fileName, json, "application/json")
        }
    }

    fun backupAll(fileHandler: PlatformFileHandler) {
        scope.launch {
            runCatching { exportService.exportAllToJson() }
                .onSuccess { json ->
                    val fileName = "BandAssistant_FULL_BACKUP_${getCurrentDateString()}.json"
                    fileHandler.saveFile(fileName, json, "application/json")
                }
                .onFailure { e -> _listState.update { it.copy(error = "Backup failed: ${e.message}") } }
        }
    }

    fun importData(fileHandler: PlatformFileHandler) {
        fileHandler.pickFile { json ->
            if (json != null) {
                scope.launch {
                    runCatching { exportService.importFromJson(json) }
                        .onSuccess { 
                            loadSetlists() 
                            _listState.update { it.copy(error = null) }
                        }
                        .onFailure { e -> _listState.update { it.copy(error = "Import failed: ${e.message}") } }
                }
            }
        }
    }

    fun closeDetail() {
        _detailState.value = SetlistDetailState(isLoading = false)
        loadSetlists()
    }

    fun dispose() = scope.cancel()
}
