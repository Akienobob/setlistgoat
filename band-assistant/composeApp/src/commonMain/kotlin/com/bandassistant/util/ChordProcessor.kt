package com.bandassistant.util

object ChordProcessor {
    private val NOTES_SHARP = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val NOTES_FLAT = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

    // Обновленный Regex: добавлена поддержка буквы H
    private val CHORD_REGEX = Regex("\\[([A-H][b#]?[^]]*)]")

    /**
     * Транспонирует все аккорды в тексте на заданное количество полутонов.
     */
    fun transpose(text: String, semitones: Int): String {
        if (semitones == 0) return text
        
        return CHORD_REGEX.replace(text) { matchResult ->
            val fullChord = matchResult.groupValues[1]
            val transposed = transposeChord(fullChord, semitones)
            "[$transposed]"
        }
    }

    /**
     * Транспонирует одиночную ноту (например, тональность "C#").
     */
    fun transposeNote(note: String, semitones: Int): String {
        if (semitones == 0 || note.isBlank()) return note
        return transposeChordPart(note.trim(), semitones)
    }

    private fun transposeChord(chord: String, semitones: Int): String {
        if (chord.contains("/")) {
            val parts = chord.split("/")
            return transposeChordPart(parts[0], semitones) + "/" + transposeChordPart(parts[1], semitones)
        }
        return transposeChordPart(chord, semitones)
    }

    private fun transposeChordPart(part: String, semitones: Int): String {
        if (part.isEmpty()) return part
        
        // Извлекаем ноту. Поддержка H (си)
        var notePart = if (part.length > 1 && (part[1] == '#' || part[1] == 'b')) {
            part.substring(0, 2)
        } else {
            part.substring(0, 1)
        }
        
        val suffix = part.substring(notePart.length)
        
        // Нормализуем H в B для расчетов
        val normalizedNote = if (notePart == "H") "B" else notePart
        
        var index = NOTES_SHARP.indexOf(normalizedNote)
        if (index == -1) index = NOTES_FLAT.indexOf(normalizedNote)
        
        if (index == -1) return part

        var newIndex = (index + semitones) % 12
        if (newIndex < 0) newIndex += 12
        
        val useFlat = semitones < 0 || notePart.contains("b")
        var newNote = if (useFlat && newIndex in listOf(1, 3, 6, 8, 10)) {
            NOTES_FLAT[newIndex]
        } else {
            NOTES_SHARP[newIndex]
        }
        
        // Если на входе было H, то и на выходе при попадании в B возвращаем H
        if (notePart == "H" && newNote == "B") newNote = "H"
        
        return newNote + suffix
    }

    /**
     * Превращает строку с аккордами в скобках в две строки для отображения.
     */
    fun lineToDisplayPair(line: String): Pair<String, String> {
        val chordsLine = StringBuilder()
        val textLine = StringBuilder()
        
        var lastMatchEnd = 0
        
        CHORD_REGEX.findAll(line).forEach { match ->
            val before = line.substring(lastMatchEnd, match.range.first)
            textLine.append(before)
            
            while (chordsLine.length < textLine.length) {
                chordsLine.append(" ")
            }
            
            val chord = match.groupValues[1]
            chordsLine.append(chord)
            
            lastMatchEnd = match.range.last + 1
        }
        
        if (lastMatchEnd < line.length) {
            textLine.append(line.substring(lastMatchEnd))
        }
        
        return if (chordsLine.isEmpty()) {
            "" to line
        } else {
            chordsLine.toString() to textLine.toString()
        }
    }

    fun getAllChords(text: String): List<String> {
        return CHORD_REGEX.findAll(text).map { it.groupValues[1] }.toList()
    }
}
