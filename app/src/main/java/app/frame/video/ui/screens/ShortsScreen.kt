package app.frame.video.ui.screens

import android.text.Html

import android.view.LayoutInflater
import app.frame.video.ui.components.shareVideo
import app.frame.video.ui.components.CommentsSheet
import app.frame.video.domain.provider.VideoComment
import app.frame.video.domain.provider.CommentProvider
import app.frame.video.R
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Comment
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.frame.video.core.provider.PlaybackResolution
import app.frame.video.core.player.PlaybackSession
import app.frame.video.domain.playback.PlaybackQueueEntry
import app.frame.video.domain.playback.PlaybackQueueMode
import app.frame.video.core.provider.ProviderManager
import app.frame.video.domain.LibraryRepository
import app.frame.video.data.local.ChannelEntity
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.ui.components.AddToPlaylistDialog
import app.frame.video.ui.components.VideoThumbnail
import app.frame.video.ui.components.VideoMenuButton
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.PlayerUiState
import app.frame.video.ui.viewmodel.PlayerViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.flowOf

/**
 * A vertical Shorts feed backed by the app-wide playback session. Inactive
 * pages render thumbnails; the selected page attaches the shared Media3 player.
 */
@Composable
fun ShortsScreen(
    discovery: DiscoveryViewModel,
    providers: ProviderManager,
    library: LibraryRepository,
    session: PlaybackSession,
    onOpenVideo: (String) -> Unit,
    onClose: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenChannel: (String) -> Unit = {},
    commentProvider: CommentProvider? = null
) {
    val feed by discovery.state.collectAsStateWithLifecycle()
    val shorts = feed.shortsVideos
    // Open on the Short that was tapped, when the queue was set up for it.
    val startPage = remember {
        val queue = session.state.value.queue
        if (queue.mode != PlaybackQueueMode.SHORTS) 0
        else shorts.indexOfFirst { it.videoId == queue.current?.videoId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { shorts.size })
    val sessionState by session.state.collectAsStateWithLifecycle()
    val metadataProvider = remember(providers) { providers.metadataProvider("newpipe") }

    LaunchedEffect(discovery) {
        discovery.ensureShortsLoaded()
    }

    LaunchedEffect(shorts) {
        if (shorts.isNotEmpty()) {
            val activeIndex = pagerState.currentPage.coerceIn(0, shorts.lastIndex)
            session.setQueue(
                entries = shorts.map { PlaybackQueueEntry(it.videoId, it.title.orEmpty(), it.thumbnailUrl, it.channelName) },
                mode = PlaybackQueueMode.SHORTS,
                startIndex = activeIndex
            )
        }
    }

    // Ask for more before the end is reached.
    LaunchedEffect(pagerState.currentPage, shorts.size) {
        if (shorts.isNotEmpty() && pagerState.currentPage >= shorts.size - 5) discovery.loadMoreShorts()
    }

    // Follow the player only when it moves on, not when more Shorts are added.
    LaunchedEffect(sessionState.currentVideoId) {
        val activeIndex = shorts.indexOfFirst { it.videoId == sessionState.currentVideoId }
        if (activeIndex >= 0 && activeIndex != pagerState.currentPage) {
            pagerState.animateScrollToPage(activeIndex)
        }
    }

    LaunchedEffect(pagerState.currentPage, shorts) {
        val nextVideo = shorts.getOrNull(pagerState.currentPage + 1) ?: return@LaunchedEffect
        try {
            withTimeoutOrNull(12_000) { providers.prefetchPlayback(nextVideo.videoId) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            shorts.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (feed.shortsLoading) {
                        CircularProgressIndicator(color = Color.White)
                        Text(
                            "Finding Shorts…",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                    } else {
                        Text(
                            "No Shorts available",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            feed.shortsError ?: "No public short-form videos were found.",
                            color = Color.White.copy(alpha = 0.76f),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Button(
                            onClick = discovery::refresh,
                            shape = CircleShape,
                            modifier = Modifier.padding(top = 16.dp).height(46.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Try again", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
            else -> VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 0,
                key = { page -> shorts[page].videoId }
            ) { page ->
                val video = shorts[page]
                if (page == pagerState.currentPage) {
                    val playerVm: PlayerViewModel = viewModel(
                        key = "shorts-${video.videoId}",
                        factory = viewModelFactory {
                            initializer { PlayerViewModel(video.videoId, providers, library) }
                        }
                    )
                    ShortsActivePage(
                        video = video,
                        index = page,
                        total = shorts.size,
                        vm = playerVm,
                        library = library,
                        session = session,
                        metadataProvider = metadataProvider,
                        onOpenVideo = onOpenVideo,
                        onOpenChannel = onOpenChannel,
                        commentProvider = commentProvider
                    )
                } else {
                    ShortsPreviewPage(video = video)
                }
            }
        }

        Row(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 10.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = { session.pause(); onClose() },
                modifier = Modifier.background(Color.Black.copy(alpha = 0.38f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Shorts", tint = Color.White)
            }
            Text("Shorts", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        IconButton(
            onClick = onOpenSearch,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 10.dp, top = 8.dp)
                .background(Color.Black.copy(alpha = 0.38f), CircleShape)
        ) {
            Icon(Icons.Default.Search, contentDescription = "Search videos", tint = Color.White)
        }
        val progress = if (sessionState.durationMs > 0L) {
            (sessionState.positionMs.toFloat() / sessionState.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                .padding(bottom = 4.dp)
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Box(
                Modifier.fillMaxWidth(progress).height(2.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun ShortsPreviewPage(video: VideoMetadataResult) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (!video.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ShortsActivePage(
    video: app.frame.video.domain.provider.VideoMetadataResult,
    index: Int,
    total: Int,
    vm: PlayerViewModel,
    library: LibraryRepository,
    session: PlaybackSession,
    metadataProvider: VideoProvider?,
    onOpenVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    commentProvider: CommentProvider?
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val liked by remember(video.videoId) { library.observeIsLiked(video.videoId) }
        .collectAsStateWithLifecycle(initialValue = false)
    val sessionState by session.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val channelId = video.channelId?.takeIf { it.isNotBlank() }
    val subscribedFlow = remember(channelId) {
        channelId?.let { library.observeIsSubscribed(it) } ?: flowOf(false)
    }
    val subscribed by subscribedFlow.collectAsStateWithLifecycle(initialValue = false)
    val context = LocalContext.current
    var showPlaylistPicker by remember(video.videoId) { mutableStateOf(false) }
    var description by remember(video.videoId) { mutableStateOf(video.description?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }) }
    var descriptionExpanded by remember(video.videoId) { mutableStateOf(false) }
    LaunchedEffect(video.videoId, metadataProvider) {
        if (description.isNullOrBlank()) {
            val metadata = try {
                withTimeoutOrNull(12_000L) { metadataProvider?.getVideoMetadata(video.videoId) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            description = metadata?.description?.takeIf { it.isNotBlank() }?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() } ?: description
        }
    }
    var muted by remember(video.videoId) { mutableStateOf(false) }
    LaunchedEffect(muted, video.videoId) { session.player.volume = if (muted) 0f else 1f }
    DisposableEffect(video.videoId) {
        onDispose { session.player.volume = 1f }
    }
    DisposableEffect(video.videoId) {
        onDispose {
            if (session.state.value.currentVideoId == video.videoId) session.pause()
        }
    }

    var showComments by remember(video.videoId) { mutableStateOf(false) }
    fun setLiked(value: Boolean) {
        scope.launch {
            try {
                library.ensureVideo(video.videoId, video.title, video.thumbnailUrl)
                library.setLiked(video.videoId, value)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // Stays behind the video until its first frame, so swiping never shows a black page.
        ShortsPreviewPage(video)
        when (val playback = state) {
            PlayerUiState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
            is PlayerUiState.Ready -> ShortsExoSurface(
                videoId = video.videoId,
                source = playback.source,
                vm = vm,
                session = session,
                onDoubleTap = { setLiked(true) }
            )
            is PlayerUiState.Failed -> Column(
                Modifier.align(Alignment.Center).fillMaxWidth()
                    .padding(start = 24.dp, end = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "This Short couldn't play",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    "This Short may be unavailable or in a format this device can’t decode.",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                IconButton(onClick = vm::load) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry playback", tint = Color.White)
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(120.dp).align(Alignment.TopCenter).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))))
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.35f).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f)))))
        Box(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(14.dp).size(44.dp).clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(role = Role.Button, onClickLabel = if (muted) "Unmute" else "Mute") { muted = !muted },
            contentAlignment = Alignment.Center
        ) {
            Icon(if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, contentDescription = if (muted) "Unmute" else "Mute", tint = Color.White, modifier = Modifier.size(22.dp))
        }

        val paused = sessionState.currentVideoId == video.videoId && !sessionState.isPlaying &&
            !sessionState.isBuffering && sessionState.error == null && state is PlayerUiState.Ready
        if (paused) Icon(
            Icons.Default.PlayArrow,
            contentDescription = "Paused",
            tint = Color.White,
            modifier = Modifier.align(Alignment.Center).size(72.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape).padding(12.dp)
        )

        if (sessionState.currentVideoId == video.videoId && sessionState.error != null) {
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth()
                    .padding(start = 24.dp, end = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "This Short couldn’t play. Try again or choose another video.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                IconButton(onClick = session::retryCurrent) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry Short", tint = Color.White)
                }
            }
        }

        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth(0.74f)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    Modifier.weight(1f).clickable(
                        enabled = channelId != null,
                        role = Role.Button,
                        onClickLabel = "Open ${video.channelName ?: "creator"} channel",
                        onClick = { channelId?.let(onOpenChannel) }
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!video.channelAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = video.channelAvatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(30.dp).clip(CircleShape)
                        )
                    }
                    Text(
                        video.channelName?.takeIf { it.isNotBlank() } ?: "",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (channelId != null) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                try {
                                    library.saveChannel(
                                        ChannelEntity(
                                            id = channelId,
                                            title = video.channelName?.takeIf { it.isNotBlank() } ?: "Channel",
                                            channelUrl = channelId,
                                            thumbnailUrl = video.channelAvatarUrl
                                        )
                                    )
                                    library.setSubscribed(channelId, !subscribed)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) { }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(if (subscribed) "Subscribed" else "Subscribe", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Text(
                video.title?.takeIf { it.isNotBlank() } ?: "Short video",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!description.isNullOrBlank()) {
                Column(
                    Modifier.fillMaxWidth().clickable(
                        role = Role.Button,
                        onClickLabel = if (descriptionExpanded) "Collapse Short description" else "Expand Short description",
                        onClick = { descriptionExpanded = !descriptionExpanded }
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        description.orEmpty(),
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (descriptionExpanded) 12 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (descriptionExpanded) "Show less" else "More",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            videoMetadataLine(video)?.let { meta ->
                Text(
                    meta,
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                .padding(end = 6.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShortsAction(
                if (liked) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                if (liked) "Liked" else "Like",
                onClickLabel = if (liked) "Unlike this Short" else "Like this Short"
            ) { setLiked(!liked) }
            if (commentProvider != null) ShortsAction(Icons.Default.Comment, "Comments") { showComments = true }
            ShortsAction(Icons.Default.PlaylistAdd, "Save") { showPlaylistPicker = true }
            ShortsAction(Icons.Default.Share, "Share") { shareVideo(context, video.videoId) }
            ShortsAction(Icons.Default.Info, "Details") { onOpenVideo(video.videoId) }
            VideoMenuButton(
                video.videoId, video.title ?: "Short video", video.thumbnailUrl,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.30f), CircleShape),
                tint = Color.White
            )
        }
    }

    if (showComments && commentProvider != null) {
        ShortsComments(video.videoId, commentProvider) { showComments = false }
    }
    if (showPlaylistPicker) {
        AddToPlaylistDialog(
            videoId = video.videoId,
            videoTitle = video.title,
            videoThumbnailUrl = video.thumbnailUrl,
            repository = library,
            onDismiss = { showPlaylistPicker = false }
        )
    }
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
private fun ShortsExoSurface(
    videoId: String,
    source: PlaybackResolution.Ready,
    vm: PlayerViewModel,
    session: PlaybackSession,
    onDoubleTap: () -> Unit
) {
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val lifecycleOwner = LocalLifecycleOwner.current
    val player = session.player

    LaunchedEffect(videoId, source.uri) {
        session.playQueued(PlaybackQueueEntry(videoId, ""), source, vm.positionMs)
    }

    LaunchedEffect(player, videoId) {
        while (true) {
            delay(5_000)
            if (player.currentMediaItem?.mediaId == videoId) {
                vm.positionMs = player.currentPosition
                vm.savePosition(player.currentPosition, player.duration)
            }
        }
    }

    var wasPlayingBeforeStop by remember(videoId) { mutableStateOf(false) }
    DisposableEffect(player, lifecycleOwner, videoId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> if (player.currentMediaItem?.mediaId == videoId) {
                    wasPlayingBeforeStop = player.isPlaying
                    vm.positionMs = player.currentPosition
                    vm.savePosition(player.currentPosition, player.duration)
                    session.pause()
                }
                Lifecycle.Event.ON_START -> if (
                    wasPlayingBeforeStop && player.currentMediaItem?.mediaId == videoId
                ) {
                    session.resume()
                    wasPlayingBeforeStop = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            if (player.currentMediaItem?.mediaId == videoId) {
                vm.positionMs = player.currentPosition
                vm.savePosition(player.currentPosition, player.duration)
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AndroidView(
        factory = {
            // A texture surface moves with the pager; the default surface can flash or lag while swiping.
            (LayoutInflater.from(it).inflate(R.layout.mini_player_view, null) as PlayerView).apply {
                this.player = player
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                keepScreenOn = true
            }
        },
        update = { it.player = player },
        modifier = Modifier.fillMaxSize()
    )
    Box(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Short video"
                onClick(label = "Play or pause") { session.togglePlayback(); true }
            }
            .pointerInput(videoId) {
                detectTapGestures(onTap = { session.togglePlayback() }, onDoubleTap = { doubleTap() })
            }
    )
}

@Composable
private fun ShortsAction(
    icon: ImageVector,
    label: String,
    onClickLabel: String = label,
    onClick: () -> Unit
) {
    Column(
        Modifier.widthIn(min = 56.dp).clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.48f), CircleShape).padding(11.dp)
        )
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ShortsComments(videoId: String, provider: CommentProvider, onDismiss: () -> Unit) {
    var comments by remember(videoId) { mutableStateOf<List<VideoComment>>(emptyList()) }
    var total by remember(videoId) { mutableStateOf<Long?>(null) }
    var next by remember(videoId) { mutableStateOf<Any?>(null) }
    var loading by remember(videoId) { mutableStateOf(true) }
    var loadingMore by remember(videoId) { mutableStateOf(false) }
    var message by remember(videoId) { mutableStateOf<String?>(null) }
    var attempt by remember(videoId) { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(videoId, attempt) {
        loading = true
        try {
            val page = provider.getComments(videoId)
            comments = page.comments
            total = page.totalCount
            next = page.nextPage
            message = if (page.comments.isEmpty()) "No comments yet." else null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            message = "Comments are unavailable for this Short."
        }
        loading = false
    }
    CommentsSheet(
        comments = comments,
        totalCount = total,
        loadingMore = loadingMore,
        hasMore = next != null,
        onLoadMore = {
            val token = next
            if (token != null && !loadingMore) {
                loadingMore = true
                scope.launch {
                    try {
                        val page = provider.getComments(videoId, token)
                        comments = comments + page.comments
                        next = page.nextPage
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // Loaded comments stay; the button allows another try.
                    }
                    loadingMore = false
                }
            }
        },
        onDismiss = onDismiss,
        loading = loading,
        message = message,
        onRetry = { attempt += 1 }
    )
}
