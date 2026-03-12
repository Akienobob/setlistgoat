
# SetListGoat — Project Concept Summary

## Goal
Create a cross‑platform application for musicians to manage songs, song structures, rehearsals and concert setlists.

The project also serves as a Java portfolio project demonstrating:
- modern Java features
- clean architecture
- database layer
- mobile UI
- structured domain modelling

Target platforms:
Android, Desktop
Future: iOS, Web

---

# Technology Stack

Backend / Logic
Java 21

Features used:
records
sealed interfaces
pattern matching
text blocks

UI
Kotlin + Compose Multiplatform

Database
SQLite

Build
Gradle (Kotlin DSL)

IDE
IntelliJ / Android Studio

Recommended plugins:
Kotlin
Compose Multiplatform
Database Tools
SonarQube for IDE

---

# Architecture

Layered architecture

UI (Compose)
↓
ViewModel (StateFlow)
↓
Services (Java)
↓
Repositories (Java)
↓
SQLite

Dependency injection:
constructor injection via ApplicationContext

---

# Main Domain Entities

Tables:

songs
song_sections
song_variants
setlists
setlist_items

Domain models:

Song
SongSection
SongVariant
Setlist
SetlistItem
SectionType

Derived models (not stored):

SongStructure
SongTimeline
SongEvent

---

# Song Structure

Songs consist of ordered sections.

Example:

Intro 8 bars
Verse 16 bars
Chorus 8 bars

Sections stored in:

song_sections

Fields:

type
position
bars
time_signature

Ordering uses step size 10.

Example:

10
20
30

Benefits:
easy insertion
minimal DB updates
drag‑drop friendly

---

# Variant System

Each band member can maintain their own variant.

Architecture:

Song
+
SongVariant
→ merged view

Variants store only overrides:

bpm_override
notes_override
structure overrides

Advantages:
no duplicated song data

---

# Musical Time Model

Two time systems:

Musical time:
bar
beat

Playback time:
seconds / milliseconds

---

# Tick Based Engine

Internal engine uses ticks.

ticksPerBeat = 480

Example 4/4:

1 beat = 480 ticks
1 bar = 1920 ticks

Advantages:

integer math
precise timing
no floating errors
similar to DAW/MIDI engines

UI works with bars/beats.
Engine uses ticks.

---

# Time Signature

TimeSignature(beatsPerBar, beatUnit)

Examples:

4/4
5/4
7/8
9/8

Playback logic only needs beatsPerBar.

---

# BPM

BPM = beats per minute

beatDuration = 60 / BPM

barDuration = beatDuration × beatsPerBar

---

# Timeline System

Timeline is generated from song structure.

Pipeline:

Song + SongSections
→ SongStructure
→ TimelineBuilder
→ SongTimeline
→ MetronomeEngine
→ SongEvents

Timeline is never stored in DB.

---

# SongTimeline Model

Contains:

songId
bpm
timeSignature
ticksPerBeat
events
eventsByTick

eventsByTick enables fast event lookup.

---

# Event Types

SongEvent (sealed)

SectionStartEvent
CountdownEvent
CueEvent

Example:

tick 0 → Intro
tick 15360 → Verse
tick 46080 → Chorus

Countdown:

tick 44160 → 4
tick 44640 → 3
tick 45120 → 2
tick 45600 → 1

---

# TimelineBuilder

Algorithm:

currentTick = 0

for section:

  create SectionStartEvent(currentTick)

  sectionTicks =
    bars × beatsPerBar × ticksPerBeat

  currentTick += sectionTicks

Then index events:

Map<tick, events>

---

# Metronome Engine

currentTick++

Beat detection:

currentTick % ticksPerBeat == 0

Bar detection:

currentTick % ticksPerBar == 0

Event trigger:

eventsByTick.get(currentTick)

---

# MVP Features

song library
song editor
structure editor
setlists
metronome

---

# Future Features

timeline playback
countdown
voice cues
lyrics cues
concert mode
audio analysis
cloud sync

---

# Recommended Development Order

1 domain models
2 SQL schema
3 DatabaseManager
4 JDBC helpers
5 repositories
6 services
7 ApplicationContext
8 ViewModels
9 Song list UI
10 Song editor
11 Structure editor
12 Setlists
13 Metronome
14 Timeline engine

---

# Design Principles

clean architecture
immutable models
modern Java
tick based timing
derived timeline

---

Project codename: SetListGoat
