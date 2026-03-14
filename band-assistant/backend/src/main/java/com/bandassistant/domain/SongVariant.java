package com.bandassistant.domain;

import java.time.Instant;

public record SongVariant(
        long id,
        long songId,
        String name,
        Integer bpmOverride,
        String keyOverride,
        String notes,
        String structureJson,
        Integer durationSeconds,
        Instant createdAt
) {
    public SongVariant {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Variant name must not be blank");
    }

    public static SongVariant create(long songId, String name) {
        return new SongVariant(0, songId, name, null, null, null, null, null, Instant.now());
    }

    public SongVariant withName(String name)           { return new SongVariant(id, songId, name, bpmOverride, keyOverride, notes, structureJson, durationSeconds, createdAt); }
    public SongVariant withBpmOverride(Integer bpm)   { return new SongVariant(id, songId, name, bpm, keyOverride, notes, structureJson, durationSeconds, createdAt); }
    public SongVariant withKeyOverride(String key)    { return new SongVariant(id, songId, name, bpmOverride, key, notes, structureJson, durationSeconds, createdAt); }
    public SongVariant withNotes(String notes)        { return new SongVariant(id, songId, name, bpmOverride, keyOverride, notes, structureJson, durationSeconds, createdAt); }
    public SongVariant withStructure(String json)     { return new SongVariant(id, songId, name, bpmOverride, keyOverride, notes, json, durationSeconds, createdAt); }
    public SongVariant withDuration(Integer seconds)  { return new SongVariant(id, songId, name, bpmOverride, keyOverride, notes, structureJson, seconds, createdAt); }

    public Integer effectiveBpm(Song song) {
        return bpmOverride != null ? bpmOverride : song.bpm();
    }

    public String effectiveKey(Song song) {
        return keyOverride != null ? keyOverride : song.key();
    }

    public Integer effectiveDuration(Song song) {
        return durationSeconds != null ? durationSeconds : song.durationSeconds();
    }
}
