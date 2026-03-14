package com.bandassistant.repository;

import com.bandassistant.domain.Song;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.infrastructure.db.RowMapper;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class SongRepository {

    private static final RowMapper<Song> ROW_MAPPER = rs -> {
        long id = rs.getLong("id");
        String title = rs.getString("title");
        String artist = rs.getString("artist");
        
        int bpmVal = rs.getInt("bpm");
        Integer bpm = rs.wasNull() ? null : bpmVal;
        
        String key = rs.getString("key");
        String notes = rs.getString("notes");
        String status = rs.getString("status");
        
        int energyVal = rs.getInt("energy_level");
        Integer energy = rs.wasNull() ? 5 : energyVal; // Default 5 if null
        
        int durationVal = rs.getInt("duration_seconds");
        Integer duration = rs.wasNull() ? null : durationVal;

        Instant createdAt = Instant.ofEpochMilli(rs.getLong("created_at"));
        Instant updatedAt = Instant.ofEpochMilli(rs.getLong("updated_at"));
        
        return new Song(id, title, artist, bpm, key, notes, status, energy, duration, createdAt, updatedAt);
    };

    private final JdbcHelper jdbc;

    public SongRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    public List<Song> findAll() {
        return jdbc.query(
            "SELECT * FROM songs ORDER BY title COLLATE NOCASE",
            ROW_MAPPER
        );
    }

    public List<Long> findAllIds() {
        return jdbc.query(
            "SELECT id FROM songs",
            rs -> rs.getLong("id")
        );
    }

    public List<String> findAllUniqueArtists() {
        return jdbc.query(
            "SELECT DISTINCT artist FROM songs WHERE artist IS NOT NULL AND artist != '' ORDER BY artist COLLATE NOCASE",
            rs -> rs.getString("artist")
        );
    }

    public List<Song> search(String query) {
        var pattern = "%" + query.toLowerCase() + "%";
        return jdbc.query("""
            SELECT * FROM songs 
            WHERE LOWER(title) LIKE ? OR LOWER(artist) LIKE ? 
            ORDER BY title COLLATE NOCASE
            """, 
            ROW_MAPPER, 
            pattern, pattern
        );
    }

    public Optional<Song> findByTitleAndArtist(String title, String artist) {
        if (artist == null || artist.isBlank()) {
            return jdbc.queryOne(
                "SELECT * FROM songs WHERE LOWER(title) = LOWER(?) AND (artist IS NULL OR artist = '')",
                ROW_MAPPER,
                title.trim()
            );
        }
        return jdbc.queryOne(
            "SELECT * FROM songs WHERE LOWER(title) = LOWER(?) AND LOWER(artist) = LOWER(?)",
            ROW_MAPPER,
            title.trim(), artist.trim()
        );
    }

    public Optional<Song> findById(long id) {
        return jdbc.queryOne("SELECT * FROM songs WHERE id = ?", ROW_MAPPER, id);
    }

    public Song save(Song song) {
        var id = jdbc.insert("""
            INSERT INTO songs (title, artist, bpm, key, notes, status, energy_level, duration_seconds, created_at, updated_at) 
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            song.title(), song.artist(), song.bpm(), song.key(), song.notes(),
            song.status(), song.energyLevel(), song.durationSeconds(),
            song.createdAt().toEpochMilli(), song.updatedAt().toEpochMilli()
        );
        return findById(id).orElseThrow();
    }

    public Song update(Song song) {
        jdbc.update("""
            UPDATE songs 
            SET title = ?, artist = ?, bpm = ?, key = ?, notes = ?, status = ?, energy_level = ?, duration_seconds = ?, updated_at = ? 
            WHERE id = ?
            """,
            song.title(), song.artist(), song.bpm(), song.key(), song.notes(),
            song.status(), song.energyLevel(), song.durationSeconds(),
            Instant.now().toEpochMilli(), song.id()
        );
        return findById(song.id()).orElseThrow();
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM songs WHERE id = ?", id);
    }

    // --- Bulk Operations ---

    public void deleteMultiple(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        jdbc.update("DELETE FROM songs WHERE id IN (" + placeholders + ")", ids.toArray());
    }

    public void updateStatusMultiple(List<Long> ids, String status) {
        if (ids == null || ids.isEmpty()) return;
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        Object[] params = new Object[ids.size() + 1];
        params[0] = status;
        for (int i = 0; i < ids.size(); i++) params[i + 1] = ids.get(i);
        
        jdbc.update("UPDATE songs SET status = ?, updated_at = " + Instant.now().toEpochMilli() + " WHERE id IN (" + placeholders + ")", params);
    }

    public void updateBpmMultiple(List<Long> ids, Integer bpm) {
        if (ids == null || ids.isEmpty()) return;
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        Object[] params = new Object[ids.size() + 1];
        params[0] = bpm;
        for (int i = 0; i < ids.size(); i++) params[i + 1] = ids.get(i);
        
        jdbc.update("UPDATE songs SET bpm = ?, updated_at = " + Instant.now().toEpochMilli() + " WHERE id IN (" + placeholders + ")", params);
    }

    public void updateKeyMultiple(List<Long> ids, String key) {
        if (ids == null || ids.isEmpty()) return;
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        Object[] params = new Object[ids.size() + 1];
        params[0] = key;
        for (int i = 0; i < ids.size(); i++) params[i + 1] = ids.get(i);
        
        jdbc.update("UPDATE songs SET key = ?, updated_at = " + Instant.now().toEpochMilli() + " WHERE id IN (" + placeholders + ")", params);
    }
}
