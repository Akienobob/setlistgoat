package com.bandassistant.metronome

import com.bandassistant.timeline.SongTimeline
import com.bandassistant.timeline.SongEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/**
 * Базовый движок метронома.
 */
abstract class MetronomeEngine {
    protected val uiScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    protected val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    protected val _currentTick = MutableStateFlow(0L)
    val currentTick: StateFlow<Long> = _currentTick.asStateFlow()

    protected var playbackThread: Thread? = null

    abstract fun playClick(isStrong: Boolean)

    open fun start(timeline: SongTimeline) {
        if (_isPlaying.value) return
        _isPlaying.value = true
        
        val audioExecutor = Executors.newFixedThreadPool(2)

        playbackThread = thread(start = true, isDaemon = true, name = "metronome-basic") {
            val bpm = timeline.bpm()
            val ticksPerBeat = timeline.ticksPerBeat()
            val nanoPerTick = (60_000_000_000L) / (bpm.toLong() * ticksPerBeat)
            
            var startTime = System.nanoTime()
            var tickCounter = 0L
            val maxTick = (timeline.allEvents().lastOrNull()?.tick() ?: 0L) + (ticksPerBeat * 4)

            while (_isPlaying.value && !Thread.currentThread().isInterrupted) {
                val now = System.nanoTime()
                val expectedTick = (now - startTime) / nanoPerTick

                if (tickCounter <= expectedTick) {
                    while (tickCounter <= expectedTick) {
                        val events = timeline.getEventsAt(tickCounter)
                        for (event in events) {
                            if (event is SongEvent.BeatEvent) {
                                audioExecutor.execute { playClick(event.isStrong()) }
                            }
                        }
                        tickCounter++
                    }
                    if (tickCounter % 120 == 0L) {
                        val t = tickCounter
                        uiScope.launch { _currentTick.value = t }
                    }
                }

                if (tickCounter > maxTick) {
                    stop()
                    break
                }
                Thread.yield()
            }
            audioExecutor.shutdown()
        }
    }

    open fun stop() {
        _isPlaying.value = false
        playbackThread?.interrupt()
        playbackThread = null
        uiScope.launch { _currentTick.value = 0L }
    }
}
