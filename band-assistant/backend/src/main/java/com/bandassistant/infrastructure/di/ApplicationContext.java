package com.bandassistant.infrastructure.di;

import com.bandassistant.infrastructure.db.DatabaseConfig;
import com.bandassistant.infrastructure.db.JdbcHelper;
import com.bandassistant.repository.*;
import com.bandassistant.service.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Application-level dependency injection container.
 */
public class ApplicationContext implements AutoCloseable {

    private final DataSource dataSource;
    private final JdbcHelper jdbcHelper;
    private Connection keepAliveConnection; 

    private final SongRepository songRepository;
    private final SectionRepository sectionRepository;
    private final VariantRepository variantRepository;
    private final SetlistRepository setlistRepository;
    private final SettingsRepository settingsRepository;

    private final SongService songService;
    private final StructureService structureService;
    private final VariantService variantService;
    private final SetlistService setlistService;
    private final MetronomeService metronomeService;
    private final TimelineService timelineService;
    private final ExportService exportService;
    private final SettingsService settingsService;

    private ApplicationContext(String dbPath) {
        var dbConfig = new DatabaseConfig(dbPath);
        this.dataSource = dbConfig.dataSource();
        this.jdbcHelper = new JdbcHelper(dataSource);

        // Если это база в памяти для тестов, открываем постоянное соединение,
        // чтобы база не удалялась при закрытии временных соединений в JdbcHelper.
        if (dbPath.contains(":memory:")) {
            try {
                this.keepAliveConnection = dataSource.getConnection();
            } catch (SQLException e) {
                // ignore
            }
        }

        dbConfig.initSchema(jdbcHelper);

        this.songRepository    = new SongRepository(jdbcHelper);
        this.sectionRepository = new SectionRepository(jdbcHelper);
        this.variantRepository = new VariantRepository(jdbcHelper);
        this.setlistRepository = new SetlistRepository(jdbcHelper);
        this.settingsRepository = new SettingsRepository(jdbcHelper);

        this.songService      = new SongService(songRepository, variantRepository, setlistRepository);
        this.structureService = new StructureService(variantRepository, songRepository);
        this.variantService   = new VariantService(variantRepository, songRepository, setlistRepository);
        this.setlistService   = new SetlistService(setlistRepository, songRepository, variantRepository);
        this.metronomeService = new MetronomeService();
        this.timelineService  = new TimelineService();
        this.exportService    = new ExportService(songService, setlistService, structureService, variantService);
        this.settingsService  = new SettingsService(settingsRepository);
    }

    public static ApplicationContext create(String dbPath) {
        return new ApplicationContext(dbPath);
    }

    /** 
     * Создаем контекст с базой в памяти для тестов.
     * Используем shared cache, чтобы таблицы были видны всем соединениям.
     */
    public static ApplicationContext inMemory() {
        // Добавляем уникальный ID, чтобы разные запуски тестов не пересекались
        String dbName = "mem_test_" + System.nanoTime();
        return new ApplicationContext("file:" + dbName + "?mode=memory&cache=shared");
    }

    @Override
    public void close() {
        if (keepAliveConnection != null) {
            try {
                keepAliveConnection.close();
            } catch (SQLException e) {
                // ignore
            }
        }
    }

    public SongService songService()           { return songService; }
    public StructureService structureService() { return structureService; }
    public VariantService variantService()     { return variantService; }
    public SetlistService setlistService()     { return setlistService; }
    public MetronomeService metronomeService() { return metronomeService; }
    public TimelineService timelineService()   { return timelineService; }
    public ExportService exportService()       { return exportService; }
    public SettingsService settingsService()   { return settingsService; }

    public SongRepository songRepository()       { return songRepository; }
    public SectionRepository sectionRepository() { return sectionRepository; }
    public VariantRepository variantRepository() { return variantRepository; }
    public SetlistRepository setlistRepository() { return setlistRepository; }
}
