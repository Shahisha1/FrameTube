package app.frame.video.domain.provider

data class VideoComment(
    val author: String,
    val avatarUrl: String?,
    val text: String,
    val likeCount: Long?,
    val publishedText: String?
)

data class CommentPage(
    val comments: List<VideoComment>,
    val totalCount: Long?,
    val nextPage: Any? = null
)

class CommentsUnavailableException(message: String) : Exception(message)

/** Optional public comments contract; failures must never block playback. */
interface CommentProvider {
    suspend fun getComments(videoId: String, page: Any? = null): CommentPage
}
