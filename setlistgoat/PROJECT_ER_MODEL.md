# ER-модель и архитектура проекта Setlist Goat 🎸

В этом документе представлена детальная структура базы данных и описание связей между объектами приложения Band Assistant.

## 1. ER-диаграмма (Mermaid)

```mermaid
erDiagram
    SONG ||--o{ SONG_SECTION : "has"
    SONG ||--o{ SONG_VARIANT : "has"
    SONG ||--o{ SETLIST_ITEM : "included in"
    SETLIST ||--o{ SETLIST_ITEM : "contains"
    SONG_VARIANT ||--o{ SETLIST_ITEM : "can be selected in"

    SONG {
        long id PK
        string title "Not Null"
        string artist
        int bpm "20-1000"
        string key "e.g. Am"
        string notes "General info"
        string status "READY, REHEARSAL, DRAFT"
        int energy_level "1-10"
        int duration_seconds
        long created_at "Epoch ms"
        long updated_at "Epoch ms"
    }

    SONG_SECTION {
        long id PK
        long song_id FK
        string type_key "INTRO, VERSE, CHORUS, etc."
        string label "Custom name"
        int order_index
        int measure_count "Default 8"
        int ts_numerator "Time Sig Num"
        int ts_denominator "Time Sig Den"
        string key_override
        string lyrics "ChordPro format"
        string notes
    }

    SONG_VARIANT {
        long id PK
        long song_id FK
        string name "e.g. Acoustic, Live"
        int bpm_override
        string key_override
        string notes
        string structure_json "Full section override"
        int duration_seconds
        long created_at
    }

    SETLIST {
        long id PK
        string name "Not Null"
        string event_date "ISO LocalDate"
        string venue
        string notes
        long created_at
        long updated_at
    }

    SETLIST_ITEM {
        long id PK
        long setlist_id FK
        long song_id FK
        long variant_id FK "Optional override"
        int order_index
        string performance_notes
        int transition_seconds
        string item_type "SONG or HEADER"
    }

    SETTINGS {
        string key PK
        string value
    }
```

## 2. Описание сущностей

### 2.1. Songs (Песни)
Основная сущность библиотеки. 
- **Status**: Позволяет фильтровать репертуар по степени готовности.
- **Energy Level**: Используется для планирования динамики сетлиста.
- **Duration**: Хранит время звучания. Если не задано вручную, рассчитывается динамически.

### 2.2. Song Sections (Секции)
Определяют структуру песни (Куплеты, Припевы). 
- **Lyrics**: Хранит текст в формате **ChordPro** `[Am]`.
- **Musical Data**: Поля `measure_count` и `ts_*` позволяют метроному знать размер и длительность каждой части.

### 2.3. Song Variants (Варианты)
Позволяют иметь несколько версий исполнения одной песни.
- **Structure JSON**: В отличие от основной песни, хранит структуру в JSON для гибкости.
- **Overrides**: Если `bpm_override` или `key_override` заданы, они заменяют основные значения песни в сетлисте.

### 2.4. Setlists & Items (Сетлисты)
Списки песен для выступлений.
- **Item Type**: Элемент может быть либо песней (`SONG`), либо текстовым заголовком/разделителем (`HEADER`), например "Антракт".
- **Transition Seconds**: Пауза после конкретной песни.

## 3. Архитектурные связи

### Модуль `:backend` (Java 21)
- **Domain Layer**: Использует Java Records для иммутабельности данных.
- **Repository Layer**: Прямое взаимодействие с SQLite через `JdbcHelper`. Использует `RowMapper` для преобразования ResultSet в объекты.
- **Service Layer**: Содержит бизнес-логику (транспонирование, экспорт, расчет таймлайна).
- **DI**: `ApplicationContext` — центральный контейнер, управляющий жизненным циклом всех сервисов.

### Модуль `:composeApp` (KMP)
- **ViewModel**: Кроссплатформенная логика на Kotlin. Взаимодействует с Java-сервисами.
- **UI**: Jetpack Compose Multiplatform.
- **Reactivity**: Реализована через `Listener` паттерн в сервисах, что позволяет UI мгновенно обновляться при изменениях в БД.

## 4. Особенности реализации
- **ChordPro Engine**: Обработка аккордов происходит "на лету" при отображении.
- **Tick-Based Metronome**: Внутренний движок использует 480 тиков на долю для обеспечения точности без ошибок округления Float.
- **Android/Desktop Compatibility**: База данных инициализируется через `JdbcHelper`, который прозрачно работает и с десктопным JDBC, и с Android SQLDroid.
