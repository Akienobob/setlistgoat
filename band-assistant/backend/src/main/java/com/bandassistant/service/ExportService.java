package com.bandassistant.service;

import com.bandassistant.domain.*;
import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;

public class ExportService {
    private static final Logger logger = LoggerFactory.getLogger(ExportService.class);

    private final SongService songService;
    private final SetlistService setlistService;
    private final StructureService structureService;
    private final VariantService variantService;
    private final ObjectMapper objectMapper;

    // Гибкие DTO для импорта с аннотациями для Android
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SongDto(
        @JsonProperty("id") Long id,
        @JsonProperty("title") String title,
        @JsonProperty("artist") String artist,
        @JsonProperty("bpm") Integer bpm,
        @JsonProperty("key") String key,
        @JsonProperty("notes") String notes,
        @JsonProperty("status") String status,
        @JsonProperty("energyLevel") Integer energyLevel,
        @JsonProperty("durationSeconds") Integer durationSeconds
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SectionDto(
        @JsonProperty("type") JsonNode type,
        @JsonProperty("label") String label,
        @JsonProperty("measureCount") Integer measureCount,
        @JsonProperty("tsNumerator") Integer tsNumerator,
        @JsonProperty("tsDenominator") Integer tsDenominator,
        @JsonProperty("lyrics") String lyrics,
        @JsonProperty("notes") String notes
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VariantDto(
        @JsonProperty("id") Long id,
        @JsonProperty("name") String name,
        @JsonProperty("bpmOverride") Integer bpmOverride,
        @JsonProperty("keyOverride") String keyOverride,
        @JsonProperty("notes") String notes,
        @JsonProperty("structureJson") String structureJson,
        @JsonProperty("durationSeconds") Integer durationSeconds
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SongExportDto(
        @JsonProperty("song") SongDto song,
        @JsonProperty("sections") List<SectionDto> sections,
        @JsonProperty("variants") List<VariantDto> variants
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FullExportDto(
        @JsonProperty("songs") List<SongExportDto> songs,
        @JsonProperty("setlists") List<SetlistExportDto> setlists
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SetlistExportDto(
        @JsonProperty("name") String name,
        @JsonProperty("eventDate") String eventDate,
        @JsonProperty("venue") String venue,
        @JsonProperty("notes") String notes,
        @JsonProperty("items") List<SetlistItem> items,
        @JsonProperty("includedSongs") List<SongExportDto> includedSongs
    ) {}

    private record SongImportResult(long songId, Map<Long, Long> variantIdMap) {}

    public ExportService(SongService songService, SetlistService setlistService, 
                         StructureService structureService, VariantService variantService) {
        this.songService = songService;
        this.setlistService = setlistService;
        this.structureService = structureService;
        this.variantService = variantService;
        
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static record FullExport(List<SongExport> songs, List<SetlistExport> setlists) {}
    public static record SongExport(Song song, List<SongSection> sections, List<SongVariant> variants) {}
    public static record SetlistExport(Setlist setlist, List<SetlistItem> items, List<SongExport> includedSongs) {}

    public String exportAllToJson() throws IOException {
        List<Song> allSongs = songService.getAllSongs();
        List<SongExport> songExports = new ArrayList<>();
        for (Song song : allSongs) {
            SongExport se = createSongExport(song.id());
            if (se != null) songExports.add(se);
        }

        List<Setlist> allSetlists = setlistService.getAllSetlists();
        List<SetlistExport> setlistExports = new ArrayList<>();
        for (Setlist setlist : allSetlists) {
            setlistExports.add(createSetlistExport(setlist.id()));
        }

        FullExport fullExport = new FullExport(songExports, setlistExports);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(fullExport);
    }

    public String exportSetlistToJson(long setlistId) throws IOException {
        SetlistExport export = createSetlistExport(setlistId);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(export);
    }

    private SongExport createSongExport(long songId) {
        try {
            var song = songService.getSongById(songId);
            var sections = structureService.getSections(songId, null);
            var variants = variantService.getVariantsForSong(songId);
            return new SongExport(song, sections, variants);
        } catch (Exception e) { return null; }
    }

    private SetlistExport createSetlistExport(long setlistId) {
        Setlist setlist = setlistService.getSetlistById(setlistId);
        var items = setlistService.getItems(setlistId);
        List<SongExport> includedSongs = new ArrayList<>();
        for (var item : items) {
            if (item.itemType() == SetlistItem.ItemType.SONG) {
                SongExport se = createSongExport(item.songId());
                if (se != null) includedSongs.add(se);
            }
        }
        return new SetlistExport(setlist, items, includedSongs);
    }

    public void importFromJson(String json) throws IOException {
        logger.info("Starting import from JSON. Size: {}", json.length());
        try {
            JsonNode root = objectMapper.readTree(json);
            
            if (root.isArray()) {
                // Support for Array of songs
                for (JsonNode node : root) {
                    try {
                        SongExportDto se = objectMapper.treeToValue(node, SongExportDto.class);
                        importSongDto(se);
                    } catch (Exception e) {
                        logger.error("Failed to import song from array element: {}", e.getMessage());
                    }
                }
            } else if (root.has("songs")) {
                FullExportDto data = objectMapper.readValue(json, FullExportDto.class);
                importFullData(data);
            } else if (root.has("song")) {
                // Support for single song import
                SongExportDto singleSong = objectMapper.readValue(json, SongExportDto.class);
                importSongDto(singleSong);
            } else if (root.has("name") || root.has("includedSongs")) {
                SetlistExportDto setlistData = objectMapper.readValue(json, SetlistExportDto.class);
                importSingleSetlist(setlistData);
            } else {
                throw new IOException("Unknown JSON structure: missing 'songs', 'song' or 'name' fields");
            }
        } catch (Exception e) {
            logger.error("Global import failure", e);
            throw new IOException("Import failed: " + e.getMessage(), e);
        }
    }

    private void importFullData(FullExportDto data) {
        Map<Long, SongImportResult> songResults = new HashMap<>();
        if (data.songs() != null) {
            for (SongExportDto se : data.songs()) {
                try {
                    var result = importSongDto(se);
                    if (se.song().id() != null) {
                        songResults.put(se.song().id(), result);
                    }
                } catch (Exception e) {
                    logger.error("Failed to import song '{}': {}", se.song().title(), e.getMessage());
                }
            }
        }
        
        if (data.setlists() != null) {
            for (SetlistExportDto sd : data.setlists()) {
                try {
                    importSetlistWithMapping(sd, songResults);
                } catch (Exception e) {
                    logger.error("Failed to import setlist '{}': {}", sd.name(), e.getMessage());
                }
            }
        }
    }

    private void importSingleSetlist(SetlistExportDto data) {
        Map<Long, SongImportResult> songResults = new HashMap<>();
        if (data.includedSongs() != null) {
            for (SongExportDto se : data.includedSongs()) {
                try {
                    var result = importSongDto(se);
                    if (se.song().id() != null) {
                        songResults.put(se.song().id(), result);
                    }
                } catch (Exception e) {
                    logger.error("Failed to import included song '{}': {}", se.song().title(), e.getMessage());
                }
            }
        }
        try {
            importSetlistWithMapping(data, songResults);
        } catch (Exception e) {
            logger.error("Failed to import single setlist '{}': {}", data.name(), e.getMessage());
        }
    }

    private void importSetlistWithMapping(SetlistExportDto data, Map<Long, SongImportResult> songResults) {
        if (data.name() == null || data.name().isBlank()) return;
        
        Setlist setlist = setlistService.createSetlist(Setlist.create(data.name(), null, data.venue()));
        
        if (data.items() != null) {
            for (SetlistItem item : data.items()) {
                try {
                    if (item.itemType() == SetlistItem.ItemType.SONG) {
                        SongImportResult res = songResults.get(item.songId());
                        if (res != null && res.songId() > 0) {
                            Long newVariantId = item.variantId() != null ? res.variantIdMap().get(item.variantId()) : null;
                            setlistService.addSongToSetlist(setlist.id(), res.songId(), newVariantId);
                        }
                    } else {
                        setlistService.addLabelToSetlist(setlist.id(), item.performanceNotes());
                    }
                } catch (Exception e) {
                    logger.error("Failed to add item to setlist: {}", e.getMessage());
                }
            }
        }
    }

    private Integer normalizeBpm(Integer bpm) {
        if (bpm == null || bpm < 20 || bpm > 1000) return null;
        return bpm;
    }

    private SongSection.SectionType parseSectionType(JsonNode node) {
        if (node == null || node.isNull()) return new SongSection.SectionType.Verse();
        if (node.isTextual()) return SongSection.SectionType.fromKey(node.asText());
        
        if (node.isObject()) {
            if (node.has("@type")) {
                try {
                    return objectMapper.treeToValue(node, SongSection.SectionType.class);
                } catch (Exception e) {}
            }
            if (node.has("key")) return SongSection.SectionType.fromKey(node.get("key").asText());
        }
        return new SongSection.SectionType.Verse();
    }

    private SongImportResult importSongDto(SongExportDto se) {
        var s = se.song();
        if (s == null || s.title() == null || s.title().isBlank()) return new SongImportResult(0, Collections.emptyMap());

        Integer bpm = normalizeBpm(s.bpm());

        var existing = songService.searchSongs(s.title());
        Song songToUse = null;
        for (var ex : existing) {
            if (ex.title().equalsIgnoreCase(s.title()) && 
                (s.artist() == null || s.artist().isBlank() || Objects.equals(ex.artist(), s.artist()))) {
                songToUse = ex;
                break;
            }
        }

        Map<Long, Long> variantIdMap = new HashMap<>();

        if (songToUse == null) {
            try {
                // Initial creation
                songToUse = songService.createSong(s.title(), s.artist(), bpm, s.key(), s.notes());
                // Update with smart fields
                songToUse = songService.updateSong(songToUse
                    .withStatus(s.status() != null ? s.status() : "READY")
                    .withEnergyLevel(s.energyLevel() != null ? s.energyLevel() : 5)
                    .withDuration(s.durationSeconds())
                );
            } catch (DuplicateSongException e) {
                songToUse = e.getExistingSong();
            } catch (Exception e) {
                logger.error("Error creating song {}: {}", s.title(), e.getMessage());
                return new SongImportResult(0, Collections.emptyMap());
            }
            
            if (se.sections() != null && songToUse != null && songToUse.id() > 0) {
                try {
                    List<SongSection> importedSections = new ArrayList<>();
                    for (int i = 0; i < se.sections().size(); i++) {
                        SectionDto sec = se.sections().get(i);
                        importedSections.add(new SongSection(
                            0, songToUse.id(), parseSectionType(sec.type()), sec.label(), i,
                            sec.measureCount() != null ? sec.measureCount() : 8, 
                            sec.tsNumerator() != null ? sec.tsNumerator() : 4, 
                            sec.tsDenominator() != null ? sec.tsDenominator() : 4,
                            null, sec.lyrics(), sec.notes()
                        ));
                    }
                    structureService.overwriteStructure(songToUse.id(), null, importedSections);
                } catch (Exception e) {
                    logger.error("Failed to save structure for song '{}'", s.title(), e);
                }
            }
        }

        if (songToUse != null && songToUse.id() > 0) {
            var existingVariants = variantService.getVariantsForSong(songToUse.id());
            if (se.variants() != null) {
                for (VariantDto v : se.variants()) {
                    try {
                        long targetVariantId = 0;
                        for (var ev : existingVariants) {
                            if (ev.name().equalsIgnoreCase(v.name())) {
                                targetVariantId = ev.id();
                                break;
                            }
                        }
                        if (targetVariantId == 0) {
                            SongVariant variant = SongVariant.create(songToUse.id(), v.name())
                                .withBpmOverride(normalizeBpm(v.bpmOverride()))
                                .withKeyOverride(v.keyOverride())
                                .withNotes(v.notes())
                                .withStructure(v.structureJson())
                                .withDuration(v.durationSeconds());
                            targetVariantId = variantService.saveVariant(variant).id();
                        }
                        if (v.id() != null) variantIdMap.put(v.id(), targetVariantId);
                    } catch (Exception e) {
                        logger.error("Failed to import variant '{}' for song '{}'", v.name(), s.title());
                    }
                }
            }
        }

        return new SongImportResult(songToUse != null ? songToUse.id() : 0, variantIdMap);
    }
}
