# Mohit Music

**Mohit Music** (`com.mohityadav.mohitmusic`) is a modular, modern Android music player and streaming application built with **Kotlin**, **Jetpack Compose (Material 3)**, **AndroidX Media3 (ExoPlayer + MediaSession)**, **Room**, **DataStore**, and **NewPipe Extractor**, developed by **Mohityadav**.

---

## Main Features

- **Home Screen**: Continue listening, recently played, recently added, trending music (when available from source), quick access to personal playlists, recent searches, and top search bar.
- **YouTube Integration (`:youtube-connector`)**: Independent module powered by NewPipe Extractor supporting search (videos, channels, playlists), search suggestions, direct YouTube URL metadata extraction, audio quality selection, remote playlist loading, and automatic retry on expired stream URLs. Never bypasses DRM, paywalls, or login restrictions.
- **Independent Music Engine (`:music-engine`)**: Reusable Media3 ExoPlayer + `MediaSessionService` module supporting play, pause, resume, stop, next/previous, seek bar & +/-10s skip, queue management, repeat off/one/all, shuffle, audio focus, headphone-unplug pause (`ACTION_AUDIO_BECOMING_NOISY`), background foreground service playback, media notifications, and lock-screen controls. Supports MP3, M4A, AAC, WAV, FLAC, OGG, and Opus.
- **Full-Screen & Persistent Mini Player**: Responsive Material 3 full-screen player with artwork, favorite toggle, seek bar, playback controls, queue viewer, and a persistent mini-player docked above bottom navigation.
- **Playlists**: Create, rename, delete personal playlists; add, remove, and reorder tracks; play or shuffle entire playlists; inspect remote YouTube playlists separately.
- **Search & History**: Search music/videos/channels/playlists with live suggestions, individual or bulk search history deletion, and toggleable playback history tracking.
- **Library & Local Audio**: Recently played, favorites, saved tracks, local device audio scanner (`MediaStore`), personal playlists, downloads, and playback history.
- **Downloads**: Resumable download manager using Android Storage Access Framework (SAF) / app-scoped storage with progress tracking, pause/resume/cancel, completed & failed views, and file info for legally accessible streams.
- **Local Channel Subscriptions**: Save channels locally, refresh latest public uploads, toggle per-channel or global update notifications (local-only; does not require or imitate official YouTube account subscriptions).
- **Settings**: Light / Dark / System theme, audio quality preference, autoplay & queue restore defaults, background playback toggle, notification toggles, SAF download folder picker, clear cache, clear history, privacy info, open-source licenses, and About Mohit Music.

---

## Architecture & Module Structure

Mohit Music follows a clean, multi-module Android architecture so audio providers, playback engine, persistence, and UI remain decoupled:

```text
Mohit-Music/
├── app/                # Main Android application, Navigation, ViewModels, Screens, DI Container
├── core/               # Domain models (Track, Playlist, PlaybackState, AudioProvider, AppResult)
├── youtube-connector/  # Independent YouTube search & stream extraction via NewPipe Extractor
├── music-engine/       # Independent Media3 ExoPlayer + MediaSessionService + Queue Controller
├── data/               # Room DB, DataStore Settings, LocalAudioScanner, DirectUrlProvider, Downloads
├── ui-components/      # Shared Material 3 Theme, MiniPlayer, FullScreenPlayer, Track Cards & Dialogs
├── gradle/             # Version catalog (libs.versions.toml) and Gradle 8.9 Wrapper
└── .github/workflows/  # CI/CD workflows for build, unit tests, lint, and release
```

---

## Development Requirements

- **Android Studio**: Ladybug (2024.2.1) or newer
- **JDK**: Java 17 (Temurin / OpenJDK 17)
- **Android SDK**: Compile SDK 35, Target SDK 35, Min SDK 26 (Android 8.0 Oreo)
- **Gradle**: 8.9 (bundled via `./gradlew`)
- **Kotlin**: 2.0.21

---

## Opening in Android Studio

1. Extract `Mohit-Music.zip`.
2. Open **Android Studio** -> **File** -> **Open** -> select the extracted `Mohit-Music/` folder.
3. Wait for Gradle Sync to download dependencies (requires internet access for Google Maven, Maven Central, and JitPack).
4. Select a connected Android 8.0+ device or emulator and click **Run (`app`)**.

---

## Building the APK Locally

```bash
# Debug APK
./gradlew :app:assembleDebug

# Run all unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Unsigned Release APK
./gradlew :app:assembleRelease
```

Generated APKs are placed in:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release-unsigned.apk`

---

## Uploading the Project to GitHub

```bash
cd Mohit-Music
git init
git add .
git commit -m "Initial commit: Mohit Music Android App"
git branch -M main
git remote add origin https://github.com/<your-username>/Mohit-Music.git
git push -u origin main
```

---

## GitHub Actions CI/CD

Three workflows are pre-configured in `.github/workflows/`:

1. **`android-build.yml`**: Runs on pushes to `main`/`master`/`develop`, pull requests, and manual dispatch. Builds `:app:assembleDebug` (and `:app:assembleRelease` on push/dispatch) and uploads APKs as artifacts.
2. **`android-test.yml`**: Runs `./gradlew testDebugUnitTest` across all modules and `./gradlew :app:lintDebug`, uploading JUnit and Lint HTML reports.
3. **`android-release.yml`**: Runs on version tags (`v*`, e.g., `v1.0.0`) or manual dispatch. Builds Release APK and/or AAB. If signing secrets are configured, signs the release automatically; otherwise builds clearly labeled unsigned release artifacts.

### Downloading APK Artifacts from GitHub

1. Open your repository on GitHub and click the **Actions** tab.
2. Select the latest completed **Android Build** or **Android Release** workflow run.
3. Scroll down to **Artifacts** and click `mohit-music-debug-apk` (or the release artifact) to download.

### Configuring Release Signing (GitHub Secrets)

Never commit `.jks` keystores or passwords into Git. Instead, add these four repository secrets under **Settings -> Secrets and variables -> Actions**:

| Secret Name | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded release keystore (`base64 -w 0 release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore |
| `KEY_PASSWORD` | Key password |

---

## Adding Another Audio Provider

Because `:music-engine` depends only on `:core` (`Track` and `TrackStreamResolver`), adding a new provider (e.g., SoundCloud, PeerTube, podcast RSS, or a self-hosted media server) requires zero changes to the playback engine:

1. Create a new module or class implementing `com.mohityadav.mohitmusic.core.provider.AudioProvider`.
2. Implement `search(...)`, `resolveStream(...)`, and `supportsUrl(...)`.
3. Register the provider in `MohitMusicContainer` inside `:app`.

---

## Known Limitations

- **YouTube Availability**: Public metadata and stream availability depend on upstream YouTube changes and NewPipe Extractor compatibility. DRM-protected, age-restricted, private, or paid content is not bypassed and will display an error message.
- **Local Subscriptions Only**: Channel subscriptions are stored locally in Room and checked on demand; official YouTube account OAuth sync is not included.
- **Downloads**: Only publicly accessible, non-DRM streams or direct audio URLs can be downloaded. Users are responsible for complying with copyright law and source terms of service.

---

## Legal & License

Mohit Music is developed by **Mohityadav** and distributed under the **GNU General Public License v3.0 (GPL-3.0)** (see `LICENSE`) in compliance with NewPipe Extractor's GPL-3.0 license. Third-party library attributions are listed in `NOTICE`.
