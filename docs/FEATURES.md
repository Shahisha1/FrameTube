# FrameTube viewing controls

## SponsorBlock

SponsorBlock is optional and disabled by default. When enabled, FrameTube requests community-submitted segment timings from the public SponsorBlock API using the current video ID and the categories selected in Settings. It does not send a FrameTube account, library, subscriptions or Takeout data. The API provider receives the video ID and normal network metadata such as the device IP address.

Supported categories are sponsor, self-promotion, interaction reminders, intros, outros, previews, off-topic music and filler. Only segments marked with the API's `skip` action are used. A missing response, malformed entry or network failure does not stop playback. Community submissions can be inaccurate; users can disable any category or turn the feature off.

SponsorBlock is a third-party community service. FrameTube is not affiliated with its maintainers.

## DeArrow titles and Return YouTube Dislike

Both lookups are optional and disabled by default. When enabled for a public YouTube video ID:

- **DeArrow titles** queries `sponsor.ajay.app` with the first four hex characters of the SHA-256 of the video ID and uses a community title when one is available. Original and locked titles are handled as returned by the API.
- **Return YouTube Dislike** queries `returnyoutubedislikeapi.com` with the video ID and shows a community dislike count next to the like control.

Only the video ID is sent to these services. No account, library, subscription or Takeout data is sent; the services receive normal network metadata such as the device IP address. Invalid, Shorts-only or local IDs make no request. The services have a 5 second timeout: server errors, missing entries, deleted entries, negative counts or timeouts hide the affected title or dislike count without interrupting playback. Community numbers may be inaccurate and are not presented as FrameTube's own data.

## Comments and chapters

The watch page requests public comments for the video through the same app metadata layer used for other NewPipe extraction. A summary card shows the first available comment and a sheet can load additional pages. If comments are turned off, unavailable or fail to load, the watch page says so and playback continues normally. Comments are not stored in the local library.

Chapters are parsed locally from timestamp lines in the video description. Tapping a chapter seeks within the current video. Missing or malformed timestamps produce no chapter list.

## Player, gestures and background playback

- The video player supports play/pause, ±10 second seek, a scrubbable progress bar (when duration is known) and a saved playback speed that persists across sessions.
- Dragging horizontally on the video scrubs a seek preview and seeks on release. Dragging vertically on the left half adjusts window brightness; dragging on the right half adjusts media volume.
- Picture-in-picture is available while a video is playing on supported devices.
- Playback is exposed through a Media3 media session service so audio/video can continue outside the watch screen with system media controls. Current title, creator and artwork metadata are refreshed without restarting playback. On Android 13 and newer, notification permission is requested once when the app starts; playback still works if it is denied, but media notifications may not appear.
- If a stream expires, FrameTube refreshes the stream URL at most twice per video while keeping the playback position, then shows the normal retry error.
- When playing outside the watch or Shorts screen, a compact mini-player appears above the bottom navigation with the current title, channel name, progress, play/pause, next and close controls. Closing it stops playback and clears the queue.

## Library and feed

- Recent searches and watch history can be cleared or removed from the Library/History screens. Search suggestions and history remain on-device unless deleted. Subscriptions can be exported as shareable JSON containing each channel ID, title and URL.
- Playlists can be edited locally; any video or Short can be saved to a local playlist or the protected Watch later list. Watch later cannot be renamed or deleted. A playlist can be played in order as a user queue, and the watch page shows up-next controls when a queue has more than one item.
- Home shows public uploads from locally subscribed channels and a locally built "Continue watching" shelf from saved playback positions. Entries with no known duration, no saved position or essentially finished playback are omitted.
- Home topic chips are derived locally from recent watch titles, searches and liked videos with a small deterministic keyword builder; selecting a topic runs a real public video search for that phrase. Not interested feedback is kept locally and excluded from discovery results. No claim is made to reproduce YouTube's private recommendation algorithm.
- The feed quality controls apply locally: hide uploads of 60 seconds or less when duration metadata is available, hide titles containing any comma-separated muted term, and limit how many uploads from one channel appear in the current feed list.

## Shorts and channel pages

- Shorts play from a queue built from real short-form search results, with mute, expandable descriptions, like, save to playlist, share, creator navigation and details actions. Community dislike or comment counts are not fabricated when unavailable.
- Channel pages show banner, avatar, channel name, verification mark when reported, subscriber count when available, a one-line description, local subscribe/unsubscribe, and Home, Videos, Shorts and Playlists tabs with paged results where supported.

## Accessibility

The player gesture surface exposes a screen-reader description of its double-tap, brightness, volume and temporary-speed gestures. Core playback actions remain available through labeled controls and a seek slider. Shorts actions and subscription channel filters expose button roles and action labels; expandable Short descriptions announce whether they will expand or collapse. Standard Compose animations follow Android's system animator-duration scale, including the Remove animations accessibility setting. Video playback itself remains user-controlled and is not animated by the Compose UI layer. TalkBack, large-font, switch-access and contrast behavior still require emulator or physical-device verification.

## Interface reference

FrameTube's mobile navigation uses a compact icon bar; larger windows use a navigation rail with labels. The layout and customization approach is informed by the public Metrolist project, but FrameTube keeps its own app name, red-accent palette, copy, architecture and assets. No Metrolist code or artwork is included.
