package com.bandassistant.domain;

public record SongSection(
        long id,
        long songId,
        SectionType type,
        String label,
        int orderIndex,
        Integer measureCount,
        Integer tsNumerator,
        Integer tsDenominator,
        String keyOverride,
        String lyrics,
        String notes
        // TODO: Integer bpmOverride (for future tempo changes within a song)
) {
    public static SongSection create(long songId, SectionType type, String label, int orderIndex) {
        // Default to 4/4 and 8 bars for a new section
        return new SongSection(0, songId, type, label, orderIndex, 8, 4, 4, null, null, null);
    }

    public SongSection withOrderIndex(int orderIndex) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
    }
    
    public SongSection withMusicalData(Integer measureCount, Integer tsNumerator, Integer tsDenominator) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
    }

    public SongSection withKeyOverride(String keyOverride) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
    }

    public SongSection withLyrics(String lyrics) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
    }

    public SongSection withNotes(String notes) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
    }

    @com.fasterxml.jackson.annotation.JsonProperty("typeKey")
    public String getTypeKey() {
        return type.key();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("displayType")
    public String getDisplayType() {
        return type.displayName();
    }

    public sealed interface SectionType
            permits SectionType.Intro, SectionType.Verse, SectionType.PreChorus,
                    SectionType.Chorus, SectionType.Bridge, SectionType.Solo,
                    SectionType.Outro, SectionType.Custom {

        record Intro()      implements SectionType {}
        record Verse()      implements SectionType {}
        record PreChorus()  implements SectionType {}
        record Chorus()     implements SectionType {}
        record Bridge()     implements SectionType {}
        record Solo()       implements SectionType {}
        record Outro()      implements SectionType {}
        record Custom(String name) implements SectionType {}

        default String displayName() {
            return switch (this) {
                case Intro i      -> "Intro";
                case Verse v      -> "Verse";
                case PreChorus pc -> "Pre-Chorus";
                case Chorus c     -> "Chorus";
                case Bridge b     -> "Bridge";
                case Solo s       -> "Solo";
                case Outro o      -> "Outro";
                case Custom c     -> c.name();
            };
        }

        default String key() {
            return switch (this) {
                case Intro i      -> "INTRO";
                case Verse v      -> "VERSE";
                case PreChorus pc -> "PRE_CHORUS";
                case Chorus c     -> "CHORUS";
                case Bridge b     -> "BRIDGE";
                case Solo s       -> "SOLO";
                case Outro o      -> "OUTRO";
                case Custom c     -> "CUSTOM:" + c.name();
            };
        }

        static SectionType fromKey(String key) {
            return switch (key) {
                case "INTRO"      -> new Intro();
                case "VERSE"      -> new Verse();
                case "PRE_CHORUS" -> new PreChorus();
                case "CHORUS"     -> new Chorus();
                case "BRIDGE"     -> new Bridge();
                case "SOLO"       -> new Solo();
                case "OUTRO"      -> new Outro();
                default -> {
                    if (key.startsWith("CUSTOM:")) {
                        yield new Custom(key.substring(7));
                    }
                    throw new IllegalArgumentException("Unknown section type key: " + key);
                }
            };
        }
    }
}
