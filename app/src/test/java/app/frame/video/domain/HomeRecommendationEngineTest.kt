package app.frame.video.domain

import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRecommendationEngineTest {
    @Test
    fun derivesTopicQueriesFromRecentTitlesAndAddsDiscoveryFallbacks() {
        val gamingQueries = HomeRecommendationEngine.buildQueries(
            listOf("How to build a Gaming PC for beginners")
        )
        val keyboardQueries = HomeRecommendationEngine.buildQueries(
            listOf("A quiet mechanical keyboard build")
        )
        val searchQueries = HomeRecommendationEngine.buildQueries(
            emptyList(),
            recentSearches = listOf("Kotlin Compose")
        )

        assertTrue(gamingQueries.any { it.contains("gaming pc") })
        assertTrue(keyboardQueries.any { it.contains("mechanical keyboard") })
        assertTrue(searchQueries.first().contains("kotlin compose"))
        assertEquals("popular videos", gamingQueries[gamingQueries.size - 2])
        assertEquals("trending videos", gamingQueries.last())
    }

    @Test
    fun newUsersReceiveFallbackQueriesWithoutHistory() {
        assertEquals(
            listOf("popular videos", "trending videos"),
            HomeRecommendationEngine.buildQueries(emptyList())
        )
    }

    @Test
    fun interleavesBatchesAndRemovesDuplicateVideos() {
        fun video(id: String) = VideoMetadataResult(
            videoId = id,
            title = id,
            channelId = null,
            thumbnailUrl = null,
            availability = MetadataAvailability.AVAILABLE
        )

        val result = HomeRecommendationEngine.interleave(
            listOf(
                listOf(video("a"), video("b"), video("c")),
                listOf(video("b"), video("d"), video("e")),
                listOf(video("f"), video("g"))
            ),
            limit = 5
        )

        assertEquals(listOf("a", "b", "f", "d", "g"), result.map { it.videoId })
    }

    @Test
    fun rankingPrioritizesSearchIntentAndSpreadsChannels() {
        fun video(id: String, title: String, channel: String) = VideoMetadataResult(id, title, null, null, MetadataAvailability.AVAILABLE, channelName = channel)
        val ranked = HomeRecommendationEngine.rank(
            listOf(video("a", "Cooking pasta", "Kitchen"), video("b", "Kotlin Compose player", "Dev"), video("c", "Compose animation", "Dev"), video("d", "Kotlin Android app", "Mobile")),
            emptyList(), listOf("Kotlin Compose"), limit = 4, maxPerChannel = 1
        )
        assertEquals("b", ranked.first().videoId)
        assertEquals(4, ranked.map { it.videoId }.distinct().size)
    }

    @Test
    fun interleaveHonoursLimitAndEmptyBatches() {
        assertTrue(HomeRecommendationEngine.interleave(emptyList()).isEmpty())
        assertEquals(
            listOf("a"),
            HomeRecommendationEngine.interleave(
                listOf(listOf(VideoMetadataResult("a", "A", null, null, MetadataAvailability.AVAILABLE))),
                limit = 1
            ).map { it.videoId }
        )
    }

    @Test
    fun remoteCandidatePoolUsesOnlyGenericQueries() {
        val inferredInterests = HomeRecommendationEngine.buildQueries(
            listOf("Kotlin Compose Android tutorials"),
            recentSearches = listOf("mechanical keyboard switches")
        ).filterNot { it in HomeRecommendationEngine.candidateQueries() }

        assertEquals(listOf("popular videos", "trending videos"), HomeRecommendationEngine.candidateQueries())
        assertTrue(inferredInterests.any { it.contains("kotlin compose") })
        assertTrue(inferredInterests.any { it.contains("mechanical keyboard") })
        assertTrue(inferredInterests.none { it in HomeRecommendationEngine.candidateQueries() })
    }

}
