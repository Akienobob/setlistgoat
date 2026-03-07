package com.bandassistant.service;

import com.bandassistant.infrastructure.di.ApplicationContext;
import org.junit.jupiter.api.*;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SongServiceIntegrationTest {

    private static ApplicationContext ctx;

    @BeforeAll
    static void setup() {
        ctx = ApplicationContext.inMemory();
    }

    @Test @Order(1)
    void createSong_persistsAndReturnsWithId() {
        var song = ctx.songService().createSong("Bohemian Rhapsody", "Queen", 144, "Bb", null);
        assertTrue(song.id() > 0);
        assertEquals("Bohemian Rhapsody", song.title());
        assertEquals("Queen", song.artist());
    }

    @Test @Order(2)
    void getAllSongs_returnsSavedSong() {
        var songs = ctx.songService().getAllSongs();
        assertFalse(songs.isEmpty());
        assertTrue(songs.stream().anyMatch(s -> s.title().equals("Bohemian Rhapsody")));
    }

    @Test @Order(3)
    void searchSongs_byArtist_returnsMatch() {
        ctx.songService().createSong("We Will Rock You", "Queen", 82, "A", null);
        var results = ctx.songService().searchSongs("queen");
        assertEquals(2, results.size());
    }

    @Test @Order(4)
    void updateSong_changesBpmAndPersists() {
        var song = ctx.songService().getAllSongs().getFirst();
        var updated = ctx.songService().updateSong(song.withBpm(120));
        assertEquals(120, updated.bpm());
    }

    @Test @Order(5)
    void deleteSong_removesFromDb() {
        var song = ctx.songService().createSong("Temp Song", null, null, null, null);
        long id = song.id();
        ctx.songService().deleteSong(id);
        assertThrows(NoSuchElementException.class, () -> ctx.songService().getSongById(id));
    }

    @Test @Order(6)
    void getSongById_notFound_throws() {
        assertThrows(NoSuchElementException.class, () -> ctx.songService().getSongById(99999L));
    }
}
