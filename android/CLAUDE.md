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

Multi-module Android project with three Gradle modules:

| Module | Type | Package | Role |
|---|---|---|---|
| `:app` | Android application | `me.hrant.musicplayer` | UI, Compose screens, entry point |
| `:app:domain` | Pure Kotlin JVM library | `me.hrant.domain` | Business logic, use cases (no Android deps) |
| `:app:data` | Android library | `me.hrant.data` | Data sources, Retrofit networking |

- **Kotlin** + **Jetpack Compose** (Material3, BOM `2026.02.01`)
- **AGP 9.1.0**, **Kotlin 2.2.10**, **Gradle 9.3.1**, **Java 17**
- `minSdk 29`, `targetSdk 36` (compileSdk 36.1)
- **KSP 2.3.6** for annotation processing (no KAPT)

Dependencies are managed via **version catalog** at `gradle/libs.versions.toml`.

## Dependency Injection

Hilt 2.59.2 is wired across all three modules:

| Module | Hilt setup |
|---|---|
| `:app` | `@HiltAndroidApp` on `MusicPlayerApp`, `@AndroidEntryPoint` on `MainActivity` |
| `:app:data` | `hilt-android` + `hilt-android-compiler` via KSP; `DataModule` in `me.hrant.data.di` |
| `:app:domain` | `dagger` + `hilt-core` + `dagger-compiler` via KSP (no Android deps); `DomainModule` in `me.hrant.domain.di` |

**`DataModule`** (`abstract class` + `companion object`) — `@Binds` for repository interfaces go in the abstract class body; `@Provides` for `Moshi`, `Retrofit`, and API services go in the `companion object`.

**`DomainModule`** (`abstract class`) — `@Binds` for use case interfaces go here.

Hilt `@Module` classes must be `public` — they cannot be `internal` because Hilt's generated component in `:app` references them directly across module boundaries.

## Networking

`:app:data` has Retrofit 3.0.0 + Moshi 1.15.2 (`moshi-kotlin` with `KotlinJsonAdapterFactory`) + `converter-moshi`. `Moshi` and `Retrofit` instances are provided by `DataModule` with base URL `https://music-player-6odl.onrender.com/`. No API services are defined yet.
