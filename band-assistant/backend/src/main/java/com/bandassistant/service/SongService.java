package com.bandassistant.service;

import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongVariant;
import com.bandassistant.repository.SongRepository;
import com.bandassistant.repository.VariantRepository;
import com.bandassistant.repository.SetlistRepository;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

public class SongService {

    private final SongRepository songRepository;
    private final VariantRepository variantRepository;
    private final SetlistRepository setlistRepository;

    public SongService(SongRepository songRepository, VariantRepository variantRepository, SetlistRepository setlistRepository) {
        this.songRepository = songRepository;
        this.variantRepository = variantRepository;
        this.setlistRepository = setlistRepository;
    }

    public List<Song> getAllSongs() {
        return songRepository.findAll();
    }

    public List<Song> searchSongs(String query) {
        if (query == null || query.isBlank()) return getAllSongs();
        return songRepository.search(query.trim());
    }

    public List<String> getAllUniqueArtists() {
        return songRepository.findAllUniqueArtists();
    }

    public Song getSongById(long id) {
        return songRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Song not found: " + id));
    }

    public Song createSong(String title, String artist, Integer bpm, String key, String notes) {
        checkDuplicate(title, artist, bpm, key, false, 0);

        var song = Song.create(title, artist, bpm, key, notes);
        var savedSong = songRepository.save(song);
        
        // Автоматически создаем основной вариант для новой песни
        var defaultVariant = SongVariant.create(savedSong.id(), "Original");
        variantRepository.save(defaultVariant);
        
        return savedSong;
    }

    public Song updateSong(Song song) {
        getSongById(song.id());
        checkDuplicate(song.title(), song.artist(), song.bpm(), song.key(), true, song.id());
        return songRepository.update(song);
    }

    private void checkDuplicate(String title, String artist, Integer bpm, String key, boolean isUpdate, long currentId) {
        songRepository.findByTitleAndArtist(title, artist).ifPresent(existing -> {
            if (isUpdate && existing.id() == currentId) return;

            boolean sameBpm = Objects.equals(existing.bpm(), bpm);
            boolean sameKey = Objects.equals(existing.key(), key);

            if (sameBpm && sameKey) {
                throw new DuplicateSongException(
                    "Song '" + title + "' by '" + (artist != null ? artist : "Unknown") + "' already exists.",
                    existing,
                    false
                );
            } else {
                throw new DuplicateSongException(
                    "Song '" + title + "' by '" + (artist != null ? artist : "Unknown") + "' already exists but with different BPM/Key.",
                    existing,
                    true
                );
            }
        });
    }

    public void deleteSong(long id) {
        getSongById(id);
        // Удаляем песню изо всех сетлистов перед полным удалением
        setlistRepository.deleteItemsBySongId(id);
        songRepository.delete(id);
    }
}
