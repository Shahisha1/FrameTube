<h1 align="center">FrameTube</h1>

<p align="center">
  A native Android video app for watching public videos without an account.<br>
  Built with Kotlin, Jetpack Compose, Room and Media3.
</p>

<p align="center">
  <a href="#features">Features</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#build">Build</a> ·
  <a href="#documentation">Documentation</a>
</p>

---

## Features

| | |
|---|---|
| **Watch** | Search videos, channels and playlists. Resume playback, choose supported quality/audio/subtitles, change speed from 0.25× to 2×, double-tap or drag to seek, hold for temporary 2× speed, swipe vertically for brightness/volume, lock controls, use landscape fullscreen with window-state restoration, picture-in-picture and background playback with a mini-player showing title, channel and queue controls. |
| **Details** | Chapters from descriptions, public comments, related videos, playlists and a shared user queue. |
| **Community data** | Optional DeArrow titles and Return YouTube Dislike counts. Both are off by default and never block playback. |
| **SponsorBlock** | Skip community-submitted segments, with a switch for each category. Off by default. |
| **Home and channels** | Pull-to-refresh, discovery categories, subscribed uploads, and channel Home/Videos/Shorts/Playlists tabs with paged results. |
| **Library** | Subscriptions, likes, history, downloads, playlists and a protected Watch later list, all stored on your device. Playlist save and play-all queue. |
| **Subscriptions feed** | Recent uploads from channels you follow, paged per channel with retryable failures, channel filters and subscription export. Home feed filters can hide Shorts, muted words and repeat uploads. |
| **Local personalisation** | Optional on-device ranking from watch history, searches and liked videos. Not interested feedback is stored locally and excluded from recommendations. Inspect/export topics or clear interests and feedback without deleting library history. |
| **Shorts** | Full-screen vertical playback with swipe navigation, mute, expandable descriptions, creator actions and preloading. |
| **Appearance** | Light, dark or system theme, with dynamic color on supported Android versions. |
| **Takeout import** | Bring in your subscriptions and playlists from Google Takeout after a preview. |
| **Downloads** | Save direct video files from sources that allow it. YouTube streams are blocked. |
| **Piped fallback** | Optionally use a Piped instance of your choice when playback fails. |

## Privacy

> [!NOTE]
> There is no sign-in and nothing syncs to a Google account. Optional Home personalisation ranks a generic candidate pool locally; watch history, searches, likes and inferred interests are not uploaded. You can inspect/export the inferred topics or clear them independently of your library. When SponsorBlock, DeArrow or Return YouTube Dislike is on, only the current video ID is sent to its public API. Comments use public NewPipe extraction and are not stored.

## Project references

FrameTube is an independent implementation. These projects informed product decisions and feature research; this does not imply affiliation or that their source code is included.

- [SparkTube](https://github.com/devfahim00/SparkTube) — reference for an anonymous, region-aware discovery experience, a dedicated music destination, and locally stored history and favorites.
- [NewPipe](https://github.com/TeamNewPipe/NewPipe) — NewPipeExtractor integration and reference for account-free public media extraction.
- [Flow](https://github.com/Flow-Tube/Flow) — reference for a modern Compose-based video client and local discovery concepts.
- [StreamTube](https://github.com/shreyas-bangera/streamtube) — reference for familiar playback gestures and touch interaction patterns.

Feature availability and implementation in FrameTube may differ from these projects. See [third-party notices](THIRD_PARTY_NOTICES.md) for dependency licensing.

## Build

You need JDK 17 or newer and Android SDK platform 35.

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

Pull request CI runs unit tests and Android lint, assembles the debug APK, verifies it is non-empty and uploads it as a short-lived artifact.

## Documentation

| Topic | Where |
|---|---|
| Layers and data flow | [Architecture](docs/ARCHITECTURE.md) |
| Viewing controls and feed filters | [Features and settings](docs/FEATURES.md) |
| Download rules and limits | [Offline downloads](docs/OFFLINE_DOWNLOADS.md) |
| CI, signing secrets and tagging | [Releasing](docs/RELEASING.md) |
| Dependency licenses | [Third-party notices](THIRD_PARTY_NOTICES.md) |

---

<sub>FrameTube is independent and is not affiliated with YouTube or Google.</sub>
