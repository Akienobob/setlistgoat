package com.bandassistant.viewmodel

import com.bandassistant.domain.Song
import com.bandassistant.domain.SongVariant
import com.bandassistant.service.SongService
import com.bandassistant.service.VariantService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SongLibraryViewModel(
    private val songService: SongService,
    private val variantService: VariantService
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    data class SongWithVariants(
        val song: Song,
        val variants: List<SongVariant>,
        val isExpanded: Boolean = false
    )

    sealed interface State {
        data object Loading : State
        data class Success(val items: List<SongWithVariants>, val searchQuery: String = "") : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        scope.launch {
            _state.value = State.Loading
            runCatching {
                val query = (_state.value as? State.Success)?.searchQuery ?: ""
                val songs = if (query.isBlank()) songService.getAllSongs() else songService.searchSongs(query)
                
                songs.map { song ->
                    val variants = variantService.getVariantsForSong(song.id())
                    SongWithVariants(song, variants)
                }
            }
                .onSuccess { items -> _state.value = State.Success(items, (_state.value as? State.Success)?.searchQuery ?: "") }
                .onFailure { e -> _state.value = State.Error(e.message ?: "Unknown error") }
        }
    }

    fun onSearchQueryChanged(query: String) {
        val current = _state.value as? State.Success ?: return
        _state.value = current.copy(searchQuery = query)
        refresh()
    }

    fun toggleExpanded(songId: Long) {
        val current = _state.value as? State.Success ?: return
        val newItems = current.items.map {
            if (it.song.id() == songId) it.copy(isExpanded = !it.isExpanded) else it
        }
        _state.value = current.copy(items = newItems)
    }

    fun deleteSong(id: Long) {
        scope.launch {
            runCatching { songService.deleteSong(id) }
                .onSuccess { refresh() }
        }
    }

    fun deleteVariant(variantId: Long, songId: Long) {
        scope.launch {
            runCatching { 
                variantService.deleteVariant(variantId)
                
                // Проверяем, сколько вариантов осталось
                val remaining = variantService.getVariantsForSong(songId)
                if (remaining.size == 1) {
                    val last = remaining[0]
                    if (!last.name().equals("Original", ignoreCase = true)) {
                        variantService.updateVariant(last.withName("Original"))
                    }
                }
            }
                .onSuccess { refresh() }
        }
    }

    fun promoteVariantToMain(variant: SongVariant) {
        scope.launch {
            runCatching {
                val song = songService.getSongById(variant.songId())
                
                // 1. Обновляем основную песню данными из варианта
                val updatedSong = song
                    .withBpm(variant.bpmOverride() ?: song.bpm())
                    .withKey(variant.keyOverride() ?: song.key())
                    .withNotes(variant.notes() ?: song.notes())
                
                songService.updateSong(updatedSong)
                
                // 2. Находим текущий "Original" и заменяем его структуру структурой из этого варианта
                val variants = variantService.getVariantsForSong(song.id())
                val original = variants.find { it.name().equals("Original", ignoreCase = true) }
                
                if (original != null) {
                    variantService.updateVariant(original.withStructure(variant.structureJson() ?: "[]"))
                }
                
                // 3. Удаляем этот вариант, так как он теперь стал "главным" (частью Original)
                if (original?.id() != variant.id()) {
                    variantService.deleteVariant(variant.id())
                }
            }
                .onSuccess { refresh() }
        }
    }
}
