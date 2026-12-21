package app.frame.video.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.data.local.PlaylistEntity
import app.frame.video.domain.LibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Lets any screen add or remove a video from local playlists without leaving
 * playback. Playlist membership is observed from Room so the checkmarks stay
 * accurate even if the video appears in several playlists.
 */
@Composable
fun AddToPlaylistDialog(
    videoId: String,
    videoTitle: String?,
    videoThumbnailUrl: String?,
    repository: LibraryRepository,
    onDismiss: () -> Unit
) {
    val playlists by remember { repository.observePlaylists() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val memberPlaylistIds by remember(videoId) { repository.observePlaylistIdsForVideo(videoId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun ensureVideoAnd(block: suspend () -> Unit) {
        scope.launch {
            error = null
            try {
                repository.ensureVideo(videoId, videoTitle, videoThumbnailUrl)
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Could not update your playlists. Try again."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null) },
        title = { Text("Save to playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (playlists.isEmpty()) {
                    Text(
                        "No playlists yet. Create one to start collecting videos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            val checked = playlist.id in memberPlaylistIds
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (checked) {
                                        ensureVideoAnd { repository.removeVideoFromPlaylist(playlist.id, videoId) }
                                    } else {
                                        ensureVideoAnd { repository.addVideoToPlaylist(playlist.id, videoId) }
                                    }
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(playlist.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("New playlist") },
                    enabled = !creating
                )
                OutlinedButton(
                    onClick = {
                        val cleanName = newName.trim()
                        if (cleanName.isBlank()) {
                            error = "Playlist name cannot be empty."
                            return@OutlinedButton
                        }
                        scope.launch {
                            creating = true
                            error = null
                            try {
                                repository.ensureVideo(videoId, videoTitle, videoThumbnailUrl)
                                val playlist = PlaylistEntity(UUID.randomUUID().toString(), cleanName)
                                repository.savePlaylist(playlist)
                                repository.addVideoToPlaylist(playlist.id, videoId)
                                newName = ""
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                error = "Could not create the playlist. Try again."
                            } finally {
                                creating = false
                            }
                        }
                    },
                    enabled = !creating && newName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (creating) "Creating…" else "Create and add")
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
