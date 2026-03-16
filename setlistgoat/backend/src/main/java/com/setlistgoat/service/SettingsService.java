package com.setlistgoat.service;

import com.setlistgoat.repository.SettingsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

public class SettingsService {
    private final SettingsRepository repository;
    private final ObjectMapper objectMapper;

    public SettingsService(SettingsRepository repository) {
        this.repository = repository;
        this.objectMapper = new ObjectMapper();
    }

    public void saveSetting(String key, String value) {
        repository.save(key, value);
    }

    public String getSetting(String key, String defaultValue) {
        return repository.findByKey(key).orElse(defaultValue);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String val = getSetting(key, null);
        return val != null ? Boolean.parseBoolean(val) : defaultValue;
    }

    public void saveBoolean(String key, boolean value) {
        saveSetting(key, String.valueOf(value));
    }
}
