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
| **Watch** | Search videos, channels and playlists. Play streams, resume where you left off, change speed. |
| **SponsorBlock** | Skip community-submitted segments, with a switch for each category. Off by default. |
| **Library** | Subscriptions, likes, history and playlists, all stored on your device. |
| **Subscriptions feed** | Recent uploads from channels you follow, with filters for Shorts, muted words and repeat uploads. |
| **Takeout import** | Bring in your subscriptions and playlists from Google Takeout after a preview. |
| **Downloads** | Save direct video files from sources that allow it. YouTube streams are blocked. |
| **Piped fallback** | Optionally use a Piped instance of your choice when playback fails. |

## Privacy

> [!NOTE]
> There is no sign-in and nothing syncs to a Google account. The feed is a filtered view of public uploads, not a personal recommendation profile. When SponsorBlock is on, only the current video ID is sent to its public API.

## Build

You need JDK 17 or newer and Android SDK platform 35.

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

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
