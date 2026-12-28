package app.frame.video.domain

import app.frame.video.domain.provider.VideoMetadataResult

/** The Home "All" tab: recent subscription uploads first, then recommendations, with no video twice. */
data class HomeSections(
    val subscriptions: List<VideoMetadataResult>,
    val recommended: List<VideoMetadataResult>
)

fun buildHomeSections(
    subscribed: List<VideoMetadataResult>,
    discovered: List<VideoMetadataResult>,
    alreadyShownIds: Set<String>,
    hideShorts: Boolean,
    mutedKeywords: String,
    maxPerChannel: Int,
    subscriptionLimit: Int = 4
): HomeSections {
    fun visible(videos: List<VideoMetadataResult>) =
        filterRecommendations(videos, hideShorts, mutedKeywords, maxPerChannel)
            .filterNot { it.videoId in alreadyShownIds }
    val subscriptions = visible(subscribed).take(subscriptionLimit)
    val used = subscriptions.mapTo(HashSet()) { it.videoId }
    return HomeSections(subscriptions, visible(discovered).filterNot { it.videoId in used })
}
