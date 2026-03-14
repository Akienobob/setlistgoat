package com.bandassistant.service;

import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongVariant;
import com.bandassistant.repository.SongRepository;
import com.bandassistant.repository.VariantRepository;
import com.bandassistant.repository.SetlistRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class SongService {

    private final SongRepository songRepository;
    private final VariantRepository variantRepository;
    private final SetlistRepository setlistRepository;
    private final List<Consumer<List<Song>>> listeners = new CopyOnWriteArrayList<>();

    public SongService(SongRepository songRepository, VariantRepository variantRepository, SetlistRepository setlistRepository) {
        this.songRepository = songRepository;
        this.variantRepository = variantRepository;
        this.setlistRepository = setlistRepository;
    }

    public void addListener(Consumer<List<Song>> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<List<Song>> listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        List<Song> all = getAllSongs();
        for (var listener : listeners) {
            listener.accept(all);
        }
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
        
        notifyListeners();
        return savedSong;
    }

    public Song updateSong(Song song) {
        getSongById(song.id());
        checkDuplicate(song.title(), song.artist(), song.bpm(), song.key(), true, song.id());
        var updated = songRepository.update(song);
        notifyListeners();
        return updated;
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
        notifyListeners();
    }

    // --- Bulk Operations ---

    public void deleteSongs(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        for (long id : ids) {
            setlistRepository.deleteItemsBySongId(id);
        }
        songRepository.deleteMultiple(ids);
        notifyListeners();
    }

    public void updateSongsStatus(List<Long> ids, String status) {
        songRepository.updateStatusMultiple(ids, status);
        notifyListeners();
    }

    public void updateSongsBpm(List<Long> ids, Integer bpm) {
        songRepository.updateBpmMultiple(ids, bpm);
        notifyListeners();
    }

    public void updateSongsKey(List<Long> ids, String key) {
        songRepository.updateKeyMultiple(ids, key);
        notifyListeners();
    }
}
