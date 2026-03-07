package com.bandassistant.timeline;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * An immutable generated timeline of a song.
 */
public record SongTimeline(
        long songId,
        int bpm,
        int ticksPerBeat,
        List<SongEvent> allEvents,
        Map<Long, List<SongEvent>> eventsByTick
) {
    public static final int DEFAULT_TICKS_PER_BEAT = 480;

    /** Returns total duration of the song in seconds. */
    public double totalDurationSeconds() {
        if (allEvents.isEmpty()) return 0.0;
        long maxTick = allEvents.stream().mapToLong(SongEvent::tick).max().orElse(0L);
        // We need to add the duration of the last bar/beat if needed, 
        // but for now, the last event (end of last section) defines the length.
        return (double) maxTick / (ticksPerBeat * (bpm / 60.0));
    }

    public List<SongEvent> getEventsAt(long tick) {
        return eventsByTick.getOrDefault(tick, List.of());
    }
}
