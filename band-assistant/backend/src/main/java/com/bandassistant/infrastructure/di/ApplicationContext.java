package com.bandassistant.infrastructure.di;

import com.bandassistant.infrastructure.db.DatabaseConfig;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.repository.*;
import com.bandassistant.service.*;

import javax.sql.DataSource;

/**
 * Application-level dependency injection container.
 *
 * <p>Uses constructor injection throughout — no reflection, no magic.
 * All objects are singletons within a single application context instance.
 *
 * <p>To swap SQLite for another database, replace {@link DatabaseConfig}
 * and provide a different {@link DataSource} — nothing else changes.
 *
 * <p>Usage:
 * <pre>{@code
 *   var ctx = ApplicationContext.create("band-assistant.db");
 *   var songs = ctx.songService().getAllSongs();
 * }</pre>
 */
public class ApplicationContext {

    // ── Infrastructure ────────────────────────────────────────────────────────
    private final DataSource dataSource;
    private final JdbcHelper jdbcHelper;

    // ── Repositories ──────────────────────────────────────────────────────────
    private final SongRepository songRepository;
    private final SectionRepository sectionRepository;
    private final VariantRepository variantRepository;
    private final SetlistRepository setlistRepository;

    // ── Services ──────────────────────────────────────────────────────────────
    private final SongService songService;
    private final StructureService structureService;
    private final VariantService variantService;
    private final SetlistService setlistService;
    private final MetronomeService metronomeService;
    private final TimelineService timelineService;
    private final ExportService exportService;

    private ApplicationContext(String dbPath) {
        // Infrastructure
        var dbConfig = new DatabaseConfig(dbPath);
        this.dataSource = dbConfig.dataSource();
        this.jdbcHelper = new JdbcHelper(dataSource);
        dbConfig.initSchema(jdbcHelper);

        // Repositories
        this.songRepository    = new SongRepository(jdbcHelper);
        this.sectionRepository = new SectionRepository(jdbcHelper);
        this.variantRepository = new VariantRepository(jdbcHelper);
        this.setlistRepository = new SetlistRepository(jdbcHelper);

        // Services
        this.songService      = new SongService(songRepository);
        this.structureService = new StructureService(sectionRepository, songRepository);
        this.variantService   = new VariantService(variantRepository, songRepository);
        this.setlistService   = new SetlistService(setlistRepository, songRepository, variantRepository);
        this.metronomeService = new MetronomeService();
        this.timelineService  = new TimelineService();
        this.exportService    = new ExportService(songService, setlistService, structureService);
    }

    /** Factory method — preferred entry point. */
    public static ApplicationContext create(String dbPath) {
        return new ApplicationContext(dbPath);
    }

    /** Convenience factory for in-memory SQLite database (tests / demos). */
    public static ApplicationContext inMemory() {
        return new ApplicationContext(":memory:");
    }

    // ── Public accessors ──────────────────────────────────────────────────────

    public SongService songService()           { return songService; }
    public StructureService structureService() { return structureService; }
    public VariantService variantService()     { return variantService; }
    public SetlistService setlistService()     { return setlistService; }
    public MetronomeService metronomeService() { return metronomeService; }
    public TimelineService timelineService()   { return timelineService; }
    public ExportService exportService()       { return exportService; }

    public SongRepository songRepository()       { return songRepository; }
    public SectionRepository sectionRepository() { return sectionRepository; }
    public VariantRepository variantRepository() { return variantRepository; }
    public SetlistRepository setlistRepository() { return setlistRepository; }
}
