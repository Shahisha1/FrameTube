package app.frame.video.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.frame.video.domain.provider.VideoComment
import app.frame.video.ui.theme.frameColors
import coil.compose.AsyncImage

/** Small watch-page card showing the first real comment, if comments are available. */
@Composable
fun CommentsSummary(
    comments: List<VideoComment>,
    totalCount: Long?,
    loading: Boolean,
    unavailable: Boolean,
    onOpenAll: () -> Unit
) {
    val colors = frameColors
    val canOpen = comments.isNotEmpty()
    FrameCard(
        Modifier.fillMaxWidth().then(
            if (canOpen) Modifier.clickable(onClickLabel = "Open comments", onClick = onOpenAll) else Modifier
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Comments",
                    color = colors.fg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (totalCount != null && totalCount > 0L) {
                    Text(
                        compactCommentCount(totalCount),
                        color = colors.dim,
                        fontSize = 12.sp
                    )
                }
                if (canOpen) {
                    Text(
                        "View all",
                        color = colors.accentText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onOpenAll)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
            when {
                loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                    Text("Loading comments…", color = colors.dim, fontSize = 12.sp)
                }
                comments.isEmpty() -> Text(
                    if (unavailable) "Comments are turned off or unavailable for this video."
                    else "No comments yet.",
                    color = colors.dim,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                else -> CommentRow(comments.first())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    comments: List<VideoComment>,
    totalCount: Long?,
    loadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = frameColors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.fg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(Modifier.padding(vertical = 10.dp).size(width = 36.dp, height = 4.dp)
                .clip(CircleShape).background(colors.line))
        }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                totalCount?.takeIf { it > 0L }?.let { "Comments · ${compactCommentCount(it)}" } ?: "Comments",
                color = colors.fg,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                items(comments) { comment ->
                    CommentRow(comment)
                }
                if (hasMore) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (loadingMore) {
                                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = colors.accent)
                            } else {
                                FrameButton(text = "Load more comments", onClick = onLoadMore)
                            }
                        }
                    }
                }
                item { Box(Modifier.padding(bottom = 18.dp)) }
            }
        }
    }
}

@Composable
private fun CommentRow(comment: VideoComment) {
    val colors = frameColors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (!comment.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = comment.avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(36.dp).clip(CircleShape)
            )
        } else {
            FrameAvatar(
                imageUrl = null,
                name = comment.author,
                size = 36.dp,
                background = colors.soft,
                textColor = colors.accentText
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    comment.author,
                    color = colors.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                comment.publishedText?.let { published ->
                    Text(
                        published,
                        color = colors.dim,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
            Text(
                comment.text,
                color = colors.fg,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
            comment.likeCount?.takeIf { it > 0L }?.let { likes ->
                Text(
                    "${compactCommentCount(likes)} likes",
                    color = colors.dim,
                    fontSize = 11.sp
                )
            }
        }
    }
}

internal fun compactCommentCount(value: Long): String = when {
    value >= 1_000_000_000L -> "%.1fB".format(value / 1_000_000_000.0)
    value >= 1_000_000L -> "%.1fM".format(value / 1_000_000.0)
    value >= 1_000L -> "%.1fK".format(value / 1_000.0)
    else -> value.toString()
}
