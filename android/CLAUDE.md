# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Install on connected device/emulator
./gradlew installDebug

# Run unit tests
./gradlew test

# Run a single unit test class
./gradlew test --tests "me.hrant.musicplayer.ExampleUnitTest"

# Run instrumented (on-device) tests
./gradlew connectedAndroidTest

# Lint
./gradlew lint
```

## Architecture & Stack

This is an early-stage Android app (single module `:app`) with:

- **Kotlin** + **Jetpack Compose** (Material3, BOM `2026.02.01`)
- **AGP 9.1.0**, **Kotlin 2.2.10**, **Gradle 9.3.1**
- `minSdk 29`, `targetSdk 36` (compileSdk 36.1)
- Package: `me.hrant.musicplayer`

Dependencies are managed via **version catalog** at `gradle/libs.versions.toml`.

Entry point is `MainActivity`, which uses `enableEdgeToEdge()` and sets a Compose content tree wrapped in `MusicPlayerTheme` (defined in `ui/theme/`).

The app is currently a scaffold — no music playback logic exists yet. The `ui/theme/` package holds `Color.kt`, `Theme.kt`, and `Type.kt`.
