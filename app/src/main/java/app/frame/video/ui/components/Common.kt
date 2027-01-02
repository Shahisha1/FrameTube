package app.frame.video.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import app.frame.video.data.local.VideoEntity
import app.frame.video.ui.theme.frameColors
import coil.compose.AsyncImage
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EmptyState(title: String, hint: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = frameColors.fg,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            hint,
            color = frameColors.dim,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            FrameButton(actionLabel, onAction)
        }
    }
}

@Composable
fun FrameFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val c = frameColors
    Box(
        Modifier.height(34.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) c.accent else c.card)
            .border(1.dp, if (selected) Color.Transparent else c.line, RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = when {
                !enabled -> c.dim.copy(alpha = 0.5f)
                selected -> Color.White
                else -> c.fg
            },
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun <T : Any> PagedList(
    pagingItems: LazyPagingItems<T>,
    key: (T) -> Any,
    emptyTitle: String,
    emptyHint: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    row: @Composable (T) -> Unit
) {
    val refresh = pagingItems.loadState.refresh
    when {
        pagingItems.itemCount == 0 && refresh is LoadState.Loading ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 3.dp, modifier = Modifier.size(32.dp), color = frameColors.accent)
            }
        pagingItems.itemCount == 0 && refresh is LoadState.Error ->
            EmptyState("Could not load this list", "Check your connection and try again.", "Retry") { pagingItems.retry() }
        pagingItems.itemCount == 0 -> EmptyState(emptyTitle, emptyHint, actionLabel, onAction)
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(count = pagingItems.itemCount, key = pagingItems.itemKey(key)) { index ->
                pagingItems[index]?.let { row(it) }
            }
        }
    }
}

@Composable
fun VideoThumbnail(url: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val request = androidx.compose.runtime.remember(url) {
        coil.request.ImageRequest.Builder(context)
            .data(url?.takeIf { it.isNotBlank() })
            .crossfade(110)
            .build()
    }
    val surface = frameColors.skeleton
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        placeholder = ColorPainter(surface),
        error = ColorPainter(surface),
        fallback = ColorPainter(surface),
        modifier = modifier.clip(RoundedCornerShape(12.dp))
    )
}

@Composable
fun VideoRow(
    video: VideoEntity,
    onOpen: (String) -> Unit,
    channelName: String? = null,
    channelAvatarUrl: String? = null,
    metadataLine: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    showCard: Boolean = true
) {
    val c = frameColors
    val title = video.title.takeIf { it.isNotBlank() && it != video.id } ?: "Video title unavailable"
    val thumbnail = video.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: "https://i.ytimg.com/vi/${video.id}/hqdefault.jpg"
    val thumbWidth = if (showCard) 128.dp else 150.dp
    val thumbHeight = if (showCard) 72.dp else 84.dp
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "Open video") { onOpen(video.id) }
                .then(if (showCard) Modifier.padding(8.dp) else Modifier.padding(vertical = 6.dp)),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(Modifier.size(thumbWidth, thumbHeight).clip(RoundedCornerShape(if (showCard) 8.dp else 12.dp)).background(c.skeleton)) {
                if (thumbnail.isNotBlank()) {
                    AsyncImage(
                        model = thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = c.dim, modifier = Modifier.align(Alignment.Center))
                }
                video.durationSeconds?.takeIf { it > 0L }?.let {
                    val total = it
                    val label = if (total >= 3_600L) "%d:%02d:%02d".format(total / 3_600, (total % 3_600) / 60, total % 60)
                    else "%d:%02d".format(total / 60, total % 60)
                    Text(
                        label,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column(Modifier.weight(1f).padding(top = 1.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    title,
                    color = c.fg,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    channelName?.takeIf { it.isNotBlank() }
                        ?: if (video.channelId.isNullOrBlank()) "YouTube" else video.source.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                    color = c.dim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!metadataLine.isNullOrBlank()) {
                    Text(
                        metadataLine,
                        color = c.dim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                trailingContent?.invoke()
                VideoMenuButton(
                    video.id,
                    title,
                    thumbnail,
                    modifier = Modifier.size(36.dp),
                    tint = c.dim
                )
            }
        }
    }
    if (showCard) {
        FrameCard(Modifier.fillMaxWidth()) { content() }
    } else {
        content()
    }
}

/** Formats ISO timestamps from YouTube into a short readable date. */
fun formatDisplayDate(raw: String?): String? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (!text.contains('T')) return text
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    return runCatching {
        val instant = if (text.endsWith("Z")) Instant.parse(text) else OffsetDateTime.parse(text).toInstant()
        formatter.withZone(ZoneId.systemDefault()).format(instant)
    }.recoverCatching {
        LocalDate.parse(text.substringBefore('T')).format(formatter)
    }.getOrDefault(text)
}

fun openOnYouTube(context: Context, videoId: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) { }
}
