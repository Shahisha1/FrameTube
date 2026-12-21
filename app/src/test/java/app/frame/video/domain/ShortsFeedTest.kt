package app.frame.video.domain

import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsFeedTest {
    private fun video(durationSeconds: Long?, flagged: Boolean = false) = VideoMetadataResult(
        videoId = "dQw4w9WgXcQ",
        title = "t",
        channelId = "c",
        thumbnailUrl = null,
        availability = MetadataAvailability.AVAILABLE,
        durationSeconds = durationSeconds,
        isShortFormContent = flagged
    )

    @Test
    fun flaggedItemIsShortEvenWithoutDuration() = assertTrue(video(null, flagged = true).isShortsCandidate())

    @Test
    fun videosUpToThreeMinutesCanBeShorts() {
        assertTrue(video(45).isShortsCandidate())
        assertTrue(video(60).isShortsCandidate())
        assertTrue(video(180).isShortsCandidate())
    }

    @Test
    fun videosLongerThanThreeMinutesAreNotShortUnlessFlagged() =
        assertFalse(video(181).isShortsCandidate())

    @Test
    fun unknownOrLiveDurationIsNotShort() {
        assertFalse(video(null).isShortsCandidate())
        assertFalse(video(0).isShortsCandidate())
        assertFalse(video(-1).isShortsCandidate())
    }
}
