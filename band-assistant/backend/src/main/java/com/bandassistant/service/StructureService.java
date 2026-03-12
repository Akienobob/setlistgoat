package com.bandassistant.service;

import com.bandassistant.domain.SongSection;
import com.bandassistant.domain.SongVariant;
import com.bandassistant.repository.SongRepository;
import com.bandassistant.repository.VariantRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.IntStream;

/**
 * Service for managing song musical structure (sections, measures, cues).
 * Optimized for JSON storage within SongVariants.
 */
public class StructureService {
    private static final Logger logger = LoggerFactory.getLogger(StructureService.class);

    private final VariantRepository variantRepository;
    private final SongRepository songRepository;
    private final ObjectMapper objectMapper;

    public StructureService(VariantRepository variantRepository, SongRepository songRepository) {
        this.variantRepository = variantRepository;
        this.songRepository = songRepository;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Возвращает секции для конкретного варианта или для "Original", если variantId не указан.
     */
    public List<SongSection> getSections(long songId, Long variantId) {
        var variant = (variantId != null && variantId > 0) 
            ? variantRepository.findById(variantId).orElseGet(() -> findDefaultVariant(songId))
            : findDefaultVariant(songId);
        return parseJson(variant.structureJson());
    }

    public void addSection(long songId, Long variantId, SongSection.SectionType type, String label) {
        modifyStructure(songId, variantId, sections -> {
            sections.add(SongSection.create(songId, type, label, sections.size()));
        });
    }

    public void addSection(long songId, Long variantId, SongSection.SectionType type, String label, Integer measureCount, Integer tsNumerator, Integer tsDenominator) {
        modifyStructure(songId, variantId, sections -> {
            sections.add(new SongSection(0, songId, type, label, sections.size(), measureCount, tsNumerator, tsDenominator, null, null, null));
        });
    }

    public void updateSection(long songId, Long variantId, SongSection section) {
        modifyStructure(songId, variantId, sections -> {
            IntStream.range(0, sections.size())
                .filter(i -> sections.get(i).orderIndex() == section.orderIndex())
                .findFirst()
                .ifPresent(i -> sections.set(i, section));
        });
    }

    public void overwriteStructure(long songId, Long variantId, List<SongSection> newSections) {
        var variant = (variantId != null && variantId > 0)
            ? variantRepository.findById(variantId).orElseGet(() -> findDefaultVariant(songId))
            : findDefaultVariant(songId);
            
        logger.info("Overwriting structure for songId: {}, variantId: {} (target variant: {})", songId, variantId, variant.id());

        // Переиндексируем перед сохранением
        List<SongSection> reindexed = new ArrayList<>();
        for (int i = 0; i < newSections.size(); i++) {
            reindexed.add(newSections.get(i).withOrderIndex(i).withSongId(songId));
        }
        saveSectionsToVariant(variant, reindexed);
    }

    public void duplicateSection(long songId, Long variantId, int orderIndex) {
        modifyStructure(songId, variantId, sections -> {
            if (orderIndex >= 0 && orderIndex < sections.size()) {
                var original = sections.get(orderIndex);
                var copy = new SongSection(
                    0, original.songId(), original.type(), 
                    original.label() + " (copy)", 
                    original.orderIndex() + 1,
                    original.measureCount(), original.tsNumerator(), original.tsDenominator(),
                    original.keyOverride(), original.lyrics(), original.notes()
                );
                sections.add(orderIndex + 1, copy);
                reindex(sections);
            }
        });
    }

    public void deleteSection(long songId, Long variantId, int orderIndex) {
        modifyStructure(songId, variantId, sections -> {
            if (orderIndex >= 0 && orderIndex < sections.size()) {
                sections.remove(orderIndex);
                reindex(sections);
            }
        });
    }

    public void reorderSections(long songId, Long variantId, List<Integer> newOrder) {
        modifyStructure(songId, variantId, sections -> {
            List<SongSection> original = new ArrayList<>(sections);
            sections.clear();
            newOrder.stream()
                .map(original::get)
                .forEach(sections::add);
            reindex(sections);
        });
    }

    private void modifyStructure(long songId, Long variantId, java.util.function.Consumer<List<SongSection>> action) {
        var variant = (variantId != null && variantId > 0)
            ? variantRepository.findById(variantId).orElseGet(() -> findDefaultVariant(songId))
            : findDefaultVariant(songId);
            
        var sections = parseJson(variant.structureJson());
        action.accept(sections);
        saveSectionsToVariant(variant, sections);
    }

    private SongVariant findDefaultVariant(long songId) {
        var variants = variantRepository.findBySongId(songId);
        
        // 1. Пытаемся найти Original
        var original = variants.stream()
                .filter(v -> v.name().equalsIgnoreCase("Original"))
                .findFirst();
        
        if (original.isPresent()) return original.get();

        // 2. Если Original нет, берем первый попавшийся
        if (!variants.isEmpty()) return variants.get(0);
        
        // 3. Если вариантов вообще нет (странно, но бывает), создаем Original
        logger.warn("No variants found for song {}, creating default Original", songId);
        return variantRepository.save(SongVariant.create(songId, "Original").withStructure("[]"));
    }

    private List<SongSection> parseJson(String json) {
        if (json == null || json.isBlank() || json.equals("null")) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<SongSection>>() {});
        } catch (Exception e) {
            logger.error("Failed to parse structure JSON: {}", json, e);
            return new ArrayList<>();
        }
    }

    private void saveSectionsToVariant(SongVariant variant, List<SongSection> sections) {
        try {
            String json = objectMapper.writeValueAsString(sections);
            variantRepository.update(variant.withStructure(json));
            logger.info("Saved {} sections to variant id {}", sections.size(), variant.id());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize song structure", e);
        }
    }

    private void reindex(List<SongSection> sections) {
        IntStream.range(0, sections.size())
            .forEach(i -> sections.set(i, sections.get(i).withOrderIndex(i)));
    }
}
