package com.bandassistant.viewmodel

import com.bandassistant.domain.SongSection
import com.bandassistant.service.SongService
import com.bandassistant.service.StructureService
import com.bandassistant.service.VariantService
import com.bandassistant.timeline.TimelineBuilder
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.util.ChordProcessor
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class StructureEditorViewModel(
    private val structureService: StructureService,
    private val songService: SongService,
    private val variantService: VariantService,
    private val songId: Long,
    private val variantId: Long? = null,
    private val metronomeEngine: MetronomeEngine
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val timelineBuilder = TimelineBuilder()

    sealed interface State {
        data object Loading : State
        data class Success(
            val sections: List<SongSection>, 
            val songTitle: String = "", 
            val bpm: Int = 120, 
            val key: String = "", 
            val transposition: Int = 0
        ) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    val isPlaying = metronomeEngine.isPlaying
    val currentTick = metronomeEngine.currentTick

    init { load() }

    fun transpose(semitones: Int) {
        val s = _state.value as? State.Success ?: return
        if (s.key.isBlank()) return // Нельзя транспонировать пустую тональность
        _state.update { s.copy(transposition = s.transposition + semitones) }
    }

    fun saveTransposition() {
        val s = _state.value as? State.Success ?: return
        if (s.transposition == 0 || s.key.isBlank()) return
        
        scope.launch {
            runCatching {
                // 1. Обновляем аккорды во всех секциях
                val updatedSections = s.sections.map {
                    it.withLyrics(ChordProcessor.transpose(it.lyrics() ?: "", s.transposition))
                }
                updatedSections.forEach { structureService.updateSection(songId, variantId, it) }
                
                // 2. Транспонируем саму ноту тональности
                val newKey = ChordProcessor.transposeNote(s.key, s.transposition)
                
                // 3. Обновляем тональность в метаданных
                if (variantId != null && variantId > 0) {
                    val variants = variantService.getVariantsForSong(songId)
                    val currentVariant = variants.find { it.id() == variantId }
                    if (currentVariant != null) {
                        variantService.updateVariant(currentVariant.withKeyOverride(newKey))
                    }
                } else {
                    val song = songService.getSongById(songId).withKey(newKey)
                    songService.updateSong(song)
                }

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
            runCatching { structureService.addSection(songId, variantId, nextType, nextType.displayName()) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun duplicateSection(index: Int) {
        scope.launch {
            runCatching { structureService.duplicateSection(songId, variantId, index) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun deleteSection(index: Int) {
        scope.launch {
            runCatching { structureService.deleteSection(songId, variantId, index) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun updateSection(section: SongSection) {
        val currentTransposition = (_state.value as? State.Success)?.transposition ?: 0
        
        scope.launch {
            runCatching {
                val sectionToSave = if (currentTransposition != 0) {
                    section.withLyrics(ChordProcessor.transpose(section.lyrics() ?: "", -currentTransposition))
                } else {
                    section
                }
                structureService.updateSection(songId, variantId, sectionToSave) 
            }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    fun moveUp(index: Int) {
        val sections = (_state.value as? State.Success)?.sections ?: return
        if (index <= 0) return
        
        val newOrder = (0 until sections.size).toMutableList()
        val temp = newOrder[index]
        newOrder[index] = newOrder[index - 1]
        newOrder[index - 1] = temp
        
        reorder(newOrder)
    }

    fun moveDown(index: Int) {
        val sections = (_state.value as? State.Success)?.sections ?: return
        if (index < 0 || index >= sections.size - 1) return
        
        val newOrder = (0 until sections.size).toMutableList()
        val temp = newOrder[index]
        newOrder[index] = newOrder[index + 1]
        newOrder[index + 1] = temp
        
        reorder(newOrder)
    }

    private fun reorder(newOrder: List<Int>) {
        scope.launch {
            runCatching { structureService.reorderSections(songId, variantId, newOrder) }
                .onSuccess { load() }
                .onFailure { setError(it) }
        }
    }

    private fun load(resetTransposition: Boolean = false) {
        scope.launch {
            runCatching {
                val song = songService.getSongById(songId)
                val sections = structureService.getSections(songId, variantId)
                
                val title = song.title()
                
                val (bpm, key) = if (variantId != null && variantId > 0) {
                    val variants = variantService.getVariantsForSong(songId)
                    val variant = variants.find { it.id() == variantId }
                    if (variant != null) {
                        Pair(variant.effectiveBpm(song) ?: 120, variant.effectiveKey(song) ?: "")
                    } else {
                        Pair(song.bpm() ?: 120, song.key() ?: "")
                    }
                } else {
                    Pair(song.bpm() ?: 120, song.key() ?: "")
                }
                
                val currentTransposition = if (resetTransposition) 0 else (_state.value as? State.Success)?.transposition ?: 0
                State.Success(sections, title, bpm, key, currentTransposition)
            }
                .onSuccess { newState -> _state.value = newState }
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
