package app.frame.video.ui.screens

import android.app.DownloadManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.frame.video.data.download.DownloadItem
import app.frame.video.data.download.DownloadStore
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DownloadsScreen(store: DownloadStore, onPlay: (Long) -> Unit) {
    var downloads by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(store) {
        while (isActive) {
            downloads = withContext(Dispatchers.IO) { store.list() }
            delay(1_500)
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Downloads", style = MaterialTheme.typography.headlineMedium)
                Text("Saved inside FrameTube for offline playback. These videos stay out of your public gallery.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (downloads.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(38.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Nothing saved yet", style = MaterialTheme.typography.titleMedium)
                    Text("Use Download on a video to keep an offline copy here.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            items(downloads, key = { it.id }) { item ->
                DownloadRow(item, onPlay) {
                    scope.launch {
                        withContext(Dispatchers.IO) { store.remove(item.id) }
                        downloads = withContext(Dispatchers.IO) { store.list() }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, onPlay: (Long) -> Unit, onRemove: () -> Unit) {
    val status = when (item.status) {
        DownloadManager.STATUS_SUCCESSFUL -> "Available offline"
        DownloadManager.STATUS_RUNNING -> "Downloading"
        DownloadManager.STATUS_PENDING -> "Waiting"
        DownloadManager.STATUS_PAUSED -> "Paused"
        else -> "Download failed · code ${item.reason}"
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (item.videoId != null) {
                AsyncImage(model = "https://i.ytimg.com/vi/${item.videoId}/hqdefault.jpg", contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.size(112.dp, 70.dp).clip(RoundedCornerShape(9.dp)))
            } else {
                Box(Modifier.size(112.dp, 70.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.status == DownloadManager.STATUS_RUNNING || item.status == DownloadManager.STATUS_PENDING || item.status == DownloadManager.STATUS_PAUSED) {
                    LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
                    Text(if (item.totalBytes > 0) "${item.downloadedBytes / 1_048_576} / ${item.totalBytes / 1_048_576} MB"
                        else "${item.downloadedBytes / 1_048_576} MB downloaded",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (item.complete) TextButton(onClick = { onPlay(item.id) }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("Play offline", modifier = Modifier.padding(start = 5.dp))
                }
            }
            IconButton(onClick = onRemove) { Icon(Icons.Default.DeleteOutline, contentDescription = "Remove download") }
        }
        HorizontalDivider(Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
