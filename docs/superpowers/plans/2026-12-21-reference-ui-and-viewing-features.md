# Reference UI pass and viewing features Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make FrameTube look and behave like a polished YouTube client (Home, watch page with mini-player, Channel, Shorts) and add DeArrow, Return YouTube Dislike, chapters, comments, gestures, picture-in-picture and background play, plus playback recovery.

**Architecture:** Keep the single module and manual DI (`AppContainer`). New network clients follow `SponsorBlockClient` (HttpURLConnection + org.json, pure `parse*` function tested on JVM). Screens are rebuilt in Compose from `ui/components/` pieces; no reference source is copied.

**Tech Stack:** Kotlin, Compose + Material 3, Room, DataStore, Media3 1.5.1, NewPipe Extractor 0.27.1, JUnit4.

**Spec:** `docs/superpowers/specs/2026-12-21-reference-ui-and-viewing-features-design.md`

## Global Constraints

- No copied source. Flow is GPL-3.0: ideas only. Stream Tube (MIT): ideas adapted, credited in `THIRD_PARTY_NOTICES.md` (Task 15).
- No fake, placeholder or dummy data anywhere. If real data is missing, leave the element out.
- No rewrite, no Hilt, no multi-module. Smallest code that works.
- Navigation stays Home, Shorts, Subscriptions, Library. Keep FrameTube's name, red accent and own palette.
- Network features that send a video ID to a third party (DeArrow, Return YouTube Dislike) are off by default, like SponsorBlock.
- Do not commit or push unless the user explicitly says so. "Checkpoint" steps below mean "leave changes in the working tree".
- This sandbox has no Android SDK, so Gradle cannot run here. Tests are run locally: `./gradlew testDebugUnitTest`. Visual and playback tasks need a device check.

## Review Focus

- A video ID that is not 11 characters (for example a Shorts or local ID): DeArrow and RYD make no request and return null.
- DeArrow or RYD server down, slow (5 s timeout) or returning HTTP 404/5xx: the original title shows and the dislike count is hidden; playback and feeds are never delayed.
- RYD returns `deleted: true` or a negative count: the dislike count is hidden, never shown as "-1".
- Stream URL expired mid-playback: at most 2 re-resolves per video, then the existing error message; never an endless retry loop.
- Duration missing or 0 on a history item: the Continue watching progress bar is omitted, with no division by zero.
- Very long or right-to-left titles: titles clamp to two lines without pushing the three-dot menu off screen.

---

### Task 1: Stop idle polling in PlaybackSession

**Files:**
- Modify: `app/src/main/java/app/frame/video/core/player/PlaybackSession.kt`

**Interfaces:**
- Produces: no API change; `state` keeps publishing position while playing.

- [ ] **Step 1:** Replace the unconditional `while (isActive) { publish(); delay(400) }` loop with one that publishes every 400 ms only while `player.isPlaying`, and otherwise suspends until `onIsPlayingChanged(true)` (use a `MutableStateFlow<Boolean>` set from the listener and `first { it }` to wait). `publish()` is still called once on every pause/state change by the listener.
- [ ] **Step 2:** Device check: pause a video, confirm the position bar stops moving and the Perfetto/`adb shell dumpsys gfxinfo app.frame.video` frame count stays flat while paused; resume and confirm the bar moves.
- [ ] **Step 3:** Checkpoint (no commit).

### Task 2: Playback recovery

**Files:**
- Create: `app/src/main/java/app/frame/video/domain/playback/PlaybackRecoveryPolicy.kt`
- Test: `app/src/test/java/app/frame/video/domain/playback/PlaybackRecoveryPolicyTest.kt`
- Modify: `app/src/main/java/app/frame/video/core/player/PlaybackSession.kt`

**Interfaces:**
- Produces: `object PlaybackRecoveryPolicy { const val MAX_ATTEMPTS = 2; fun shouldRetry(errorCode: Int, attempt: Int): Boolean }`

