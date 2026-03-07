package com.bandassistant.timeline;

/**
 * Represents a musical time signature (e.g., 4/4, 3/4).
 */
public record TimeSignature(int beatsPerBar, int beatUnit) {
    public static final TimeSignature DEFAULT_4_4 = new TimeSignature(4, 4);
}
