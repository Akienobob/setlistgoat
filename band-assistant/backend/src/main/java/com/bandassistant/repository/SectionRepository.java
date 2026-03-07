package com.bandassistant.repository;

import com.bandassistant.domain.SongSection;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.infrastructure.db.RowMapper;

import java.util.List;
import java.util.Optional;

public class SectionRepository {

    private static final RowMapper<SongSection> ROW_MAPPER = rs -> new SongSection(
            rs.getLong("id"),
            rs.getLong("song_id"),
            SongSection.SectionType.fromKey(rs.getString("type_key")),
            rs.getString("label"),
            rs.getInt("order_index"),
            (Integer) rs.getObject("measure_count"),
            (Integer) rs.getObject("ts_numerator"),
            (Integer) rs.getObject("ts_denominator"),
            rs.getString("key_override"),
            rs.getString("lyrics"),
            rs.getString("notes")
    );

    private final JdbcHelper jdbc;

    public SectionRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    public List<SongSection> findBySongId(long songId) {
        return jdbc.query("""
            SELECT * FROM song_sections 
            WHERE song_id = ? 
            ORDER BY order_index
            """,
            ROW_MAPPER, songId
        );
    }

    public Optional<SongSection> findById(long id) {
        return jdbc.queryOne("SELECT * FROM song_sections WHERE id = ?", ROW_MAPPER, id);
    }

    public SongSection save(SongSection section) {
        var id = jdbc.insert("""
            INSERT INTO song_sections (
                song_id, type_key, label, order_index, 
                measure_count, ts_numerator, ts_denominator, 
                key_override, lyrics, notes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            section.songId(), section.type().key(), section.label(), section.orderIndex(),
            section.measureCount(), section.tsNumerator(), section.tsDenominator(),
            section.keyOverride(), section.lyrics(), section.notes()
        );
        return findById(id).orElseThrow();
    }

    public SongSection update(SongSection section) {
        jdbc.update("""
            UPDATE song_sections SET 
                type_key = ?, label = ?, order_index = ?, 
                measure_count = ?, ts_numerator = ?, ts_denominator = ?, 
                key_override = ?, lyrics = ?, notes = ? 
            WHERE id = ?
            """,
            section.type().key(), section.label(), section.orderIndex(),
            section.measureCount(), section.tsNumerator(), section.tsDenominator(),
            section.keyOverride(), section.lyrics(), section.notes(), section.id()
        );
        return findById(section.id()).orElseThrow();
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM song_sections WHERE id = ?", id);
    }

    public void deleteAllForSong(long songId) {
        jdbc.update("DELETE FROM song_sections WHERE song_id = ?", songId);
    }

    public void reorder(long songId, List<SongSection> sections) {
        // Мы используем существующие ID для пересохранения порядка
        for (int i = 0; i < sections.size(); i++) {
            update(sections.get(i).withOrderIndex(i));
        }
    }
}
