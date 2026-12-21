# Reference UI pass and viewing features

## Intent
FrameTube should look and feel like a polished YouTube client, like Flow and Stream Tube, while staying account-free and ad-free. The user wants a YouTube clone with SponsorBlock and no ads.

## Goals
1. Rebuild Home, watch page with mini-player, Shorts and Channel to match the layout and behaviour of the two reference projects' screenshots, in FrameTube's own Compose code.
2. Add viewing features: DeArrow, Return YouTube Dislike, comments, chapters, picture-in-picture, background play, gestures. Include playback recovery (re-resolve expired streams, retry via Piped) and stop the idle 400 ms polling in `PlaybackSession`.

## Non-goals
Music hub, Google sign-in or sync, casting, Discord, TV mode, learning recommendations (a later milestone).

## Anti-goals
- No copied source. Flow is GPL-3.0: ideas only. Stream Tube is MIT: ideas may be adapted, credited in `THIRD_PARTY_NOTICES.md`.
- No fake data, placeholder screens or dummy content.
- No rewrite, no Hilt, no multi-module. Keep FrameTube's name, red accent, and Home/Shorts/Subscriptions/Library navigation.

## Constraints
Kotlin, Compose + Material 3, Room, Media3, NewPipe Extractor. Smallest code that works. Run Gradle tests/builds; check visual and playback work on a device. Do not commit unless explicitly authorized. Ad-free comes from direct stream playback, so no ad blocker is built.

## Approaches
1. **Rebuild screens in FrameTube's own code, guided by reference screenshots (chosen).** Safe on licensing, fits the existing architecture, incremental.
2. Port Stream Tube's Android code (MIT). Faster, but its architecture and Google-account assumptions don't match FrameTube and would need heavy edits.
3. Fork Flow. Rejected: GPL-3.0 and far larger than FrameTube.

## Left to the builder
Exact layouts per screen (taken from the reference screenshots), which providers supply DeArrow and Return YouTube Dislike data, how settings for each feature are exposed, test coverage.
