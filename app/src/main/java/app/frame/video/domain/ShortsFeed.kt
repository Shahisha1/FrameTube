package app.frame.video.domain

import app.frame.video.domain.provider.VideoMetadataResult

/**
 * Search results rarely carry the extractor's Shorts flag. YouTube Shorts can run
 * up to three minutes, so duration is a useful fallback when the extractor omits it.
 * Unknown, zero or negative durations (including live streams) never count.
 */
fun VideoMetadataResult.isShortsCandidate(): Boolean =
    isShortFormContent || durationSeconds?.let { it in 1L..180L } == true
