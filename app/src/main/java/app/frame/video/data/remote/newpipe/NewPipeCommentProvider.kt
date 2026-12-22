package app.frame.video.data.remote.newpipe

import app.frame.video.domain.provider.CommentPage
import app.frame.video.domain.provider.CommentProvider
import app.frame.video.domain.provider.CommentsUnavailableException
import app.frame.video.domain.provider.VideoComment
import kotlinx.coroutines.CancellationException
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import java.io.IOException

private val commentsBreakTag = Regex("(?i)<br\\s*/?>|&lt;br\\s*/?&gt;")
private val commentsFormattingTag = Regex("(?i)</?(?:a|b|i|u|em|strong|span|font)(?:\\s[^>]*)?>")

internal fun cleanCommentText(text: String?): String {
    var cleaned = commentsBreakTag.replace(text.orEmpty(), "\n")
    cleaned = commentsFormattingTag.replace(cleaned, "")
    cleaned = cleaned
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
    return cleaned
        .replace("\r\n", "\n")
        .replace(Regex("[ \\t]*\n[ \\t]*"), "\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

internal fun mapComment(
    author: String?,
    avatarUrl: String?,
    text: String?,
    likeCount: Long?,
    publishedText: String?
): VideoComment = VideoComment(
    author = author?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown",
    avatarUrl = avatarUrl?.trim()?.takeIf { it.isNotEmpty() },
    text = cleanCommentText(text),
    likeCount = likeCount?.takeIf { it >= 0L },
    publishedText = publishedText?.trim()?.takeIf { it.isNotEmpty() }
)

private fun CommentsInfoItem.toVideoComment(): VideoComment = mapComment(
    author = uploaderName,
    avatarUrl = uploaderAvatars.firstOrNull()?.url,
    text = commentText?.content,
    likeCount = likeCount.toLong().takeIf { it >= 0L },
    publishedText = textualUploadDate
)

private class CommentsCursor(internal val info: CommentsInfo, internal val page: Page)

/** Reads public YouTube comments through NewPipe Extractor; no account data is sent. */
class NewPipeCommentProvider : CommentProvider {
    override suspend fun getComments(videoId: String, page: Any?): CommentPage {
        if (!VIDEO_ID.matches(videoId)) {
            throw CommentsUnavailableException("Comments are unavailable for this video.")
        }
        if (page != null && page !is CommentsCursor) {
            throw CommentsUnavailableException("Comments page expired. Reload comments.")
        }
        return try {
            if (page == null) {
                val info = NewPipeClient.comments(videoId)
                if (info.isCommentsDisabled) {
                    throw CommentsUnavailableException("Comments are turned off for this video.")
                }
                CommentPage(
                    comments = info.relatedItems.orEmpty().map { it.toVideoComment() },
                    totalCount = info.commentsCount.takeIf { it > 0 }?.toLong(),
                    nextPage = info.nextPage?.let { CommentsCursor(info, it) }
                )
            } else {
                val cursor = page as CommentsCursor
                val more = NewPipeClient.moreComments(cursor.info, cursor.page)
                CommentPage(
                    comments = more.items.orEmpty().map { it.toVideoComment() },
                    totalCount = cursor.info.commentsCount.takeIf { it > 0 }?.toLong(),
                    nextPage = more.nextPage?.let { CommentsCursor(cursor.info, it) }
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (unavailable: CommentsUnavailableException) {
            throw unavailable
        } catch (error: IOException) {
            throw IOException("Comments could not be loaded right now.", error)
        } catch (error: Exception) {
            if (error.message.orEmpty().contains("disabled", ignoreCase = true)) {
                throw CommentsUnavailableException("Comments are turned off for this video.")
            }
            throw error
        }
    }

    private companion object {
        val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")
    }
}
