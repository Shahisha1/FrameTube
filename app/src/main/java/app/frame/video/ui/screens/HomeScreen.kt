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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.ui.components.FrameAvatar
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.components.FrameCard
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.components.VideoMenuButton
import app.frame.video.ui.theme.frameColors
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.LibraryViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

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
    val colors = frameColors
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

    PullToRefreshBox(
        isRefreshing = feed.loading || feed.discoveryLoading || feed.shortsLoading,
        onRefresh = discovery::refresh,
        modifier = Modifier.fillMaxSize().background(colors.bg)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "home-topics") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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

            when {
                activeLoading -> item(key = "home-loading") { HomeLoadingSkeleton(count = 2) }
                activeVideos.isEmpty() -> item(key = "home-empty") {
                    val message = if (selectedTopic == "All") {
                        feed.discoveryError ?: "No videos are available right now."
                    } else {
                        feed.topicError ?: "No videos are available for this topic right now."
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedTopic == "All") "Nothing to show right now" else "Nothing in ${categories.firstOrNull { it.second == selectedTopic }?.first ?: "this topic"} yet",
                            color = colors.fg,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "$message Pull down to refresh or try another option.",
                            color = colors.dim,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        FrameButton(
                            text = "Try again",
                            onClick = {
                                if (selectedTopic == "All") discovery.refresh() else discovery.loadTopic(selectedTopic)
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FrameButton(
                                text = if (selectedTopic == "All") "Search videos" else "Search this topic",
                                onClick = {
                                    if (selectedTopic == "All") onOpenSearch() else onExploreTopic(selectedTopic)
                                },
                                container = colors.card,
                                contentColor = colors.fg
                            )
                            if (selectedTopic != "All") {
                                FrameButton(
                                    text = "All topics",
                                    onClick = { selectedTopic = "All" },
                                    container = colors.card,
                                    contentColor = colors.fg
                                )
                            }
                        }
                        if (selectedTopic == "All" && subscribedUploads.isEmpty()) {
                            FrameButton(
                                text = "Browse subscriptions",
                                onClick = onOpenChannels,
                                container = colors.card,
                                contentColor = colors.fg
                            )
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
                item(key = "home-shorts-shelf") { HomeShortsShelf(feed, onOpenShorts) }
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
                                color = colors.dim,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            FrameButton(
                                text = "Try again",
                                onClick = discovery::loadMoreDiscovery,
                                container = colors.card,
                                contentColor = colors.fg
                            )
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
    val colors = frameColors
    when {
        feed.shortsVideos.isNotEmpty() -> Column(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Shorts",
                    modifier = Modifier.weight(1f),
                    color = colors.fg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "See all",
                    color = colors.accentText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(role = Role.Button) { onOpenShorts(null) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(feed.shortsVideos.take(12), key = { "short-${it.videoId}" }) { short ->
                    Column(
                        Modifier.width(140.dp).clickable(role = Role.Button) { onOpenShorts(short.videoId) },
                        verticalArrangement = Arrangement.spacedBy(7.dp)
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
                            Text(
                                "SHORTS",
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.75f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            short.title?.takeIf { it.isNotBlank() } ?: "Untitled Short",
                            color = colors.fg,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            short.channelName?.takeIf { it.isNotBlank() } ?: "YouTube",
                            color = colors.dim,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        feed.shortsLoading -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Shorts", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Finding short videos…", color = colors.dim, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HomeLoadingSkeleton(count: Int = 3) {
    val colors = frameColors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            FrameCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(colors.skeleton)
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.skeleton))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier.fillMaxWidth(0.86f).height(14.dp)
                                    .clip(RoundedCornerShape(7.dp)).background(colors.skeleton)
                            )
                            Box(
                                Modifier.fillMaxWidth(0.45f).height(11.dp)
                                    .clip(RoundedCornerShape(6.dp)).background(colors.skeleton)
                            )
                        }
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
    val colors = frameColors
    FrameCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .background(colors.skeleton)
                    .clickable(role = Role.Button, onClickLabel = "Play video", onClick = onClick)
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
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!channelAvatar.isNullOrBlank()) {
                    AsyncImage(
                        model = channelAvatar,
                        contentDescription = "$channel channel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                    )
                } else {
                    FrameAvatar(
                        imageUrl = null,
                        name = channel,
                        size = 40.dp,
                        background = colors.accent,
                        textColor = Color.White
                    )
                }
                Column(
                    Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Play video", onClick = onClick)
                        .padding(top = 1.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        title,
                        color = colors.fg,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            channel,
                            color = colors.dim,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (!metadataLine.isNullOrBlank()) {
                        Text(
                            metadataLine,
                            color = colors.dim,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                VideoMenuButton(
                    videoId = videoId,
                    title = title,
                    thumbnailUrl = thumbnail,
                    modifier = Modifier.size(44.dp),
                    tint = colors.dim
                )
            }
        }
    }
}
