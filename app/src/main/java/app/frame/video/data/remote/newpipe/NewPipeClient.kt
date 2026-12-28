package app.frame.video.data.remote.newpipe

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ListExtractor
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.ListExtractor
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

internal data class ExtractedSearchPage(
    val items: List<InfoItem>,
    val nextPage: Page?,
    val queryHandler: SearchQueryHandler
)

/** Owns process-wide NewPipe setup and isolates blocking extraction on Dispatchers.IO. */
internal object NewPipeClient {
    private val lock = Any()
    @Volatile private var initialized = false
    @Volatile private var contentCountryCode = "NP"

    fun setContentCountry(countryCode: String) {
        val normalized = countryCode.uppercase().takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "NP"
        contentCountryCode = normalized
        if (initialized) NewPipe.setPreferredContentCountry(ContentCountry(normalized))
    }

    // Metadata and playback often ask for the same StreamInfo at once.
    // Share one extraction and keep a short-lived result for the other caller.
    private data class CachedStream(val info: StreamInfo, val expiresAt: Long)
    private val streamCache = ConcurrentHashMap<String, CachedStream>()
    private val streamFlights = ConcurrentHashMap<String, Deferred<StreamInfo>>()
    private val extractionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun trimStreamCache(now: Long) {
        streamCache.entries
            .filter { it.value.expiresAt <= now }
            .forEach { streamCache.remove(it.key, it.value) }
        if (streamCache.size > MAX_STREAM_CACHE) {
            streamCache.keys.take(streamCache.size - MAX_STREAM_CACHE).forEach(streamCache::remove)
        }
    }

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(lock) {
            if (!initialized) {
                NewPipe.init(FrameNewPipeDownloader(), Localization("en", "US"), ContentCountry(contentCountryCode))
                initialized = true
            }
        }
    }

    suspend fun stream(videoId: String): StreamInfo = withContext(Dispatchers.IO) {
        ensureInitialized()
        val now = System.currentTimeMillis()
        streamCache[videoId]?.let { cached ->
            if (cached.expiresAt > now) return@withContext cached.info
            streamCache.remove(videoId, cached)
        }

        val flight = streamFlights.compute(videoId) { _, active ->
            if (active == null || active.isCompleted) {
                extractionScope.async {
                    val info = try {
                        StreamInfo.getInfo(
                            ServiceList.YouTube,
                            "https://www.youtube.com/watch?v=$videoId"
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        FrameInnerTubeFallback.streamInfo(videoId) ?: throw error
                    }
                    val completedAt = System.currentTimeMillis()
                    streamCache[videoId] = CachedStream(info, completedAt + STREAM_CACHE_TTL_MS)
                    trimStreamCache(completedAt)
                    info
                }
            } else active
        }!!

        flight.invokeOnCompletion { streamFlights.remove(videoId, flight) }
        flight.await()
    }

    suspend fun search(query: String, contentFilter: String? = null): ExtractedSearchPage = withContext(Dispatchers.IO) {
        ensureInitialized()
        val service = ServiceList.YouTube
        val extractor = if (contentFilter.isNullOrBlank()) service.getSearchExtractor(query)
            else service.getSearchExtractor(query, listOf(contentFilter), "")
        // SearchInfo.getInfo(extractor) reads data that only fetchPage() loads; without
        // this call every search comes back empty.
        extractor.fetchPage()
        val info = SearchInfo.getInfo(extractor)
        ExtractedSearchPage(info.relatedItems.orEmpty(), info.nextPage, extractor.linkHandler)
    }

    suspend fun searchMore(handler: SearchQueryHandler, page: Page): ExtractedSearchPage = withContext(Dispatchers.IO) {
        ensureInitialized()
        val result = SearchInfo.getMoreItems(ServiceList.YouTube, handler, page)
        ExtractedSearchPage(result.items.orEmpty(), result.nextPage, handler)
    }

    suspend fun suggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        ensureInitialized()
        ServiceList.YouTube.suggestionExtractor.suggestionList(query).orEmpty()
            .map(String::trim).filter(String::isNotBlank).distinct().take(8)
    }

    suspend fun channel(url: String): ChannelInfo = withContext(Dispatchers.IO) {
        ensureInitialized()
        ChannelInfo.getInfo(ServiceList.YouTube, url)
    }

    suspend fun channelTab(handler: ListLinkHandler): ChannelTabInfo = withContext(Dispatchers.IO) {
        ensureInitialized()
        ChannelTabInfo.getInfo(ServiceList.YouTube, handler)
    }

    suspend fun moreChannelTab(
        handler: ListLinkHandler,
        page: Page
    ): ListExtractor.InfoItemsPage<InfoItem> = withContext(Dispatchers.IO) {
        ensureInitialized()
        ChannelTabInfo.getMoreItems(ServiceList.YouTube, handler, page)
    }

    suspend fun channelVideos(info: ChannelInfo): List<StreamInfoItem> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val videoTab = info.tabs.firstOrNull { tab ->
            tab.contentFilters.any { it.equals("videos", ignoreCase = true) }
        } ?: info.tabs.firstOrNull()
        if (videoTab == null) emptyList()
        else ChannelTabInfo.getInfo(ServiceList.YouTube, videoTab).relatedItems.orEmpty()
            .filterIsInstance<StreamInfoItem>()
    }

    suspend fun channelShorts(info: ChannelInfo): List<StreamInfoItem> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val shortsTab = info.tabs.firstOrNull { tab ->
            tab.contentFilters.any { it.equals("shorts", ignoreCase = true) }
        } ?: return@withContext emptyList()
        ChannelTabInfo.getInfo(ServiceList.YouTube, shortsTab).relatedItems.orEmpty()
            .filterIsInstance<StreamInfoItem>()
    }

    suspend fun comments(videoId: String): CommentsInfo = withContext(Dispatchers.IO) {
        ensureInitialized()
        CommentsInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
    }

    suspend fun moreComments(
        info: CommentsInfo,
        page: Page
    ): ListExtractor.InfoItemsPage<CommentsInfoItem> = withContext(Dispatchers.IO) {
        ensureInitialized()
        CommentsInfo.getMoreItems(ServiceList.YouTube, info, page)
    }

    private const val STREAM_CACHE_TTL_MS = 30_000L
    private const val MAX_STREAM_CACHE = 48
}
