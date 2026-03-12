package com.bandassistant.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonIgnoreProperties(ignoreUnknown = true)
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
) {
    public static SongSection create(long songId, SectionType type, String label, int orderIndex) {
        return new SongSection(0, songId, type, label, orderIndex, 8, 4, 4, null, null, null);
    }

    public SongSection withId(long id) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
    }

    public SongSection withSongId(long songId) {
        return new SongSection(id, songId, type, label, orderIndex, measureCount, tsNumerator, tsDenominator, keyOverride, lyrics, notes);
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

    @JsonIgnore
    public String getTypeKey() {
        return type.key();
    }

    @JsonIgnore
    public String getDisplayType() {
        return type.displayName();
    }

    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "@type"
    )
    @JsonSubTypes({
        @JsonSubTypes.Type(value = SectionType.Intro.class, name = "Intro"),
        @JsonSubTypes.Type(value = SectionType.Verse.class, name = "Verse"),
        @JsonSubTypes.Type(value = SectionType.PreChorus.class, name = "PreChorus"),
        @JsonSubTypes.Type(value = SectionType.Chorus.class, name = "Chorus"),
        @JsonSubTypes.Type(value = SectionType.Bridge.class, name = "Bridge"),
        @JsonSubTypes.Type(value = SectionType.Solo.class, name = "Solo"),
        @JsonSubTypes.Type(value = SectionType.Instrumental.class, name = "Instrumental"),
        @JsonSubTypes.Type(value = SectionType.Outro.class, name = "Outro"),
        @JsonSubTypes.Type(value = SectionType.Modulation.class, name = "Modulation"),
        @JsonSubTypes.Type(value = SectionType.Custom.class, name = "Custom")
    })
    public sealed interface SectionType
            permits SectionType.Intro, SectionType.Verse, SectionType.PreChorus,
                    SectionType.Chorus, SectionType.Bridge, SectionType.Solo,
                    SectionType.Instrumental, SectionType.Outro, SectionType.Modulation, SectionType.Custom {

        record Intro()      implements SectionType {}
        record Verse()      implements SectionType {}
        record PreChorus()  implements SectionType {}
        record Chorus()     implements SectionType {}
        record Bridge()     implements SectionType {}
        record Solo()       implements SectionType {}
        record Instrumental() implements SectionType {}
        record Outro()      implements SectionType {}
        record Modulation() implements SectionType {}
        record Custom(String name) implements SectionType {}

        default String displayName() {
            return switch (this) {
                case Intro i      -> "Intro";
                case Verse v      -> "Verse";
                case PreChorus pc -> "Pre-Chorus";
                case Chorus c     -> "Chorus";
                case Bridge b     -> "Bridge";
                case Solo s       -> "Solo";
                case Instrumental i -> "Instrumental";
                case Outro o      -> "Outro";
                case Modulation m -> "Modulation";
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
                case Instrumental i -> "INSTRUMENTAL";
                case Outro o      -> "OUTRO";
                case Modulation m -> "MODULATION";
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
                case "INSTRUMENTAL" -> new Instrumental();
                case "OUTRO"      -> new Outro();
                case "MODULATION" -> new Modulation();
                default -> {
                    if (key != null && key.startsWith("CUSTOM:")) {
                        yield new Custom(key.substring(7));
                    }
                    yield new Verse();
                }
            };
        }
    }
}
