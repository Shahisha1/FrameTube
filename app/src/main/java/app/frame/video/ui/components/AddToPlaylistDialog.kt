package app.frame.video.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.data.local.PlaylistEntity
import app.frame.video.domain.LibraryRepository
import app.frame.video.ui.theme.frameColors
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
    val colors = frameColors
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
        containerColor = colors.card,
        titleContentColor = colors.fg,
        textContentColor = colors.fg,
        icon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = colors.accentText) },
        title = { Text("Save to playlist", fontSize = 19.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (playlists.isEmpty()) {
                    Text(
                        "No playlists yet. Create one to start collecting videos.",
                        color = colors.dim,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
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
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accent,
                                        checkmarkColor = Color.White,
                                        uncheckedColor = colors.dim
                                    )
                                )
                                Text(playlist.title, color = colors.fg, fontSize = 15.sp, maxLines = 2)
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
                    enabled = !creating,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.bg,
                        unfocusedContainerColor = colors.bg,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.line,
                        focusedTextColor = colors.fg,
                        unfocusedTextColor = colors.fg,
                        focusedLabelColor = colors.accentText,
                        unfocusedLabelColor = colors.dim,
                        cursorColor = colors.accent
                    )
                )
                FrameButton(
                    text = if (creating) "Creating…" else "Create and add",
                    onClick = {
                        val cleanName = newName.trim()
                        if (cleanName.isBlank()) {
                            error = "Playlist name cannot be empty."
                            return@FrameButton
                        }
                        if (creating) return@FrameButton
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
                )
                error?.let {
                    Text(it, color = colors.accentText, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = colors.accentText) }
        }
    )
}
