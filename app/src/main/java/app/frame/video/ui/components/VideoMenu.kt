package app.frame.video.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.frame.video.core.player.PlaybackSession
import app.frame.video.data.download.DownloadStore
import app.frame.video.domain.LibraryRepository
import app.frame.video.domain.playback.PlaybackQueueEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** App-wide services behind every video's menu, so each list does not pass them down. */
class VideoActions(
    val library: LibraryRepository,
    val session: PlaybackSession,
    val downloads: DownloadStore,
    val onNotInterested: (String) -> Unit = {}
)

val LocalVideoActions = staticCompositionLocalOf<VideoActions?> { null }

/** The one dropdown style used across the app. */
@Composable
fun FrameMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.width(232.dp),
        offset = DpOffset(0.dp, 6.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        content = content
    )
}

@Composable
fun FrameMenuItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        },
        onClick = onClick
    )
}

suspend fun startDownload(context: Context, downloads: DownloadStore, videoId: String, title: String) {
    val message = try {
        if (downloads.enqueueVideo(videoId, title)) "Downloading in FrameTube" else "Already in your downloads"
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        error.message ?: "Could not start the download."
    }
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

fun shareVideo(context: Context, videoId: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=$videoId")
    }
    context.startActivity(Intent.createChooser(intent, "Share video"))
}

/** Menu entries shared by video cards, rows, Shorts and the watch page. */
@Composable
fun VideoMenuEntries(
    videoId: String,
    title: String,
    thumbnailUrl: String?,
    onDismiss: () -> Unit,
    onSaveToPlaylist: () -> Unit
) {
    val actions = LocalVideoActions.current ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val entry = PlaybackQueueEntry(videoId, title, thumbnailUrl)
    FrameMenuItem("Play next", Icons.Default.QueuePlayNext) {
        onDismiss(); actions.session.addToQueue(entry, playNext = true); toast("Will play next")
    }
    FrameMenuItem("Add to queue", Icons.Default.AddToQueue) {
        onDismiss(); actions.session.addToQueue(entry); toast("Added to queue")
    }
    FrameMenuItem("Save to Watch later", Icons.Default.BookmarkAdd) {
        onDismiss()
        scope.launch {
            try {
                val added = actions.library.saveToWatchLater(videoId, title, thumbnailUrl)
                toast(if (added) "Saved to Watch later" else "Already in Watch later")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                toast(error.message ?: "Could not save this video.")
            }
        }
    }
    FrameMenuItem("Not interested", Icons.Default.RemoveCircleOutline) {
        onDismiss()
        actions.onNotInterested(videoId)
        toast("Removed from recommendations")
    }
    FrameMenuItem("Save to playlist", Icons.Default.PlaylistAdd) { onDismiss(); onSaveToPlaylist() }
    FrameMenuItem("Download", Icons.Default.Download) {
        // Launch before dismissing so the menu's scope is still alive to start the work.
        scope.launch {
            startDownload(context, actions.downloads, videoId, title)
            onDismiss()
        }
    }
    FrameMenuItem("Share", Icons.Default.Share) { onDismiss(); shareVideo(context, videoId) }
    FrameMenuItem("Copy link", Icons.Default.ContentCopy) {
        onDismiss()
        context.getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("Video link", "https://www.youtube.com/watch?v=$videoId"))
        toast("Link copied")
    }
}

/** Three-dot button with the full video menu. */
@Composable
fun VideoMenuButton(
    videoId: String,
    title: String,
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val actions = LocalVideoActions.current ?: return
    var expanded by remember { mutableStateOf(false) }
    var showPlaylists by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = modifier.size(40.dp)) {
            Icon(Icons.Default.MoreVert, contentDescription = "Video options", tint = tint)
        }
        FrameMenu(expanded, { expanded = false }) {
            VideoMenuEntries(videoId, title, thumbnailUrl, { expanded = false }) { showPlaylists = true }
        }
    }
    if (showPlaylists) {
        AddToPlaylistDialog(videoId, title, thumbnailUrl, actions.library) { showPlaylists = false }
    }
}
