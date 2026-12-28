package app.frame.video.core.provider

import app.frame.video.domain.provider.VideoProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

class ProviderManagerTest {
    @Test
    fun prefetchIsReusedWhenTheVideoBecomesActive() = runBlocking {
        var calls = 0
        val provider = CountingProvider {
            calls += 1
            PlaybackResolution.Ready("https://example.test/stream", "video/mp4", "test")
        }
        val manager = ProviderManager(emptyList<VideoProvider>(), listOf(provider))

        val prefetched = manager.prefetchPlayback("abcdefghijk")
        val active = manager.resolvePlayback("abcdefghijk")

        assertEquals(prefetched, active)
        assertEquals(1, calls)
    }

    @Test
    fun concurrentRequestsForOneVideoShareTheSameExtraction() = runBlocking {
        var calls = 0
        val provider = CountingProvider {
            calls += 1
            delay(40)
            PlaybackResolution.Ready("https://example.test/stream", "video/mp4", "test")
        }
        val manager = ProviderManager(emptyList<VideoProvider>(), listOf(provider))

        coroutineScope {
            val first = async { manager.resolvePlayback("abcdefghijk") }
            val second = async { manager.resolvePlayback("abcdefghijk") }
            assertEquals(first.await(), second.await())
        }
        assertEquals(1, calls)
    }

    @Test
    fun failedResolutionIsNotCachedAndCanBeRetried() = runBlocking {
        var calls = 0
        val provider = CountingProvider {
            calls += 1
            if (calls == 1) {
                PlaybackResolution.Failed(PlaybackState.NETWORK_ERROR, "offline")
            } else {
                PlaybackResolution.Ready("https://example.test/stream", "video/mp4", "test")
            }
        }
        val manager = ProviderManager(emptyList<VideoProvider>(), listOf(provider))

        assertTrue(manager.resolvePlayback("abcdefghijk") is PlaybackResolution.Failed)
        assertTrue(manager.resolvePlayback("abcdefghijk") is PlaybackResolution.Ready)
        assertEquals(2, calls)
    }

    @Test
    fun invalidatingPlaybackForcesFreshStreamResolution() = runBlocking {
        var calls = 0
        val provider = CountingProvider {
            calls += 1
            PlaybackResolution.Ready("https://example.test/stream-$calls", "video/mp4", "test")
        }
        val manager = ProviderManager(emptyList<VideoProvider>(), listOf(provider))

        val first = manager.resolvePlayback("abcdefghijk")
        manager.invalidatePlayback("abcdefghijk")
        val second = manager.resolvePlayback("abcdefghijk")

        assertTrue(first is PlaybackResolution.Ready)
        assertTrue(second is PlaybackResolution.Ready)
        assertEquals(2, calls)
        assertEquals("https://example.test/stream-1", (first as PlaybackResolution.Ready).uri)
        assertEquals("https://example.test/stream-2", (second as PlaybackResolution.Ready).uri)
    }

    private class CountingProvider(
        private val result: suspend () -> PlaybackResolution
    ) : PlaybackProvider {
        override val providerId: String = "test"
        override fun supports(videoId: String): Boolean = true
        override suspend fun resolve(videoId: String): PlaybackResolution = result()
    }
}
