package com.bandassistant.viewmodel

import com.bandassistant.domain.Song
import com.bandassistant.service.SongService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SongEditorViewModel(
    private val songService: SongService,
    private val songId: Long? = null
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    data class FormState(
        val title: String = "",
        val artist: String = "",
        val bpm: String = "",
        val key: String = "",
        val notes: String = "",
        val isLoading: Boolean = false,
        val isSaved: Boolean = false,
        val error: String? = null
    ) {
        val isValid get() = title.isNotBlank()
        val bpmInt  get() = bpm.toIntOrNull()
    }

    private val _form = MutableStateFlow(FormState())
    val form: StateFlow<FormState> = _form.asStateFlow()

    init {
        if (songId != null && songId > 0) loadSong(songId)
    }

    fun onTitleChanged(v: String)  { _form.update { it.copy(title = v, error = null) } }
    fun onArtistChanged(v: String) { _form.update { it.copy(artist = v) } }
    fun onBpmChanged(v: String)    { _form.update { it.copy(bpm = v) } }
    fun onKeyChanged(v: String)    { _form.update { it.copy(key = v) } }
    fun onNotesChanged(v: String)  { _form.update { it.copy(notes = v) } }

    /**
     * Сохраняет песню.
     * @param onSuccess Callback, вызываемый после успешного сохранения. Передает ID песни.
     */
    fun save(onSuccess: ((Long) -> Unit)? = null) {
        val f = _form.value
        if (!f.isValid) {
            _form.update { it.copy(error = "Title is required") }
            return
        }
        scope.launch {
            _form.update { it.copy(isLoading = true, error = null) }
            runCatching {
                if (songId == null || songId <= 0) {
                    val created = songService.createSong(
                        f.title, 
                        f.artist.ifBlank { null }, 
                        f.bpmInt, 
                        f.key.ifBlank { null }, 
                        f.notes.ifBlank { null }
                    )
                    created.id()
                } else {
                    val existing = songService.getSongById(songId)
                    val updated = songService.updateSong(
                        existing.withTitle(f.title)
                            .withArtist(f.artist.ifBlank { null })
                            .withBpm(f.bpmInt)
                            .withKey(f.key.ifBlank { null })
                            .withNotes(f.notes.ifBlank { null })
                    )
                    updated.id()
                }
            }
                .onSuccess { id -> 
                    _form.update { it.copy(isLoading = false, isSaved = (onSuccess == null)) } 
                    onSuccess?.invoke(id)
                }
                .onFailure { e -> 
                    _form.update { it.copy(isLoading = false, error = e.message ?: "Save failed") } 
                }
        }
    }

    private fun loadSong(id: Long) {
        scope.launch {
            _form.update { it.copy(isLoading = true) }
            runCatching { songService.getSongById(id) }
                .onSuccess { song ->
                    _form.update { it.copy(
                        title = song.title(),
                        artist = song.artist() ?: "",
                        bpm = song.bpm()?.toString() ?: "",
                        key = song.key() ?: "",
                        notes = song.notes() ?: "",
                        isLoading = false
                    )}
                }
                .onFailure { e -> 
                    _form.update { it.copy(isLoading = false, error = e.message ?: "Load failed") } 
                }
        }
    }

    fun dispose() = scope.cancel()
}
