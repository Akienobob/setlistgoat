package com.bandassistant.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SectionTypeTest {

    static Stream<Arguments> keyRoundTripArgs() {
        return Stream.of(
            Arguments.of(new SongSection.SectionType.Intro(),      "INTRO"),
            Arguments.of(new SongSection.SectionType.Verse(),      "VERSE"),
            Arguments.of(new SongSection.SectionType.PreChorus(),  "PRE_CHORUS"),
            Arguments.of(new SongSection.SectionType.Chorus(),     "CHORUS"),
            Arguments.of(new SongSection.SectionType.Bridge(),     "BRIDGE"),
            Arguments.of(new SongSection.SectionType.Solo(),       "SOLO"),
            Arguments.of(new SongSection.SectionType.Instrumental(), "INSTRUMENTAL"),
            Arguments.of(new SongSection.SectionType.Outro(),      "OUTRO"),
            Arguments.of(new SongSection.SectionType.Modulation(),  "MODULATION"),
            Arguments.of(new SongSection.SectionType.Custom("Fill"), "CUSTOM:Fill")
        );
    }

    @ParameterizedTest
    @MethodSource("keyRoundTripArgs")
    void keyRoundTrip(SongSection.SectionType type, String expectedKey) {
        assertEquals(expectedKey, type.key());
        assertEquals(type, SongSection.SectionType.fromKey(expectedKey));
    }

    @Test
    void custom_displayName_returnsCustomName() {
        var custom = new SongSection.SectionType.Custom("Breakdown");
        assertEquals("Breakdown", custom.displayName());
    }

    @Test
    void fromKey_unknown_returnsVerseByDefault() {
        assertInstanceOf(SongSection.SectionType.Verse.class, SongSection.SectionType.fromKey("INVALID"));
    }

    @Test
    void patternMatchingSwitch_isExhaustive() {
        SongSection.SectionType type = new SongSection.SectionType.Chorus();
        String result = switch (type) {
            case SongSection.SectionType.Intro i        -> "intro";
            case SongSection.SectionType.Verse v        -> "verse";
            case SongSection.SectionType.PreChorus pc    -> "pre-chorus";
            case SongSection.SectionType.Chorus c       -> "chorus";
            case SongSection.SectionType.Bridge b       -> "bridge";
            case SongSection.SectionType.Solo s         -> "solo";
            case SongSection.SectionType.Instrumental i2 -> "instrumental";
            case SongSection.SectionType.Outro o        -> "outro";
            case SongSection.SectionType.Modulation m   -> "modulation";
            case SongSection.SectionType.Custom c       -> c.name();
        };
        assertEquals("chorus", result);
    }
}
