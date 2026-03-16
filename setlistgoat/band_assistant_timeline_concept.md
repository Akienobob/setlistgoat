
# Band Assistant — Timeline System Concept

## Purpose
Timeline is a generated time model of a song based on its structure. It is used for:
- metronome playback
- countdown before sections
- musician cues
- vocalist cues
- future concert mode

Timeline is NOT stored in the database.
It is generated dynamically from the song structure.

---

# Core Architecture

Song + SongSections
→ SongStructure
→ TimelineBuilder
→ SongTimeline
→ MetronomeEngine
→ SongEvent

Structure changes → timeline rebuild.

Benefits:
- no synchronization problems
- no stale data
- simpler architecture

---

# Musical Time Model

Two time coordinate systems exist.

Domain (musical):
- bar
- beat

Example:
bar 21 beat 3

Engine (real time):
- milliseconds
- seconds

Used only in playback.

---

# Internal Engine Time

The engine uses ticks.

tick = smallest timing unit

Standard MIDI resolution:

ticksPerBeat = 480

Example (4/4):

1 beat = 480 ticks
1 bar = 1920 ticks

Advantages:
- integer math
- no floating‑point drift
- precise playback

---

# Time Signature Model

record TimeSignature(
    int beatsPerBar,
    int beatUnit
)

Examples:
4/4 → (4,4)
7/8 → (7,8)
5/4 → (5,4)

Playback logic only needs beatsPerBar.

---

# BPM Model

BPM = beats per minute

beatDuration = 60 / BPM

Example:

BPM 120 → beat = 0.5 s

barDuration = beatDuration × beatsPerBar

---

# Timeline Model

record SongTimeline(
    long songId,
    int bpm,
    TimeSignature timeSignature,
    int ticksPerBeat,
    List<SongEvent> events,
    Map<Long, List<SongEvent>> eventsByTick
)

eventsByTick allows fast playback lookup.

---

# Event System

sealed interface SongEvent
    permits SectionStartEvent,
            CountdownEvent,
            CueEvent

SectionStartEvent:

record SectionStartEvent(
    long tick,
    SectionType section
)

Example:
tick 0 → Intro
tick 15360 → Verse
tick 30720 → Chorus

---

CountdownEvent:

record CountdownEvent(
    long tick,
    int beatsRemaining,
    SectionType nextSection
)

Example:
bar 21 → 4
bar 22 → 3
bar 23 → 2
bar 24 → 1
bar 25 → Chorus

---

CueEvent:

record CueEvent(
    long tick,
    String message
)

Example:
"Verse starts"

---

# TimelineBuilder

Responsibility: convert SongStructure → SongTimeline.

Pseudo logic:

currentTick = 0

for section in structure:

    add SectionStartEvent(currentTick)

    sectionTicks =
        section.bars
        × beatsPerBar
        × ticksPerBeat

    currentTick += sectionTicks

After creation events must be indexed:

Map<Long, List<SongEvent>> eventsByTick

---

# MetronomeEngine

Engine advances tick by tick.

currentTick++

Event check:

events = eventsByTick.get(currentTick)

If events exist → trigger them.

---

# Beat Detection

if currentTick % ticksPerBeat == 0
    new beat

---

# Bar Detection

ticksPerBar = beatsPerBar × ticksPerBeat

if currentTick % ticksPerBar == 0
    new bar

---

# Example Song

Structure:

Intro 8 bars
Verse 16 bars
Chorus 8 bars

Timeline:

tick 0 → Intro
tick 15360 → Verse
tick 46080 → Chorus

Countdown example:

tick 44160 → 4
tick 44640 → 3
tick 45120 → 2
tick 45600 → 1
tick 46080 → Chorus

---

# Playback Pipeline

SongStructure
→ TimelineBuilder
→ SongTimeline
→ MetronomeEngine
→ SongEvents

UI works in bars/beats.
Engine works in ticks.

---

# Design Principles

- immutable models
- Java records
- sealed interfaces
- no database dependency
- clean architecture
- integer timing

---

# Implementation Task for AI Agent

Implement the Timeline system.

Input:
- Song
- SongStructure
- SongSection list

Output:
- SongTimeline

Requirements:
1. Use tick-based timing (ticksPerBeat = 480).
2. Convert sections to tick positions.
3. Generate events:
   - SectionStartEvent
   - CountdownEvent
   - CueEvent
4. Index events by tick.
5. Ensure the timeline is immutable.
6. Follow project architecture.
7. Timeline must never be persisted in the database.

The system must support:
- metronome
- countdown
- cues
- future concert playback
