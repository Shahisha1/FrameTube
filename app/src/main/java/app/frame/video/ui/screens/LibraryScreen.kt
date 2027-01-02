package app.frame.video.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.ui.components.FrameAvatar
import app.frame.video.ui.components.FrameCard
import app.frame.video.ui.components.FrameLinkRow
import app.frame.video.ui.components.VideoThumbnail
import app.frame.video.ui.theme.frameColors
import app.frame.video.ui.viewmodel.LibraryViewModel
import coil.compose.AsyncImage
import java.io.File

@Composable
fun LibraryScreen(
    vm: LibraryViewModel,
    profileName: String,
    profilePhotoPath: String,
    onOpenProfile: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenLiked: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHome: () -> Unit
) {
    val colors = frameColors
    val counts by vm.counts.collectAsStateWithLifecycle()
    val continueWatching by vm.continueWatching.collectAsStateWithLifecycle()
    val channels by vm.subscribedChannels.collectAsStateWithLifecycle()
    val signedIn = profileName.isNotBlank()
    val name = profileName.ifBlank { "Guest" }
    val links = listOf(
        "Downloads" to onOpenDownloads,
        "Playlists" to onOpenPlaylists,
        "Channels" to onOpenChannels,
        "Subscriptions" to onOpenSubscriptions,
        "Liked videos" to onOpenLiked,
        "Watch history" to onOpenHistory,
        "Settings" to onOpenSettings
    )

    Column(
        Modifier.fillMaxSize().background(colors.bg).verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        FrameCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FrameAvatar(
                        imageUrl = profilePhotoPath.takeIf { it.isNotBlank() },
                        name = name,
                        size = 72.dp,
                        modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "Edit profile", onClick = onOpenProfile),
                        background = colors.accent,
                        textColor = Color.White
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            name,
                            color = colors.fg,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(colors.soft)
                                .clickable(role = Role.Button, onClick = onOpenProfile)
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                if (signedIn) "Edit profile" else "Create account",
                                color = colors.accentText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth()) {
                    LibraryStat(counts = channels.size, label = "Subscribed", modifier = Modifier.weight(1f), onClick = onOpenSubscriptions)
                    LibraryStat(counts = counts.liked, label = "Liked", modifier = Modifier.weight(1f), onClick = onOpenLiked)
                    LibraryStat(counts = counts.watched, label = "Watched", modifier = Modifier.weight(1f), onClick = onOpenHistory)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Continue watching", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (continueWatching.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nothing watched yet. ", color = colors.dim, fontSize = 14.sp)
                Text(
                    "Watch something",
                    color = colors.accentText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onOpenHome)
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(continueWatching, key = { it.videoId }) { item ->
                    Column(
                        Modifier.width(150.dp).clickable(role = Role.Button, onClickLabel = "Play ${item.title}") {
                            onOpenVideo(item.videoId)
                        }
                    ) {
                        val title = item.title.takeIf { it.isNotBlank() && it != item.videoId } ?: "Untitled video"
                        Box(
                            Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(12.dp))
                                .background(colors.skeleton)
                        ) {
                            if (!item.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    placeholder = ColorPainter(colors.skeleton),
                                    error = ColorPainter(colors.skeleton),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (item.thumbnailUrl.isNullOrBlank()) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.dim,
                                    modifier = Modifier.align(Alignment.Center).size(26.dp)
                                )
                            }
                            Box(
                                Modifier.align(Alignment.BottomStart).fillMaxWidth(item.progress.coerceIn(0f, 1f))
                                    .height(3.dp).background(colors.accent)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            title,
                            color = colors.fg,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        FrameCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                links.forEachIndexed { index, (label, action) ->
                    FrameLinkRow(
                        label = label,
                        onClick = action,
                        showDivider = index != links.lastIndex
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LibraryStat(counts: Int, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = frameColors
    Column(
        modifier.height(52.dp).clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            counts.toString(),
            color = colors.fg,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(label, color = colors.dim, fontSize = 12.sp)
    }
}