- [ ] **Step 1: Write the failing test.** `retriesExpiredStreamOnFirstAttempt`: `shouldRetry(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 0)` is true. `retriesNetworkFailureAndTimeout`: same for `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED` and `ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT` at attempt 1. `stopsAfterMaxAttempts`: `shouldRetry(ERROR_CODE_IO_BAD_HTTP_STATUS, 2)` is false. `doesNotRetryDecoderErrors`: `shouldRetry(ERROR_CODE_DECODER_INIT_FAILED, 0)` is false.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*PlaybackRecoveryPolicyTest'`; expected FAIL (class missing).
- [ ] **Step 3:** Implement the object: retry only for the three IO codes above while `attempt < MAX_ATTEMPTS`.
- [ ] **Step 4:** Run the same command; expected PASS.
- [ ] **Step 5:** In `PlaybackSession.listener.onPlayerError`, track `recoveryAttempts` (reset when a different video starts). When `shouldRetry` is true, remember `player.currentPosition`, call `providers.resolvePlayback(currentVideoId)` in `scope`, and `applyResolved(entry, ready, savedPosition)`; otherwise keep today's error message. Cancellation must propagate.
- [ ] **Step 6:** Device check: start a video, toggle airplane mode for 10 s then back; playback resumes at the same position or shows the error after 2 tries.

### Task 3: Return YouTube Dislike client

**Files:**
- Create: `app/src/main/java/app/frame/video/data/dislike/ReturnYouTubeDislikeClient.kt`
- Test: `app/src/test/java/app/frame/video/data/dislike/ReturnYouTubeDislikeClientTest.kt`

**Interfaces:**
- Produces: `data class DislikeVotes(val likes: Long, val dislikes: Long)`; `class ReturnYouTubeDislikeClient(endpoint: String = "https://returnyoutubedislikeapi.com/votes") { suspend fun getVotes(videoId: String): DislikeVotes?; companion { internal fun parseVotes(json: String): DislikeVotes? } }`

- [ ] **Step 1: Write the failing test.** `parsesLikesAndDislikes`: `parseVotes("""{"id":"dQw4w9WgXcQ","likes":10,"dislikes":2,"rating":4.3,"viewCount":100,"deleted":false}""")` equals `DislikeVotes(10, 2)`. `deletedReturnsNull`: same JSON with `"deleted":true` is null. `negativeDislikesReturnsNull`: `"dislikes":-1` is null. `malformedReturnsNull`: `"not json"` is null.
- [ ] **Step 2:** Run the test class; expected FAIL.
- [ ] **Step 3:** Implement like `SponsorBlockClient`: validate `^[A-Za-z0-9_-]{11}$`, GET `$endpoint?videoId=$videoId`, 5 s timeouts, `User-Agent: FrameTube/1.0`, 404 returns null, other non-2xx throws `IOException`; wrap `parseVotes` in try/catch for `JSONException`.
- [ ] **Step 4:** Run the test class; expected PASS.

### Task 4: DeArrow client (titles)

**Files:**
- Create: `app/src/main/java/app/frame/video/data/dearrow/DeArrowClient.kt`
- Test: `app/src/test/java/app/frame/video/data/dearrow/DeArrowClientTest.kt`

**Interfaces:**
- Produces: `class DeArrowClient(endpoint: String = "https://sponsor.ajay.app/api/branding") { suspend fun getTitle(videoId: String): String?; companion { internal fun pickTitle(json: String, videoId: String): String? } }`

- [ ] **Step 1:** Confirm the request shape against the DeArrow API docs (wiki.sponsor.ajay.app, "DeArrow" API): the request path is `$endpoint/<first 4 hex characters of sha256(videoId)>` and the response is an object keyed by full video ID with `titles: [{title, original, votes, locked}]`. Adjust the test JSON if the docs differ.
- [ ] **Step 2: Write the failing test.** `picksLockedTitleFirst`: titles `[{"title":"A","votes":5,"locked":false,"original":false},{"title":"B","votes":0,"locked":true,"original":false}]` gives `"B"`. `picksHighestVotedWhenNoneLocked`: A(5) and C(2) gives `"A"`. `skipsOriginalAndNegativeVotes`: only `original:true` or `votes:-1` entries gives null. `stripsNoAutoformatMarker`: title `">iPhone"` gives `"iPhone"`. `missingVideoKeyReturnsNull`.
- [ ] **Step 3:** Run the test class; expected FAIL.
- [ ] **Step 4:** Implement `pickTitle` and `getTitle` (same HTTP rules as Task 3; skip invalid IDs; null on any failure).
- [ ] **Step 5:** Run the test class; expected PASS. Thumbnails are out of scope for this plan.

### Task 5: Preferences and Settings toggles

**Files:**
- Modify: `app/src/main/java/app/frame/video/core/datastore/FramePreferences.kt`, `app/src/main/java/app/frame/video/ui/screens/SettingsScreen.kt`, `app/src/main/java/app/frame/video/AppContainer.kt`, `docs/FEATURES.md`

