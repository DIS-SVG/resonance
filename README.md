# Resonance — Free & Open Source Music Player for Android

Resonance is a modern, offline-first, ad-free Android music player built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **AndroidX Media3 (ExoPlayer)**.

No ads, no subscriptions, no trackers, no internet required.

## Features

- **Instant Playback with Bundled Demo Tracks** — Ships with 3 original, royalty-free stereo WAV tracks (`Amber Drift`, `Midnight Cassette`, `Pine Echo`) synthesized in pure Python by [`tools/generate_demo_tracks.py`](tools/generate_demo_tracks.py) with custom cover art, so the app is immediately playable on first launch.
- **Discover Tab (Free Legal Streaming & Previews)** — Browse and search millions of audio items with zero API keys required:
  - **Full Tracks (Audius)** — Free full-length songs from independent creators with genre filters and search.
  - **Live Radio (Radio Browser)** — Tens of thousands of free live radio stations worldwide by genre or country.
  - **30s Previews (iTunes Search)** — Official 30-second previews of commercial songs. *(Full-length copyrighted Spotify/Apple catalogs require paid licensing agreements and cannot be bundled or streamed for free in an open-source app.)*
- **Local Audio Library** — Scans on-device MP3, FLAC, WAV, OGG, M4A, Opus, and AAC files via `MediaStore`, complete with embedded album art, instant search, and sorting (Title, Artist, Album, Duration, Recently Added).
- **Playlists & Favorites** — Create, rename, and delete playlists, add/remove songs, track recently played songs, and maintain a Favorites collection — all persisted locally as clean JSON (`resonance_library.json`).
- **Background Playback & Media Session** — Uses Media3 `MediaSessionService` + `ExoPlayer` for lock-screen/notification controls, audio focus handling, and automatic pause when headphones disconnect.
- **Equalizer & Tone Shaping** — Multi-band equalizer attached to ExoPlayer's audio session with built-in presets (*Flat*, *Warm Analog*, *Bass Boost*, *Vocal*, *Acoustic*, *Late Night*), Bass Boost, Spatial Virtualizer, and playback speed (0.5x–2.0x).
- **Audio Visualizer** — Three real-time modes (*Spectrum Bars*, *Smooth Waveform*, *Vinyl Pulse*). Uses Android's live hardware FFT `Visualizer` when optional `RECORD_AUDIO` permission is granted, and smoothly falls back to a tempo- and EQ-reactive spectrum otherwise.
- **Now Playing Controls** — Full-screen cover art / visualizer toggle, seek bar, shuffle, repeat (Off / All / One), sleep timer (5–60 min), and interactive Up Next queue.
- **Studio Dark & Paper Light Themes** — Warm obsidian dark mode, crisp paper light mode, or follow-system theme with dynamic album-art accent tinting.

## Project Structure

```
resonance/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── res/
│   │   ├── raw/                        # Bundled stereo WAV demo tracks
│   │   ├── drawable/                   # Cover art & adaptive icon vectors
│   │   └── values/
│   └── java/org/openmusic/resonance/
│       ├── data/                       # Models, DemoTrackProvider, MediaStore scanner, JSON repo, prefs
│       ├── playback/                   # Media3 service, controller, EqualizerManager, VisualizerEngine
│       ├── ui/
│       │   ├── theme/                  # Material 3 Studio Dark / Paper Light theme
│       │   ├── components/             # ArtworkView, AudioVisualizer, MiniPlayer, TrackRow, Dialogs
│       │   ├── screens/                # Library, Playlists, Now Playing, Equalizer, Settings
│       │   ├── ResonanceViewModel.kt
│       │   └── ResonanceAppRoot.kt
│       └── util/FormatUtils.kt
├── app/src/test/                       # JVM unit tests
├── tools/generate_demo_tracks.py       # Reproducible pure-Python WAV synthesizer
├── LICENSE                             # Triple-license index (MIT OR Apache-2.0 OR GPL-3.0-only)
├── LICENSE-MIT
├── LICENSE-APACHE
└── LICENSE-GPLv3
```

## Build & Run

### Prerequisites
- JDK 17+ (built and verified with OpenJDK 21)
- Android SDK with API 35 (`compileSdk = 35`, `minSdk = 26`)

### Build Debug APK & Run Tests
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled APK is generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

### Install on a Connected Device or Emulator
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Regenerate Bundled Demo Tracks
```bash
python3 tools/generate_demo_tracks.py
```

## Permissions Explained

| Permission | Purpose | Required? |
|---|---|---|
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` | Scan local music files from device storage | Optional (demo tracks work without it) |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep music playing in the background | Yes |
| `POST_NOTIFICATIONS` | Show lock-screen/notification playback controls (Android 13+) | Optional |
| `RECORD_AUDIO` | Enable live hardware FFT waveform capture via Android `Visualizer` API | Optional (no audio is ever recorded or transmitted) |

## License

Resonance is **triple-licensed**. You may use, distribute, and modify this project under the terms of **any one** of the following licenses, at your option:

- **MIT License** ([`LICENSE-MIT`](LICENSE-MIT))
- **Apache License 2.0** ([`LICENSE-APACHE`](LICENSE-APACHE))
- **GNU GPL v3.0** ([`LICENSE-GPLv3`](LICENSE-GPLv3))

`SPDX-License-Identifier: MIT OR Apache-2.0 OR GPL-3.0-only`
