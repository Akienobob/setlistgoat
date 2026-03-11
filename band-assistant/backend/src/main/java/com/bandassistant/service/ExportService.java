package com.bandassistant.service;

import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongSection;
import com.bandassistant.domain.SongVariant;
import com.bandassistant.domain.Setlist;
import com.bandassistant.domain.SetlistItem;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class ExportService {

    private final SongService songService;
    private final SetlistService setlistService;
    private final StructureService structureService;
    private final VariantService variantService;
    private final ObjectMapper objectMapper;

    public ExportService(SongService songService, SetlistService setlistService, 
                         StructureService structureService, VariantService variantService) {
        this.songService = songService;
        this.setlistService = setlistService;
        this.structureService = structureService;
        this.variantService = variantService;
        
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.objectMapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    }

    public static record FullExport(
            List<SongExport> songs,
            List<SetlistExport> setlists
    ) {}

    public static record SongExport(
            Song song,
            List<SongSection> sections,
            List<SongVariant> variants
    ) {}

    public static record SetlistExport(
            Setlist setlist,
            List<SetlistItem> items,
            List<SongExport> includedSongs 
    ) {}

    public String exportAllToJson() throws IOException {
        List<Song> allSongs = songService.getAllSongs();
        List<SongExport> songExports = new ArrayList<>();
        for (Song song : allSongs) {
            songExports.add(createSongExport(song.id()));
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
        var song = songService.getSongById(songId);
        // После перехода на JSON используем новый метод getSections
        var sections = structureService.getSections(songId, null);
        var variants = variantService.getVariantsForSong(songId);
        return new SongExport(song, sections, variants);
    }

    private SetlistExport createSetlistExport(long setlistId) {
        Setlist setlist = setlistService.getSetlistById(setlistId);
        var items = setlistService.getItems(setlistId);
        
        List<SongExport> includedSongs = new ArrayList<>();
        for (var item : items) {
            if (item.itemType() == SetlistItem.ItemType.SONG) {
                includedSongs.add(createSongExport(item.songId()));
            }
        }
        
        return new SetlistExport(setlist, items, includedSongs);
    }

    public void importFromJson(String json) throws IOException {
        try {
            FullExport data = objectMapper.readValue(json, FullExport.class);
            importFullData(data);
        } catch (Exception e) {
            SetlistExport setlistData = objectMapper.readValue(json, SetlistExport.class);
            importSingleSetlist(setlistData);
        }
    }

    private void importFullData(FullExport data) {
        Map<Long, Long> songIdMap = new HashMap<>();
        Map<Long, Long> variantIdMap = new HashMap<>();
        
        for (SongExport se : data.songs()) {
            ImportResult res = importSong(se);
            songIdMap.put(se.song().id(), res.newSongId);
            variantIdMap.putAll(res.variantIdMap);
        }
        
        for (SetlistExport sle : data.setlists()) {
            importSetlistWithMapping(sle, songIdMap, variantIdMap);
        }
    }

    private void importSingleSetlist(SetlistExport data) {
        Map<Long, Long> songIdMap = new HashMap<>();
        Map<Long, Long> variantIdMap = new HashMap<>();
        
        if (data.includedSongs() != null) {
            for (SongExport se : data.includedSongs()) {
                ImportResult res = importSong(se);
                songIdMap.put(se.song().id(), res.newSongId);
                variantIdMap.putAll(res.variantIdMap);
            }
        }
        
        importSetlistWithMapping(data, songIdMap, variantIdMap);
    }

    private static record ImportResult(long newSongId, Map<Long, Long> variantIdMap) {}

    private ImportResult importSong(SongExport se) {
        long songId;
        var existing = songService.searchSongs(se.song().title());
        Song songToUse = null;
        for (var s : existing) {
            if (s.title().equalsIgnoreCase(se.song().title()) && 
                ((s.artist() == null && se.song().artist() == null) || 
                 (s.artist() != null && s.artist().equalsIgnoreCase(se.song().artist())))) {
                songToUse = s;
                break;
            }
        }

        if (songToUse == null) {
            songToUse = songService.createSong(
                se.song().title(), se.song().artist(), se.song().bpm(), se.song().key(), se.song().notes()
            );
            // Импорт структуры в основной вариант
            for (SongSection section : se.sections()) {
                structureService.addSection(
                    songToUse.id(), null, section.type(), section.label(), 
                    section.measureCount(), section.tsNumerator(), section.tsDenominator()
                );
            }
        }
        songId = songToUse.id();

        Map<Long, Long> vMap = new HashMap<>();
        if (se.variants() != null) {
            var currentVariants = variantService.getVariantsForSong(songId);
            for (var v : se.variants()) {
                var existingV = currentVariants.stream().filter(cv -> cv.name().equalsIgnoreCase(v.name())).findFirst();
                if (existingV.isPresent()) {
                    vMap.put(v.id(), existingV.get().id());
                } else {
                    // Создаем вариант с уже готовой структурой (если она есть)
                    var newV = variantService.createVariant(songId, v.name());
                    variantService.updateVariant(newV
                        .withBpmOverride(v.bpmOverride())
                        .withKeyOverride(v.keyOverride())
                        .withNotes(v.notes())
                        .withStructure(v.structureJson()));
                    vMap.put(v.id(), newV.id());
                }
            }
        }

        return new ImportResult(songId, vMap);
    }

    private void importSetlistWithMapping(SetlistExport sle, Map<Long, Long> songIdMap, Map<Long, Long> variantIdMap) {
        Setlist savedSetlist = setlistService.createSetlist(
            Setlist.create(sle.setlist().name(), sle.setlist().eventDate(), sle.setlist().venue())
        );
        for (SetlistItem item : sle.items()) {
            if (item.itemType() == SetlistItem.ItemType.SONG) {
                Long newSongId = songIdMap.get(item.songId());
                if (newSongId != null) {
                    Long newVariantId = item.variantId() != null ? variantIdMap.get(item.variantId()) : null;
                    var newItem = setlistService.addSongToSetlist(savedSetlist.id(), newSongId, newVariantId);
                    if (item.performanceNotes() != null || item.transitionSeconds() != null) {
                        setlistService.updateItem(newItem.withNotes(item.performanceNotes()).withTransition(item.transitionSeconds()));
                    }
                }
            } else if (item.itemType() == SetlistItem.ItemType.HEADER) {
                setlistService.addLabelToSetlist(savedSetlist.id(), item.performanceNotes());
            }
        }
    }
}
