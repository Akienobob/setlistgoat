package com.bandassistant.viewmodel

import com.bandassistant.domain.SongSection
import com.bandassistant.service.SongService
import com.bandassistant.service.StructureService
import com.bandassistant.timeline.TimelineBuilder
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.util.ChordProcessor
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class StructureEditorViewModel(
    private val structureService: StructureService,
    private val songService: SongService,
    private val songId: Long,
    private val metronomeEngine: MetronomeEngine
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val timelineBuilder = TimelineBuilder()

    sealed interface State {
        data object Loading : State
        data class Success(val sections: List<SongSection>, val songTitle: String = "", val bpm: Int = 120, val key: String = "C", val transposition: Int = 0) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    val isPlaying = metronomeEngine.isPlaying
    val currentTick = metronomeEngine.currentTick

    init { load() }

    fun transpose(semitones: Int) {
        val s = _state.value as? State.Success ?: return
        _state.update { s.copy(transposition = s.transposition + semitones) }
    }

    fun saveTransposition() {
        val s = _state.value as? State.Success ?: return
        if (s.transposition == 0) return
        
        scope.launch {
            runCatching {
                val updatedSections = s.sections.map {
                    it.withLyrics(ChordProcessor.transpose(it.lyrics() ?: "", s.transposition))
                }
                updatedSections.forEach { structureService.updateSection(it) }
                
                val newKey = ChordProcessor.transpose(s.key, s.transposition)
                val song = songService.getSongById(songId).withKey(newKey)
                songService.updateSong(song)

                load(resetTransposition = true)
            }.onFailure { setError(it) }
        }
    }

    fun togglePlay() {
        val s = _state.value as? State.Success ?: return
        if (metronomeEngine.isPlaying.value) {
            metronomeEngine.stop()
        } else {
            val song = songService.getSongById(songId)
            val timeline = timelineBuilder.build(song, s.sections)
            metronomeEngine.start(timeline)
        }
    }

    fun addSection() {
        val currentState = _state.value as? State.Success
        val lastSection = currentState?.sections?.lastOrNull()
        
        val nextType: SongSection.SectionType = when (lastSection?.type()) {
            null -> SongSection.SectionType.Intro()
            is SongSection.SectionType.Intro -> SongSection.SectionType.Verse()
            is SongSection.SectionType.Verse -> SongSection.SectionType.Chorus()
            is SongSection.SectionType.Chorus -> SongSection.SectionType.Verse()
            is SongSection.SectionType.Bridge -> SongSection.SectionType.Chorus()
            else -> SongSection.SectionType.Verse()
        }

        scope.launch {
            runCatching { structureService.addSection(songId, nextType, nextType.displayName()) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun duplicateSection(sectionId: Long) {
        scope.launch {
            runCatching { structureService.duplicateSection(sectionId) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun deleteSection(sectionId: Long) {
        scope.launch {
            runCatching { structureService.deleteSection(sectionId) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun updateSection(section: SongSection) {
        scope.launch {
            runCatching { structureService.updateSection(section) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun moveUp(sectionId: Long) {
        val sections = (_state.value as? State.Success)?.sections ?: return
        val idx = sections.indexOfFirst { it.id() == sectionId }
        if (idx <= 0) return
        val reordered = sections.toMutableList().also { it.add(idx - 1, it.removeAt(idx)) }
        reorder(reordered.map { it.id() })
    }

    fun moveDown(sectionId: Long) {
        val sections = (_state.value as? State.Success)?.sections ?: return
        val idx = sections.indexOfFirst { it.id() == sectionId }
        if (idx == -1 || idx >= sections.size - 1) return
        val reordered = sections.toMutableList().also { it.add(idx + 1, it.removeAt(idx)) }
        reorder(reordered.map { it.id() })
    }

    private fun reorder(orderedIds: List<Long>) {
        scope.launch {
            runCatching { structureService.reorderSections(songId, orderedIds) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    private fun load(resetTransposition: Boolean = false) {
        scope.launch {
            runCatching {
                val song = songService.getSongById(songId)
                val sections = structureService.getSectionsForSong(songId)
                // Возвращаем объект с данными, чтобы не ограничиваться Triple
                object {
                    val sections = sections
                    val title = song.title()
                    val bpm = song.bpm() ?: 120
                    val key = song.key() ?: "C"
                }
            }
                .onSuccess { data -> 
                    val transposition = if (resetTransposition) 0 else (_state.value as? State.Success)?.transposition ?: 0
                    _state.value = State.Success(data.sections, data.title, data.bpm, data.key, transposition)
                }
                .onFailure { setError(it) }
        }
    }

    private fun setError(t: Throwable) {
        _state.value = State.Error(t.message ?: "Unknown error")
    }

    fun dispose() {
        metronomeEngine.stop()
        scope.cancel()
    }
}
