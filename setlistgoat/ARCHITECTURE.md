# Архитектура проекта Setlist Goat 🏗️

## Общая структура модулей
Проект построен на базе Kotlin Multiplatform (KMP) с разделением на бизнес-логику и UI.

1. **`:backend`** (Java 21):
   - Содержит доменные сущности (Song, Setlist, SetlistItem, SongSection, SongVariant).
   - Инфраструктура: SQLite через JDBC (`JdbcHelper`).
   - DI: `ApplicationContext` управляет всеми репозиториями и сервисами.
   - Ключевые сервисы: `SongService`, `SetlistService`, `StructureService`, `ExportService`, `VariantService`.

2. **`:composeApp`** (Kotlin/Compose Multiplatform):
   - Поддерживает Android и Desktop.
   - Использует `:backend` как прямую зависимость.
   - ViewModel в `commonMain` обеспечивают кроссплатформенную логику экранов.

## Ключевые технические решения

### Музыкальный движок (ChordPro)
- **Хранение**: Аккорды хранятся прямо в текстовом поле `lyrics` в формате `[Am]`.
- **Обработка**: Класс `ChordProcessor` отвечает за парсинг и транспонирование.
- **Отображение**: Компонент `ChordLyricsView` рендерит аккорды над текстом, используя моноширинный шрифт для идеального выравнивания.

### Smart Data Storage & Bulk Operations
- **Схема данных**: Сущности `Song` и `SongVariant` расширены полями `status` (READY/REHEARSAL/DRAFT), `energy_level` (1-10) и `duration_seconds`.
- **Массовые операции**: Репозиторий поддерживает эффективные `UPDATE/DELETE` запросы через `WHERE id IN (...)`.
- **Реактивность**: `SongService` использует паттерн Listener для уведомления UI об изменениях данных, что обеспечивает синхронизацию между разными экранами (Библиотека, Сетлисты).

### Система Экспорта и Импорта
- **HTML/PDF**: Генерация отчетов происходит на уровне `commonMain` через `ReportGenerator`.
- **JSON**: Поддержка полного бэкапа и импорта. Импортер в `ExportService` адаптирован для Android через Jackson Mix-ins/Annotations.

### UI и UX (Mobile First)
- **Compact Row Design**: Использование 3-строчной структуры для элементов списков (Название, Артист, Метаданные) для экономии места на мобильных экранах.
- **Dynamic Insets**: Ручное управление `contentWindowInsets` в `Scaffold` для минимизации высоты навигационных панелей.
- **Stable Drag & Drop**: Применение `rememberUpdatedState` и анимаций `animateItem()` для надежной сортировки элементов в сетлисте.

### Хранение данных
- База данных SQLite (`setlist-goat.db`).
- Иерархия: Песня -> Секции (структура) и Варианты (версии исполнения).
- Сетлист -> Элементы (песни или текстовые заголовки).

## Жизненный цикл (KMP Lifecycle)
- ViewModel создаются лениво в `AppViewModel` и живут на протяжении всей сессии работы приложения, что предотвращает потерю состояния и отмену корутин при навигации.
