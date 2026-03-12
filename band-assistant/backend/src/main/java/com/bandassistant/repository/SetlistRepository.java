package com.bandassistant.repository;

import com.bandassistant.domain.Setlist;
import com.bandassistant.domain.SetlistItem;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.infrastructure.db.RowMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class SetlistRepository {

    private static final RowMapper<Setlist> SETLIST_MAPPER = rs -> new Setlist(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("event_date") != null ? LocalDate.parse(rs.getString("event_date")) : null,
            rs.getString("venue"),
            rs.getString("notes"),
            Instant.ofEpochMilli(rs.getLong("created_at")),
            Instant.ofEpochMilli(rs.getLong("updated_at"))
    );

    private static final RowMapper<SetlistItem> ITEM_MAPPER = rs -> {
        String typeStr = rs.getString("item_type");
        SetlistItem.ItemType type = (typeStr != null) ? SetlistItem.ItemType.valueOf(typeStr) : SetlistItem.ItemType.SONG;
        
        return new SetlistItem(
            rs.getLong("id"),
            rs.getLong("setlist_id"),
            rs.getLong("song_id"),
            rs.getObject("variant_id") != null ? rs.getLong("variant_id") : null,
            rs.getInt("order_index"),
            rs.getString("performance_notes"),
            (Integer) rs.getObject("transition_seconds"),
            type
        );
    };

    private final JdbcHelper jdbc;

    public SetlistRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    public List<Setlist> findAll() {
        return jdbc.query(
            "SELECT * FROM setlists ORDER BY event_date DESC, name COLLATE NOCASE",
            SETLIST_MAPPER
        );
    }

    public Optional<Setlist> findById(long id) {
        return jdbc.queryOne("SELECT * FROM setlists WHERE id = ?", SETLIST_MAPPER, id);
    }

    public Setlist save(Setlist setlist) {
        long id = jdbc.insert(
            "INSERT INTO setlists (name, event_date, venue, notes, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
            setlist.name(),
            setlist.eventDate() != null ? setlist.eventDate().toString() : null,
            setlist.venue(), setlist.notes(),
            setlist.createdAt().toEpochMilli(), setlist.updatedAt().toEpochMilli()
        );
        return findById(id).orElseThrow();
    }

    public Setlist update(Setlist setlist) {
        jdbc.update(
            "UPDATE setlists SET name = ?, event_date = ?, venue = ?, notes = ?, updated_at = ? WHERE id = ?",
            setlist.name(),
            setlist.eventDate() != null ? setlist.eventDate().toString() : null,
            setlist.venue(), setlist.notes(),
            Instant.now().toEpochMilli(), setlist.id()
        );
        return findById(setlist.id()).orElseThrow();
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM setlists WHERE id = ?", id);
    }

    public List<SetlistItem> findItemsBySetlistId(long setlistId) {
        return jdbc.query(
            "SELECT * FROM setlist_items WHERE setlist_id = ? ORDER BY order_index",
            ITEM_MAPPER, setlistId
        );
    }

    public Optional<SetlistItem> findItemById(long id) {
        return jdbc.queryOne("SELECT * FROM setlist_items WHERE id = ?", ITEM_MAPPER, id);
    }

    public SetlistItem saveItem(SetlistItem item) {
        long id = jdbc.insert("""
            INSERT INTO setlist_items (setlist_id, song_id, variant_id, order_index, performance_notes, transition_seconds, item_type) 
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
            item.setlistId(), item.songId(), item.variantId(),
            item.orderIndex(), item.performanceNotes(), item.transitionSeconds(),
            item.itemType().name()
        );
        return findItemById(id).orElseThrow();
    }

    public SetlistItem updateItem(SetlistItem item) {
        jdbc.update("""
            UPDATE setlist_items 
            SET variant_id = ?, order_index = ?, performance_notes = ?, transition_seconds = ?, item_type = ? 
            WHERE id = ?
            """,
            item.variantId(), item.orderIndex(), item.performanceNotes(),
            item.transitionSeconds(), item.itemType().name(), item.id()
        );
        return findItemById(item.id()).orElseThrow();
    }

    public void deleteItem(long id) {
        jdbc.update("DELETE FROM setlist_items WHERE id = ?", id);
    }

    public void deleteItemsBySongId(long songId) {
        jdbc.update("DELETE FROM setlist_items WHERE song_id = ?", songId);
    }

    public void clearVariantIdInItems(long variantId) {
        jdbc.update("UPDATE setlist_items SET variant_id = NULL WHERE variant_id = ?", variantId);
    }
}
