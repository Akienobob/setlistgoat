package com.bandassistant.service;

import com.bandassistant.domain.Song;

public class DuplicateSongException extends RuntimeException {
    private final Song existingSong;
    private final boolean suggestVariant;

    public DuplicateSongException(String message, Song existingSong, boolean suggestVariant) {
        super(message);
        this.existingSong = existingSong;
        this.suggestVariant = suggestVariant;
    }

    public Song getExistingSong() {
        return existingSong;
    }

    public boolean isSuggestVariant() {
        return suggestVariant;
    }
}
