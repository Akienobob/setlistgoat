package com.bandassistant.service;

import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongVariant;
import com.bandassistant.repository.SongRepository;
import com.bandassistant.repository.VariantRepository;
import com.bandassistant.repository.SetlistRepository;

import java.util.List;
import java.util.NoSuchElementException;

public class VariantService {

    private final VariantRepository variantRepository;
    private final SongRepository songRepository;
    private final SetlistRepository setlistRepository;

    public VariantService(VariantRepository variantRepository, SongRepository songRepository, SetlistRepository setlistRepository) {
        this.variantRepository = variantRepository;
        this.songRepository = songRepository;
        this.setlistRepository = setlistRepository;
    }

    public List<SongVariant> getVariantsForSong(long songId) {
        requireSongExists(songId);
        return variantRepository.findBySongId(songId);
    }

    public SongVariant createVariant(long songId, String name) {
        requireSongExists(songId);
        var variant = SongVariant.create(songId, name);
        return variantRepository.save(variant);
    }

    public SongVariant saveVariant(SongVariant variant) {
        requireSongExists(variant.songId());
        return variantRepository.save(variant);
    }

    public SongVariant updateVariant(SongVariant variant) {
        requireVariantExists(variant.id());
        return variantRepository.update(variant);
    }

    public void deleteVariant(long variantId) {
        requireVariantExists(variantId);
        // Очищаем ссылки на этот вариант в сетлистах перед удалением
        setlistRepository.clearVariantIdInItems(variantId);
        variantRepository.delete(variantId);
    }

    public int resolveEffectiveBpm(SongVariant variant) {
        var song = requireSongExists(variant.songId());
        var bpm = variant.effectiveBpm(song);
        return bpm != null ? bpm : 120;
    }

    private Song requireSongExists(long songId) {
        return songRepository.findById(songId)
            .orElseThrow(() -> new NoSuchElementException("Song not found: " + songId));
    }

    private SongVariant requireVariantExists(long id) {
        return variantRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Variant not found: " + id));
    }
}
