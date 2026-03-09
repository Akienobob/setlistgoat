package com.bandassistant.infrastructure.db;

import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Configures the SQLite data source and owns schema initialisation.
 * Supports both Desktop (Xerial JDBC) and Android (SQLDroid).
 */
public class DatabaseConfig {

    private final String dbPath;
    private final boolean isAndroid;

    public DatabaseConfig(String dbPath) {
        this.dbPath = dbPath;
        this.isAndroid = System.getProperty("java.vendor").contains("Android");
    }

    public DataSource dataSource() {
        if (isAndroid) {
            return androidDataSource();
        } else {
            var ds = new SQLiteDataSource();
            ds.setUrl("jdbc:sqlite:" + dbPath);
            return ds;
        }
    }

    private DataSource androidDataSource() {
        return new DataSource() {
            @Override
            public Connection getConnection() throws SQLException {
                try {
                    Class.forName("org.sqldroid.SQLDroidDriver");
                    return DriverManager.getConnection("jdbc:sqldroid:" + dbPath);
                } catch (ClassNotFoundException e) {
                    throw new SQLException("SQLDroid driver not found", e);
                }
            }
            @Override public Connection getConnection(String username, String password) throws SQLException { return getConnection(); }
            @Override public java.io.PrintWriter getLogWriter() { return null; }
            @Override public void setLogWriter(java.io.PrintWriter out) {}
            @Override public void setLoginTimeout(int seconds) {}
            @Override public int getLoginTimeout() { return 0; }
            @Override public java.util.logging.Logger getParentLogger() { return null; }
            @Override public <T> T unwrap(Class<T> iface) { return null; }
            @Override public boolean isWrapperFor(Class<?> iface) { return false; }
        };
    }

    public void initSchema(JdbcHelper jdbc) {
        enableForeignKeys(jdbc);
        createSongsTable(jdbc);
        createSongSectionsTable(jdbc);
        createSongVariantsTable(jdbc);
        createSetlistsTable(jdbc);
        createSetlistItemsTable(jdbc);
        createSettingsTable(jdbc);
        
        // Миграция: добавляем колонку item_type если её нет
        try {
            jdbc.execute("ALTER TABLE setlist_items ADD COLUMN item_type TEXT DEFAULT 'SONG'");
        } catch (Exception e) {
            // Колонка уже существует
        }
    }

    private void enableForeignKeys(JdbcHelper jdbc) {
        jdbc.execute("PRAGMA foreign_keys = ON");
    }

    private void createSongsTable(JdbcHelper jdbc) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS songs (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                title       TEXT    NOT NULL,
                artist      TEXT,
                bpm         INTEGER,
                key         TEXT,
                notes       TEXT,
                created_at  INTEGER NOT NULL,
                updated_at  INTEGER NOT NULL
            )
            """);
    }

    private void createSongSectionsTable(JdbcHelper jdbc) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS song_sections (
                id                INTEGER PRIMARY KEY AUTOINCREMENT,
                song_id           INTEGER NOT NULL REFERENCES songs(id) ON DELETE CASCADE,
                type_key          TEXT    NOT NULL,
                label             TEXT    NOT NULL,
                order_index       INTEGER NOT NULL,
                measure_count     INTEGER,
                ts_numerator      INTEGER,
                ts_denominator    INTEGER,
                key_override      TEXT,
                lyrics            TEXT,
                notes             TEXT
            )
            """);
    }

    private void createSongVariantsTable(JdbcHelper jdbc) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS song_variants (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                song_id      INTEGER NOT NULL REFERENCES songs(id) ON DELETE CASCADE,
                name         TEXT    NOT NULL,
                bpm_override INTEGER,
                key_override TEXT,
                notes        TEXT,
                created_at   INTEGER NOT NULL
            )
            """);
    }

    private void createSetlistsTable(JdbcHelper jdbc) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS setlists (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                name        TEXT    NOT NULL,
                event_date  TEXT,
                venue       TEXT,
                notes       TEXT,
                created_at  INTEGER NOT NULL,
                updated_at  INTEGER NOT NULL
            )
            """);
    }

    private void createSetlistItemsTable(JdbcHelper jdbc) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS setlist_items (
                id                  INTEGER PRIMARY KEY AUTOINCREMENT,
                setlist_id          INTEGER NOT NULL REFERENCES setlists(id) ON DELETE CASCADE,
                song_id             INTEGER NOT NULL REFERENCES songs(id)    ON DELETE RESTRICT,
                variant_id          INTEGER          REFERENCES song_variants(id) ON DELETE SET NULL,
                order_index         INTEGER NOT NULL,
                performance_notes   TEXT,
                transition_seconds  INTEGER,
                item_type           TEXT DEFAULT 'SONG'
            )
            """);
    }

    private void createSettingsTable(JdbcHelper jdbc) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS settings (
                key   TEXT PRIMARY KEY,
                value TEXT
            )
            """);
    }
}
