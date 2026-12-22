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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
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

@OptIn(ExperimentalMaterial3Api::class)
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
    maxPerChannel: Int = 3,
    scrollToTopSignal: Int = 0
) {
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5 * 60 * 1000L)
                discovery.refreshIfStale()
            }
        }
    }
    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > 0) listState.animateScrollToItem(0)
    }
    val feed by discovery.state.collectAsStateWithLifecycle()
    var selectedTopic by remember { mutableStateOf("All") }
    val categories = remember(feed.topicQueries) {
        listOf(
            "All" to "All",
            "Movies" to "movie trailers and scenes",
            "Music" to "music videos",
            "Gaming" to "gaming videos",
            "News" to "latest news",
            "Sports" to "sports highlights",
            "Learning" to "educational videos",
            "Podcasts" to "podcasts"
        ) + feed.topicQueries.map { it to it }.distinctBy { it.second }
    }
    val categoryLabel = categories.firstOrNull { it.second == selectedTopic }?.first ?: selectedTopic

    LaunchedEffect(categories) {
        if (selectedTopic != "All" && categories.none { it.second == selectedTopic }) selectedTopic = "All"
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
        )
    }
    val topicRecommendations = remember(selectedTopic, feed.topicVideos[selectedTopic], hideShorts, mutedKeywords, maxPerChannel) {
        if (selectedTopic == "All") emptyList() else {
            feed.topicVideos[selectedTopic]?.let {
                app.frame.video.domain.filterRecommendations(it, hideShorts, mutedKeywords, maxPerChannel)
            }.orEmpty()
        }
    }
    val subscribedUploads = remember(feed.videos, hideShorts, mutedKeywords, maxPerChannel) {
        app.frame.video.domain.filterRecommendations(feed.videos, hideShorts, mutedKeywords, maxPerChannel).take(8)
    }
    val activeVideos = if (selectedTopic == "All") allRecommendations else topicRecommendations
    val activeLoading = if (selectedTopic == "All") {
        feed.discoveryLoading && allRecommendations.isEmpty()
    } else {
        feed.topicLoading == selectedTopic && topicRecommendations.isEmpty()
    }
    val nearFeedEnd by remember(selectedTopic) {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(
        nearFeedEnd, selectedTopic, activeVideos.size,
        feed.discoveryLoading, feed.discoveryLoadingMore, feed.discoveryHasMore,
        feed.topicLoading, feed.topicLoadingMore, feed.topicNextTokens[selectedTopic]
    ) {
        if (!nearFeedEnd || activeVideos.isEmpty()) return@LaunchedEffect
        if (selectedTopic == "All") {
            if (!feed.discoveryLoading && !feed.discoveryLoadingMore && feed.discoveryHasMore) {
                discovery.loadMoreDiscovery()
            }
        } else if (feed.topicLoading != selectedTopic && feed.topicLoadingMore != selectedTopic &&
            feed.topicNextTokens.containsKey(selectedTopic)
        ) {
            discovery.loadMoreTopic(selectedTopic)
        }
    }

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = feed.loading || feed.discoveryLoading || feed.shortsLoading,
        onRefresh = discovery::refresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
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
                    categories.forEach { (label, query) ->
                        FilterChip(
                            selected = selectedTopic == query,
                            onClick = {
                                selectedTopic = query
                                if (query != "All" && query !in feed.topicVideos) discovery.loadTopic(query)
                            },
                            label = { Text(label, maxLines = 1) },
                            shape = RoundedCornerShape(10.dp),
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

            when {
                activeLoading -> item { HomeLoadingSkeleton(count = 2) }
                activeVideos.isEmpty() -> item {
                    val message = if (selectedTopic == "All") {
                        feed.discoveryError ?: "No videos are available right now."
                    } else {
                        feed.topicError ?: "No videos are available for this topic right now."
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                if (selectedTopic == "All") discovery.refresh() else discovery.loadTopic(selectedTopic)
                            }) { Text("Try again") }
                            OutlinedButton(onClick = {
                                if (selectedTopic == "All") onOpenSearch() else onExploreTopic(selectedTopic)
                            }) { Text(if (selectedTopic == "All") "Search videos" else "Search this topic") }
                        }
                        if (selectedTopic == "All" && subscribedUploads.isEmpty()) {
                            OutlinedButton(onClick = onOpenChannels) { Text("Browse subscriptions") }
                        }
                    }
                }
            }

            val firstBatch = activeVideos.take(6)
            val restBatch = activeVideos.drop(6)
            val keyPrefix = if (selectedTopic == "All") "recommendation-" else "topic-"
            items(firstBatch, key = { keyPrefix + it.videoId }) { video ->
                HomeVideoItem(
                    videoId = video.videoId,
                    title = video.title?.takeIf { it.isNotBlank() } ?: "Untitled video",
                    thumbnail = video.thumbnailUrl,
                    channel = video.channelName ?: "YouTube",
                    duration = video.durationSeconds,
                    channelAvatar = video.channelAvatarUrl,
                    metadataLine = videoMetadataLine(video),
                    onClick = { onOpenRecommendation(video.videoId, activeVideos) }
                )
            }

            if (!hideShorts) {
                item { HomeShortsShelf(feed, onOpenShorts) }
            }

            items(restBatch, key = { keyPrefix + it.videoId }) { video ->
                HomeVideoItem(
                    videoId = video.videoId,
                    title = video.title?.takeIf { it.isNotBlank() } ?: "Untitled video",
                    thumbnail = video.thumbnailUrl,
                    channel = video.channelName ?: "YouTube",
                    duration = video.durationSeconds,
                    channelAvatar = video.channelAvatarUrl,
                    metadataLine = videoMetadataLine(video),
                    onClick = { onOpenRecommendation(video.videoId, activeVideos) }
                )
            }

            if (selectedTopic == "All") {
                if (feed.discoveryLoadingMore) {
                    item(key = "home-loading-more") { HomeLoadingSkeleton(count = 1) }
                } else if (feed.discoveryMoreError != null) {
                    item(key = "home-load-more-error") {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                feed.discoveryMoreError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = discovery::loadMoreDiscovery) { Text("Try again") }
                        }
                    }
                }
            } else if (feed.topicLoadingMore == selectedTopic) {
                item(key = "topic-loading-more") { HomeLoadingSkeleton(count = 1) }
            }
        }
    }
}

@Composable
private fun HomeShortsShelf(
    feed: app.frame.video.ui.viewmodel.SubscriptionFeedUiState,
    onOpenShorts: (String?) -> Unit
) {
    when {
        feed.shortsVideos.isNotEmpty() -> Column(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Shorts",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onOpenShorts(null) }) { Text("See all") }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(feed.shortsVideos.take(12), key = { "short-${it.videoId}" }) { short ->
                    Column(
                        Modifier.width(148.dp).clickable { onOpenShorts(short.videoId) },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(12.dp))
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
                            Text(
                                "SHORTS",
                                modifier = Modifier.align(Alignment.BottomStart).padding(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            short.title?.takeIf { it.isNotBlank() } ?: "Untitled Short",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            short.channelName?.takeIf { it.isNotBlank() } ?: "YouTube",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        feed.shortsLoading -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Shorts", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Finding short videos…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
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
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.86f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!channelAvatar.isNullOrBlank()) {
                    AsyncImage(
                        model = channelAvatar,
                        contentDescription = "$channel channel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(36.dp).clip(CircleShape)
                    )
                } else {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        channel,
                        style = MaterialTheme.typography.bodyMedium,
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
}
