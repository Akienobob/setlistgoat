package com.bandassistant.service;

import com.bandassistant.domain.Song;
import com.bandassistant.domain.SongSection;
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

public class ExportService {

    private final SongService songService;
    private final SetlistService setlistService;
    private final StructureService structureService;
    private final ObjectMapper objectMapper;

    public ExportService(SongService songService, SetlistService setlistService, StructureService structureService) {
        this.songService = songService;
        this.setlistService = setlistService;
        this.structureService = structureService;
        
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
            List<SongSection> sections
    ) {}

    public static record SetlistExport(
            Setlist setlist,
            List<SetlistItem> items
    ) {}

    public String exportAllToJson() throws IOException {
        List<Song> allSongs = songService.getAllSongs();
        List<SongExport> songExports = new ArrayList<>();
        for (Song song : allSongs) {
            var sections = structureService.getSectionsForSong(song.id());
            songExports.add(new SongExport(song, sections));
        }

        List<Setlist> allSetlists = setlistService.getAllSetlists();
        List<SetlistExport> setlistExports = new ArrayList<>();
        for (Setlist setlist : allSetlists) {
            var items = setlistService.getItems(setlist.id());
            setlistExports.add(new SetlistExport(setlist, items));
        }

        FullExport fullExport = new FullExport(songExports, setlistExports);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(fullExport);
    }

    public String exportSongToJson(long songId) throws IOException {
        Song song = songService.getSongById(songId);
        var sections = structureService.getSectionsForSong(songId);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(new SongExport(song, sections));
    }

    public String exportSetlistToJson(long setlistId) throws IOException {
        Setlist setlist = setlistService.getSetlistById(setlistId);
        var items = setlistService.getItems(setlistId);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(new SetlistExport(setlist, items));
    }
    
    public void importFromJson(String json) throws IOException {
        FullExport data = objectMapper.readValue(json, FullExport.class);
        
        // Мапа для сопоставления старых ID песен с новыми (если ID в базе будут другими при вставке)
        // Но для простоты MVP пока просто вставляем как новые сущности
        for (SongExport se : data.songs()) {
            Song savedSong = songService.createSong(
                se.song().title(), 
                se.song().artist(), 
                se.song().bpm(), 
                se.song().key(), 
                se.song().notes()
            );
            for (SongSection section : se.sections()) {
                structureService.addSection(
                    savedSong.id(),
                    section.type(),
                    section.label(),
                    section.measureCount(),
                    section.tsNumerator(),
                    section.tsDenominator()
                );
            }
        }
        
        // Импорт сетлистов (упрощенно)
        for (SetlistExport sle : data.setlists()) {
            Setlist savedSetlist = setlistService.createSetlist(
                Setlist.create(sle.setlist().name(), sle.setlist().eventDate(), sle.setlist().venue())
            );
            for (SetlistItem item : sle.items()) {
                // Тут сложнее, так как нужно найти новый ID песни по какому-то признаку (например, названию)
                // Или пока оставить импорт сетлистов как "TODO: сопоставление ID"
            }
        }
    }
}
