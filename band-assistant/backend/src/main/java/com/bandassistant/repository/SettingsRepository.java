package com.bandassistant.repository;

import com.bandassistant.infrastructure.db.JdbcHelper;
import java.util.Optional;

public class SettingsRepository {
    private final JdbcHelper jdbc;

    public SettingsRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    public void save(String key, String value) {
        jdbc.update("INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)", key, value);
    }

    public Optional<String> findByKey(String key) {
        return jdbc.queryOne("SELECT value FROM settings WHERE key = ?",
            rs -> rs.getString("value"), key);
    }
}
