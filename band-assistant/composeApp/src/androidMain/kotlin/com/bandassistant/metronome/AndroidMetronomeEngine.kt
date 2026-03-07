package com.bandassistant.metronome

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.bandassistant.timeline.SongTimeline
import com.bandassistant.timeline.SongEvent
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

/**
 * Android-реализация метронома на базе SoundPool для минимальной задержки.
 */
class AndroidMetronomeEngine(private val context: Context) : MetronomeEngine() {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                // Меняем USAGE на MEDIA, чтобы громкость регулировалась стандартными кнопками телефона
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .build()

    private var clickSoundId: Int = 0
    private var strongClickSoundId: Int = 0

    init {
        clickSoundId = loadSound("click")
        strongClickSoundId = loadSound("click_strong")
        if (strongClickSoundId == 0) strongClickSoundId = clickSoundId
    }

    private fun loadSound(name: String): Int {
        val id = context.resources.getIdentifier(name, "raw", context.packageName)
        return if (id != 0) {
            soundPool.load(context, id, 1)
        } else {
            0
        }
    }

    override fun playClick(isStrong: Boolean) {
        val soundId = if (isStrong) strongClickSoundId else clickSoundId
        if (soundId != 0) {
            soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
        }
    }

    override fun start(timeline: SongTimeline) {
        if (_isPlaying.value) return
        _isPlaying.value = true

        playbackThread = thread(priority = Thread.MAX_PRIORITY, isDaemon = true, name = "metronome-android") {
            val bpm = timeline.bpm()
            val ticksPerBeat = timeline.ticksPerBeat()
            val nanoPerTick = (60_000_000_000L) / (bpm.toLong() * ticksPerBeat)
            
            val startTime = System.nanoTime()
            var tickCounter = 0L
            val lastEventTick = timeline.allEvents().lastOrNull()?.tick() ?: 0L
            val maxTick = lastEventTick + (ticksPerBeat * 4)

            try {
                while (_isPlaying.value && !Thread.currentThread().isInterrupted) {
                    val now = System.nanoTime()
                    val targetTick = (now - startTime) / nanoPerTick

                    while (tickCounter <= targetTick && _isPlaying.value) {
                        val events = timeline.getEventsAt(tickCounter)
                        for (event in events) {
                            if (event is SongEvent.BeatEvent) {
                                playClick(event.isStrong())
                            }
                        }
                        tickCounter++
                        
                        if (tickCounter % (ticksPerBeat / 4) == 0L) {
                            val current = tickCounter
                            uiScope.launch { _currentTick.value = current }
                        }
                    }

                    if (tickCounter > maxTick) {
                        stop()
                        break
                    }

                    val nextTickTime = startTime + (tickCounter * nanoPerTick)
                    val remaining = nextTickTime - System.nanoTime()
                    if (remaining > 2_000_000) {
                        Thread.sleep(1)
                    } else if (remaining > 0) {
                        Thread.yield()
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
    }
}
