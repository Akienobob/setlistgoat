package com.setlistgoat.viewmodel

import com.setlistgoat.domain.Song
import com.setlistgoat.domain.SongVariant
import com.setlistgoat.service.SongService
import com.setlistgoat.service.VariantService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SongLibraryViewModel(
    private val songService: SongService,
    private val variantService: VariantService
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    enum class SortOrder { TITLE, ARTIST, BPM, DURATION, ENERGY }
    enum class StatusFilter { ALL, READY, REHEARSAL, DRAFT }

    data class SongWithVariants(
        val song: Song,
        val variants: List<SongVariant>,
        val isExpanded: Boolean = false,
        val isSelected: Boolean = false
    )

    sealed interface State {
        data object Loading : State
        data class Success(
            val items: List<SongWithVariants>, 
            val searchQuery: String = "",
            val statusFilter: StatusFilter = StatusFilter.ALL,
            val sortOrder: SortOrder = SortOrder.TITLE,
            val isSelectionMode: Boolean = false,
            val selectedIds: Set<Long> = emptySet(),
            val allArtists: List<String> = emptyList()
        ) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        songService.addListener { refresh() }
        refresh()
    }

    fun refresh() {
        scope.launch {
            val currentState = _state.value
            val query = (currentState as? State.Success)?.searchQuery ?: ""
            val statusF = (currentState as? State.Success)?.statusFilter ?: StatusFilter.ALL
            val sortO = (currentState as? State.Success)?.sortOrder ?: SortOrder.TITLE
            val selectedIds = (currentState as? State.Success)?.selectedIds ?: emptySet()
            val isSelectionMode = (currentState as? State.Success)?.isSelectionMode ?: false

            runCatching {
                val songs = if (query.isBlank()) songService.getAllSongs() else songService.searchSongs(query)
                val artists = songService.getAllUniqueArtists()
                
                var filteredSongs = songs
                if (statusF != StatusFilter.ALL) {
                    filteredSongs = filteredSongs.filter { it.status().equals(statusF.name, ignoreCase = true) }
                }

                val sortedSongs = when (sortO) {
                    SortOrder.TITLE -> filteredSongs.sortedBy { it.title().lowercase() }
                    SortOrder.ARTIST -> filteredSongs.sortedBy { it.artist()?.lowercase() ?: "" }
                    SortOrder.BPM -> filteredSongs.sortedBy { it.bpm() ?: 0 }
                    SortOrder.DURATION -> filteredSongs.sortedBy { it.durationSeconds() ?: 0 }
                    SortOrder.ENERGY -> filteredSongs.sortedBy { it.energyLevel() ?: 5 }
                }

                sortedSongs.map { song ->
                    val variants = variantService.getVariantsForSong(song.id())
                    SongWithVariants(
                        song = song, 
                        variants = variants,
                        isSelected = selectedIds.contains(song.id())
                    )
                } to artists
            }
                .onSuccess { (items, artists) -> 
                    _state.value = State.Success(
                        items = items, 
                        searchQuery = query,
                        statusFilter = statusF,
                        sortOrder = sortO,
                        isSelectionMode = isSelectionMode,
                        selectedIds = selectedIds,
                        allArtists = artists
                    ) 
                }
                .onFailure { e -> _state.value = State.Error(e.message ?: "Unknown error") }
        }
    }

    fun onSearchQueryChanged(query: String) {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(searchQuery = query)
        refresh()
    }

    fun onStatusFilterChanged(filter: StatusFilter) {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(statusFilter = filter)
        refresh()
    }

    fun onSortOrderChanged(order: SortOrder) {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(sortOrder = order)
        refresh()
    }

    fun toggleExpanded(songId: Long) {
        val current = _state.value as? State.Success ?: return
        val newItems = current.items.map {
            if (it.song.id() == songId) it.copy(isExpanded = !it.isExpanded) else it
        }
        _state.value = current.copy(items = newItems)
    }

    // --- Selection Logic ---

    fun enterSelectionMode() {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(isSelectionMode = true)
    }

    fun toggleSelection(songId: Long) {
        val current = _state.value as? State.Success ?: return
        val newSelected = current.selectedIds.toMutableSet()
        if (newSelected.contains(songId)) {
            newSelected.remove(songId)
        } else {
            newSelected.add(songId)
        }
        
        val isMode = true 
        val newItems = current.items.map { it.copy(isSelected = newSelected.contains(it.song.id())) }
        
        _state.value = current.copy(
            items = newItems, 
            selectedIds = newSelected, 
            isSelectionMode = isMode
        )
    }

    /** Clears selection but remains in Selection Mode */
    fun clearSelection() {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(
            selectedIds = emptySet(),
            items = current.items.map { it.copy(isSelected = false) }
        )
    }

    /** Fully exits Selection Mode */
    fun exitSelectionMode() {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(
            isSelectionMode = false, 
            selectedIds = emptySet(),
            items = current.items.map { it.copy(isSelected = false) }
        )
    }

    fun selectAll() {
        val current = _state.value as? State.Success ?: return
        val allIds = current.items.map { it.song.id() }.toSet()
        _state.value = current.copy(
            selectedIds = allIds,
            items = current.items.map { it.copy(isSelected = true) }
        )
    }

    // --- Bulk Operations ---

    fun deleteSelected() {
        val current = _state.value as? State.Success ?: return
        if (current.selectedIds.isEmpty()) return
        scope.launch {
            runCatching { songService.deleteSongs(current.selectedIds.toList()) }
                .onSuccess { exitSelectionMode() }
        }
    }

    fun updateSelectedStatus(status: String) {
        val current = _state.value as? State.Success ?: return
        if (current.selectedIds.isEmpty()) return
        scope.launch {
            runCatching { songService.updateSongsStatus(current.selectedIds.toList(), status) }
                .onSuccess { exitSelectionMode() }
        }
    }

    fun deleteSong(id: Long) {
        scope.launch { runCatching { songService.deleteSong(id) } }
    }

    fun deleteVariant(variantId: Long, songId: Long) {
        scope.launch {
            runCatching { 
                variantService.deleteVariant(variantId)
                val remaining = variantService.getVariantsForSong(songId)
                if (remaining.size == 1 && !remaining[0].name().equals("Original", ignoreCase = true)) {
                    variantService.updateVariant(remaining[0].withName("Original"))
                }
            }
        }
    }

    fun promoteVariantToMain(variant: SongVariant) {
        scope.launch {
            runCatching {
                val song = songService.getSongById(variant.songId())
                songService.updateSong(song.withBpm(variant.bpmOverride() ?: song.bpm())
                    .withKey(variant.keyOverride() ?: song.key()).withNotes(variant.notes() ?: song.notes()))
                
                val variants = variantService.getVariantsForSong(song.id())
                val original = variants.find { it.name().equals("Original", ignoreCase = true) }
                if (original != null) variantService.updateVariant(original.withStructure(variant.structureJson() ?: "[]"))
                if (original?.id() != variant.id()) variantService.deleteVariant(variant.id())
            }
        }
    }

    fun dispose() = scope.cancel()
}
