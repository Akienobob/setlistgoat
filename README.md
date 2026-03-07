# Band Assistant 🎸

Professional tool for musicians to manage song libraries, create setlists, and use a high-precision metronome for live performances.

![Version](https://img.shields.io/badge/version-1.0.0--MVP-orange)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-blue?logo=kotlin)
![Compose](https://img.shields.io/badge/Compose_Multiplatform-1.7.3-purple)

## 🌟 Key Features

- **Song Library**: Full management of your tracks, including artist info, BPM, and keys.
- **Structure Editor**: Smart section editor (Verse, Chorus, Bridge) with bar counts and time signatures.
- **Setlist Manager**: 
  - Create and reorder setlists with smooth **Drag & Drop**.
  - Automatic total duration calculation based on song structures and tempo.
- **High-Precision Metronome**:
  - **Desktop**: MIDI-based system for perfect timing.
  - **Android**: Low-latency audio using SoundPool.
- **Reporting & Printing**:
  - Generate clean text reports for setlists or individual songs.
  - Save as PDF or print directly for stage use.
- **Data Portability**:
  - Full Backup/Import via JSON.
  - Share setlists or song structures with bandmates.

## 🛠 Tech Stack

- **Backend**: Java 21 (Clean Architecture, direct library injection).
- **UI**: Kotlin Multiplatform / Jetpack Compose.
- **Database**: SQLite (JDBC on Desktop, SQLDroid on Android).
- **Design System**: "Midnight Studio" custom theme (Glassmorphism & Amber highlights).

## 🚀 Getting Started

### Prerequisites
- JDK 21
- Android Studio / IntelliJ IDEA

### Installation
1. Clone the repository:
   ```bash
   git clone https://github.com/your-username/band-assistant.git
   ```
2. Open the project in Android Studio.
3. For Desktop: Run `./gradlew :composeApp:run`
4. For Android: Deploy the `:composeApp` module to your device.

## 📁 Project Structure
- `:backend`: Core business logic and database interactions (Java).
- `:composeApp`: UI and platform-specific implementations (Kotlin Multiplatform).

## 📜 License
This project is private for now. All rights reserved.

---
*Developed with ❤️ for musicians.*
