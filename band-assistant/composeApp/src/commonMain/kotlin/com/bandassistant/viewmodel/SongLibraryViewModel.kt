package com.bandassistant.viewmodel

import com.bandassistant.domain.Song
import com.bandassistant.service.SongService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SongLibraryViewModel(private val songService: SongService) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    sealed interface State {
        data object Loading : State
        data class Error(val message: String) : State
        data class Success(
            val songs: List<Song>,
            val searchQuery: String = ""
        ) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        scope.launch {
            _state.value = State.Loading
            runCatching { songService.getAllSongs() }
                .onSuccess { songs ->
                    _state.value = State.Success(songs.sortedBy { it.title() })
                }
                .onFailure { e ->
                    _state.value = State.Error(e.message ?: "Unknown error")
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        val currentState = _state.value
        if (currentState is State.Success) {
            _state.update { currentState.copy(searchQuery = query) }
            scope.launch {
                runCatching { songService.searchSongs(query) }
                    .onSuccess { songs ->
                        _state.update { 
                            (it as State.Success).copy(songs = songs.sortedBy { s -> s.title() }) 
                        }
                    }
            }
        }
    }

    fun deleteSong(id: Long) {
        scope.launch {
            runCatching { songService.deleteSong(id) }
                .onSuccess { refresh() }
        }
    }

    fun dispose() {
        scope.cancel()
    }
}
