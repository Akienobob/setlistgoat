package com.setlistgoat.viewmodel

import com.setlistgoat.domain.Setlist
import com.setlistgoat.domain.SetlistItem
import com.setlistgoat.domain.Song
import com.setlistgoat.domain.SongSection
import com.setlistgoat.domain.SongVariant
import com.setlistgoat.report.ReportConfig
import com.setlistgoat.report.ReportGenerator
import com.setlistgoat.service.SetlistService
import com.setlistgoat.service.SongService
import com.setlistgoat.service.StructureService
import com.setlistgoat.service.VariantService
import com.setlistgoat.service.ExportService
import com.setlistgoat.service.SettingsService
import com.setlistgoat.util.PlatformFileHandler
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class SetlistViewModel(
    private val setlistService: SetlistService,
    private val songService: SongService,
    private val structureService: StructureService,
    private val variantService: VariantService,
    private val exportService: ExportService,
    private val settingsService: SettingsService
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Guard to prevent multiple simultaneous reorders
    @Volatile
    private var isReordering = false

    // Храним ссылку на SongLibraryViewModel для обновления после импорта
    var songLibraryViewModel: SongLibraryViewModel? = null

    data class SetlistListState(
        val setlists: List<Setlist> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    )

    data class SetlistDetailState(
        val setlist: Setlist? = null,
        val items: List<SetlistItem> = emptyList(),
        val availableSongs: List<Song> = emptyList(),
        val songVariants: Map<Long, List<SongVariant>> = emptyMap(),
        val totalDurationSeconds: Long = 0,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    private val _listState = MutableStateFlow(SetlistListState(isLoading = true))
    val listState: StateFlow<SetlistListState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(SetlistDetailState())
    val detailState: StateFlow<SetlistDetailState> = _detailState.asStateFlow()

    // Канал для уведомлений UI (Snackbar)
    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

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
                
                val variantsMap = mutableMapOf<Long, List<SongVariant>>()
                items.forEach { item ->
                    if (item.itemType() == SetlistItem.ItemType.SONG) {
                        val variants = runCatching { variantService.getVariantsForSong(item.songId()) }.getOrDefault(emptyList())
                        variantsMap[item.songId()] = variants
                    }
                }
                
                val totalSec = calculateTotalTime(items, allSongs, variantsMap)
                
                SetlistDetailState(setlist, items, allSongs, variantsMap, totalSec, false)
            }
                .onSuccess { state -> _detailState.value = state }
                .onFailure { e -> 
                    _detailState.value = SetlistDetailState(isLoading = false, error = e.message) 
                }
        }
    }

    private fun calculateTotalTime(items: List<SetlistItem>, allSongs: List<Song>, variantsMap: Map<Long, List<SongVariant>>): Long {
        var totalSec = 0L
        for (item in items) {
            if (item.itemType() == SetlistItem.ItemType.HEADER) continue
            
            val song = allSongs.find { it.id() == item.songId() }
            if (song != null) {
                val variantId = item.variantId()?.takeIf { it > 0 }
                val variant = variantId?.let { vid ->
                    variantsMap[song.id()]?.find { it.id() == vid }
                }
                
                val manualDur = variant?.durationSeconds() ?: song.durationSeconds()
                
                if (manualDur != null && manualDur > 0) {
                    totalSec += manualDur.toLong()
                } else {
                    val sections = runCatching<List<SongSection>> {
                        structureService.getSections(song.id(), variantId) 
                    }.getOrDefault(emptyList())
                    
                    if (sections.isNotEmpty()) {
                        val bpm = variant?.bpmOverride()?.toDouble() ?: song.bpm()?.toDouble() ?: 120.0
                        totalSec += sections.sumOf { s ->
                            val bars = s.measureCount() ?: 0
                            val num = s.tsNumerator() ?: 4
                            ((bars * num * 60.0) / bpm).toLong()
                        }
                    } else {
                        totalSec += 180L
                    }
                }
            }
            totalSec += (item.transitionSeconds() ?: 0).toLong()
        }
        return totalSec
    }

    private fun getFullReportHtml(setlist: Setlist, items: List<SetlistItem>, songs: List<Song>, totalSec: Long): String {
        return ReportGenerator.generateSetlistHtml(
            setlist, items, songs, totalSec, getCurrentDateString(), getReportConfig()
        )
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        val currentItems = _detailState.value.items.toMutableList()
        if (fromIndex !in currentItems.indices || toIndex !in currentItems.indices) return
        
        val item = currentItems.removeAt(fromIndex)
        currentItems.add(toIndex, item)
        
        _detailState.update { it.copy(items = currentItems) }
    }

    fun commitReorder() {
        if (isReordering) return // Prevent concurrent reorder commits
        
        val setlistId = _detailState.value.setlist?.id() ?: return
        val itemIds = _detailState.value.items.map { it.id() }
        
        scope.launch {
            isReordering = true
            runCatching { setlistService.reorderItems(setlistId, itemIds) }
                .onFailure { e -> _detailState.update { it.copy(error = "Reorder failed: ${e.message}") } }
                .also { isReordering = false }
        }
    }

    fun updateItemVariant(itemId: Long, variantId: Long?) {
        val items = _detailState.value.items.toMutableList()
        val index = items.indexOfFirst { it.id() == itemId }
        if (index != -1) {
            val updatedItem = items[index].withVariant(variantId)
            items[index] = updatedItem
            
            scope.launch {
                runCatching { 
                    setlistService.updateItem(updatedItem)
                    val allSongs = songService.getAllSongs()
                    val state = _detailState.value
                    val totalSec = calculateTotalTime(items, allSongs, state.songVariants)
                    _detailState.update { it.copy(items = items, totalDurationSeconds = totalSec) }
                }
            }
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

    fun updateItemNotes(itemId: Long, notes: String) {
        val items = _detailState.value.items.toMutableList()
        val index = items.indexOfFirst { it.id() == itemId }
        if (index != -1) {
            val updatedItem = items[index].withNotes(notes)
            items[index] = updatedItem
            _detailState.update { it.copy(items = items) }
            
            scope.launch {
                runCatching { setlistService.updateItem(updatedItem) }
            }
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

    fun createAndAddSong(title: String) {
        val current = _detailState.value.setlist ?: return
        scope.launch {
            runCatching {
                val newSong = songService.createSong(title, null, null, null, null)
                setlistService.addSongToSetlist(current.id(), newSong.id(), null)
            }
                .onSuccess { 
                    openSetlist(current.id()) 
                    songLibraryViewModel?.refresh() // Обновляем библиотеку
                }
                .onFailure { e -> _detailState.update { s -> s.copy(error = e.message) } }
        }
    }

    fun addLabelToSetlist(title: String) {
        val current = _detailState.value.setlist ?: return
        scope.launch {
            runCatching { setlistService.addLabelToSetlist(current.id(), title) }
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

    fun generateRandomSetlist(name: String, count: Int, onlyReady: Boolean) {
        if (name.isBlank() || count <= 0) return
        scope.launch {
            _listState.update { it.copy(isLoading = true) }
            runCatching { setlistService.generateRandomSetlist(name, count, onlyReady) }
                .onSuccess { 
                    loadSetlists() 
                    _toastEvent.emit("Random setlist '$name' created!")
                }
                .onFailure { e -> 
                    _listState.update { s -> s.copy(isLoading = false, error = e.message) } 
                    _toastEvent.emit("Generation failed!")
                }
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
            showTotalDuration = settingsService.getBoolean("report.showTotalDuration", true),
            showChords = settingsService.getBoolean("report.showChords", true),
            showLyrics = settingsService.getBoolean("report.showLyrics", true)
        )
    }

    fun shareSetlistReport(fileHandler: PlatformFileHandler) {
        val state = _detailState.value
        val setlist = state.setlist ?: return
        val html = getFullReportHtml(setlist, state.items, state.availableSongs, state.totalDurationSeconds)
        val fileName = "Setlist_Report_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
        fileHandler.shareFile(fileName, html, "text/html")
    }

    fun shareSetlistReportById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val items = setlistService.getItems(setlistId).sortedBy { it.orderIndex() }
            val allSongs = songService.getAllSongs()
            val totalSec = calculateTotalTime(items, allSongs, emptyMap())
            
            val html = getFullReportHtml(setlist, items, allSongs, totalSec)
            val fileName = "Setlist_Report_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.shareFile(fileName, html, "text/html")
        }
    }

    fun saveSetlistReportById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val items = setlistService.getItems(setlistId).sortedBy { it.orderIndex() }
            val allSongs = songService.getAllSongs()
            val totalSec = calculateTotalTime(items, allSongs, emptyMap())
            
            val html = getFullReportHtml(setlist, items, allSongs, totalSec)
            val fileName = "Setlist_Report_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.saveFile(fileName, html, "text/html")
        }
    }

    fun printSetlistReportById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull() ?: return@launch
            val items = setlistService.getItems(setlistId).sortedBy { it.orderIndex() }
            val allSongs = songService.getAllSongs()
            val totalSec = calculateTotalTime(items, allSongs, emptyMap())
            
            val html = getFullReportHtml(setlist, items, allSongs, totalSec)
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
                if (item.itemType() == SetlistItem.ItemType.HEADER) {
                    text.append("\n--- ${item.performanceNotes()?.uppercase()} ---\n")
                } else {
                    val song = songs.find { it.id() == item.songId() }
                    text.append("${index + 1}. ${song?.title() ?: "Unknown"}\n")
                }
            }
            fileHandler.copyToClipboard(text.toString())
        }
    }

    fun exportSetlistJsonById(setlistId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            runCatching { exportService.exportSetlistToJson(setlistId) }
                .onSuccess { json ->
                    val setlist = runCatching { setlistService.getSetlistById(setlistId) }.getOrNull()
                    val name = setlist?.name() ?: "Unknown"
                    val fileName = "Setlist_DATA_${name.replace(" ", "_")}_${getCurrentDateString()}.json"
                    fileHandler.saveFile(fileName, json, "application/json")
                }
        }
    }

    fun saveSetlistReport(fileHandler: PlatformFileHandler) {
        val state = _detailState.value
        val setlist = state.setlist ?: return
        val html = getFullReportHtml(setlist, state.items, state.availableSongs, state.totalDurationSeconds)
        val fileName = "Setlist_Report_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.html"
        fileHandler.saveFile(fileName, html, "text/html")
    }

    fun printSetlistReport(fileHandler: PlatformFileHandler) {
        val state = _detailState.value
        val setlist = state.setlist ?: return
        val html = getFullReportHtml(setlist, state.items, state.availableSongs, state.totalDurationSeconds)
        fileHandler.printText(setlist.name(), html)
    }

    fun shareSongReport(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val sections = structureService.getSections(songId, null)
            val html = ReportGenerator.generateSongHtml(song, sections, getCurrentDateString(), getReportConfig())
            val fileName = "Song_Report_${song.title().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.shareFile(fileName, html, "text/html")
        }
    }

    fun saveSongReport(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val sections = structureService.getSections(songId, null)
            val html = ReportGenerator.generateSongHtml(song, sections, getCurrentDateString(), getReportConfig())
            val fileName = "Song_Report_${song.title().replace(" ", "_")}_${getCurrentDateString()}.html"
            fileHandler.saveFile(fileName, html, "text/html")
        }
    }

    fun printSongReport(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            val song = songService.getSongById(songId)
            val sections = structureService.getSections(songId, null)
            val html = ReportGenerator.generateSongHtml(song, sections, getCurrentDateString(), getReportConfig())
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
            if (item.itemType() == SetlistItem.ItemType.HEADER) {
                text.append("\n--- ${item.performanceNotes()?.uppercase()} ---\n")
            } else {
                val song = songs.find { it.id() == item.songId() }
                text.append("${index + 1}. ${song?.title() ?: "Unknown"}\n")
            }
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
            runCatching { exportService.exportSetlistToJson(setlist.id()) }
                .onSuccess { json ->
                    val fileName = "Setlist_DATA_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.json"
                    fileHandler.saveFile(fileName, json, "application/json")
                }
        }
    }

    fun backupAll(fileHandler: PlatformFileHandler) {
        scope.launch {
            runCatching { exportService.exportAllToJson() }
                .onSuccess { json ->
                    val fileName = "BandAssistant_FULL_BACKUP_${getCurrentDateString()}.json"
                    fileHandler.saveFile(fileName, json, "application/json")
                    _toastEvent.emit("Backup saved: $fileName")
                }
                .onFailure { e -> 
                    _listState.update { it.copy(error = "Backup failed: ${e.message}") } 
                    _toastEvent.emit("Backup failed!")
                }
        }
    }

    fun importData(fileHandler: PlatformFileHandler) {
        fileHandler.pickFile { json ->
            if (json != null) {
                scope.launch {
                    runCatching { exportService.importFromJson(json) }
                        .onSuccess { 
                            loadSetlists() 
                            songLibraryViewModel?.refresh() 
                            _listState.update { it.copy(error = null) } 
                            _toastEvent.emit("Import successful!")
                        }
                        .onFailure { e -> 
                            _listState.update { it.copy(error = "Import failed: ${e.message}") } 
                            _toastEvent.emit("Import failed: ${e.message}")
                        }
                }
            } else {
                scope.launch { _toastEvent.emit("No file selected") }
            }
        }
    }

    fun closeDetail() {
        _detailState.value = SetlistDetailState(isLoading = false)
        loadSetlists()
    }

    fun dispose() = scope.cancel()
}
