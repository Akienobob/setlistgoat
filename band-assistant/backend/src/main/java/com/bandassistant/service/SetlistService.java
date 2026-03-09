package com.bandassistant.service;

import com.bandassistant.domain.Setlist;
import com.bandassistant.domain.SetlistItem;
import com.bandassistant.repository.SetlistRepository;
import com.bandassistant.repository.SongRepository;
import com.bandassistant.repository.VariantRepository;

import java.util.List;
import java.util.NoSuchElementException;

public class SetlistService {

    private final SetlistRepository setlistRepository;
    private final SongRepository songRepository;
    private final VariantRepository variantRepository;

    public SetlistService(
            SetlistRepository setlistRepository,
            SongRepository songRepository,
            VariantRepository variantRepository) {
        this.setlistRepository = setlistRepository;
        this.songRepository = songRepository;
        this.variantRepository = variantRepository;
    }

    public List<Setlist> getAllSetlists() {
        return setlistRepository.findAll();
    }

    public Setlist getSetlistById(long id) {
        return setlistRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Setlist not found: " + id));
    }

    public Setlist createSetlist(Setlist setlist) {
        return setlistRepository.save(setlist);
    }

    public Setlist updateSetlist(Setlist setlist) {
        getSetlistById(setlist.id());
        return setlistRepository.update(setlist);
    }

    public void deleteSetlist(long id) {
        getSetlistById(id);
        setlistRepository.delete(id);
    }

    public List<SetlistItem> getItems(long setlistId) {
        getSetlistById(setlistId);
        return setlistRepository.findItemsBySetlistId(setlistId);
    }

    public SetlistItem addSongToSetlist(long setlistId, long songId, Long variantId) {
        getSetlistById(setlistId);
        requireSongExists(songId);
        if (variantId != null) requireVariantExists(variantId);

        var existing = setlistRepository.findItemsBySetlistId(setlistId);
        int nextIndex = existing.size();
        var item = SetlistItem.create(setlistId, songId, nextIndex).withVariant(variantId);
        return setlistRepository.saveItem(item);
    }

    public SetlistItem addLabelToSetlist(long setlistId, String title) {
        getSetlistById(setlistId);
        var existing = setlistRepository.findItemsBySetlistId(setlistId);
        int nextIndex = existing.size();
        var item = SetlistItem.createHeader(setlistId, title, nextIndex);
        return setlistRepository.saveItem(item);
    }

    public SetlistItem updateItem(SetlistItem item) {
        requireItemExists(item.id());
        if (item.itemType() == SetlistItem.ItemType.SONG && item.variantId() != null) {
            requireVariantExists(item.variantId());
        }
        return setlistRepository.updateItem(item);
    }

    public void removeItem(long itemId) {
        var item = requireItemExists(itemId);
        setlistRepository.deleteItem(itemId);
        reindexItems(item.setlistId());
    }

    public List<SetlistItem> reorderItems(long setlistId, List<Long> orderedIds) {
        getSetlistById(setlistId);
        var items = setlistRepository.findItemsBySetlistId(setlistId);
        for (int i = 0; i < orderedIds.size(); i++) {
            long id = orderedIds.get(i);
            var item = items.stream()
                .filter(it -> it.id() == id)
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("SetlistItem not found: " + id));
            setlistRepository.updateItem(item.withOrderIndex(i));
        }
        return setlistRepository.findItemsBySetlistId(setlistId);
    }

    private void requireSongExists(long songId) {
        songRepository.findById(songId)
            .orElseThrow(() -> new NoSuchElementException("Song not found: " + songId));
    }

    private void requireVariantExists(long variantId) {
        variantRepository.findById(variantId)
            .orElseThrow(() -> new NoSuchElementException("Variant not found: " + variantId));
    }

    private SetlistItem requireItemExists(long itemId) {
        return setlistRepository.findItemById(itemId)
            .orElseThrow(() -> new NoSuchElementException("SetlistItem not found: " + itemId));
    }

    private void reindexItems(long setlistId) {
        var items = setlistRepository.findItemsBySetlistId(setlistId);
        for (int i = 0; i < items.size(); i++) {
            setlistRepository.updateItem(items.get(i).withOrderIndex(i));
        }
    }
}
