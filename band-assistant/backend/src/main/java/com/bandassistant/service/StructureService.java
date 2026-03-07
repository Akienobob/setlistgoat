package com.bandassistant.service;

import com.bandassistant.domain.SongSection;
import com.bandassistant.repository.SectionRepository;
import com.bandassistant.repository.SongRepository;

import java.util.List;
import java.util.NoSuchElementException;

public class StructureService {

    private final SectionRepository sectionRepository;
    private final SongRepository songRepository;

    public StructureService(SectionRepository sectionRepository, SongRepository songRepository) {
        this.sectionRepository = sectionRepository;
        this.songRepository = songRepository;
    }

    public List<SongSection> getSectionsForSong(long songId) {
        requireSongExists(songId);
        return sectionRepository.findBySongId(songId);
    }

    public SongSection addSection(long songId, SongSection.SectionType type, String label) {
        requireSongExists(songId);
        var existing = sectionRepository.findBySongId(songId);
        int nextIndex = existing.size();
        var section = SongSection.create(songId, type, label, nextIndex);
        return sectionRepository.save(section);
    }

    public SongSection addSection(long songId, SongSection.SectionType type, String label, Integer measureCount, Integer tsNumerator, Integer tsDenominator) {
        requireSongExists(songId);
        var existing = sectionRepository.findBySongId(songId);
        int nextIndex = existing.size();
        var section = new SongSection(0, songId, type, label, nextIndex, measureCount, tsNumerator, tsDenominator, null, null, null);
        return sectionRepository.save(section);
    }

    /**
     * Создает копию существующей секции и вставляет её сразу после оригинала.
     */
    public SongSection duplicateSection(long sectionId) {
        var original = requireSectionExists(sectionId);
        var sections = sectionRepository.findBySongId(original.songId());
        
        // Создаем копию с новым ID (0) и тем же содержимым
        var copy = new SongSection(
            0, original.songId(), original.type(), 
            original.label() + " (copy)", 
            original.orderIndex() + 1,
            original.measureCount(), original.tsNumerator(), original.tsDenominator(),
            original.keyOverride(), original.lyrics(), original.notes()
        );

        // Сохраняем и переиндексируем остальные, чтобы вставить копию в нужное место
        var savedCopy = sectionRepository.save(copy);
        reindexSections(original.songId());
        return savedCopy;
    }

    public SongSection updateSection(SongSection section) {
        requireSectionExists(section.id());
        return sectionRepository.update(section);
    }

    public void deleteSection(long sectionId) {
        var section = requireSectionExists(sectionId);
        sectionRepository.delete(sectionId);
        reindexSections(section.songId());
    }

    public List<SongSection> reorderSections(long songId, List<Long> orderedIds) {
        requireSongExists(songId);
        var sections = sectionRepository.findBySongId(songId);
        var reordered = orderedIds.stream()
            .map(id -> sections.stream()
                .filter(s -> s.id() == id)
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Section not found: " + id)))
            .toList();
        sectionRepository.reorder(songId, reordered);
        return sectionRepository.findBySongId(songId);
    }

    private void requireSongExists(long songId) {
        songRepository.findById(songId)
            .orElseThrow(() -> new NoSuchElementException("Song not found: " + songId));
    }

    private SongSection requireSectionExists(long sectionId) {
        return sectionRepository.findById(sectionId)
            .orElseThrow(() -> new NoSuchElementException("Section not found: " + sectionId));
    }

    private void reindexSections(long songId) {
        var sections = sectionRepository.findBySongId(songId);
        for (int i = 0; i < sections.size(); i++) {
            sectionRepository.update(sections.get(i).withOrderIndex(i));
        }
    }
}
