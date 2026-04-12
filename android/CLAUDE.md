# CLAUDE.md

This file gives repository-specific guidance for code agents working in this project.

## Project Overview

This is a multi-module Android music player built with Kotlin, Jetpack Compose, Hilt, WorkManager, Retrofit, Moshi, DataStore, and Media3 ExoPlayer.

Modules:

| Module | Package | Role |
|---|---|---|
| `:app` | `me.hrant.musicplayer` | Android app, Compose UI, foreground playback service, app DI |
| `:app:data` | `me.hrant.data` | Networking, file download, local song cache, auto-sync scheduler |
| `:app:domain` | `me.hrant.domain` | Domain models, repository contracts, use cases, scheduler abstraction |

Current toolchain from Gradle config:

- AGP `9.1.0`
- Kotlin `2.3.20`
- Java/Kotlin target `17`
- Compose BOM `2026.03.01`
- `minSdk 29`, `targetSdk 36`, `compileSdk 36.1`
- KSP is used; there is no KAPT

## Build & Test

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew installDebug
./gradlew test
./gradlew connectedAndroidTest
./gradlew lint

# Focused module runs
./gradlew :app:testDebugUnitTest
./gradlew :app:data:test
./gradlew :app:domain:test
```

## App Flow

- `PlayerActivity` is the launcher activity.
- On startup it requests notification permission on Android 13+.
- `PlayerViewModel` loads the current song through `GetNewSongUseCase`.
- Successful loads return a file path under `applicationContext.filesDir`.
- `PlayerService` runs as a foreground media playback service and owns the singleton `ExoPlayer`.
- Compose UI binds to the service and renders playback state from `playerState`.
- The UI also exposes an auto-sync toggle backed by WorkManager.

## Data Flow

- `MusicApiService.getNewSong()` fetches song metadata from `GET /songs/new`.
- `FileApi.downloadFile(@Url ...)` streams the actual audio file.
- `MusicRepositoryImpl` first checks the local cache and previously-downloaded file unless `force = true`.
- `DownloadRepositoryImpl` saves audio as `song_<id>.mp3` in the app files directory and reports progress.
- `LocalSongCacheImpl` stores the last song metadata in DataStore preferences.

Base API URL is defined in `DataModule`:

- `https://music-player-6odl.onrender.com/`

## Auto Sync

- `SongAutoSyncSchedulerImpl` schedules unique periodic work every 15 minutes with network-required constraints.
- `AutoSyncSongsWorker` calls `GetNewSongUseCase(force = true, filesDirPath = applicationContext.filesDir.path)`.
- Auto-sync state in the UI is derived from whether the unique periodic work is currently enqueued or running.

## Dependency Injection

Hilt is wired across all modules:

- `MusicPlayerApp` is `@HiltAndroidApp` and provides WorkManager configuration through `HiltWorkerFactory`.
- `PlayerActivity` and `PlayerService` are `@AndroidEntryPoint`.
- `PresentationModule` provides the singleton `ExoPlayer`.
- `DataModule` binds repositories, cache, and scheduler, and provides Retrofit, Moshi, WorkManager, and DataStore.
- `DomainModule` binds use case interfaces to implementations.

Important boundary rule:

- Keep abstractions in `:app:domain`.
- `:app` should depend on use cases and domain contracts, not concrete data implementations.

## Testing

Current tests are JUnit 4 based.

- `:app` tests `PlayerViewModel`
- `:app:data` tests `DownloadRepositoryImpl` with `MockWebServer`
- `:app:domain` tests `GetNewSongUseCaseImpl`

Useful libraries already present:

- `kotlinx-coroutines-test`
- `MockK`
- `MockWebServer`
- AndroidX test + Espresso + Compose UI test dependencies

When changing behavior:

- Add JVM tests for use cases, repositories, and view-model state transitions first.
- Use instrumentation tests only for Android framework, WorkManager, or Compose/device behavior.

## Code Conventions

- Kotlin official style is enabled in `gradle.properties`.
- Use 4-space indentation.
- Keep package names lowercase and types in `PascalCase`.
- Follow the current naming scheme: `*UseCase`, `*Repository`, `*RepositoryImpl`, `*Module`, `*Worker`, `*ViewModel`.
- Keep UI code in `app/src/main/java/.../ui`, DI code in `.../di`, and remote/local implementations in `:app:data`.

## Notes For Future Docs

If you later write or update `README.md`, describe the project as:

- a Compose-based Android music player,
- downloading the latest song from a backend,
- caching the last successful song locally,
- playing audio through a foreground Media3 service,
- and optionally refreshing songs in the background with WorkManager.
