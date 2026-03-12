package com.bandassistant.service;

import com.bandassistant.domain.*;
import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.util.*;

public class ExportService {

    private final SongService songService;
    private final SetlistService setlistService;
    private final StructureService structureService;
    private final VariantService variantService;
    private final ObjectMapper objectMapper;

    // Гибкие DTO для импорта (поля могут отсутствовать в JSON)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SongDto(String title, String artist, Integer bpm, String key, String notes) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SectionDto(SongSection.SectionType type, String label, Integer measureCount, Integer tsNumerator, Integer tsDenominator, String lyrics, String notes) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SongExportDto(SongDto song, List<SectionDto> sections, List<SongVariant> variants) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FullExportDto(List<SongExportDto> songs, List<SetlistExportDto> setlists) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SetlistExportDto(String name, String eventDate, String venue, String notes, List<SetlistItem> items, List<SongExportDto> includedSongs) {}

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
        JsonNode root = objectMapper.readTree(json);
        if (root.has("songs")) {
            FullExportDto data = objectMapper.readValue(json, FullExportDto.class);
            importFullData(data);
        } else {
            SetlistExportDto setlistData = objectMapper.readValue(json, SetlistExportDto.class);
            importSingleSetlist(setlistData);
        }
    }

    private void importFullData(FullExportDto data) {
        if (data.songs() != null) {
            for (SongExportDto se : data.songs()) {
                importSongDto(se);
            }
        }
    }

    private void importSingleSetlist(SetlistExportDto data) {
        if (data.includedSongs() != null) {
            for (SongExportDto se : data.includedSongs()) {
                importSongDto(se);
            }
        }
        setlistService.createSetlist(Setlist.create(data.name(), null, data.venue()));
    }

    private long importSongDto(SongExportDto se) {
        var s = se.song();
        var existing = songService.searchSongs(s.title());
        Song songToUse = null;
        for (var ex : existing) {
            if (ex.title().equalsIgnoreCase(s.title())) {
                songToUse = ex;
                break;
            }
        }

        if (songToUse == null) {
            songToUse = songService.createSong(s.title(), s.artist(), s.bpm(), s.key(), s.notes());
            if (se.sections() != null) {
                List<SongSection> importedSections = new ArrayList<>();
                for (int i = 0; i < se.sections().size(); i++) {
                    SectionDto sec = se.sections().get(i);
                    importedSections.add(new SongSection(
                        0, songToUse.id(), sec.type(), sec.label(), i, 
                        sec.measureCount() != null ? sec.measureCount() : 8, 
                        sec.tsNumerator() != null ? sec.tsNumerator() : 4, 
                        sec.tsDenominator() != null ? sec.tsDenominator() : 4,
                        null, sec.lyrics(), sec.notes()
                    ));
                }
                structureService.overwriteStructure(songToUse.id(), null, importedSections);
            }
        }
        return songToUse.id();
    }
}
