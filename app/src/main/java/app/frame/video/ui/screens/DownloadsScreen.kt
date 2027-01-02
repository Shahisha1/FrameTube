package app.frame.video.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.frame.video.data.download.DownloadItem
import app.frame.video.data.download.DownloadStatus
import app.frame.video.data.download.DownloadStore
import app.frame.video.ui.components.AccentHeader
import app.frame.video.ui.components.EmptyState
import app.frame.video.ui.components.FrameCard
import app.frame.video.ui.components.startDownload
import app.frame.video.ui.theme.frameColors
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DownloadsScreen(store: DownloadStore, onPlay: (String) -> Unit, onBack: () -> Unit) {
    val colors = frameColors
    var downloads by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pendingRemove by remember { mutableStateOf<DownloadItem?>(null) }
    LaunchedEffect(store) {
        while (isActive) {
            downloads = withContext(Dispatchers.IO) { store.list() }
            delay(1_000)
        }
    }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader("Downloads", onBack)
        if (downloads.isEmpty()) {
            EmptyState(
                title = "Nothing here yet",
                hint = "Use Download on any video to save it for offline playback. Downloads stay inside FrameTube and out of your gallery.",
                actionLabel = "Browse videos",
                onAction = onBack
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(downloads, key = { it.videoId }) { item ->
                    DownloadRow(
                        item = item,
                        onPlay = onPlay,
                        onRetry = { scope.launch { startDownload(context, store, item.videoId, item.title) } },
                        onRemove = { pendingRemove = item }
                    )
                }
            }
        }
    }
    pendingRemove?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Delete download?") },
            text = { Text(item.title) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRemove = null
                    scope.launch {
                        withContext(Dispatchers.IO) { store.remove(item.videoId) }
                        downloads = withContext(Dispatchers.IO) { store.list() }
                    }
                }) { Text("Delete", color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingRemove = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, onPlay: (String) -> Unit, onRetry: () -> Unit, onRemove: () -> Unit) {
    val colors = frameColors
    val status = when (item.status) {
        DownloadStatus.DONE -> "Available offline · ${item.downloadedBytes / 1_048_576} MB"
        DownloadStatus.RUNNING -> "Downloading"
        DownloadStatus.QUEUED -> "Waiting"
        DownloadStatus.FAILED -> item.error ?: "Download failed"
    }
    FrameCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                Modifier.size(128.dp, 72.dp).clip(RoundedCornerShape(8.dp)).background(colors.skeleton),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = "https://i.ytimg.com/vi/${item.videoId}/hqdefault.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.title,
                    color = colors.fg,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    status,
                    color = if (item.complete) colors.accentText else colors.dim,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.status == DownloadStatus.RUNNING || item.status == DownloadStatus.QUEUED) {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp).clip(CircleShape),
                        trackColor = colors.skeleton
                    )
                    Text(
                        if (item.totalBytes > 0) "${item.downloadedBytes / 1_048_576} / ${item.totalBytes / 1_048_576} MB"
                        else "${item.downloadedBytes / 1_048_576} MB downloaded",
                        color = colors.dim,
                        fontSize = 11.sp
                    )
                }
                if (item.complete) {
                    Row(
                        Modifier.padding(top = 4.dp).height(34.dp).clip(RoundedCornerShape(17.dp))
                            .background(colors.soft)
                            .clickable(role = Role.Button) { onPlay(item.videoId) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(17.dp))
                        Text("Play offline", color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (item.status == DownloadStatus.FAILED) {
                    IconButton(onClick = onRetry, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry download", tint = colors.dim, modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove download", tint = colors.dim, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
