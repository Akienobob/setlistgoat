package com.bandassistant.repository;

import com.bandassistant.domain.Song;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.infrastructure.db.RowMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class SongRepository {

    private static final RowMapper<Song> ROW_MAPPER = rs -> new Song(
            rs.getLong("id"),
            rs.getString("title"),
            rs.getString("artist"),
            (Integer) rs.getObject("bpm"),
            rs.getString("key"),
            rs.getString("notes"),
            Instant.ofEpochMilli(rs.getLong("created_at")),
            Instant.ofEpochMilli(rs.getLong("updated_at"))
    );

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

    public Optional<Song> findById(long id) {
        return jdbc.queryOne("SELECT * FROM songs WHERE id = ?", ROW_MAPPER, id);
    }

    public Song save(Song song) {
        var id = jdbc.insert("""
            INSERT INTO songs (title, artist, bpm, key, notes, created_at, updated_at) 
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
            song.title(), song.artist(), song.bpm(), song.key(), song.notes(),
            song.createdAt().toEpochMilli(), song.updatedAt().toEpochMilli()
        );
        return findById(id).orElseThrow();
    }

    public Song update(Song song) {
        jdbc.update("""
            UPDATE songs 
            SET title = ?, artist = ?, bpm = ?, key = ?, notes = ?, updated_at = ? 
            WHERE id = ?
            """,
            song.title(), song.artist(), song.bpm(), song.key(), song.notes(),
            Instant.now().toEpochMilli(), song.id()
        );
        return findById(song.id()).orElseThrow();
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM songs WHERE id = ?", id);
    }
}
