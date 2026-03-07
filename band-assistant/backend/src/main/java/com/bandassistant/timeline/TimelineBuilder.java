package com.bandassistant.timeline;

import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts Song + Sections into a playable SongTimeline.
 */
public class TimelineBuilder {

    private static final int TICKS_PER_QUARTER = 480;

    /**
     * @param subdivisionFactor 1 for Quarters, 2 for Eighths, 4 for Sixteenths.
     */
    public SongTimeline build(Song song, List<SongSection> sections, int subdivisionFactor) {
        int bpm = song.bpm() != null ? song.bpm() : 120;
        List<SongEvent> allEvents = new ArrayList<>();
        
        long currentTick = 0;
        // Рассчитываем, через сколько тиков должен быть каждый удар (клик)
        int ticksPerClick = TICKS_PER_QUARTER / subdivisionFactor;

        for (var section : sections) {
            allEvents.add(new SongEvent.SectionStartEvent(currentTick, section.type(), section.label()));

            int bars = section.measureCount() != null ? section.measureCount() : 1;
            int num  = section.tsNumerator() != null ? section.tsNumerator() : 4;
            
            // Расставляем клики с учетом подразделений
            for (int bar = 0; bar < bars; bar++) {
                int totalClicksInBar = num * subdivisionFactor;
                for (int click = 0; click < totalClicksInBar; click++) {
                    // Акцент ставим только на первую долю такта (начало такта)
                    boolean isStrong = (click == 0);
                    allEvents.add(new SongEvent.BeatEvent(
                            currentTick + (long) click * ticksPerClick, 
                            (click / subdivisionFactor) + 1, 
                            isStrong
                    ));
                }
                currentTick += (long) num * TICKS_PER_QUARTER;
            }
        }

        Map<Long, List<SongEvent>> eventsByTick = new HashMap<>();
        for (var event : allEvents) {
            eventsByTick.computeIfAbsent(event.tick(), k -> new ArrayList<>()).add(event);
        }

        return new SongTimeline(song.id(), bpm, TICKS_PER_QUARTER, allEvents, eventsByTick);
    }

    /** Compatibility method for simple quarter-note timeline. */
    public SongTimeline build(Song song, List<SongSection> sections) {
        return build(song, sections, 1);
    }
}
