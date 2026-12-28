package app.frame.video.domain

import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoSearchResult

enum class VideoSearchSort {
    RELEVANCE,
    MOST_VIEWED,
    LONGEST,
    SHORTEST
}

/** Merges a fetched page without losing the previous cursor when a page fails. */
fun mergeSearchPages(current: VideoSearchResult, next: VideoSearchResult): VideoSearchResult {
    val failedWithoutItems = next.errorMessage != null &&
        next.items.isEmpty() && next.channels.isEmpty() && next.playlists.isEmpty()
    return current.copy(
        items = HomeRecommendationEngine.appendUniqueVideos(current.items, next.items),
        channels = (current.channels + next.channels).distinctBy { it.url },
        playlists = (current.playlists + next.playlists).distinctBy { it.url },
        nextPageToken = if (failedWithoutItems) current.nextPageToken else next.nextPageToken,
        errorMessage = next.errorMessage
    )
}

/** Sorts only the results already fetched; the provider's relevance order stays the default. */
fun sortSearchVideos(
    videos: List<VideoMetadataResult>,
    mode: VideoSearchSort
): List<VideoMetadataResult> = when (mode) {
    VideoSearchSort.RELEVANCE -> videos
    VideoSearchSort.MOST_VIEWED -> videos.sortedWith(
        compareByDescending<VideoMetadataResult> { it.viewCount ?: -1L }
    )
    VideoSearchSort.LONGEST -> videos.sortedWith(
        compareByDescending<VideoMetadataResult> { it.durationSeconds ?: -1L }
    )
    VideoSearchSort.SHORTEST -> videos.sortedWith(
        compareBy<VideoMetadataResult> { it.durationSeconds ?: Long.MAX_VALUE }
    )
}
