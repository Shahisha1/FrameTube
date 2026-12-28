package app.frame.video.domain

import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchSortingTest {
    private fun video(id: String, views: Long?, duration: Long?) = VideoMetadataResult(
        videoId = id,
        title = id,
        channelId = null,
        thumbnailUrl = null,
        availability = MetadataAvailability.AVAILABLE,
        durationSeconds = duration,
        viewCount = views
    )

    @Test
    fun relevancePreservesProviderOrder() {
        val videos = listOf(video("first", 10, 60), video("second", 100, 120))
        assertEquals(listOf("first", "second"), sortSearchVideos(videos, VideoSearchSort.RELEVANCE).map { it.videoId })
    }

    @Test
    fun mostViewedAndDurationSortsAreStableAndHandleMissingMetadata() {
        val videos = listOf(
            video("unknown", null, null),
            video("short", 50, 30),
            video("popular", 500, 600)
        )
        assertEquals(listOf("popular", "short", "unknown"), sortSearchVideos(videos, VideoSearchSort.MOST_VIEWED).map { it.videoId })
        assertEquals(listOf("popular", "short", "unknown"), sortSearchVideos(videos, VideoSearchSort.LONGEST).map { it.videoId })
        assertEquals(listOf("short", "popular", "unknown"), sortSearchVideos(videos, VideoSearchSort.SHORTEST).map { it.videoId })
    }
}
