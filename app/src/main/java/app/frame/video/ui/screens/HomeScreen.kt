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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.frame.video.domain.buildHomeSections
import app.frame.video.domain.filterRecommendations
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.components.VideoMenuButton
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.LibraryViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

private const val SHORTS_SHELF_SIZE = 12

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
                // Never swap the feed while the user is scrolled into it.
                if (listState.firstVisibleItemIndex == 0) discovery.refreshIfStale()
            }
        }
    }
    // Remembered across tab switches so an old request is not replayed on return.
    var handledScrollSignal by rememberSaveable { mutableStateOf(scrollToTopSignal) }
    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal != handledScrollSignal) {
            handledScrollSignal = scrollToTopSignal
            listState.animateScrollToItem(0)
        }
    }
    val feed by discovery.state.collectAsStateWithLifecycle()
    var selectedTopic by rememberSaveable { mutableStateOf("All") }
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

    LaunchedEffect(categories, feed.discoveryLoading) {
        if (!feed.discoveryLoading && selectedTopic != "All" && categories.none { it.second == selectedTopic }) selectedTopic = "All"
    }
    LaunchedEffect(selectedTopic, feed.topicVideos) {
        if (selectedTopic != "All" && selectedTopic !in feed.topicVideos && feed.topicLoading != selectedTopic) {
            discovery.loadTopic(selectedTopic)
        }
    }

    val shelfIds = remember(feed.shortsVideos, hideShorts) {
        if (hideShorts) emptySet() else feed.shortsVideos.take(SHORTS_SHELF_SIZE).mapTo(HashSet()) { it.videoId }
    }
    val sections = remember(feed.videos, feed.discoveredVideos, shelfIds, hideShorts, mutedKeywords, maxPerChannel) {
        buildHomeSections(feed.videos, feed.discoveredVideos, shelfIds, hideShorts, mutedKeywords, maxPerChannel)
    }
    val topicRecommendations = remember(selectedTopic, feed.topicVideos[selectedTopic], shelfIds, hideShorts, mutedKeywords, maxPerChannel) {
        if (selectedTopic == "All") emptyList() else {
            filterRecommendations(feed.topicVideos[selectedTopic].orEmpty(), hideShorts, mutedKeywords, maxPerChannel)
                .filterNot { it.videoId in shelfIds }
        }
    }
    val subscriptionSection = if (selectedTopic == "All") sections.subscriptions else emptyList()
    val activeVideos = if (selectedTopic == "All") sections.recommended else topicRecommendations
    val activeLoading = if (selectedTopic == "All") {
        feed.discoveryLoading && sections.recommended.isEmpty()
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
        feed.discoveryLoading, feed.discoveryLoadingMore, feed.discoveryHasMore, feed.discoveryMoreError,
        feed.topicLoading, feed.topicLoadingMore, feed.topicNextTokens[selectedTopic], feed.topicMoreErrors[selectedTopic]
    ) {
        if (!nearFeedEnd || activeVideos.isEmpty()) return@LaunchedEffect
        if (selectedTopic == "All") {
            if (!feed.discoveryLoading && !feed.discoveryLoadingMore && feed.discoveryHasMore &&
                feed.discoveryMoreError == null
            ) {
                discovery.loadMoreDiscovery()
            }
        } else if (feed.topicLoading != selectedTopic && feed.topicLoadingMore != selectedTopic &&
            feed.topicNextTokens.containsKey(selectedTopic) && feed.topicMoreErrors[selectedTopic] == null
        ) {
            discovery.loadMoreTopic(selectedTopic)
        }
    }

    PullToRefreshBox(
        isRefreshing = feed.loading || feed.discoveryLoading || feed.shortsLoading ||
            feed.topicLoading == selectedTopic,
        onRefresh = {
            if (selectedTopic == "All") discovery.refresh() else discovery.refreshTopic(selectedTopic)
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag("home-feed"),
            contentPadding = PaddingValues(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "home-topics") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (label, query) ->
                        FrameFilterChip(
                            label = label,
                            selected = selectedTopic == query,
                            onClick = {
                                selectedTopic = query
                                if (query != "All" && query !in feed.topicVideos) discovery.loadTopic(query)
                            }
                        )
                    }
                }
            }

            val refreshError = feed.discoveryError
            if (selectedTopic == "All" && refreshError != null && activeVideos.isNotEmpty()) {
                item(key = "home-refresh-error") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            refreshError,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { discovery.refresh() }) { Text("Try again") }
                    }
                }
            }

            if (subscriptionSection.isNotEmpty()) {
                item(key = "home-subscriptions-header") {
                    HomeSectionHeader("From your subscriptions", onSeeAll = onOpenChannels)
                }
                items(subscriptionSection, key = { "subscription-" + it.videoId }) { video ->
                    HomeFeedItem(video) { onOpenRecommendation(video.videoId, subscriptionSection) }
                }
                if (activeVideos.isNotEmpty()) {
                    item(key = "home-recommended-header") { HomeSectionHeader("Recommended") }
                }
            }

            when {
                activeLoading -> item(key = "home-loading") { HomeLoadingSkeleton(count = 2) }
                activeVideos.isEmpty() && subscriptionSection.isEmpty() -> item(key = "home-empty") {
                    val message = if (selectedTopic == "All") {
                        feed.discoveryError ?: "No videos are available right now."
                    } else {
                        feed.topicError ?: "No videos are available for this topic right now."
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(message, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Pull down to refresh or try one of these options.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (selectedTopic == "All") discovery.refresh() else discovery.refreshTopic(selectedTopic)
                                    },
                                    shape = CircleShape
                                ) { Text("Try again") }
                                OutlinedButton(
                                    onClick = {
                                        if (selectedTopic == "All") onOpenSearch() else onExploreTopic(selectedTopic)
                                    },
                                    shape = CircleShape
                                ) { Text(if (selectedTopic == "All") "Search videos" else "Search this topic") }
                                if (selectedTopic == "All") {
                                    OutlinedButton(onClick = onOpenChannels, shape = CircleShape) { Text("Browse subscriptions") }
                                }
                            }
                        }
                    }
                }
            }

            val firstBatch = activeVideos.take(6)
            val restBatch = activeVideos.drop(6)
            val keyPrefix = if (selectedTopic == "All") "recommendation-" else "topic-"
            items(firstBatch, key = { keyPrefix + it.videoId }) { video ->
                HomeFeedItem(video) { onOpenRecommendation(video.videoId, activeVideos) }
            }

            if (!hideShorts) {
                item(key = "home-shorts-shelf") { HomeShortsShelf(feed, onOpenShorts) }
            }

            items(restBatch, key = { keyPrefix + it.videoId }) { video ->
                HomeFeedItem(video) { onOpenRecommendation(video.videoId, activeVideos) }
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
                            OutlinedButton(
                                onClick = {
                                    if (feed.discoveryHasMore) discovery.loadMoreDiscovery() else discovery.refresh()
                                },
                                shape = CircleShape
                            ) { Text(if (feed.discoveryHasMore) "Try again" else "Refresh") }
                        }
                    }
                }
            } else if (feed.topicLoadingMore == selectedTopic) {
                item(key = "topic-loading-more") { HomeLoadingSkeleton(count = 1) }
            } else if (feed.topicMoreErrors[selectedTopic] != null) {
                item(key = "topic-load-more-error") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            feed.topicMoreErrors[selectedTopic].orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                if (feed.topicNextTokens.containsKey(selectedTopic)) {
                                    discovery.loadMoreTopic(selectedTopic)
                                } else {
                                    discovery.refreshTopic(selectedTopic)
                                }
                            },
                            shape = CircleShape
                        ) {
                            Text(if (feed.topicNextTokens.containsKey(selectedTopic)) "Try again" else "Refresh")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text("See all") }
    }
}

