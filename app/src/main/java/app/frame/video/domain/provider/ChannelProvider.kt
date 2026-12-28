package app.frame.video.domain.provider

data class ChannelProfile(
    val id: String,
    val name: String,
    val url: String,
    val description: String?,
    val avatarUrl: String?,
    val bannerUrl: String?,
    val subscriberCount: Long?,
    val verified: Boolean
)

data class ChannelPageData(
    val profile: ChannelProfile,
    val videos: List<VideoMetadataResult>,
    val shorts: List<VideoMetadataResult> = emptyList(),
    val playlists: List<PlaylistSearchResult> = emptyList(),
    val videosNextPage: String? = null,
    val shortsNextPage: String? = null,
    val playlistsNextPage: String? = null
)

data class ChannelTabPageData(
    val videos: List<VideoMetadataResult> = emptyList(),
    val shorts: List<VideoMetadataResult> = emptyList(),
    val playlists: List<PlaylistSearchResult> = emptyList(),
    val nextPageToken: String? = null
)

/** Channel extraction contract; extractor types stay inside the data layer. */
interface ChannelProvider {
    val providerId: String
    suspend fun getChannelPage(url: String): ChannelPageData
    suspend fun loadMoreTab(pageToken: String): ChannelTabPageData = ChannelTabPageData()
}
