package com.bandassistant.util

import com.bandassistant.domain.SongSection

object LyricsParser {
    
    data class ParsedSection(
        val type: SongSection.SectionType,
        val label: String,
        val lyrics: String
    )

    // Регулярное выражение для поиска заголовков: [Chorus], Chorus:, Verse 1, Intro и т.д.
    private val HEADER_REGEX = Regex("^(?:\\[)?(Chorus|Verse|Bridge|Intro|Outro|Solo|Pre-Chorus|Instrumental|Refrain|Coda)(?:\\s+\\d+)?(?:\\])?[:]?\\s*$", RegexOption.IGNORE_CASE)

    /**
     * Разбирает текст на секции. 
     * Теперь умеет разбивать как по пустым строкам, так и по ключевым словам-заголовкам.
     */
    fun parse(text: String): List<ParsedSection> {
        if (text.isBlank()) return emptyList()

        val lines = text.lines()
        val sections = mutableListOf<ParsedSection>()
        
        var currentType: SongSection.SectionType? = null
        var currentLabel = ""
        val currentLyrics = mutableListOf<String>()

        fun flush() {
            val lyricsStr = currentLyrics.joinToString("\n").trim()
            if (lyricsStr.isNotBlank() || currentLabel.isNotBlank() || currentType != null) {
                sections.add(ParsedSection(
                    type = currentType ?: (if (sections.isEmpty()) SongSection.SectionType.Intro() else SongSection.SectionType.Verse()),
                    label = currentLabel,
                    lyrics = lyricsStr
                ))
            }
            currentLyrics.clear()
            currentType = null
            currentLabel = ""
        }

        for (line in lines) {
            val trimmedLine = line.trim()
            val match = HEADER_REGEX.find(trimmedLine)

            if (match != null) {
                // Если мы нашли заголовок, сохраняем предыдущую секцию и начинаем новую
                if (currentLyrics.isNotEmpty() || currentType != null) {
                    flush()
                }
                
                val typeName = match.groupValues[1].lowercase()
                currentType = when {
                    typeName.contains("pre-chorus") -> SongSection.SectionType.PreChorus()
                    typeName.contains("chorus") || typeName.contains("refrain") -> SongSection.SectionType.Chorus()
                    typeName.contains("bridge") -> SongSection.SectionType.Bridge()
                    typeName.contains("intro") -> SongSection.SectionType.Intro()
                    typeName.contains("outro") || typeName.contains("coda") -> SongSection.SectionType.Outro()
                    typeName.contains("solo") || typeName.contains("instrumental") -> SongSection.SectionType.Solo()
                    else -> SongSection.SectionType.Verse()
                }
                
                // Оставляем label пустым для стандартных типов, чтобы не дублировать в UI
                currentLabel = "" 
            } else if (trimmedLine.isBlank()) {
                // Если пустая строка - это тоже повод завершить текущую секцию (если в ней что-то было)
                if (currentLyrics.isNotEmpty()) {
                    flush()
                }
            } else {
                currentLyrics.add(line)
            }
        }

        // Не забываем сохранить последний блок
        flush()

        return sections
    }
}
