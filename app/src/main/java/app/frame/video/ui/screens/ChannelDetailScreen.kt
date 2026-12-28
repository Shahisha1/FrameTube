package app.frame.video.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.PlaylistSearchResult
import app.frame.video.ui.viewmodel.ChannelDetailViewModel
import app.frame.video.ui.components.FrameFilterChip
import coil.compose.AsyncImage
import java.util.Locale

private enum class ChannelTabKind { HOME, VIDEOS, SHORTS, PLAYLISTS }

private data class ChannelTabItem(val title: String, val kind: ChannelTabKind)

@Composable
fun ChannelDetailScreen(
    vm: ChannelDetailViewModel,
    onOpenVideo: (String) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val subscribed by vm.subscribed.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.error != null -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Channel unavailable", style = MaterialTheme.typography.titleLarge)
            Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = vm::load) { Text("Try again") }
        }
        state.profile != null -> {
            val profile = state.profile!!
            val tabs = remember {
                listOf(
                    ChannelTabItem("Home", ChannelTabKind.HOME),
                    ChannelTabItem("Videos", ChannelTabKind.VIDEOS),
                    ChannelTabItem("Shorts", ChannelTabKind.SHORTS),
                    ChannelTabItem("Playlists", ChannelTabKind.PLAYLISTS)
                )
            }
            var selectedTab by remember(profile.id) { mutableStateOf(0) }
            LaunchedEffect(tabs.size) {
                if (selectedTab >= tabs.size) selectedTab = 0
            }
            val safeTab = selectedTab.coerceIn(0, tabs.lastIndex)

            Column(Modifier.fillMaxSize()) {
                if (!profile.bannerUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = profile.bannerUrl,
                        contentDescription = "Channel banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                            .height(132.dp).clip(RoundedCornerShape(24.dp))
                    )
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!profile.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = "${profile.name} avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(82.dp).clip(CircleShape)
                            )
                        } else {
                            Box(
                                Modifier.size(82.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    profile.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (profile.verified) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = "Verified channel",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            profile.subscriberCount?.let {
                                Text(
                                    "${formatChannelCount(it)} subscribers",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    if (!profile.description.isNullOrBlank()) {
                        Text(
                            profile.description.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    Button(
                        onClick = vm::toggleSubscription,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp).height(46.dp),
                        shape = CircleShape,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (subscribed) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary,
                            contentColor = if (subscribed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(if (subscribed) "Subscribed" else "Subscribe")
                    }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { index, tab ->
                        FrameFilterChip(
                            label = tab.title,
                            selected = safeTab == index,
                            onClick = { selectedTab = index }
                        )
                    }
                }
                Box(Modifier.weight(1f)) {
                    when (tabs[safeTab].kind) {
                        ChannelTabKind.HOME -> ChannelHomeTab(
                            videos = state.videos,
                            shorts = state.shorts,
                            channelName = profile.name,
                            channelAvatar = profile.avatarUrl,
                            onOpenVideo = onOpenVideo
                        )
                        ChannelTabKind.VIDEOS -> LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                        ) {
                            if (state.videos.isEmpty()) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            "No public videos are available for this channel.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            items(state.videos, key = { it.videoId }) { video ->
                                HomeVideoItem(
                                    videoId = video.videoId,
                                    title = video.title?.takeIf { it.isNotBlank() } ?: "Video ${video.videoId}",
                                    thumbnail = video.thumbnailUrl,
                                    channel = profile.name,
                                    duration = video.durationSeconds,
                                    channelAvatar = profile.avatarUrl,
                                    metadataLine = videoMetadataLine(video),
                                    onClick = { onOpenVideo(video.videoId) }
                                )
                            }
                            if (state.videosNextPage != null || state.loadingMoreTab == "videos") {
                                item(key = "channel-videos-more") {
                                    ChannelLoadMore(
                                        loading = state.loadingMoreTab == "videos",
                                        error = if (state.loadingMoreTab == null) state.loadMoreError else null,
                                        onLoad = { vm.loadMore("videos") }
                                    )
                                }
                            }
                        }
                        ChannelTabKind.SHORTS -> ChannelShortsTab(
                            shorts = state.shorts,
                            loadingMore = state.loadingMoreTab == "shorts",
                            hasMore = state.shortsNextPage != null,
                            error = if (state.loadingMoreTab == null) state.loadMoreError else null,
                            onLoadMore = { vm.loadMore("shorts") },
                            onOpenVideo = onOpenVideo
                        )
                        ChannelTabKind.PLAYLISTS -> ChannelPlaylistsTab(
                            playlists = state.playlists,
                            loadingMore = state.loadingMoreTab == "playlists",
                            hasMore = state.playlistsNextPage != null,
                            error = if (state.loadingMoreTab == null) state.loadMoreError else null,
                            onLoadMore = { vm.loadMore("playlists") },
                            onOpenPlaylist = { url ->
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelHomeTab(
    videos: List<VideoMetadataResult>,
    shorts: List<VideoMetadataResult>,
    channelName: String,
    channelAvatar: String?,
    onOpenVideo: (String) -> Unit
) {
    if (videos.isEmpty() && shorts.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "No public videos or Shorts were returned for this channel.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
    ) {
        items(videos.take(4), key = { it.videoId }) { video ->
            HomeVideoItem(
                videoId = video.videoId,
                title = video.title?.takeIf { it.isNotBlank() } ?: "Video ${video.videoId}",
                thumbnail = video.thumbnailUrl,
                channel = channelName,
                duration = video.durationSeconds,
                channelAvatar = channelAvatar,
                metadataLine = videoMetadataLine(video),
                onClick = { onOpenVideo(video.videoId) }
            )
        }
        if (shorts.isNotEmpty()) {
            item {
                Text(
                    "Shorts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shorts, key = { it.videoId }) { short ->
                        Column(
                            Modifier.width(140.dp).clickable { onOpenVideo(short.videoId) },
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(0.6f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                if (!short.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = short.thumbnailUrl,
                                        contentDescription = short.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Text(
                                short.title?.takeIf { it.isNotBlank() } ?: "Short video",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelShortsTab(
    shorts: List<VideoMetadataResult>,
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    onLoadMore: () -> Unit,
    onOpenVideo: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        if (shorts.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No public Shorts are available for this channel.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                gridItems(shorts, key = { it.videoId }) { short ->
                    Column(
                        Modifier.clickable { onOpenVideo(short.videoId) },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            if (!short.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = short.thumbnailUrl,
                                    contentDescription = short.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            short.title?.takeIf { it.isNotBlank() } ?: "Short video",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (hasMore || loadingMore) ChannelLoadMore(loadingMore, error, onLoadMore)
    }
}

@Composable
private fun ChannelPlaylistsTab(
    playlists: List<PlaylistSearchResult>,
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    onLoadMore: () -> Unit,
    onOpenPlaylist: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        if (playlists.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No public playlists are available for this channel.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(playlists, key = { it.url }) { playlist ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist.url) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!playlist.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = playlist.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(112.dp, 64.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(Modifier.size(112.dp, 64.dp).clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(playlist.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Playlist", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (hasMore || loadingMore) ChannelLoadMore(loadingMore, error, onLoadMore)
    }
}

@Composable
private fun ChannelLoadMore(loading: Boolean, error: String?, onLoad: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onLoad, enabled = !loading, shape = CircleShape) {
            if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            else Text(if (error != null) "Try again" else "Load more")
        }
    }
}

private fun formatChannelCount(count: Long): String = when {
    count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
    count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}
