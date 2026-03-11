package com.bandassistant.domain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SongTest {

    @Test
    void create_withValidArgs_returnsSong() {
        var song = Song.create("Highway to Hell", "AC/DC", 116, "A", null);
        assertEquals("Highway to Hell", song.title());
        assertEquals("AC/DC", song.artist());
        assertEquals(116, song.bpm());
        assertEquals(0, song.id(), "New song should have id=0");
    }

    @Test
    void create_withBlankTitle_throws() {
        assertThrows(IllegalArgumentException.class, () -> Song.create("  ", "Artist", 120, null, null));
    }

    @Test
    void create_withBpmTooLow_throws() {
        assertThrows(IllegalArgumentException.class, () -> Song.create("Title", null, 10, null, null));
    }

    @Test
    void create_withBpmTooHigh_throws() {
        // Updated to 1001 to match internal limit for subdivisions
        assertThrows(IllegalArgumentException.class, () -> Song.create("Title", null, 1001, null, null));
    }

    @Test
    void withTitle_returnsNewRecord_originalUnchanged() {
        var original = Song.create("Old Title", null, null, null, null);
        var updated  = original.withTitle("New Title");
        assertEquals("Old Title", original.title());
        assertEquals("New Title", updated.title());
    }
}
