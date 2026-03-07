package com.bandassistant.service;

import com.bandassistant.domain.SetlistItem;
import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongSection;
import com.bandassistant.domain.SongVariant;
import com.bandassistant.timeline.TimelineBuilder;

import java.util.List;
import java.util.Optional;

/**
 * Computes the timeline for a setlist — total duration, per-song timing, section cue points.
 */
public class TimelineService {

    private final TimelineBuilder timelineBuilder = new TimelineBuilder();

    public record SongEntry(
            SetlistItem item,
            Song song,
            Optional<SongVariant> variant,
            List<SongSection> sections,
            int estimatedDurationSeconds,
            int startOffsetSeconds
    ) {
        public int displayBpm() {
            return variant
                .flatMap(v -> Optional.ofNullable(v.effectiveBpm(song)))
                .or(() -> Optional.ofNullable(song.bpm()))
                .orElse(120);
        }

        public String displayKey() {
            return variant
                .map(v -> v.effectiveKey(song))
                .orElse(song.key());
        }

        public int endOffsetSeconds() {
            return startOffsetSeconds + estimatedDurationSeconds;
        }
    }

    public List<SongEntry> computeTimeline(
            List<SetlistItem> items,
            java.util.function.Function<Long, Song> songLookup,
            java.util.function.Function<Long, Optional<SongVariant>> variantLookup,
            java.util.function.Function<Long, List<SongSection>> sectionLookup
    ) {
        int cursor = 0;
        var entries = new java.util.ArrayList<SongEntry>();

        for (var item : items) {
            var song     = songLookup.apply(item.songId());
            var variant  = item.variantId() != null ? variantLookup.apply(item.variantId()) : Optional.<SongVariant>empty();
            var sections = sectionLookup.apply(item.songId());
            int duration = estimateDuration(song, sections);

            entries.add(new SongEntry(item, song, variant, sections, duration, cursor));
            cursor += duration + (item.transitionSeconds() != null ? item.transitionSeconds() : 0);
        }

        return List.copyOf(entries);
    }

    public int totalSetlistDurationSeconds(List<SongEntry> timeline) {
        if (timeline.isEmpty()) return 0;
        var last = timeline.get(timeline.size() - 1);
        return last.endOffsetSeconds()
            + (last.item().transitionSeconds() != null ? last.item().transitionSeconds() : 0);
    }

    private int estimateDuration(Song song, List<SongSection> sections) {
        if (sections.isEmpty()) {
            // Если секций нет, прикидываем по стандартной длине (например, 128 тактов)
            int bpm = song.bpm() != null ? song.bpm() : 120;
            return (int)((128.0 * 4 * 60) / bpm);
        }

        // Используем наш новый TimelineBuilder для точного расчета
        var timeline = timelineBuilder.build(song, sections);
        double duration = timeline.totalDurationSeconds();
        
        return duration > 0 ? (int) Math.ceil(duration) : 180;
    }
}
