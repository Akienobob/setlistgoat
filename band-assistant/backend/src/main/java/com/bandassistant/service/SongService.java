package com.bandassistant.service;

import com.bandassistant.domain.Song;
import com.bandassistant.repository.SongRepository;

import java.util.List;
import java.util.NoSuchElementException;

public class SongService {

    private final SongRepository songRepository;

    public SongService(SongRepository songRepository) {
        this.songRepository = songRepository;
    }

    public List<Song> getAllSongs() {
        return songRepository.findAll();
    }

    public List<Song> searchSongs(String query) {
        if (query == null || query.isBlank()) return getAllSongs();
        return songRepository.search(query.trim());
    }

    public Song getSongById(long id) {
        return songRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Song not found: " + id));
    }

    public Song createSong(String title, String artist, Integer bpm, String key, String notes) {
        var song = Song.create(title, artist, bpm, key, notes);
        return songRepository.save(song);
    }

    public Song updateSong(Song song) {
        getSongById(song.id());
        return songRepository.update(song);
    }

    public void deleteSong(long id) {
        getSongById(id);
        songRepository.delete(id);
    }
}
