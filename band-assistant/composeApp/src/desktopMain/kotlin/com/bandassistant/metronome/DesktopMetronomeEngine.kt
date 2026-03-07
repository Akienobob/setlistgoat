package com.bandassistant.metronome

import com.bandassistant.timeline.SongTimeline
import com.bandassistant.timeline.SongEvent
import kotlinx.coroutines.launch
import javax.sound.midi.MidiSystem
import javax.sound.midi.Synthesizer

/**
 * Возвращаемся к MIDI-реализации для Desktop.
 * Это единственный способ добиться идеального тайминга (zero jitter) на JVM.
 */
class DesktopMetronomeEngine : MetronomeEngine() {

    private var synthesizer: Synthesizer? = null
    private var midiChannel: javax.sound.midi.MidiChannel? = null

    init {
        try {
            synthesizer = MidiSystem.getSynthesizer()
            synthesizer?.open()
            // Канал 9 — ударные. Woodblock (76/77) звучит максимально четко.
            midiChannel = synthesizer?.channels?.get(9)
            println("Metronome: MIDI Engine restored (Rock solid timing).")
        } catch (e: Exception) {
            println("Metronome MIDI Error: ${e.message}")
        }
    }

    override fun playClick(isStrong: Boolean) {
        // MIDI noteOn практически не имеет задержки
        val note = if (isStrong) 76 else 77
        midiChannel?.noteOn(note, 100) 
    }

    override fun start(timeline: SongTimeline) {
        if (_isPlaying.value) return
        _isPlaying.value = true

        playbackThread = kotlin.concurrent.thread(priority = Thread.MAX_PRIORITY, isDaemon = true, name = "metronome-desktop-midi") {
            val bpm = timeline.bpm()
            val ticksPerBeat = timeline.ticksPerBeat()
            val nanoPerTick = (60_000_000_000L) / (bpm.toLong() * ticksPerBeat)
            
            val startTime = System.nanoTime()
            var tickCounter = 0L
            val lastEventTick = timeline.allEvents().lastOrNull()?.tick() ?: 0L
            val maxTick = lastEventTick + (ticksPerBeat * 4)

            try {
                while (_isPlaying.value) {
                    val now = System.nanoTime()
                    // Дрифт-фри расчет: считаем, какой тик ДОЛЖЕН звучать сейчас
                    val targetTick = (now - startTime) / nanoPerTick

                    while (tickCounter <= targetTick && _isPlaying.value) {
                        val events = timeline.getEventsAt(tickCounter)
                        for (event in events) {
                            if (event is SongEvent.BeatEvent) {
                                playClick(event.isStrong())
                            }
                        }
                        tickCounter++
                        
                        // Обновляем UI (визуализация)
                        if (tickCounter % (ticksPerBeat / 4) == 0L) {
                            val t = tickCounter
                            uiScope.launch { _currentTick.value = t }
                        }
                    }

                    if (tickCounter > maxTick) {
                        stop()
                        break
                    }

                    // Микро-пауза для экономии CPU, но без потери точности
                    val nextTickTime = startTime + (tickCounter * nanoPerTick)
                    val remaining = nextTickTime - System.nanoTime()
                    if (remaining > 2_000_000) { // Если больше 2мс - спим
                        Thread.sleep(1)
                    } else if (remaining > 0) {
                        Thread.yield() // Если меньше 2мс - просто ждем
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isPlaying.value = false
            }
        }
    }

    override fun stop() {
        super.stop()
        try {
            midiChannel?.allNotesOff()
        } catch (e: Exception) {}
    }
}
