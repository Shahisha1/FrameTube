package app.frame.video.data.worker

import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionUpdatePolicyTest {
    private fun video(id: String) = VideoMetadataResult(
        videoId = id,
        title = "Video $id",
        channelId = "channel",
        thumbnailUrl = null,
        availability = MetadataAvailability.AVAILABLE
    )

    @Test
    fun firstCheckCreatesQuietBaseline() {
        val result = SubscriptionUpdatePolicy.evaluate(null, listOf(video("a"), video("b")))
        assertTrue(result.isInitialBaseline)
        assertTrue(result.newVideos.isEmpty())
        assertEquals(setOf("a", "b"), result.knownVideoIds)
    }

    @Test
    fun onlyPreviouslyUnseenVideosAreReturned() {
        val result = SubscriptionUpdatePolicy.evaluate(setOf("a", "b"), listOf(video("c"), video("b"), video("a")))
        assertFalse(result.isInitialBaseline)
        assertEquals(listOf("c"), result.newVideos.map { it.videoId })
        assertEquals(setOf("a", "b", "c"), result.knownVideoIds)
    }

    @Test
    fun duplicateIdsAreCollapsedAndRememberingIsBounded() {
        val result = SubscriptionUpdatePolicy.evaluate(emptySet(), (1..60).map { video("id$it") } + video("id60"), 50)
        assertEquals(50, result.knownVideoIds.size)
        assertEquals(50, result.newVideos.size)
    }
}