@Composable
private fun HomeFeedItem(video: VideoMetadataResult, onClick: () -> Unit) {
    HomeVideoItem(
        videoId = video.videoId,
        title = video.title?.takeIf { it.isNotBlank() } ?: "Untitled video",
        thumbnail = video.thumbnailUrl,
        channel = video.channelName ?: "YouTube",
        duration = video.durationSeconds,
        channelAvatar = video.channelAvatarUrl,
        metadataLine = videoMetadataLine(video),
        onClick = onClick
    )
}

@Composable
private fun HomeShortsShelf(
    feed: app.frame.video.ui.viewmodel.SubscriptionFeedUiState,
    onOpenShorts: (String?) -> Unit
) {
    when {
        feed.shortsVideos.isNotEmpty() -> Column(
            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp)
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
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(feed.shortsVideos.take(SHORTS_SHELF_SIZE), key = { "short-${it.videoId}" }) { short ->
                    Column(
                        Modifier.width(152.dp).clickable { onOpenShorts(short.videoId) },
                        verticalArrangement = Arrangement.spacedBy(7.dp)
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
                            short.title?.takeIf { it.isNotBlank() } ?: "Untitled Short",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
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
private fun HomeLoadingSkeleton(count: Int = 3) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "Loading videos" },
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        repeat(count) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                    Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(
                            Modifier.fillMaxWidth(0.86f).height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                        Box(
                            Modifier.fillMaxWidth(0.52f).height(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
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
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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
                            .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!channelAvatar.isNullOrBlank()) {
                    AsyncImage(
                        model = channelAvatar,
                        contentDescription = "$channel channel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                    )
                } else {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 19.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClickLabel = "Play video", onClick = onClick)
                    )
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
                VideoMenuButton(videoId, title, thumbnail)
            }
        }
    }
}