**Interfaces:**
- Produces: `FramePreferences.deArrowEnabled: Flow<Boolean>`, `returnDislikeEnabled: Flow<Boolean>` (both default false); `suspend fun setDeArrow(enabled: Boolean)`, `suspend fun setReturnDislike(enabled: Boolean)`; `AppContainer.deArrow: DeArrowClient`, `AppContainer.returnDislike: ReturnYouTubeDislikeClient` (lazy).

- [ ] **Step 1:** Add the two keys, flows and setters by copying the `sponsorBlockEnabled` pattern.
- [ ] **Step 2:** Add a "Viewing" section to `SettingsScreen` with two switches. Each states what is sent: "Sends the video ID to sponsor.ajay.app" and "Sends the video ID to returnyoutubedislikeapi.com".
- [ ] **Step 3:** Document both in `docs/FEATURES.md` (third-party services, off by default, failures never block playback).
- [ ] **Step 4:** Device check: toggles persist after app restart.

### Task 6: Description and chapters

**Files:**
- Modify: `app/src/main/java/app/frame/video/domain/provider/VideoProvider.kt` (add `val description: String? = null` to `VideoMetadataResult`), `app/src/main/java/app/frame/video/data/remote/newpipe/NewPipeVideoProvider.kt` (map the extractor description)
- Create: `app/src/main/java/app/frame/video/domain/Chapters.kt`
- Test: `app/src/test/java/app/frame/video/domain/ChaptersTest.kt`

**Interfaces:**
- Produces: `data class Chapter(val startSeconds: Long, val title: String)`; `fun parseChapters(description: String?, durationSeconds: Long?): List<Chapter>`

- [ ] **Step 1: Write the failing test.** `parsesTimestampLines`: `"0:00 Intro\n1:30 Setup\n10:05 Demo"` gives three chapters at 0, 90 and 605 seconds. `requiresStartAtZero`: a list starting at `0:30` gives empty. `requiresAtLeastThree`: two lines give empty. `ignoresChaptersPastDuration`: with `durationSeconds = 100`, a `5:00` line is dropped (and then fewer than three leaves empty). `supportsHours`: `1:02:03` is 3723 seconds. `nullDescriptionGivesEmpty`.
- [ ] **Step 2:** Run the test class; expected FAIL.
- [ ] **Step 3:** Implement with a line regex for `^(?:(\d+):)?(\d{1,2}):(\d{2})\s+(.+)$` after trimming and removing a leading `-` or bullet; results sorted and strictly increasing.
- [ ] **Step 4:** Run the test class; expected PASS.
- [ ] **Step 5:** Map the description in `NewPipeVideoProvider` (check the 0.27.1 `StreamInfo`/`StreamInfoItem` description accessor in the library sources before writing this line).

### Task 7: Gesture math and player gestures

**Files:**
- Create: `app/src/main/java/app/frame/video/ui/screens/PlayerGestures.kt`
- Test: `app/src/test/java/app/frame/video/ui/screens/PlayerGesturesTest.kt`
- Modify: `app/src/main/java/app/frame/video/ui/screens/PlayerScreen.kt`

**Interfaces:**
- Produces: `fun adjustLevel(current: Float, dragDeltaPx: Float, heightPx: Float): Float` (clamped 0..1; dragging up raises); `fun seekTarget(positionMs: Long, dragDeltaPx: Float, widthPx: Float, durationMs: Long): Long` (full-width drag = 90 s, clamped to 0..duration)

- [ ] **Step 1: Write the failing test.** `dragUpRaisesLevel`: `adjustLevel(0.5f, -100f, 1000f)` is 0.6f. `levelClampsAtBounds`: results stay within 0..1. `fullWidthDragSeeksNinetySeconds`: `seekTarget(0, 1000f, 1000f, 600_000)` is 90_000. `seekClampsToDuration`.
- [ ] **Step 2:** Run the test class; expected FAIL.
- [ ] **Step 3:** Implement both functions.
- [ ] **Step 4:** Run the test class; expected PASS.
- [ ] **Step 5:** In `PlayerScreen`, add `pointerInput` drag handling over the video area: left-half vertical drag sets window brightness, right-half vertical drag sets `AudioManager` stream volume, horizontal drag seeks via `session.seekTo` on release. Gestures are disabled when the control overlay is hidden mid-load.
- [ ] **Step 6:** Device check each gesture.

