# Music Player

An Android music player app built with Kotlin, Jetpack Compose, Hilt, ExoPlayer, and WorkManager. It downloads, caches, and plays songs, supports foreground background playback, and prefetches fresh songs automatically in the background.

## Overview

This app loads a song from a remote backend, downloads it into the app's local files directory, caches the latest song metadata, and plays audio through a foreground playback service. When auto-sync is enabled, WorkManager periodically fetches a fresh song in the background so the next app launch can start faster.

## Features

- Load a new song from a remote API
- Download and cache songs locally
- Reuse cached songs when the file already exists
- Play audio in the background through a foreground `Service`
- Expose playback state such as play/pause, position, duration, and errors
- Communicate between `Activity` and `Service` through a Binder
- Prefetch a fresh song periodically with WorkManager
- Use Hilt for dependency injection
- Keep UI, domain, and data concerns separated across modules

## Architecture

The project follows a layered, multi-module structure:

- `:app` - presentation layer, Compose UI, `PlayerActivity`, `PlayerViewModel`, `PlayerService`, app-level DI
- `:app:domain` - use cases, repository contracts, domain model, background sync scheduler contract
- `:app:data` - repository implementations, Retrofit APIs, DataStore cache, download logic, WorkManager scheduler and worker

Presentation triggers domain use cases. Domain depends on interfaces. Data implements those interfaces and hides networking, caching, file IO, and background work details.

## How Playback Works

- `PlayerActivity` launches the UI and binds to `PlayerService`
- `PlayerViewModel` requests a song through `GetNewSongUseCase`
- The downloaded or cached file path is sent to `PlayerService`
- `PlayerService` owns a singleton Media3 `ExoPlayer`
- Playback state is exposed with `StateFlow`
- Compose UI observes state and sends actions like play, pause, seek, and restart

Playback continues in a foreground service so audio can keep running while the app is backgrounded.

## Background Sync with WorkManager

Auto-sync is implemented in the data layer with WorkManager:

- `SongAutoSyncSchedulerImpl` schedules unique periodic work every 15 minutes
- `AutoSyncSongsWorker` calls the domain `GetNewSongUseCase`
- Hilt injects dependencies into the worker through `HiltWorkerFactory`
- The UI only talks to scheduler use cases, not WorkManager directly

## Dependency Injection

Hilt is used across all modules:

- `MusicPlayerApp` is annotated with `@HiltAndroidApp`
- `PlayerActivity` and `PlayerService` are `@AndroidEntryPoint`
- `DataModule` provides Retrofit, Moshi, DataStore, WorkManager, and repository bindings
- `DomainModule` binds use case interfaces to implementations
- `PresentationModule` provides the app-wide `ExoPlayer`

## Tech Stack

- Kotlin
- Android SDK
- Jetpack Compose + Material 3
- ViewModel + StateFlow + Coroutines
- Hilt
- WorkManager
- Foreground Service + Binder
- Media3 ExoPlayer
- Retrofit + Moshi
- DataStore

## Getting Started

### Requirements

- Android Studio with a recent Android SDK
- JDK 17
- An emulator or Android device for running the app

### Build and Run

```bash
./gradlew assembleDebug
./gradlew installDebug
```

### Run Tests

```bash
./gradlew test
./gradlew connectedAndroidTest
```

### Useful Commands

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:data:test
./gradlew :app:domain:test
./gradlew lint
```

## Notes

- The remote base URL is configured in `app/data/src/main/java/me/hrant/data/di/DataModule.kt`
- Downloaded songs are stored under the app's internal files directory
- Cached song metadata is stored with DataStore preferences
