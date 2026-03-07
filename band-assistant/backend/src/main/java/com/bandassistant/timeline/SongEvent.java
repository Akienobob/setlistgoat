package com.bandassistant.timeline;

import com.bandassistant.domain.SongSection;

/**
 * Represents something that happens at a specific tick in the song.
 */
public sealed interface SongEvent 
    permits SongEvent.SectionStartEvent, 
            SongEvent.BeatEvent, 
            SongEvent.CountdownEvent,
            SongEvent.CueEvent {

    long tick();

    /** Start of a musical section (Intro, Verse, etc.) */
    record SectionStartEvent(long tick, SongSection.SectionType type, String label) implements SongEvent {}

    /** A metronome tick. */
    record BeatEvent(long tick, int beatNumber, boolean isStrong) implements SongEvent {}

    /** Audio/Visual countdown before a section. */
    record CountdownEvent(long tick, int beatsRemaining) implements SongEvent {}

    /** General cue (lyrics, notes, guitar changes). */
    record CueEvent(long tick, String message) implements SongEvent {}
}
