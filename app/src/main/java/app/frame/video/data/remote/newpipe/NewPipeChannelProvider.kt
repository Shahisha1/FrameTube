package app.frame.video.data.remote.newpipe

import app.frame.video.domain.provider.ChannelPageData
import app.frame.video.domain.provider.ChannelProfile
import app.frame.video.domain.provider.ChannelTabPageData
import app.frame.video.domain.provider.PlaylistSearchResult
import app.frame.video.domain.provider.ChannelProvider
import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class NewPipeChannelProvider : ChannelProvider {
    override val providerId: String = "newpipe"

    private data class TabCursor(
        val channelId: String,
        val kind: String,
        val handler: ListLinkHandler,
        val page: Page
    )
    private val pageCursors = ConcurrentHashMap<String, TabCursor>()

    private fun rememberNextPage(channelId: String, kind: String, handler: ListLinkHandler, page: Page?): String? {
        if (page == null) return null
        // Keep a bounded cursor cache without invalidating every active channel's page token.
        // A full clear here made pagination fail once a user followed enough channels.
        if (pageCursors.size >= 512) pageCursors.keys.firstOrNull()?.let(pageCursors::remove)
        return UUID.randomUUID().toString().also { token ->
            pageCursors[token] = TabCursor(channelId, kind, handler, page)
        }
    }

    suspend fun getLatestVideos(url: String): List<VideoMetadataResult> {
        val info = NewPipeClient.channel(url)
        return NewPipeClient.channelVideos(info)
            .mapNotNull { it.toVideo(info.id, forceShort = false) }
            .distinctBy { it.videoId }
    }

    override suspend fun getChannelPage(url: String): ChannelPageData {
        val info = NewPipeClient.channel(url)
        val profile = ChannelProfile(
            id = info.id,
            name = info.name,
            url = info.url,
            description = info.description?.takeIf(String::isNotBlank),
            avatarUrl = info.avatars.firstOrNull()?.url,
            bannerUrl = info.banners.firstOrNull()?.url,
            subscriberCount = info.subscriberCount.takeIf { it >= 0L },
            verified = info.isVerified
        )
        val videoTab = info.tabs.firstOrNull { tab -> tab.contentFilters.any { it.equals("videos", true) } }
            ?: info.tabs.firstOrNull()
        val shortsTab = info.tabs.firstOrNull { tab -> tab.contentFilters.any { it.equals("shorts", true) } }
        val playlistsTab = info.tabs.firstOrNull { tab -> tab.contentFilters.any { it.equals("playlists", true) } }

        suspend fun loadTab(handler: ListLinkHandler?): org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo? {
            if (handler == null) return null
            return try {
                NewPipeClient.channelTab(handler)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }

        val (videosInfo, shortsInfo, playlistsInfo) = coroutineScope {
            val videosTask = async { loadTab(videoTab) }
            val shortsTask = async { loadTab(shortsTab) }
            val playlistsTask = async { loadTab(playlistsTab) }
            Triple(videosTask.await(), shortsTask.await(), playlistsTask.await())
        }
        val videos = videosInfo?.relatedItems.orEmpty().filterIsInstance<StreamInfoItem>()
        val shorts = shortsInfo?.relatedItems.orEmpty().filterIsInstance<StreamInfoItem>()
        val playlists = playlistsInfo?.relatedItems.orEmpty()
            .filter { it.infoType.name == "PLAYLIST" }
            .map { PlaylistSearchResult(it.url, it.name, it.thumbnails.firstOrNull()?.url) }
            .distinctBy { it.url }

        return ChannelPageData(
            profile = profile,
            videos = videos.mapNotNull { it.toVideo(info.id, forceShort = false) }.distinctBy { it.videoId },
            shorts = shorts.mapNotNull { it.toVideo(info.id, forceShort = true) }.distinctBy { it.videoId },
            playlists = playlists,
            videosNextPage = if (videoTab != null) rememberNextPage(info.id, "videos", videoTab, videosInfo?.nextPage) else null,
            shortsNextPage = if (shortsTab != null) rememberNextPage(info.id, "shorts", shortsTab, shortsInfo?.nextPage) else null,
            playlistsNextPage = if (playlistsTab != null) rememberNextPage(info.id, "playlists", playlistsTab, playlistsInfo?.nextPage) else null
        )
    }

    override suspend fun loadMoreTab(pageToken: String): ChannelTabPageData {
        val cursor = pageCursors[pageToken] ?: return ChannelTabPageData()
        // Keep the token until extraction succeeds so a failed page can be retried.
        val page = NewPipeClient.moreChannelTab(cursor.handler, cursor.page)
        pageCursors.remove(pageToken, cursor)
        val items = page.items.orEmpty()
        val next = rememberNextPage(cursor.channelId, cursor.kind, cursor.handler, page.nextPage)
        return when (cursor.kind) {
            "videos" -> ChannelTabPageData(
                videos = items.filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toVideo(cursor.channelId, forceShort = false) }
                    .distinctBy { it.videoId },
                nextPageToken = next
            )
            "shorts" -> ChannelTabPageData(
                shorts = items.filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toVideo(cursor.channelId, forceShort = true) }
                    .distinctBy { it.videoId },
                nextPageToken = next
            )
            "playlists" -> ChannelTabPageData(
                playlists = items.filter { it.infoType.name == "PLAYLIST" }
                    .map { PlaylistSearchResult(it.url, it.name, it.thumbnails.firstOrNull()?.url) }
                    .distinctBy { it.url },
                nextPageToken = next
            )
            else -> ChannelTabPageData()
        }
    }

    private fun StreamInfoItem.toVideo(channelId: String, forceShort: Boolean): VideoMetadataResult? {
        val id = VIDEO_URL_ID.find(url)?.groupValues?.getOrNull(1)
            ?: VIDEO_ID.find(url)?.value
            ?: return null
        return VideoMetadataResult(
            videoId = id,
            title = name,
            channelId = channelId,
            thumbnailUrl = thumbnails.firstOrNull()?.url,
            availability = MetadataAvailability.AVAILABLE,
            durationSeconds = duration.takeIf { it > 0L },
            isShortFormContent = forceShort || isShortFormContent,
            channelName = uploaderName.takeIf { it.isNotBlank() },
            channelAvatarUrl = uploaderAvatars.firstOrNull()?.url,
            viewCount = viewCount.takeIf { it >= 0L },
            textualUploadDate = textualUploadDate?.takeIf { it.isNotBlank() },
            isUploaderVerified = isUploaderVerified
        )
    }

    private companion object {
        val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
        val VIDEO_URL_ID = Regex("(?:v=|youtu\\.be/|shorts/)([A-Za-z0-9_-]{11})")
    }
}
