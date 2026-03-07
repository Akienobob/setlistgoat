package com.bandassistant.service;

/**
 * Metronome state machine — pure domain logic, no audio code.
 */
public class MetronomeService {

    public enum Subdivision {
        QUARTER(1), EIGHTH(2), SIXTEENTH(4);

        public final int multiplier;
        Subdivision(int multiplier) { this.multiplier = multiplier; }
    }

    public record MetronomeConfig(
            int bpm,
            int beatsPerBar,
            Subdivision subdivision
    ) {
        public MetronomeConfig {
            if (bpm < 20 || bpm > 300) throw new IllegalArgumentException("BPM must be 20–300");
            if (beatsPerBar < 1 || beatsPerBar > 16) throw new IllegalArgumentException("Beats per bar must be 1–16");
        }

        public static MetronomeConfig defaults() {
            return new MetronomeConfig(120, 4, Subdivision.QUARTER);
        }

        public double tickIntervalMs() {
            return (60_000.0 / bpm) / subdivision.multiplier;
        }

        public MetronomeConfig withBpm(int bpm)                  { return new MetronomeConfig(bpm, beatsPerBar, subdivision); }
        public MetronomeConfig withBeatsPerBar(int beatsPerBar)  { return new MetronomeConfig(bpm, beatsPerBar, subdivision); }
        public MetronomeConfig withSubdivision(Subdivision sub)  { return new MetronomeConfig(bpm, beatsPerBar, sub); }
    }

    private static final int MAX_TAP_HISTORY = 8;
    private static final long TAP_TIMEOUT_MS = 2500;

    private final long[] tapTimes = new long[MAX_TAP_HISTORY];
    private int tapCount = 0;

    public int recordTap() {
        long now = System.currentTimeMillis();
        if (tapCount > 0 && (now - tapTimes[(tapCount - 1) % MAX_TAP_HISTORY]) > TAP_TIMEOUT_MS) {
            tapCount = 0;
        }
        tapTimes[tapCount % MAX_TAP_HISTORY] = now;
        tapCount++;
        return tapCount >= 2 ? calculateTapBpm() : -1;
    }

    public void resetTapTempo() {
        tapCount = 0;
    }

    private int calculateTapBpm() {
        int usable = Math.min(tapCount, MAX_TAP_HISTORY);
        int intervals = usable - 1;
        if (intervals < 1) return -1;

        long oldest = tapTimes[(tapCount - usable) % MAX_TAP_HISTORY];
        long newest = tapTimes[(tapCount - 1) % MAX_TAP_HISTORY];
        double avgIntervalMs = (double)(newest - oldest) / intervals;
        int bpm = (int) Math.round(60_000.0 / avgIntervalMs);
        return Math.clamp(bpm, 20, 300);
    }
}
