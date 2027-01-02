package app.frame.video.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.ui.theme.frameColors

/** Title, metadata and an expandable description on the watch page. */
@Composable
fun WatchHeader(
    title: String?,
    metadataLine: String?,
    description: String?,
    loading: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = frameColors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (loading || title == null) {
                    FrameSkeleton(Modifier.fillMaxWidth(0.55f).height(20.dp))
                    FrameSkeleton(Modifier.width(132.dp).height(12.dp))
                } else {
                    Text(
                        decodeHtmlEntities(title),
                        color = colors.fg,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!metadataLine.isNullOrBlank()) {
                        Text(
                            metadataLine,
                            color = colors.dim,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
            trailing?.invoke()
        }
        val cleanDescription = decodeHtmlEntities(description)
        if (cleanDescription.isNotEmpty()) {
            var expanded by remember(cleanDescription) { mutableStateOf(false) }
            var hasOverflow by remember(cleanDescription) { mutableStateOf(false) }
            FrameCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        cleanDescription,
                        color = colors.dim,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { result ->
                            if (!expanded) hasOverflow = result.hasVisualOverflow
                        }
                    )
                    if (expanded || hasOverflow) {
                        Text(
                            if (expanded) "Show less" else "Show more",
                            color = colors.accentText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 6.dp)
                                .clickable(role = Role.Button) { expanded = !expanded }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Compact related-video row backed by real metadata returned with the video. */
@Composable
fun RelatedVideoRow(
    video: VideoMetadataResult,
    onClick: () -> Unit
) {
    val colors = frameColors
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Play related video", onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier.width(150.dp).aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.skeleton)
        ) {
            if (!video.thumbnailUrl.isNullOrBlank()) {
                VideoThumbnail(video.thumbnailUrl, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
            } else {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = colors.dim,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            video.durationSeconds?.takeIf { it > 0L }?.let { total ->
                val label = if (total >= 3_600L) {
                    "%d:%02d:%02d".format(total / 3_600, (total % 3_600) / 60, total % 60)
                } else {
                    "%d:%02d".format(total / 60, total % 60)
                }
                Text(
                    label,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Column(Modifier.weight(1f).padding(top = 1.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                decodeHtmlEntities(video.title).ifBlank { "Untitled video" },
                color = colors.fg,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            video.channelName?.takeIf { it.isNotBlank() }?.let { channel ->
                Text(
                    decodeHtmlEntities(channel),
                    color = colors.dim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val meta = listOfNotNull(
                video.viewCount?.takeIf { it >= 0L }?.let { "${compactRelatedCount(it)} views" },
                formatDisplayDate(video.textualUploadDate)
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    color = colors.dim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        VideoMenuButton(video.videoId, video.title ?: "Untitled video", video.thumbnailUrl, tint = colors.dim)
    }
}

private fun compactRelatedCount(value: Long): String = when {
    value >= 1_000_000_000L -> "%.1fB".format(value / 1_000_000_000.0)
    value >= 1_000_000L -> "%.1fM".format(value / 1_000_000.0)
    value >= 1_000L -> "%.1fK".format(value / 1_000.0)
    else -> value.toString()
}
