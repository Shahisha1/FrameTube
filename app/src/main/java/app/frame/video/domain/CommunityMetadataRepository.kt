package app.frame.video.domain

data class CommunityVotes(val likes: Long, val dislikes: Long)

/**
 * Optional community metadata boundary. Implementations live in the data layer;
 * lookups are best-effort and must never block playback.
 */
interface CommunityMetadataRepository {
    suspend fun title(videoId: String): String?
    suspend fun votes(videoId: String): CommunityVotes?
}
