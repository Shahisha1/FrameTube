package app.frame.video.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.data.local.VideoEntity
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.LibraryViewModel
import coil.compose.AsyncImage

fun videoMetadataLine(video: VideoMetadataResult): String? {
    val parts = buildList {
        video.viewCount?.takeIf { it >= 0L }?.let { add("${compactVideoCount(it)} views") }
        video.textualUploadDate?.takeIf { it.isNotBlank() }?.let(::add)
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun compactVideoCount(value: Long): String = when {
    value >= 1_000_000_000L -> "%.1fB".format(value / 1_000_000_000.0)
    value >= 1_000_000L -> "%.1fM".format(value / 1_000_000.0)
    value >= 1_000L -> "%.1fK".format(value / 1_000.0)
    else -> value.toString()
}

@Composable
fun HomeScreen(
    vm: LibraryViewModel,
    discovery: DiscoveryViewModel,
    onOpenImport: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenSearch: () -> Unit,
    onExploreTopic: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenRecommendation: (String, List<VideoMetadataResult>) -> Unit = { id, _ -> onOpenVideo(id) },
    onOpenShorts: (String?) -> Unit = {},
    hideShorts: Boolean = false,
    mutedKeywords: String = "",
    maxPerChannel: Int = 3
) {
    val counts by vm.counts.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val continueItems by vm.continueWatching.collectAsStateWithLifecycle()
    val feed by discovery.state.collectAsStateWithLifecycle()
    var selectedTopic by remember { mutableStateOf("All") }
    val topics = remember(feed.topicQueries) { listOf("All") + feed.topicQueries }

    LaunchedEffect(topics) {
        if (selectedTopic != "All" && selectedTopic !in topics) selectedTopic = "All"
    }
    LaunchedEffect(selectedTopic, feed.topicVideos) {
        if (selectedTopic != "All" && selectedTopic !in feed.topicVideos && feed.topicLoading != selectedTopic) {
            discovery.loadTopic(selectedTopic)
        }
    }

    val allRecommendations = remember(feed.discoveredVideos, feed.videos, hideShorts, mutedKeywords, maxPerChannel) {
        app.frame.video.domain.filterRecommendations(
            feed.discoveredVideos.filterNot { candidate -> feed.videos.any { it.videoId == candidate.videoId } },
            hideShorts, mutedKeywords, maxPerChannel
        ).take(24)
    }
    val topicRecommendations = remember(selectedTopic, feed.topicVideos[selectedTopic], hideShorts, mutedKeywords, maxPerChannel) {
        if (selectedTopic == "All") emptyList() else {
            feed.topicVideos[selectedTopic]?.let {
                app.frame.video.domain.filterRecommendations(it, hideShorts, mutedKeywords, maxPerChannel).take(24)
            }.orEmpty()
        }
    }
    val subscribedUploads = remember(feed.videos, hideShorts, mutedKeywords, maxPerChannel) {
        app.frame.video.domain.filterRecommendations(feed.videos, hideShorts, mutedKeywords, maxPerChannel).take(8)
    }
    val continueVideos = remember(continueItems, recent) {
        val byId = recent.associateBy { it.id }
        continueItems.mapNotNull { item -> byId[item.videoId]?.let { item to it } }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topics.forEach { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = {
                            selectedTopic = topic
                            if (topic != "All" && topic !in feed.topicVideos) discovery.loadTopic(topic)
                        },
                        label = { Text(topic, maxLines = 1) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                            selectedLabelColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            }
        }

        if (!hideShorts && feed.shortsVideos.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shorts", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onOpenShorts(null) }) { Text("See all") }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(feed.shortsVideos.take(10), key = { "short-" + it.videoId }) { short ->
                            Column(
                                Modifier.width(148.dp).clickable { onOpenShorts(short.videoId) },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().aspectRatio(0.58f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (subscribedUploads.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("From your subscriptions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Recent uploads from channels you follow", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onOpenChannels) { Text("See all") }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(subscribedUploads, key = { "subscribed-${it.videoId}" }) { video ->
                        Column(
                            Modifier.width(224.dp).clickable { onOpenVideo(video.videoId) },
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (!video.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = video.thumbnailUrl,
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Text(
                                video.title?.takeIf { it.isNotBlank() } ?: "New upload",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                video.channelName ?: "Subscribed channel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (continueVideos.isNotEmpty()) {
            item {
                SectionHeading("Continue watching", onRefresh = null)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(continueVideos, key = { "continue-" + it.first.videoId }) { (item, video) ->
                        ContinueWatchingCard(
                            video = video,
                            progress = item.progress,
                            onClick = { onOpenVideo(video.id) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeading(
                title = if (selectedTopic == "All") feed.discoveryContext ?: "Recommended for you" else "Topic: $selectedTopic",
                onRefresh = if (selectedTopic == "All") discovery::refresh else null
            )
        }
        when {
            selectedTopic != "All" -> {
                val topicLoading = feed.topicLoading == selectedTopic
                when {
                    topicLoading && topicRecommendations.isEmpty() -> item { HomeLoadingSkeleton(count = 2) }
                    topicRecommendations.isEmpty() -> item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(feed.topicError ?: "No videos are available for this topic right now.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { discovery.loadTopic(selectedTopic) }) { Text("Try again") }
                                OutlinedButton(onClick = { onExploreTopic(selectedTopic) }) { Text("Search this topic") }
                            }
                        }
                    }
                    else -> items(topicRecommendations, key = { "topic-" + it.videoId }) { video ->
                        HomeVideoItem(
                            videoId = video.videoId,
                            title = video.title?.takeIf { it.isNotBlank() } ?: "Untitled video",
                            thumbnail = video.thumbnailUrl,
                            channel = video.channelName ?: "YouTube",
                            duration = video.durationSeconds,
                            channelAvatar = video.channelAvatarUrl,
                            metadataLine = videoMetadataLine(video),
                            onClick = { onOpenRecommendation(video.videoId, topicRecommendations) }
                        )
                    }
                }
            }
            feed.discoveryLoading && allRecommendations.isEmpty() -> item { HomeLoadingSkeleton() }
            allRecommendations.isEmpty() -> item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(feed.discoveryError ?: "No videos are available right now.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = discovery::refresh) { Text("Try again") }
                        OutlinedButton(onClick = onOpenSearch) { Text("Search videos") }
                    }
                    if (subscribedUploads.isEmpty()) {
                        OutlinedButton(onClick = onOpenChannels) { Text("Browse subscriptions") }
                    }
                }
            }
            else -> items(allRecommendations, key = { "recommendation-" + it.videoId }) { video ->
                HomeVideoItem(
                    videoId = video.videoId,
                    title = video.title?.takeIf { it.isNotBlank() } ?: "Untitled video",
                    thumbnail = video.thumbnailUrl,
                    channel = video.channelName ?: "YouTube",
                    duration = video.durationSeconds,
                    channelAvatar = video.channelAvatarUrl,
                    metadataLine = videoMetadataLine(video),
                    onClick = { onOpenRecommendation(video.videoId, allRecommendations) }
                )
            }
        }

        item {
            Text(
                "${counts.videos} saved videos · ${counts.channels} subscriptions · Stored on this device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
            )
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    video: VideoEntity,
    progress: Float,
    onClick: () -> Unit
) {
    Column(
        Modifier.width(224.dp).clickable(onClickLabel = "Resume video", onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (!video.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                Box(
                    Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
        Text(
            video.title.takeIf { it.isNotBlank() && it != video.id } ?: "Video ${video.id}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "Tap to resume",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeLoadingSkeleton(count: Int = 3) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(count) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.fillMaxWidth(0.85f).height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Box(
                            Modifier.fillMaxWidth(0.55f).height(11.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, onRefresh: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 17.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onRefresh != null) {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
            }
        }
    }
}

@Composable
fun HomeVideoItem(
    videoId: String,
    title: String,
    thumbnail: String?,
    channel: String,
    duration: Long?,
    channelAvatar: String? = null,
    metadataLine: String? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 13.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClickLabel = "Play video", onClick = onClick)
        ) {
            if (!thumbnail.isNullOrBlank()) {
                AsyncImage(
                    model = thumbnail,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            duration?.takeIf { it > 0L }?.let {
                val label = if (it >= 3600) "%d:%02d:%02d".format(it / 3600, (it % 3600) / 60, it % 60)
                    else "%d:%02d".format(it / 60, it % 60)
                Text(
                    label,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                        .background(Color.Black.copy(alpha = 0.88f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            if (!channelAvatar.isNullOrBlank()) {
                AsyncImage(
                    model = channelAvatar,
                    contentDescription = "$channel channel",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.padding(top = 1.dp).size(38.dp).clip(CircleShape)
                )
            } else {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.padding(top = 1.dp).size(38.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    channel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Video options")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Open video") },
                        onClick = { menuExpanded = false; onClick() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        onClick = {
                            menuExpanded = false
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=$videoId")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share video"))
                        }
                    )
                }
            }
        }
    }
}
