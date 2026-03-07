package com.bandassistant.viewmodel

import com.bandassistant.service.MetronomeService
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.timeline.TimelineBuilder
import com.bandassistant.domain.Song
import com.bandassistant.domain.SongSection
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class MetronomeViewModel(
    private val metronomeService: MetronomeService,
    private val metronomeEngine: MetronomeEngine
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val timelineBuilder = TimelineBuilder()

    data class State(
        val config: MetronomeService.MetronomeConfig = MetronomeService.MetronomeConfig.defaults(),
        val isPlaying: Boolean = false,
        val currentBeat: Int = 0,
        val isAccent: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        // Инициализируем состояние текущим статусом движка
        _state.update { it.copy(isPlaying = metronomeEngine.isPlaying.value) }

        scope.launch {
            metronomeEngine.isPlaying.collect { playing ->
                _state.update { it.copy(isPlaying = playing) }
            }
        }

        scope.launch {
            metronomeEngine.currentTick.collect { tick ->
                val config = _state.value.config
                val ticksPerBeat = 480 
                
                val divisor = when (config.subdivision) {
                    MetronomeService.Subdivision.QUARTER -> ticksPerBeat
                    MetronomeService.Subdivision.EIGHTH -> ticksPerBeat / 2
                    MetronomeService.Subdivision.SIXTEENTH -> ticksPerBeat / 4
                }
                
                val totalSteps = (tick / divisor).toInt()
                val stepsPerBar = when (config.subdivision) {
                    MetronomeService.Subdivision.QUARTER -> config.beatsPerBar
                    MetronomeService.Subdivision.EIGHTH -> config.beatsPerBar * 2
                    MetronomeService.Subdivision.SIXTEENTH -> config.beatsPerBar * 4
                }
                
                val currentStepInBar = totalSteps % stepsPerBar
                val isAccent = currentStepInBar == 0
                
                _state.update { it.copy(currentBeat = currentStepInBar, isAccent = isAccent) }
            }
        }
    }

    fun togglePlayback() {
        if (metronomeEngine.isPlaying.value) {
            metronomeEngine.stop()
        } else {
            start()
        }
    }

    fun setBpm(bpm: Int) {
        val newConfig = _state.value.config.withBpm(bpm.coerceIn(20, 300))
        _state.update { it.copy(config = newConfig) }
        if (metronomeEngine.isPlaying.value) {
            metronomeEngine.stop()
            start()
        }
    }

    fun setBeatsPerBar(beats: Int) {
        val newConfig = _state.value.config.withBeatsPerBar(beats)
        _state.update { it.copy(config = newConfig, currentBeat = 0) }
        if (metronomeEngine.isPlaying.value) {
            metronomeEngine.stop()
            start()
        }
    }

    fun setSubdivision(sub: MetronomeService.Subdivision) {
        val newConfig = _state.value.config.withSubdivision(sub)
        _state.update { it.copy(config = newConfig) }
        if (metronomeEngine.isPlaying.value) {
            metronomeEngine.stop()
            start()
        }
    }

    fun tap() {
        val bpm = metronomeService.recordTap()
        if (bpm > 0) setBpm(bpm)
    }

    private fun start() {
        val config = _state.value.config
        
        // Теперь мы передаем subdivisionFactor (1, 2 или 4) прямо в билдер
        val factor = when (config.subdivision) {
            MetronomeService.Subdivision.QUARTER -> 1
            MetronomeService.Subdivision.EIGHTH -> 2
            MetronomeService.Subdivision.SIXTEENTH -> 4
        }

        // BPM остается РЕАЛЬНЫМ (не "надутым")
        val song = Song.create("Metronome", null, config.bpm, null, null)
        
        // Создаем секцию с реальным количеством тактов
        val sections = listOf(
            SongSection(0, 0, SongSection.SectionType.Intro(), "Metronome", 0, 999, config.beatsPerBar, 4, null, null, null)
        )
        
        // Вызываем новый метод билдера с коэффициентом
        val timeline = timelineBuilder.build(song, sections, factor)
        metronomeEngine.start(timeline)
    }

    fun dispose() {
        // Оставляем в фоне
    }
}
