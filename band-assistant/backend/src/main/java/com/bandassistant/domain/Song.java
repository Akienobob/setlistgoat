package com.bandassistant.domain;

import java.time.Instant;

public record Song(
        long id,
        String title,
        String artist,
        Integer bpm,
        String key,
        String notes,
        String status,
        Integer energyLevel,
        Integer durationSeconds,
        Instant createdAt,
        Instant updatedAt
) {
    public Song {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Song title must not be blank");
        // Разрешаем 0 или null как "значение не задано"
        if (bpm != null && bpm != 0 && (bpm < 20 || bpm > 1000)) {
            throw new IllegalArgumentException("BPM must be between 20 and 1000 (or 0 if unknown)");
        }
    }

    /**
     * Legacy factory for backward compatibility with existing code.
     */
    public static Song create(String title, String artist, Integer bpm, String key, String notes) {
        var now = Instant.now();
        return new Song(0, title, artist, bpm, key, notes, "READY", 5, null, now, now);
    }

    public Song withTitle(String title)           { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, durationSeconds, createdAt, Instant.now()); }
    public Song withArtist(String artist)         { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, durationSeconds, createdAt, Instant.now()); }
    public Song withBpm(Integer bpm)              { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, durationSeconds, createdAt, Instant.now()); }
    public Song withKey(String key)               { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, durationSeconds, createdAt, Instant.now()); }
    public Song withNotes(String notes)           { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, durationSeconds, createdAt, Instant.now()); }
    public Song withStatus(String status)         { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, durationSeconds, createdAt, Instant.now()); }
    public Song withEnergyLevel(Integer energy)   { return new Song(id, title, artist, bpm, key, notes, status, energy, durationSeconds, createdAt, Instant.now()); }
    public Song withDuration(Integer seconds)     { return new Song(id, title, artist, bpm, key, notes, status, energyLevel, seconds, createdAt, Instant.now()); }
}
