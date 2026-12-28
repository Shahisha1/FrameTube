package app.frame.video

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import app.frame.video.core.datastore.FramePreferences
import app.frame.video.data.local.ChannelEntity
import app.frame.video.data.local.FrameDatabase
import app.frame.video.data.repository.RoomLibraryRepository
import app.frame.video.domain.provider.ChannelPageData
import app.frame.video.domain.provider.ChannelProfile
import app.frame.video.domain.provider.ChannelProvider
import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.domain.provider.VideoSearchResult
import app.frame.video.ui.screens.HomeScreen
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.LibraryViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test

private fun video(id: String, title: String) =
    VideoMetadataResult(id, title, null, null, MetadataAvailability.AVAILABLE)

/** Test double. No network: every response is decided by the test. */
private class FakeVideos : VideoProvider {
    override val providerId = "test"
    var offline = false
    var gate: CompletableDeferred<Unit>? = null
    var paged = false

    override suspend fun getVideoMetadata(videoId: String) = video(videoId, videoId)

    override suspend fun searchVideos(query: String, pageToken: String?, contentFilter: String?): VideoSearchResult {
        gate?.await()
        if (offline) return VideoSearchResult(emptyList(), null, "You are offline.")
        if (pageToken == "older") return VideoSearchResult(
            listOf(video("popular0", "Popular 0"), video("older", "An older video")), null
        )
        val items = when (query) {
            "popular videos" -> (0..9).map { video("popular$it", "Popular $it") }
            "trending videos" -> (0..9).map { video("trending$it", "Trending $it") }
            "music videos" -> listOf(video("song", "A music result"))
            else -> emptyList()
        }
        return VideoSearchResult(items, if (paged && query == "popular videos") "older" else null)
    }
}

private class FakeChannels : ChannelProvider {
    override val providerId = "test"
    override suspend fun getChannelPage(url: String) = ChannelPageData(
        ChannelProfile("channel", "Channel", url, null, null, null, null, false),
        videos = listOf(video("upload", "A subscribed upload"))
    )
}

class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = Room.inMemoryDatabaseBuilder(context, FrameDatabase::class.java).build()
    private val repo = RoomLibraryRepository(database.libraryDao())
    private val videos = FakeVideos()
    private var show by mutableStateOf(true)
    private var scrollSignal by mutableStateOf(0)

    @After fun close() = database.close()

    private fun open() {
        val discovery = DiscoveryViewModel(repo, FakeChannels(), videos, FramePreferences(context))
        val library = LibraryViewModel(repo)
        compose.setContent {
            val holder = rememberSaveableStateHolder()
            MaterialTheme {
                if (show) holder.SaveableStateProvider("home") {
                    HomeScreen(library, discovery, {}, {}, {}, {}, scrollToTopSignal = scrollSignal)
                }
            }
        }
    }

    private fun waitForText(text: String) = compose.waitUntil(15_000) {
        compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun scrollTo(text: String) =
        compose.onNodeWithTag("home-feed").performScrollToNode(hasText(text))

    @Test fun showsSkeletonThenVideos() {
        videos.gate = CompletableDeferred()
        open()
        compose.onNode(hasContentDescription("Loading videos")).assertIsDisplayed()
        videos.gate?.complete(Unit)
        waitForText("Popular 0")
    }

    @Test fun showsSubscriptionAndRecommendedSections() {
        runBlocking {
            repo.saveChannel(ChannelEntity("channel", "Channel"))
            repo.setSubscribed("channel", true)
        }
        open()
        waitForText("A subscribed upload")
        compose.onNodeWithText("From your subscriptions").assertIsDisplayed()
        scrollTo("Recommended")
    }

    @Test fun errorStateRecoversOnRetry() {
        videos.offline = true
        open()
        waitForText("You are offline.")
        videos.offline = false
        compose.onNodeWithText("Try again").performClick()
        waitForText("Popular 0")
    }

    @Test fun failedPullToRefreshKeepsTheFeed() {
        open()
        waitForText("Popular 0")
        videos.offline = true
        compose.onNodeWithTag("home-feed").performTouchInput { swipeDown() }
        waitForText("Could not refresh. Showing the videos loaded earlier.")
        compose.onNodeWithText("Popular 0").assertIsDisplayed()
    }

    @Test fun topicChipShowsThatTopic() {
        open()
        waitForText("Popular 0")
        compose.onNodeWithText("Music").performClick()
        waitForText("A music result")
    }

    @Test fun loadsTheNextPageAtTheEndOfTheFeed() {
        videos.paged = true
        open()
        waitForText("Popular 0")
        scrollTo("Trending 9")
        compose.waitUntil(15_000) { runCatching { scrollTo("An older video") }.isSuccess }
    }

    @Test fun keepsScrollPositionAcrossTabSwitchAndOnlyScrollsUpOnRequest() {
        open()
        waitForText("Popular 0")
        scrollTo("Trending 6")
        compose.runOnIdle { show = false }
        compose.runOnIdle { show = true }
        compose.onNodeWithText("Trending 6").assertIsDisplayed()

        compose.runOnIdle { scrollSignal = 1 }
        compose.onNodeWithText("All").assertIsDisplayed()

        // The handled request must not replay after another tab switch.
        scrollTo("Trending 6")
        compose.runOnIdle { show = false }
        compose.runOnIdle { show = true }
        compose.onNodeWithText("Trending 6").assertIsDisplayed()
    }
}
