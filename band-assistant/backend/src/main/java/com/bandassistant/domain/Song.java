package com.bandassistant.domain;

import java.time.Instant;
import java.util.List;

public record Song(
        long id,
        String title,
        String artist,
        Integer bpm,
        String key,
        String notes,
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

    public static Song create(String title, String artist, Integer bpm, String key, String notes) {
        var now = Instant.now();
        return new Song(0, title, artist, bpm, key, notes, now, now);
    }

    public Song withTitle(String title)   { return new Song(id, title, artist, bpm, key, notes, createdAt, Instant.now()); }
    public Song withArtist(String artist) { return new Song(id, title, artist, bpm, key, notes, createdAt, Instant.now()); }
    public Song withBpm(Integer bpm)      { return new Song(id, title, artist, bpm, key, notes, createdAt, Instant.now()); }
    public Song withKey(String key)       { return new Song(id, title, artist, bpm, key, notes, createdAt, Instant.now()); }
    public Song withNotes(String notes)   { return new Song(id, title, artist, bpm, key, notes, createdAt, Instant.now()); }
}
