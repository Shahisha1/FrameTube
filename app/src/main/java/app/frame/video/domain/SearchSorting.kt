package app.frame.video.domain

import app.frame.video.domain.provider.VideoMetadataResult

enum class VideoSearchSort {
    RELEVANCE,
    MOST_VIEWED,
    LONGEST,
    SHORTEST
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