### Task 8: Picture-in-picture

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`, `app/src/main/java/app/frame/video/MainActivity.kt`

- [ ] **Step 1:** Add `android:supportsPictureInPicture="true"` and `android:configChanges="screenSize|smallestScreenSize|screenLayout|orientation"` to `MainActivity`.
- [ ] **Step 2:** Override `onUserLeaveHint` to call `enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())` only when `container.playbackSession.state.value.isPlaying` and the current route is the player.
- [ ] **Step 3:** Hide app chrome (top bar, bottom bar, controls) while `isInPictureInPictureMode`.
- [ ] **Step 4:** Device check: play, press home, video floats; tap to return.

### Task 9: Background playback service

**Files:**
- Create: `app/src/main/java/app/frame/video/core/player/PlaybackService.kt`
- Modify: `app/build.gradle.kts` (add `androidx.media3:media3-session:1.5.1`), `app/src/main/AndroidManifest.xml`, `app/src/main/java/app/frame/video/AppContainer.kt`

**Interfaces:**
- Consumes: `AppContainer.playbackSession.player`.
- Produces: `class PlaybackService : MediaSessionService` that wraps the existing app-scoped `ExoPlayer` in a `MediaSession`; it never creates or releases a player.

- [ ] **Step 1:** Add the dependency and declare the service with `android:foregroundServiceType="mediaPlayback"` and permissions `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`.
- [ ] **Step 2:** Implement `onCreate` building `MediaSession.Builder(this, container.playbackSession.player)` and `onGetSession` returning it; `onDestroy` releases only the session. Start the service from `PlaybackSession.applyResolved`.
- [ ] **Step 3:** Request `POST_NOTIFICATIONS` once from `MainActivity` on Android 13+.
- [ ] **Step 4:** Device check: play, lock the screen, audio continues with a notification showing play/pause; swiping the notification away stops playback.

### Task 10: Comments

**Files:**
- Create: `app/src/main/java/app/frame/video/domain/provider/CommentProvider.kt`, `app/src/main/java/app/frame/video/data/remote/newpipe/NewPipeCommentProvider.kt`
- Test: `app/src/test/java/app/frame/video/data/remote/newpipe/NewPipeCommentMappingTest.kt`
- Modify: `app/src/main/java/app/frame/video/AppContainer.kt`

**Interfaces:**
- Produces: `data class VideoComment(val author: String, val avatarUrl: String?, val text: String, val likeCount: Long?, val publishedText: String?)`; `data class CommentPage(val comments: List<VideoComment>, val totalCount: Long?, val nextPage: Any?)`; `interface CommentProvider { suspend fun getComments(videoId: String, page: Any? = null): CommentPage }`

- [ ] **Step 1:** Check the 0.27.1 `CommentsInfo` API in the library sources and write a mapping function `mapComment(...)` that takes plain values, so it is JVM-testable without the extractor.
- [ ] **Step 2: Write the failing test.** `mapsBlankAuthorToUnknown`, `trimsText`, `nullLikeCountStaysNull`.
- [ ] **Step 3:** Run the test class; expected FAIL, implement, run again; expected PASS.
- [ ] **Step 4:** Implement `NewPipeCommentProvider` on top of the mapping, failing with a clear message when comments are disabled; register it in `AppContainer`.

### Task 11: Watch page layout and viewing-feature wiring

**Files:**
- Create: `app/src/main/java/app/frame/video/ui/components/WatchHeader.kt` (title, meta line with expandable description, channel row, action pills), `app/src/main/java/app/frame/video/ui/components/CommentsSummary.kt`, `app/src/main/java/app/frame/video/ui/components/ChapterList.kt`
- Modify: `app/src/main/java/app/frame/video/ui/screens/PlayerScreen.kt`, `app/src/main/java/app/frame/video/ui/viewmodel/ViewModels.kt`

**Interfaces:**
- Consumes: `DeArrowClient.getTitle`, `ReturnYouTubeDislikeClient.getVotes`, `parseChapters`, `CommentProvider.getComments`, preferences from Task 5.

- [ ] **Step 1:** Layout, top to bottom as in the references: player; title (2 lines, "…more" expands the description); channel row with avatar, name, verified tick, subscriber count and a Subscribe button; action pills row (like and dislike in one capsule, Save to playlist, Share, Download); a Comments card showing the total and the first comment; chapter list when `parseChapters` returns items (tap seeks); related videos list.
- [ ] **Step 2:** Wire DeArrow: when enabled, replace the title with `getTitle(videoId)` once it arrives; on null keep the original. In-memory cache per video ID in the ViewModel.
- [ ] **Step 3:** Wire RYD: when enabled and `getVotes` returns non-null, show the dislike count in the capsule; otherwise show the dislike button with no number.
- [ ] **Step 4:** Comments card opens a bottom sheet with a lazily paged list; empty or disabled state shows a friendly message and no error text.
- [ ] **Step 5:** Device check on a normal video, a video with chapters, a video with comments off, and with airplane mode on.

### Task 12: Mini-player

**Files:**
- Create: `app/src/main/java/app/frame/video/ui/components/MiniPlayer.kt`
- Modify: `app/src/main/java/app/frame/video/ui/FrameApp.kt`

**Interfaces:**
- Consumes: `PlaybackSession.state` (`currentVideoId`, `currentTitle`, `isPlaying`, `positionMs`, `durationMs`), `togglePlayback()`, `clearQueue()`.

- [ ] **Step 1:** Add a bar above the bottom navigation, visible when `currentVideoId != null` and the current route is not the player or Shorts: thumbnail, two-line title, play/pause, close, and a thin progress line. Tapping the bar opens `Routes.player(currentVideoId)`. Close pauses and clears the queue.
- [ ] **Step 2:** Device check: start a video, press back, mini-player appears and keeps playing; close stops audio.

### Task 13: Home layout

**Files:**
- Create: `app/src/main/java/app/frame/video/ui/components/ContinueWatchingShelf.kt`, `app/src/main/java/app/frame/video/domain/ContinueWatching.kt`
- Test: `app/src/test/java/app/frame/video/domain/ContinueWatchingTest.kt`
- Modify: `app/src/main/java/app/frame/video/ui/screens/HomeScreen.kt`

**Interfaces:**
- Produces: `data class ContinueItem(val videoId: String, val progress: Float)`; `fun continueWatching(history: List<WatchHistoryEntity>, videos: Map<String, VideoEntity>, limit: Int = 10): List<ContinueItem>` — newest first, one per video, skipping items with unknown or zero duration and items at 95% or more.

- [ ] **Step 1: Write the failing test.** `skipsUnknownDuration` (null and 0), `skipsFinishedVideos` (progress 0.95 and above), `onePerVideoNewestFirst`, `limitIsApplied`, `progressIsPositionOverDuration` (position 30, duration 120 gives 0.25f).
- [ ] **Step 2:** Run the test class; expected FAIL, implement, run again; expected PASS.
- [ ] **Step 3:** Rebuild `HomeScreen`: a chip row ("All" plus the personalised topic queries from `HomeRecommendationEngine.buildQueries`; a chip filters the feed to that query), full-width video cards (16:9 thumbnail with duration badge, channel avatar, two-line title, channel · views · age, three-dot menu), and a Continue watching shelf above the feed built from `continueWatching`. The shelf is hidden when empty. Loading skeletons and an error state with a Retry button stay.
- [ ] **Step 4:** Device check: new install with no history shows no shelf and no fake items.

### Task 14: Channel layout

**Files:**
- Modify: `app/src/main/java/app/frame/video/ui/screens/ChannelDetailScreen.kt`

- [ ] **Step 1:** Rebuild to match the reference: banner (omit when `bannerUrl` is null), large avatar, name with verified tick, subscriber count, one-line description teaser, full-width Subscribe button, then tabs Home, Videos and Shorts. Show a tab only when `ChannelPageData` has content for it (`shorts` empty hides Shorts). No Live or Albums tabs until the provider supplies them.
- [ ] **Step 2:** Device check with a channel that has Shorts and one that does not.

### Task 15: Shorts action rail and credits

**Files:**
- Modify: `app/src/main/java/app/frame/video/ui/screens/ShortsScreen.kt`, `THIRD_PARTY_NOTICES.md`

- [ ] **Step 1:** Align the Shorts layout with the reference: vertical action rail on the right (like, comments if supported, save, share, more), channel avatar and name over a two-line caption at the bottom left, view count and age under it, thin progress line above the navigation bar. Only controls backed by real actions are shown.
- [ ] **Step 2:** Add Stream Tube Desktop (MIT) to `THIRD_PARTY_NOTICES.md` with its license text and the note that ideas for DeArrow and Return YouTube Dislike integration were adapted; note Flow was used as a visual and product reference only.
- [ ] **Step 3:** Device check Shorts with the mini-player hidden and nav bar visible.
