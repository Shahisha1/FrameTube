package app.frame.video.domain

import app.frame.video.data.local.VideoEntity
import app.frame.video.data.local.WatchHistoryEntity

data class ContinueItem(val videoId: String, val progress: Float)

data class ContinueCard(val videoId: String, val title: String, val thumbnailUrl: String?, val progress: Float)

private const val FINISHED_PROGRESS = 0.95f

/**
 * Builds the Continue watching shelf from local history. Each video appears at
 * most once (its newest entry), and entries without a known duration, with no
 * playback position yet or essentially finished are omitted.
 */
fun continueWatching(
    history: List<WatchHistoryEntity>,
    videos: Map<String, VideoEntity>,
    limit: Int = 10
): List<ContinueItem> {
    if (limit <= 0) return emptyList()
    return history.asSequence()
        .sortedByDescending { it.watchedAt }
        .distinctBy { it.videoId }
        .mapNotNull { entry ->
            val video = videos[entry.videoId] ?: return@mapNotNull null
            val duration = video.durationSeconds?.takeIf { it > 0L } ?: return@mapNotNull null
            if (entry.positionSeconds <= 0L) return@mapNotNull null
            val progress = entry.positionSeconds.toFloat() / duration.toFloat()
            if (progress >= FINISHED_PROGRESS) return@mapNotNull null
            ContinueItem(video.id, progress.coerceIn(0f, 1f))
        }
        .take(limit)
        .toList()
}
