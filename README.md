# Music Player

Music Player is a small full-stack project with two parts:

- an Android client built with Kotlin, Jetpack Compose, Hilt, Media3 ExoPlayer, and WorkManager
- a lightweight Flask backend that returns song metadata for the client to download and play

The Android app can fetch a song from the backend, download and cache it locally, and play it through a foreground playback service. It can also prefetch a fresh song in the background so the next launch feels faster.

## Overview

The mobile app requests song metadata from the backend endpoint `GET /songs/new`. The response includes a song id, title, artist, and a direct audio URL. The app then downloads that file into internal storage, remembers the latest song in DataStore, and reuses cached files when possible.

The backend is intentionally simple: it serves a small in-memory list of songs and returns a random one on each request. It also exposes a health endpoint and includes a `render.yaml` deployment config.

## Features

- Load a new song from a remote API
- Download and cache songs locally
- Reuse cached songs when the file already exists
- Play audio in the background through a foreground Android `Service`
- Expose playback state such as play/pause, current position, duration, and errors
- Communicate between `Activity` and `Service` through a Binder
- Prefetch a fresh song periodically with WorkManager
- Use Hilt for dependency injection
- Separate presentation, domain, and data responsibilities across modules
- Serve song metadata from a Flask backend

## Architecture

### Android app

The Android app is split into three Gradle modules:

- `android/app` - Compose UI, `PlayerActivity`, `PlayerViewModel`, `PlayerService`, presentation DI
- `android/app/domain` - use cases, repository contracts, domain model, auto-sync scheduler contract
- `android/app/data` - repository implementations, Retrofit APIs, DataStore cache, file download logic, WorkManager worker and scheduler

### Backend

The backend lives in `backend/` and currently contains:

- `app.py` - Flask app and HTTP endpoints
- `requirements.txt` - Python dependencies
- `render.yaml` - Render deployment config

The backend returns song metadata only. Audio files are currently external MP3 URLs referenced by the JSON response.

## How Playback Works

- `PlayerActivity` starts the UI and binds to `PlayerService`
- `PlayerViewModel` loads a song through `GetNewSongUseCase`
- `MusicRepositoryImpl` checks the local cache first unless the request is forced
- `DownloadRepositoryImpl` stores audio files under the app's internal files directory
- `PlayerService` owns the singleton `ExoPlayer`
- The service exposes playback state with `StateFlow`
- The Compose UI observes that state and sends playback actions back to the service

Playback runs in a foreground service so audio can continue while the app is backgrounded.

## Background Sync with WorkManager

The Android app supports periodic background refresh:

- `SongAutoSyncSchedulerImpl` schedules unique periodic work every 15 minutes
- `AutoSyncSongsWorker` calls `GetNewSongUseCase(force = true, ...)`
- Hilt integrates with WorkManager through `HiltWorkerFactory`
- The domain layer exposes only scheduler-facing use cases, while WorkManager details stay in the data layer

## Backend API

Current Flask endpoints:

- `GET /` - health check, returns a simple JSON status payload
- `GET /songs/new` - returns a random song object

Example response:

```json
{
  "id": "5",
  "title": "Afterglow",
  "artist": "North Signal",
  "url": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3"
}
```

## Tech Stack

### Android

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

### Backend

- Python
- Flask
- Gunicorn
- Render

## Project Structure

```text
music_player/
  android/
    app/
    gradle/
    CLAUDE.md
  backend/
    app.py
    requirements.txt
    render.yaml
  README.md
```

## Getting Started

### Android app

Requirements:

- Android Studio
- JDK 17
- an emulator or Android device

Build and install:

```bash
cd android
./gradlew assembleDebug
./gradlew installDebug
```

Run tests:

```bash
cd android
./gradlew test
./gradlew connectedAndroidTest
```

### Backend

Requirements:

- Python 3

Install and run locally:

```bash
cd backend
pip install -r requirements.txt
python app.py
```

The Flask app runs on `http://localhost:5000` by default.

## Notes

- The Android app base URL is configured in `android/app/data/src/main/java/me/hrant/data/di/DataModule.kt`
- The backend currently uses an in-memory song list for simplicity
- Downloaded songs are stored in the Android app's internal files directory
- Cached song metadata is stored with DataStore preferences
