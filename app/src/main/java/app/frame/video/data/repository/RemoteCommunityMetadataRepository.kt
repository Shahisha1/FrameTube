package app.frame.video.data.repository

import app.frame.video.data.dearrow.DeArrowClient
import app.frame.video.data.dislike.ReturnYouTubeDislikeClient
import app.frame.video.domain.CommunityMetadataRepository
import app.frame.video.domain.CommunityVotes

/** Data-layer adapter for the optional DeArrow and Return YouTube Dislike clients. */
class RemoteCommunityMetadataRepository(
    private val deArrow: DeArrowClient,
    private val returnDislike: ReturnYouTubeDislikeClient
) : CommunityMetadataRepository {
    override suspend fun title(videoId: String): String? = deArrow.getTitle(videoId)

    override suspend fun votes(videoId: String): CommunityVotes? {
        val votes = returnDislike.getVotes(videoId) ?: return null
        return CommunityVotes(likes = votes.likes, dislikes = votes.dislikes)
    }
}
