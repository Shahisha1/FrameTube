package app.frame.video.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import app.frame.video.data.local.VideoEntity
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
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onAction,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) { Text(actionLabel) }
                }
            }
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = {
            Text(
                label,
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge
            )
        },
        shape = CircleShape,
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            disabledSelectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        )
    )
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
                CircularProgressIndicator(strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            }
        pagingItems.itemCount == 0 && refresh is LoadState.Error ->
            EmptyState("Could not load this list", refresh.error.message ?: "Unknown error", "Retry") { pagingItems.retry() }
        pagingItems.itemCount == 0 -> EmptyState(emptyTitle, emptyHint, actionLabel, onAction)
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 18.dp)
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
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        placeholder = ColorPainter(surface),
        error = ColorPainter(surface),
        fallback = ColorPainter(surface),
        modifier = modifier.clip(RoundedCornerShape(16.dp))
    )
}

@Composable
fun VideoRow(
    video: VideoEntity,
    onOpen: (String) -> Unit,
    channelName: String? = null,
    channelAvatarUrl: String? = null,
    metadataLine: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val title = video.title.takeIf { it.isNotBlank() && it != video.id } ?: "Video title unavailable"
    val thumbnail = video.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: "https://i.ytimg.com/vi/${video.id}/hqdefault.jpg"
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Open video") { onOpen(video.id) }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(Modifier.size(150.dp, 84.dp)) {
            if (thumbnail.isNotBlank()) {
                VideoThumbnail(thumbnail, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            video.durationSeconds?.takeIf { it > 0L }?.let {
                val total = it
                val label = if (total >= 3_600L) "%d:%02d:%02d".format(total / 3_600, (total % 3_600) / 60, total % 60)
                else "%d:%02d".format(total / 60, total % 60)
                Text(
                    label,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Column(Modifier.weight(1f).padding(top = 1.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!channelAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = channelAvatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(20.dp).clip(CircleShape)
                    )
                }
                Text(
                    channelName?.takeIf { it.isNotBlank() }
                        ?: if (video.channelId.isNullOrBlank()) "YouTube" else video.source.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!metadataLine.isNullOrBlank()) {
                Text(
                    metadataLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            VideoMenuButton(video.id, title, thumbnail)
            trailingContent?.invoke()
        }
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
