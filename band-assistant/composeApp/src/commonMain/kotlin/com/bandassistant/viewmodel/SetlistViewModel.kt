package com.bandassistant.viewmodel

import com.bandassistant.domain.Setlist
import com.bandassistant.domain.SetlistItem
import com.bandassistant.domain.Song
import com.bandassistant.service.SetlistService
import com.bandassistant.service.SongService
import com.bandassistant.service.StructureService
import com.bandassistant.service.ExportService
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
    private val exportService: ExportService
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

    fun shareCurrentSetlist(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        scope.launch {
            runCatching { exportService.exportSetlistToJson(setlist.id()) }
                .onSuccess { json -> 
                    val fileName = "Setlist_DATA_${setlist.name().replace(" ", "_")}_${getCurrentDateString()}.json"
                    fileHandler.saveFile(fileName, json, "application/json")
                }
                .onFailure { e -> _detailState.update { it.copy(error = "Share failed: ${e.message}") } }
        }
    }

    fun printCurrentSetlist(fileHandler: PlatformFileHandler) {
        val setlist = _detailState.value.setlist ?: return
        val items = _detailState.value.items
        val songs = _detailState.value.availableSongs
        
        val report = StringBuilder()
        report.append("==========================================\n")
        report.append("          BAND ASSISTANT REPORT           \n")
        report.append("==========================================\n\n")
        report.append("SETLIST: ${setlist.name().uppercase()}\n")
        if (!setlist.venue().isNullOrBlank()) report.append("VENUE: ${setlist.venue()}\n")
        report.append("DATE: ${getCurrentDateString()}\n")
        val minutes = _detailState.value.totalDurationSeconds / 60
        val seconds = _detailState.value.totalDurationSeconds % 60
        report.append("TOTAL DURATION: ${minutes}:${seconds.toString().padStart(2, '0')}\n")
        report.append("\n------------------------------------------\n")
        report.append("P R O G R A M\n")
        report.append("------------------------------------------\n\n")
        
        items.forEachIndexed { index, item ->
            val song = songs.find { it.id() == item.songId() }
            report.append("${(index + 1).toString().padStart(2, ' ')}. ${song?.title() ?: "Unknown"} ")
            song?.artist()?.let { report.append("($it)") }
            report.append("\n")
            
            val details = mutableListOf<String>()
            song?.bpm()?.let { details.add("$it BPM") }
            song?.key()?.let { details.add("Key: $it") }
            
            if (details.isNotEmpty()) {
                report.append("    ${details.joinToString(" | ")}\n")
            }
            
            if (!item.performanceNotes().isNullOrBlank()) {
                report.append("    Notes: ${item.performanceNotes()}\n")
            }
            report.append("\n")
        }
        
        if (!setlist.notes().isNullOrBlank()) {
            report.append("------------------------------------------\n")
            report.append("GENERAL NOTES:\n")
            report.append(setlist.notes())
            report.append("\n")
        }
        report.append("\nGenerated by Band Assistant App\n")
        
        fileHandler.printText(setlist.name(), report.toString())
    }

    fun printSong(songId: Long, fileHandler: PlatformFileHandler) {
        scope.launch {
            runCatching {
                val song = songService.getSongById(songId)
                val sections = structureService.getSectionsForSong(songId)
                
                val report = StringBuilder()
                report.append("==========================================\n")
                report.append("          BAND ASSISTANT REPORT           \n")
                report.append("==========================================\n\n")
                report.append("SONG: ${song.title().uppercase()}\n")
                song.artist()?.let { report.append("ARTIST: $it\n") }
                song.bpm()?.let { report.append("TEMPO: $it BPM\n") }
                song.key()?.let { report.append("KEY: $it\n") }
                report.append("DATE: ${getCurrentDateString()}\n")
                report.append("\n------------------------------------------\n")
                report.append("S T R U C T U R E\n")
                report.append("------------------------------------------\n\n")
                
                sections.forEach { section ->
                    report.append("[ ${section.displayType.uppercase()} ]")
                    if (!section.label.isNullOrBlank() && section.label != section.displayType) {
                        report.append(" - ${section.label}")
                    }
                    report.append("\n")
                    report.append("    ${section.measureCount} bars | ${section.tsNumerator}/${section.tsDenominator}\n")
                    if (!section.keyOverride.isNullOrBlank()) report.append("    Key: ${section.keyOverride}\n")
                    if (!section.notes.isNullOrBlank()) report.append("    Notes: ${section.notes}\n")
                    if (!section.lyrics.isNullOrBlank()) report.append("    Lyrics snippet: ${section.lyrics.take(50)}...\n")
                    report.append("\n")
                }
                
                if (!song.notes().isNullOrBlank()) {
                    report.append("------------------------------------------\n")
                    report.append("GENERAL NOTES:\n")
                    report.append(song.notes())
                    report.append("\n")
                }
                report.append("\nGenerated by Band Assistant App\n")
                
                fileHandler.printText(song.title(), report.toString())
            }
                .onFailure { e -> _listState.update { it.copy(error = "Print song failed: ${e.message}") } }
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
