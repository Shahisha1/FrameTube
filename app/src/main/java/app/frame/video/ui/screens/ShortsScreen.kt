package app.frame.video.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.common.util.UnstableApi
import app.frame.video.core.player.PlaybackSession
import app.frame.video.core.provider.PlaybackResolution
import app.frame.video.core.provider.ProviderManager
import app.frame.video.domain.LibraryRepository
import app.frame.video.domain.playback.PlaybackQueueEntry
import app.frame.video.domain.playback.PlaybackQueueMode
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.ui.components.AddToPlaylistDialog
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.components.MediaScrim
import app.frame.video.ui.components.VideoMenuButton
import app.frame.video.ui.components.decodeHtmlEntities
import app.frame.video.ui.components.playbackErrorMessage
import app.frame.video.ui.theme.frameColors
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.PlayerUiState
import app.frame.video.ui.viewmodel.PlayerViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    onOpenSearch: () -> Unit = {}
) {
    val feed by discovery.state.collectAsStateWithLifecycle()
    val shorts = feed.shortsVideos
    val startPage = remember {
        val queue = session.state.value.queue
        if (queue.mode != PlaybackQueueMode.SHORTS) 0
        else shorts.indexOfFirst { it.videoId == queue.current?.videoId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { shorts.size })
    val sessionState by session.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(discovery) {
        discovery.ensureShortsLoaded()
    }

    LaunchedEffect(shorts) {
        if (shorts.isNotEmpty()) {
            val activeIndex = pagerState.currentPage.coerceIn(0, shorts.lastIndex)
            session.setQueue(
                entries = shorts.map { PlaybackQueueEntry(it.videoId, it.title.orEmpty(), it.thumbnailUrl) },
                mode = PlaybackQueueMode.SHORTS,
                startIndex = activeIndex
            )
        }
    }

    LaunchedEffect(pagerState.currentPage, shorts.size) {
        if (shorts.isNotEmpty() && pagerState.currentPage >= shorts.size - 5) discovery.loadMoreShorts()
    }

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

    val nextShort: () -> Unit = {
        val next = pagerState.currentPage + 1
        if (next <= shorts.lastIndex) {
            scope.launch { pagerState.animateScrollToPage(next) }
        } else {
            discovery.loadMoreShorts()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            shorts.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (feed.shortsLoading) {
                        CircularProgressIndicator(color = Color.White)
                        Text(
                            "Finding Shorts…",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                    } else {
                        Text(
                            "No Shorts available",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            feed.shortsError ?: "No public short-form videos were found.",
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        FrameButton(
                            text = "Try again",
                            onClick = discovery::refresh,
                            modifier = Modifier.padding(top = 16.dp),
                            container = Color.White,
                            contentColor = Color.Black
                        )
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
                        onOpenVideo = onOpenVideo,
                        onNext = nextShort
                    )
                } else {
                    ShortsPreviewPage(video = video)
                }
            }
        }

        Row(
            Modifier.align(Alignment.TopStart).statusBarsPadding()
                .padding(start = 16.dp, end = 12.dp, top = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Shorts",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.55f), blurRadius = 8f)),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.72f), CircleShape)
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search videos", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Box(Modifier.width(6.dp))
            IconButton(
                onClick = { session.pause(); onClose() },
                modifier = Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.72f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Shorts", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }

        val progress = if (sessionState.durationMs > 0L) {
            (sessionState.positionMs.toFloat() / sessionState.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp)
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Box(Modifier.fillMaxWidth(progress).height(2.dp).background(frameColors.accent))
        }
    }
}

@Composable
private fun ShortsPreviewPage(video: VideoMetadataResult) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (!video.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = decodeHtmlEntities(video.title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ShortsActivePage(
    video: VideoMetadataResult,
    index: Int,
    total: Int,
    vm: PlayerViewModel,
    library: LibraryRepository,
    session: PlaybackSession,
    onOpenVideo: (String) -> Unit,
    onNext: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val liked by remember(video.videoId) { library.observeIsLiked(video.videoId) }
        .collectAsStateWithLifecycle(initialValue = false)
    val sessionState by session.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showPlaylistPicker by remember(video.videoId) { mutableStateOf(false) }
    DisposableEffect(video.videoId) {
        onDispose {
            if (session.state.value.currentVideoId == video.videoId) session.pause()
        }
    }
    val textShadow = Shadow(Color.Black.copy(alpha = 0.7f), blurRadius = 8f)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (val playback = state) {
            PlayerUiState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
            is PlayerUiState.Ready -> ShortsExoSurface(
                videoId = video.videoId,
                source = playback.source,
                vm = vm,
                session = session
            )
            is PlayerUiState.Failed -> Column(
                Modifier.align(Alignment.Center).fillMaxWidth().padding(start = 24.dp, end = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "This Short couldn't play",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    playbackErrorMessage(playback.message),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                FrameButton(
                    text = "Try again",
                    onClick = vm::load,
                    container = Color.White,
                    contentColor = Color.Black
                )
            }
        }

        if (
            state is PlayerUiState.Ready &&
            sessionState.currentVideoId == video.videoId &&
            sessionState.error != null
        ) {
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth().padding(start = 24.dp, end = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "This Short couldn't play",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    playbackErrorMessage(sessionState.error),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                FrameButton(
                    text = "Try again",
                    onClick = session::retryCurrent,
                    container = Color.White,
                    contentColor = Color.Black
                )
            }
        }

        MediaScrim(Modifier.fillMaxSize())

        val currentAndPlaying = sessionState.currentVideoId == video.videoId && sessionState.isPlaying && state is PlayerUiState.Ready
        if (sessionState.currentVideoId == video.videoId && !sessionState.isPlaying && state is PlayerUiState.Ready) {
            Text(
                "Paused",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 90.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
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
                val channelName = decodeHtmlEntities(video.channelName).takeIf { it.isNotBlank() } ?: "Unknown channel"
                Text(
                    channelName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = textShadow)
                )
            }
            val shortTitle = decodeHtmlEntities(video.title).takeIf { it.isNotBlank() } ?: "Untitled Short"
            Text(
                shortTitle,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = textShadow)
            )
            videoMetadataLine(video)?.let { meta ->
                Text(
                    meta,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = textShadow)
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 8.dp, bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShortActionPill(
                label = if (liked) "Liked" else "Like",
                active = liked,
                onClick = {
                    scope.launch {
                        try {
                            library.ensureVideo(video.videoId, video.title, video.thumbnailUrl)
                            library.setLiked(video.videoId, !liked)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) { }
                    }
                }
            )
            ShortActionPill(label = "Save") { showPlaylistPicker = true }
            ShortActionPill(label = "Share") {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=${video.videoId}")
                }
                context.startActivity(Intent.createChooser(intent, "Share Short"))
            }
            ShortActionPill(label = "Details") { onOpenVideo(video.videoId) }
            ShortActionPill(label = "Next", onClick = onNext)
            VideoMenuButton(
                videoId = video.videoId,
                title = decodeHtmlEntities(video.title).takeIf { it.isNotBlank() } ?: "Untitled Short",
                thumbnailUrl = video.thumbnailUrl,
                modifier = Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.72f), CircleShape),
                tint = Color.White
            )
        }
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

@Composable
private fun ShortActionPill(label: String, active: Boolean = false, onClick: () -> Unit) {
    val colors = frameColors
    Box(
        Modifier.width(64.dp).defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (active) colors.accent else Color.Black.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = if (active) 0f else 0.22f), RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ShortsExoSurface(
    videoId: String,
    source: PlaybackResolution.Ready,
    vm: PlayerViewModel,
    session: PlaybackSession
) {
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
            PlayerView(it).apply {
                this.player = player
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                keepScreenOn = true
            }
        },
        update = { it.player = player },
        modifier = Modifier.fillMaxSize().clickable { session.togglePlayback() }
    )
}
