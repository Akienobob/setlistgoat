package com.bandassistant.service;

import com.bandassistant.domain.SongSection;
import com.bandassistant.infrastructure.di.ApplicationContext;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StructureServiceIntegrationTest {

    private static ApplicationContext ctx;
    private static long songId;

    @BeforeAll
    static void setup() {
        ctx = ApplicationContext.inMemory();
        var song = ctx.songService().createSong("Test Song", "Artist", 120, "C", null);
        songId = song.id();
    }

    @Test @Order(1)
    void addSection_appendsToEnd() {
        ctx.structureService().addSection(songId, new SongSection.SectionType.Intro(), "Intro");
        ctx.structureService().addSection(songId, new SongSection.SectionType.Verse(), "Verse 1");
        ctx.structureService().addSection(songId, new SongSection.SectionType.Chorus(), "Chorus");

        var sections = ctx.structureService().getSectionsForSong(songId);
        assertEquals(3, sections.size());
        assertEquals("Intro", sections.get(0).label());
        assertEquals("Chorus", sections.get(2).label());
    }

    @Test @Order(2)
    void reorderSections_changesOrder() {
        var sections = ctx.structureService().getSectionsForSong(songId);
        var reversedIds = List.of(sections.get(2).id(), sections.get(1).id(), sections.get(0).id());
        var reordered = ctx.structureService().reorderSections(songId, reversedIds);
        assertEquals("Chorus", reordered.get(0).label());
        assertEquals("Intro", reordered.get(2).label());
    }

    @Test @Order(3)
    void deleteSection_reindexesRemainingItems() {
        var sections = ctx.structureService().getSectionsForSong(songId);
        ctx.structureService().deleteSection(sections.get(0).id());
        var remaining = ctx.structureService().getSectionsForSong(songId);
        assertEquals(2, remaining.size());
        assertEquals(0, remaining.get(0).orderIndex());
        assertEquals(1, remaining.get(1).orderIndex());
    }
}
