package app.frame.video.domain

import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSectionsTest {
    private fun video(id: String, title: String = id, short: Boolean = false) = VideoMetadataResult(
        id, title, null, null, MetadataAvailability.AVAILABLE, isShortFormContent = short
    )

    private fun ids(videos: List<VideoMetadataResult>) = videos.map { it.videoId }

    @Test
    fun noVideoAppearsInTwoSections() {
        val sections = buildHomeSections(
            subscribed = listOf(video("a"), video("b")),
            discovered = listOf(video("b"), video("c"), video("c"), video("shelf")),
            alreadyShownIds = setOf("shelf"),
            hideShorts = false, mutedKeywords = "", maxPerChannel = 3
        )
        assertEquals(listOf("a", "b"), ids(sections.subscriptions))
        assertEquals(listOf("c"), ids(sections.recommended))
    }

    @Test
    fun uploadsPastTheSectionLimitCanStillBeRecommended() {
        val sections = buildHomeSections(
            subscribed = listOf(video("a"), video("b")),
            discovered = listOf(video("b")),
            alreadyShownIds = emptySet(),
            hideShorts = false, mutedKeywords = "", maxPerChannel = 3, subscriptionLimit = 1
        )
        assertEquals(listOf("b"), ids(sections.recommended))
    }

    @Test
    fun feedFiltersApplyToBothSections() {
        val sections = buildHomeSections(
            subscribed = listOf(video("a", "Spoiler talk"), video("b", short = true)),
            discovered = listOf(video("c", "spoiler review")),
            alreadyShownIds = emptySet(),
            hideShorts = true, mutedKeywords = "spoiler", maxPerChannel = 3
        )
        assertTrue(sections.subscriptions.isEmpty())
        assertTrue(sections.recommended.isEmpty())
    }

    @Test
    fun topicChipsDoNotRepeatWords() {
        val topics = HomeRecommendationEngine.buildQueries(listOf("Lofi hip hop radio beats"))
            .filterNot { it in HomeRecommendationEngine.candidateQueries() }
        val words = topics.flatMap { it.split(' ') }
        assertEquals(words.size, words.toSet().size)
    }
}
