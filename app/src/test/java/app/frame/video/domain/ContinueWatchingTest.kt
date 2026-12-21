package app.frame.video.domain

import app.frame.video.data.local.VideoEntity
import app.frame.video.data.local.WatchHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinueWatchingTest {
    private fun video(id: String, duration: Long?) =
        VideoEntity(id = id, title = "Video $id", durationSeconds = duration)

    private fun history(videoId: String, watchedAt: Long, positionSeconds: Long) =
        WatchHistoryEntity(videoId = videoId, watchedAt = watchedAt, positionSeconds = positionSeconds)

    @Test
    fun skipsUnknownDuration() {
        val videos = mapOf("a" to video("a", null), "b" to video("b", 0L))
        val items = continueWatching(
            listOf(history("a", 10L, 30L), history("b", 20L, 30L)),
            videos
        )
        assertTrue(items.isEmpty())
    }

    @Test
    fun skipsFinishedVideos() {
        val videos = mapOf("a" to video("a", 100L), "b" to video("b", 100L))
        val items = continueWatching(
            listOf(history("a", 10L, 95L), history("b", 20L, 99L)),
            videos
        )
        assertTrue(items.isEmpty())
    }

    @Test
    fun onePerVideoNewestFirst() {
        val videos = mapOf("a" to video("a", 100L), "b" to video("b", 100L))
        val items = continueWatching(
            listOf(
                history("b", 1L, 10L),
                history("a", 5L, 20L),
                history("b", 7L, 30L)
            ),
            videos
        )
        assertEquals(listOf("b", "a"), items.map { it.videoId })
        assertEquals(0.3f, items.first().progress, 0.0001f)
    }

    @Test
    fun limitIsApplied() {
        val videos = (1..3).associate { ("v$it") to video("v$it", 100L) }
        val items = continueWatching(
            listOf(history("v1", 1L, 10L), history("v2", 2L, 10L), history("v3", 3L, 10L)),
            videos,
            limit = 2
        )
        assertEquals(listOf("v3", "v2"), items.map { it.videoId })
    }

    @Test
    fun progressIsPositionOverDuration() {
        val items = continueWatching(
            listOf(history("a", 1L, 30L)),
            mapOf("a" to video("a", 120L))
        )
        assertEquals(listOf(ContinueItem("a", 0.25f)), items)
    }
}
