package com.bandassistant.service;

import com.bandassistant.domain.SongSection;
import com.bandassistant.infrastructure.di.ApplicationContext;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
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
        // Передаем null в качестве variantId (второй аргумент)
        ctx.structureService().addSection(songId, null, new SongSection.SectionType.Intro(), "Intro");
        ctx.structureService().addSection(songId, null, new SongSection.SectionType.Verse(), "Verse 1");
        ctx.structureService().addSection(songId, null, new SongSection.SectionType.Chorus(), "Chorus");

        var sections = ctx.structureService().getSections(songId, null);
        assertEquals(3, sections.size());
        assertEquals("Intro", sections.get(0).label());
        assertEquals("Chorus", sections.get(2).label());
    }

    @Test @Order(2)
    void reorderSections_changesOrder() {
        // Текущий порядок: 0:Intro, 1:Verse 1, 2:Chorus
        ctx.structureService().reorderSections(songId, null, List.of(2, 1, 0));
        
        var sections = ctx.structureService().getSections(songId, null);
        assertEquals("Chorus", sections.get(0).label());
        assertEquals("Verse 1", sections.get(1).label());
        assertEquals("Intro", sections.get(2).label());
    }

    @Test @Order(3)
    void deleteSection_reindexesRemainingItems() {
        // Текущий порядок: 0:Chorus, 1:Verse 1, 2:Intro
        // Удаляем индекс 0 (Chorus)
        ctx.structureService().deleteSection(songId, null, 0);
        
        var remaining = ctx.structureService().getSections(songId, null);
        assertEquals(2, remaining.size());
        assertEquals("Verse 1", remaining.get(0).label());
        assertEquals(0, remaining.get(0).orderIndex());
        assertEquals(1, remaining.get(1).orderIndex());
    }
}
