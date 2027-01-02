package app.frame.video.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.ui.components.AccentHeader
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.theme.frameColors
import app.frame.video.ui.viewmodel.ChannelDetailViewModel
import coil.compose.AsyncImage
import java.util.Locale

private enum class ChannelTabKind { HOME, VIDEOS, SHORTS }

private data class ChannelTabItem(val title: String, val kind: ChannelTabKind)

@Composable
fun ChannelDetailScreen(
    vm: ChannelDetailViewModel,
    onOpenVideo: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = frameColors
    val state by vm.state.collectAsStateWithLifecycle()
    val subscribed by vm.subscribed.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader(state.profile?.name ?: "Channel", onBack)
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            state.error != null -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Channel unavailable", color = colors.fg, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(state.error.orEmpty(), color = colors.dim, fontSize = 14.sp)
                FrameButton(text = "Try again", onClick = vm::load)
            }
            state.profile != null -> {
                val profile = state.profile!!
                val tabs = remember {
                    listOf(
                        ChannelTabItem("Home", ChannelTabKind.HOME),
                        ChannelTabItem("Videos", ChannelTabKind.VIDEOS),
                        ChannelTabItem("Shorts", ChannelTabKind.SHORTS)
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                                .height(120.dp).clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!profile.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = "${profile.name} avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(CircleShape)
                                )
                            } else {
                                Box(
                                    Modifier.size(72.dp).clip(CircleShape).background(colors.soft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(profile.name.take(1).uppercase(), color = colors.accentText, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        profile.name,
                                        color = colors.fg,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (profile.verified) {
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = "Verified channel",
                                            tint = colors.accentText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                profile.subscriberCount?.let {
                                    Text(
                                        "${formatChannelCount(it)} subscribers",
                                        color = colors.dim,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        if (!profile.description.isNullOrBlank()) {
                            Text(
                                profile.description.trim(),
                                color = colors.dim,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                        FrameButton(
                            text = if (subscribed) "Subscribed" else "Subscribe",
                            onClick = vm::toggleSubscription,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp).height(44.dp),
                            container = if (subscribed) colors.soft else colors.accent,
                            contentColor = if (subscribed) colors.fg else Color.White
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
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
                                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                            ) {
                                if (state.videos.isEmpty()) {
                                    item {
                                        Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                "No public videos are available for this channel.",
                                                color = colors.dim,
                                                fontSize = 14.sp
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
                            }
                            ChannelTabKind.SHORTS -> ChannelShortsTab(
                                shorts = state.shorts,
                                onOpenVideo = onOpenVideo
                            )
                        }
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
    val colors = frameColors
    if (videos.isEmpty() && shorts.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "No public videos or Shorts were returned for this channel.",
                color = colors.dim,
                fontSize = 14.sp,
                modifier = Modifier.padding(24.dp)
            )
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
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
                    color = colors.fg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(shorts, key = { it.videoId }) { short ->
                        Column(
                            Modifier.width(140.dp).clickable(role = Role.Button) { onOpenVideo(short.videoId) },
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(0.6f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.skeleton)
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
                                color = colors.fg,
                                fontSize = 13.sp,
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
    onOpenVideo: (String) -> Unit
) {
    val colors = frameColors
    if (shorts.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("No public Shorts are available for this channel.", color = colors.dim, fontSize = 14.sp)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(shorts, key = { it.videoId }) { short ->
            Column(
                Modifier.clickable(role = Role.Button) { onOpenVideo(short.videoId) },
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.skeleton)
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
                    color = colors.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatChannelCount(count: Long): String = when {
    count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
    count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}
