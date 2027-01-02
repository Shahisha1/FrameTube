package app.frame.video.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlaybackQueueTest {
    private fun item(id: String) = PlaybackQueueEntry(id, "Video $id")

    @Test
    fun removesDuplicateIdsAndKeepsTheRequestedCurrentItem() {
        val queue = PlaybackQueue()
        val state = queue.replace(
            listOf(item("a"), item("b"), item("a"), item("c")),
            startIndex = 1,
            mode = PlaybackQueueMode.SHORTS
        )
        assertEquals(listOf("a", "b", "c"), state.entries.map { it.videoId })
        assertEquals("b", state.current?.videoId)
        assertEquals(PlaybackQueueMode.SHORTS, state.mode)
    }

    @Test
    fun queuePreservesChannelMetadataForMiniPlayer() {
        val queue = PlaybackQueue()
        queue.replace(
            listOf(PlaybackQueueEntry("video-1", "A video", "https://example.com/thumb.jpg", "A channel")),
            mode = PlaybackQueueMode.SINGLE
        )
        assertEquals("A channel", queue.snapshot().current?.channelName)
        assertEquals("https://example.com/thumb.jpg", queue.snapshot().current?.thumbnailUrl)
    }

    @Test
    fun nextAndPreviousMoveWithinBounds() {
        val queue = PlaybackQueue()
        queue.replace(listOf(item("a"), item("b"), item("c")), 0, PlaybackQueueMode.USER)
        assertNull(queue.previous())
        assertEquals("b", queue.next()?.videoId)
        assertEquals("a", queue.previous()?.videoId)
        assertEquals("b", queue.next()?.videoId)
        assertEquals("c", queue.next()?.videoId)
        assertNull(queue.next())
    }

    @Test
    fun appendDoesNotAddExistingIdsAndPromotesSingleQueueToUserQueue() {
        val queue = PlaybackQueue()
        queue.replace(listOf(item("a")), mode = PlaybackQueueMode.SINGLE)
        val state = queue.append(listOf(item("a"), item("b"), item("c")))
        assertEquals(listOf("a", "b", "c"), state.entries.map { it.videoId })
        assertEquals(PlaybackQueueMode.USER, state.mode)
        assertEquals("a", state.current?.videoId)
    }

    @Test
    fun shuffleUpcomingKeepsPlayedItemsAndCurrentItemInPlace() {
        val queue = PlaybackQueue()
        queue.replace(
            listOf(item("a"), item("b"), item("c"), item("d"), item("e")),
            startIndex = 2,
            mode = PlaybackQueueMode.USER
        )

        val shuffled = queue.shuffleUpcoming(Random(42))

        assertEquals(listOf("a", "b", "c"), shuffled.entries.take(3).map { it.videoId })
        assertEquals("c", shuffled.current?.videoId)
        assertEquals(setOf("d", "e"), shuffled.entries.drop(3).map { it.videoId }.toSet())
    }

    @Test
    fun removeAndReorderKeepCurrentItemIdentity() {
        val queue = PlaybackQueue()
        queue.replace(listOf(item("a"), item("b"), item("c")), 1, PlaybackQueueMode.USER)
        queue.move(1, 2)
        assertEquals("b", queue.snapshot().current?.videoId)
        queue.removeAt(2)
        assertEquals("c", queue.snapshot().current?.videoId)
        assertFalse(queue.snapshot().hasNext)
    }
}


class PlaybackCompletionPolicyTest {
    @Test
    fun autoplayQueueRespectsTheSavedPreference() {
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.AUTOPLAY, true))
        assertFalse(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.AUTOPLAY, false))
    }

    @Test
    fun userPlaylistsAndShortsContinueIndependentlyOfAutoplayPreference() {
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.USER, false))
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.SHORTS, false))
        assertFalse(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.SINGLE, true))
    }

    @Test
    fun repeatModesOverrideAutoplayOnlyWhereExpected() {
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.AUTOPLAY, false, PlaybackRepeatMode.ALL))
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.USER, false, PlaybackRepeatMode.ALL))
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.SINGLE, false, PlaybackRepeatMode.ONE))
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.SHORTS, false, PlaybackRepeatMode.ONE))
        assertFalse(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.AUTOPLAY, false, PlaybackRepeatMode.OFF))
    }

    @Test
    fun repeatOneRepeatsRegularPlaybackButNeverRepeatsShorts() {
        assertTrue(PlaybackCompletionPolicy.shouldRepeatCurrent(PlaybackQueueMode.SINGLE, PlaybackRepeatMode.ONE))
        assertTrue(PlaybackCompletionPolicy.shouldRepeatCurrent(PlaybackQueueMode.USER, PlaybackRepeatMode.ONE))
        assertFalse(PlaybackCompletionPolicy.shouldRepeatCurrent(PlaybackQueueMode.SHORTS, PlaybackRepeatMode.ONE))
        assertTrue(PlaybackCompletionPolicy.shouldAdvance(PlaybackQueueMode.SHORTS, false, PlaybackRepeatMode.ONE))
    }

    @Test
    fun repeatQueueWrapsOnlyUserAndAutoplayQueues() {
        assertTrue(PlaybackCompletionPolicy.shouldRepeatQueue(PlaybackQueueMode.USER, PlaybackRepeatMode.ALL))
        assertTrue(PlaybackCompletionPolicy.shouldRepeatQueue(PlaybackQueueMode.AUTOPLAY, PlaybackRepeatMode.ALL))
        assertFalse(PlaybackCompletionPolicy.shouldRepeatQueue(PlaybackQueueMode.SHORTS, PlaybackRepeatMode.ALL))
        assertFalse(PlaybackCompletionPolicy.shouldRepeatQueue(PlaybackQueueMode.SINGLE, PlaybackRepeatMode.ALL))
    }

    @Test fun insertAfterCurrentKeepsCurrentAndMovesExistingItems() {
        val queue = PlaybackQueue()
        fun entry(id: String) = PlaybackQueueEntry(id, id)
        queue.replace(listOf(entry("a"), entry("b"), entry("c")), startIndex = 1)
        val result = queue.insertAfterCurrent(listOf(entry("a"), entry("d")))
        assertEquals(listOf("b", "a", "d", "c"), result.entries.map { it.videoId })
        assertEquals("b", result.current?.videoId)
    }
}


class SleepTimerDeadlineTest {
    @Test
    fun returnsRemainingTimeForAnActiveDeadline() {
        assertEquals(5_000L, SleepTimerDeadline.remainingMs(15_000L, 10_000L))
    }

    @Test
    fun expiredDeadlineHasNoRemainingTime() {
        assertEquals(0L, SleepTimerDeadline.remainingMs(9_000L, 10_000L))
    }

    @Test
    fun zeroDeadlineIsInactive() {
        assertEquals(0L, SleepTimerDeadline.remainingMs(0L, 10_000L))
    }
}
