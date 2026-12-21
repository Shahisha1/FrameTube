package app.frame.video.domain

import app.frame.video.domain.provider.VideoMetadataResult

/**
 * Search results rarely carry the extractor's Shorts flag, so a video also counts
 * as a Short when its known duration is 1 to 60 seconds. Unknown, zero or negative
 * durations (including live streams) never count.
 */
fun VideoMetadataResult.isShortsCandidate(): Boolean =
    isShortFormContent || durationSeconds?.let { it in 1L..60L } == true
