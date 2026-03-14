package com.bandassistant.repository;

import com.bandassistant.domain.SongVariant;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.infrastructure.db.RowMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class VariantRepository {

    private static final RowMapper<SongVariant> ROW_MAPPER = rs -> {
        int durationVal = rs.getInt("duration_seconds");
        Integer duration = rs.wasNull() ? null : durationVal;

        return new SongVariant(
                rs.getLong("id"),
                rs.getLong("song_id"),
                rs.getString("name"),
                (Integer) rs.getObject("bpm_override"),
                rs.getString("key_override"),
                rs.getString("notes"),
                rs.getString("structure_json"),
                duration,
                Instant.ofEpochMilli(rs.getLong("created_at"))
        );
    };

    private final JdbcHelper jdbc;

    public VariantRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    public List<SongVariant> findBySongId(long songId) {
        return jdbc.query(
            "SELECT * FROM song_variants WHERE song_id = ? ORDER BY name COLLATE NOCASE",
            ROW_MAPPER, songId
        );
    }

    public Optional<SongVariant> findById(long id) {
        return jdbc.queryOne("SELECT * FROM song_variants WHERE id = ?", ROW_MAPPER, id);
    }

    public SongVariant save(SongVariant variant) {
        long id = jdbc.insert("""
            INSERT INTO song_variants (song_id, name, bpm_override, key_override, notes, structure_json, duration_seconds, created_at) 
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """,
            variant.songId(), variant.name(), variant.bpmOverride(),
            variant.keyOverride(), variant.notes(), variant.structureJson(), 
            variant.durationSeconds(), variant.createdAt().toEpochMilli()
        );
        return findById(id).orElseThrow();
    }

    public SongVariant update(SongVariant variant) {
        jdbc.update("""
            UPDATE song_variants 
            SET name = ?, bpm_override = ?, key_override = ?, notes = ?, structure_json = ?, duration_seconds = ? 
            WHERE id = ?
            """,
            variant.name(), variant.bpmOverride(), variant.keyOverride(),
            variant.notes(), variant.structureJson(), variant.durationSeconds(), variant.id()
        );
        return findById(variant.id()).orElseThrow();
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM song_variants WHERE id = ?", id);
    }
}
