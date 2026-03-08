package com.bandassistant.viewmodel

import com.bandassistant.domain.SongSection
import com.bandassistant.service.SongService
import com.bandassistant.service.StructureService
import com.bandassistant.timeline.TimelineBuilder
import com.bandassistant.metronome.MetronomeEngine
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
        data class Success(val sections: List<SongSection>, val songTitle: String = "", val bpm: Int = 120) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    val isPlaying = metronomeEngine.isPlaying
    val currentTick = metronomeEngine.currentTick

    init { load() }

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

    /**
     * "Умное" добавление секции на основе последней существующей.
     */
    fun addSection() {
        val currentState = _state.value as? State.Success
        val lastSection = currentState?.sections?.lastOrNull()
        
        val nextType: SongSection.SectionType = when (lastSection?.type()) {
            null -> SongSection.SectionType.Intro()
            is SongSection.SectionType.Intro -> SongSection.SectionType.Verse()
            is SongSection.SectionType.Verse -> SongSection.SectionType.Chorus()
            is SongSection.SectionType.Chorus -> SongSection.SectionType.Verse() // После припева обычно куплет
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

    fun moveSection(fromIndex: Int, toIndex: Int) {
        val currentState = _state.value as? State.Success ?: return
        val currentSections = currentState.sections.toMutableList()
        if (fromIndex !in currentSections.indices || toIndex !in currentSections.indices) return
        
        val item = currentSections.removeAt(fromIndex)
        currentSections.add(toIndex, item)
        
        _state.update { (it as State.Success).copy(sections = currentSections) }
    }

    fun commitReorder() {
        val currentState = _state.value as? State.Success ?: return
        val orderedIds = currentState.sections.map { it.id() }
        scope.launch {
            runCatching { structureService.reorderSections(songId, orderedIds) }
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

    private fun load() {
        scope.launch {
            runCatching {
                val song = songService.getSongById(songId)
                val sections = structureService.getSectionsForSong(songId)
                Triple(sections, song.title(), song.bpm() ?: 120)
            }
                .onSuccess { (sections, title, bpm) -> 
                    _state.value = State.Success(sections, title, bpm) 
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
