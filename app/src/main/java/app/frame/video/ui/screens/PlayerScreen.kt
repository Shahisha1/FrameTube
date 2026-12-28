package app.frame.video.ui.screens

import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import app.frame.video.ui.components.PlayerSeekBar
import app.frame.video.ui.components.WatchLayout
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.text.style.TextOverflow
import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import app.frame.video.ui.components.PlayerSeekBar
import app.frame.video.ui.components.WatchLayout
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.text.style.TextOverflow
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.ui.PlayerView
import app.frame.video.core.datastore.FramePreferences
import app.frame.video.core.provider.PlaybackResolution
import app.frame.video.core.player.PlaybackSession
import app.frame.video.data.local.ChannelEntity
import app.frame.video.data.download.DownloadStore
import app.frame.video.data.sponsorblock.SponsorBlockClient
import app.frame.video.data.sponsorblock.SponsorSegment
import app.frame.video.domain.LibraryRepository
import app.frame.video.domain.PlaybackSpeed
import app.frame.video.domain.parseChapters
import app.frame.video.domain.playback.PlaybackQueueEntry
import app.frame.video.domain.playback.PlaybackQueueMode
import app.frame.video.domain.playback.PlaybackRepeatMode
import app.frame.video.domain.provider.ChannelProfile
import app.frame.video.domain.provider.ChannelProvider
import app.frame.video.domain.provider.CommentProvider
import app.frame.video.domain.provider.CommentsUnavailableException
import app.frame.video.domain.provider.VideoComment
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.ui.components.AddToPlaylistDialog
import app.frame.video.ui.components.ChapterList
import app.frame.video.ui.components.CommentsSheet
import app.frame.video.ui.components.CommentsSummary
import app.frame.video.ui.components.RelatedVideoRow
import app.frame.video.ui.components.WatchHeader
import app.frame.video.ui.components.FrameMenu
import app.frame.video.ui.components.FrameMenuItem
import app.frame.video.ui.components.VideoMenuEntries
import app.frame.video.ui.components.startDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import app.frame.video.ui.components.formatDisplayDate
import app.frame.video.ui.viewmodel.PlayerUiState
import app.frame.video.ui.viewmodel.PlayerViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PlayerScreen(
    videoId: String,
    vm: PlayerViewModel,
    session: PlaybackSession,
    preferences: FramePreferences,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onQueueItemChanged: (String) -> Unit,
    library: LibraryRepository,
    downloadStore: DownloadStore,
    metadataProvider: VideoProvider,
    channelProvider: ChannelProvider,
    onOpenChannel: (String) -> Unit,
    isInPip: Boolean = false,
    onEnterPip: (() -> Unit)? = null,
    onPipEligibleChanged: (Boolean) -> Unit = {},
    commentProvider: CommentProvider? = null,
    onOpenRelated: (String) -> Unit = onQueueItemChanged
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.state.collectAsStateWithLifecycle()
    val sessionState by session.state.collectAsStateWithLifecycle()
    var showPlaylistPicker by remember(videoId) { mutableStateOf(false) }
    var showComments by remember(videoId) { mutableStateOf(false) }
    var showQueue by remember(videoId) { mutableStateOf(false) }
    var showMoreMenu by remember(videoId) { mutableStateOf(false) }
    val liked by remember(videoId) { library.observeIsLiked(videoId) }.collectAsStateWithLifecycle(initialValue = false)
    var fullscreen by remember(videoId) { mutableStateOf(false) }
    val deArrowEnabled by preferences.deArrowEnabled.collectAsStateWithLifecycle(initialValue = false)
    val returnDislikeEnabled by preferences.returnDislikeEnabled.collectAsStateWithLifecycle(initialValue = false)
    val communityTitle by vm.communityTitle.collectAsStateWithLifecycle()
    val votes by vm.votes.collectAsStateWithLifecycle()

    val metadata by produceState<VideoMetadataResult?>(initialValue = null, videoId) {
        try {
            value = metadataProvider.getVideoMetadata(videoId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            value = null
        }
    }
    LaunchedEffect(deArrowEnabled, videoId) {
        if (deArrowEnabled) vm.loadCommunityTitle()
    }
    LaunchedEffect(returnDislikeEnabled, videoId) {
        if (returnDislikeEnabled) vm.loadVotes()
    }
    val videoTitle = (if (deArrowEnabled) communityTitle else null)?.takeIf { it.isNotBlank() }
        ?: metadata?.title?.takeIf { it.isNotBlank() }
        ?: "Video"
    LaunchedEffect(videoId, metadata?.title, metadata?.thumbnailUrl) {
        val title = metadata?.title?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        session.updateCurrentMetadata(videoId, title, metadata?.thumbnailUrl, metadata?.channelName)
    }
    val metadataLine = metadata?.let { info ->
        listOfNotNull(
            info.viewCount?.takeIf { it >= 0L }?.let { "${compactVideoCount(it)} views" },
            formatDisplayDate(info.textualUploadDate)
        ).joinToString(" · ")
    }?.takeIf { it.isNotBlank() }
    val chapters = remember(metadata?.description, metadata?.durationSeconds) {
        parseChapters(metadata?.description, metadata?.durationSeconds)
    }

    var comments by remember(videoId) { mutableStateOf<List<VideoComment>>(emptyList()) }
    var commentTotal by remember(videoId) { mutableStateOf<Long?>(null) }
    var commentNextPage by remember(videoId) { mutableStateOf<Any?>(null) }
    var commentsLoading by remember(videoId) { mutableStateOf(commentProvider != null) }
    var commentsUnavailable by remember(videoId) { mutableStateOf(commentProvider == null) }
    var commentsLoadingMore by remember(videoId) { mutableStateOf(false) }
    LaunchedEffect(videoId, commentProvider) {
        val provider = commentProvider
        if (provider == null) {
            commentsLoading = false
            commentsUnavailable = true
            return@LaunchedEffect
        }
        commentsLoading = true
        try {
            val page = provider.getComments(videoId)
            comments = page.comments
            commentTotal = page.totalCount
            commentNextPage = page.nextPage
            commentsUnavailable = page.comments.isEmpty()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: CommentsUnavailableException) {
            comments = emptyList()
            commentTotal = null
            commentNextPage = null
            commentsUnavailable = true
        } catch (_: Exception) {
            comments = emptyList()
            commentTotal = null
            commentNextPage = null
            commentsUnavailable = true
        } finally {
            commentsLoading = false
        }
    }
    fun loadMoreComments() {
        val next = commentNextPage ?: return
        val provider = commentProvider ?: return
        if (commentsLoadingMore) return
        commentsLoadingMore = true
        scope.launch {
            try {
                val page = provider.getComments(videoId, next)
                comments = comments + page.comments
                commentNextPage = page.nextPage
                if (page.totalCount != null) commentTotal = page.totalCount
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep already loaded comments visible if another page fails.
            } finally {
                commentsLoadingMore = false
            }
        }
    }

    val channel by produceState<ChannelProfile?>(initialValue = null, metadata?.channelId) {
        val id = metadata?.channelId?.takeIf { it.isNotBlank() } ?: return@produceState
        val url = if (id.startsWith("http")) id else "https://www.youtube.com/channel/$id"
        try {
            value = channelProvider.getChannelPage(url).profile
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            value = null
        }
    }
    val subscribedFlow = remember(channel?.id) {
        channel?.let { library.observeIsSubscribed(it.id) } ?: flowOf(false)
    }
    val subscribed by subscribedFlow.collectAsStateWithLifecycle(initialValue = false)
    val upcomingVideo = sessionState.queue.entries.getOrNull(sessionState.queue.currentIndex + 1)
    LaunchedEffect(sessionState.currentVideoId, sessionState.queue.mode) {
        val nextId = sessionState.currentVideoId
        if (
            nextId != null &&
            nextId != videoId &&
            sessionState.queue.current?.videoId == nextId &&
            sessionState.queue.mode in setOf(PlaybackQueueMode.USER, PlaybackQueueMode.AUTOPLAY)
        ) {
            onQueueItemChanged(nextId)
        }
    }

    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val immersive = isInPip || fullscreen
    WatchLayout(
        // In landscape a pinned 16:9 player would leave no room for the details.
        stickyPlayer = portrait && !immersive,
        showDetails = !immersive,
        modifier = if (immersive) Modifier else Modifier.statusBarsPadding().navigationBarsPadding(),
        player = {
        when (val s = state) {
            PlayerUiState.Loading -> Card(
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                shape = RoundedCornerShape(0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator()
                        Text("Loading video", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            is PlayerUiState.Ready -> ExoSurface(
                videoId, videoTitle, s.source, vm, session, preferences, onBack,
                isInPip = isInPip,
                fullscreen = fullscreen,
                onFullscreenChanged = { fullscreen = it },
                onEnterPip = onEnterPip,
                onPipEligibleChanged = onPipEligibleChanged
            )
            is PlayerUiState.Failed -> Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Video unavailable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(s.message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = vm::load, shape = CircleShape, modifier = Modifier.height(44.dp)) { Text("Try again") }
                }
            }
        }

        },
        details = {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (sessionState.currentVideoId == videoId && sessionState.error != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            sessionState.error.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = session::retryCurrent) { Text("Try again") }
                    }
                }
            }
            WatchHeader(
                title = videoTitle,
                metadataLine = metadataLine,
                description = metadata?.description
            )

            if (channel != null) {
                val profile = channel!!
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!profile.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = "${profile.name} channel",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp).clip(CircleShape).clickable { onOpenChannel(profile.id) }
                        )
                    } else {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp).clickable { onOpenChannel(profile.id) },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        Modifier.weight(1f).clickable { onOpenChannel(profile.id) },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (profile.verified) {
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = "Verified channel",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        profile.subscriberCount?.let {
                            Text("${formatChannelCount(it)} subscribers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    library.saveChannel(ChannelEntity(profile.id, profile.name, profile.url, profile.avatarUrl))
                                    library.setSubscribed(profile.id, !subscribed)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) { }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (subscribed) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary,
                            contentColor = if (subscribed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(if (subscribed) "Subscribed" else "Subscribe")
                    }
                }
            } else if (!metadata?.channelName.isNullOrBlank()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!metadata?.channelAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = metadata?.channelAvatarUrl,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(48.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(metadata?.channelName.orEmpty(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconToggleButton(
                            checked = liked,
                            onCheckedChange = { requested ->
                                scope.launch {
                                    try {
                                        library.ensureVideo(videoId, videoTitle, metadata?.thumbnailUrl)
                                        library.setLiked(videoId, requested)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) { }
                                }
                            }
                        ) {
                            Icon(
                                if (liked) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                                contentDescription = if (liked) "Unlike video" else "Like video",
                                tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val voteData = votes
                        if (returnDislikeEnabled && voteData != null) {
                            HorizontalDivider(
                                Modifier.size(width = 1.dp, height = 22.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                Modifier.padding(start = 4.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.ThumbDown,
                                    contentDescription = "Community dislikes",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    compactVideoCount(voteData.dislikes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    TextButton(
                        onClick = { showPlaylistPicker = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("Save", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=$videoId")
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, "Share video"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("Share", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        onClick = { scope.launch { startDownload(context, downloadStore, videoId, videoTitle) } }
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("Download", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    TextButton(
                        onClick = { showMoreMenu = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("More", modifier = Modifier.padding(start = 4.dp))
                    }
                    FrameMenu(showMoreMenu, { showMoreMenu = false }) {
                        VideoMenuEntries(videoId, videoTitle, metadata?.thumbnailUrl, { showMoreMenu = false }) { showPlaylistPicker = true }
                        FrameMenuItem("Settings", Icons.Default.Settings) { showMoreMenu = false; onOpenSettings() }
                    }
                }
            }

            if (sessionState.queue.entries.size > 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Up next", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(upcomingVideo?.title ?: "End of queue", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { showQueue = true }) { Text("Queue · ${sessionState.queue.entries.size}") }
                        IconButton(onClick = session::playPrevious, enabled = sessionState.queue.hasPrevious) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Play previous video")
                        }
                        IconButton(onClick = session::playNext, enabled = sessionState.queue.hasNext) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Play next video")
                        }
                    }
                }
            }

            if (chapters.isNotEmpty()) {
                ChapterList(chapters) { chapter ->
                    val target = chapter.startSeconds * 1_000L
                    session.seekTo(target)
                    vm.positionMs = target
                }
            }

            CommentsSummary(
                comments = comments,
                totalCount = commentTotal,
                loading = commentsLoading,
                unavailable = commentsUnavailable,
                onOpenAll = { if (comments.isNotEmpty()) showComments = true }
            )

            val related = metadata?.relatedVideos.orEmpty()
            if (related.isNotEmpty()) {
                Text(
                    "Related videos",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
                related.forEach { video ->
                    key(video.videoId) {
                        RelatedVideoRow(video = video, onClick = { onOpenRelated(video.videoId) })
                    }
                }
            }
        }
        }
    )

    if (showPlaylistPicker) {
        AddToPlaylistDialog(
            videoId = videoId,
            videoTitle = videoTitle.takeIf { it != "Video" } ?: metadata?.title?.takeIf { it.isNotBlank() },
            videoThumbnailUrl = metadata?.thumbnailUrl,
            repository = library,
            onDismiss = { showPlaylistPicker = false }
        )
    }
    if (showQueue) {
        AlertDialog(
            onDismissRequest = { showQueue = false },
            title = { Text("Up next") },
            text = {
                Column(
                    Modifier.fillMaxWidth().height(360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = session::shuffleUpcomingQueue) { Text("Shuffle upcoming") }
                        TextButton(onClick = session::cycleRepeatMode) {
                            Text(
                                when (sessionState.repeatMode) {
                                    PlaybackRepeatMode.OFF -> "Repeat off"
                                    PlaybackRepeatMode.ALL -> "Repeat queue"
                                    PlaybackRepeatMode.ONE -> "Repeat one"
                                }
                            )
                        }
                    }
                    sessionState.queue.entries.forEachIndexed { index, entry ->
                        val current = index == sessionState.queue.currentIndex
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(if (current) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!entry.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = entry.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 76.dp, height = 44.dp).clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title.ifBlank { "Untitled video" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 2
                                )
                                if (current) Text("Now playing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(onClick = { session.playQueueItem(index); showQueue = false }) {
                                Text(if (current) "Playing" else "Play")
                            }
                            IconButton(
                                onClick = { session.removeFromQueue(index) },
                                enabled = !current && sessionState.queue.entries.size > 1
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove from queue", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQueue = false }) { Text("Done") } }
        )
    }
    if (showComments && comments.isNotEmpty()) {
        CommentsSheet(
            comments = comments,
            totalCount = commentTotal,
            loadingMore = commentsLoadingMore,
            hasMore = commentNextPage != null,
            onLoadMore = ::loadMoreComments,
            onDismiss = { showComments = false }
        )
    }
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
private fun ExoSurface(
    videoId: String,
    title: String,
    source: PlaybackResolution.Ready,
    vm: PlayerViewModel,
    session: PlaybackSession,
    preferences: FramePreferences,
    onBack: () -> Unit,
    isInPip: Boolean,
    fullscreen: Boolean,
    onFullscreenChanged: (Boolean) -> Unit,
    onEnterPip: (() -> Unit)?,
    onPipEligibleChanged: (Boolean) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val player = session.player
    val scope = rememberCoroutineScope()
    val savedSpeed by preferences.playbackSpeed.collectAsStateWithLifecycle(initialValue = 1f)
    val resumePosition = remember(videoId) {
        if (player.currentMediaItem?.mediaId == videoId) player.currentPosition.coerceAtLeast(0L) else vm.positionMs
    }
    LaunchedEffect(videoId, source.uri) {
        session.playQueued(PlaybackQueueEntry(videoId, "Video"), source, resumePosition)
    }
    LaunchedEffect(player, savedSpeed) {
        if (abs(player.playbackParameters.speed - savedSpeed) > 0.001f) {
            player.playbackParameters = PlaybackParameters(savedSpeed)
        }
    }

    val sponsorBlockEnabled by preferences.sponsorBlockEnabled.collectAsStateWithLifecycle(initialValue = true)
    val sponsorBlockCategories by preferences.sponsorBlockCategories.collectAsStateWithLifecycle(initialValue = FramePreferences.DEFAULT_SPONSORBLOCK_CATEGORIES)
    val sponsorSegments = remember(player) { mutableStateListOf<SponsorSegment>() }
    val skippedStarts = remember(player) { mutableSetOf<Long>() }
    var skipNotice by remember(player) { mutableStateOf<String?>(null) }
    var isPlaying by remember(player) { mutableStateOf(player.isPlaying) }
    var positionMs by remember(player) { mutableStateOf(player.currentPosition) }
    var durationMs by remember(player) { mutableStateOf(0L) }
    var bufferedMs by remember(player) { mutableStateOf(0L) }
    var speedMenu by remember { mutableStateOf(false) }
    var scrubbing by remember(player) { mutableStateOf(false) }
    var controlsVisible by remember(player, videoId) { mutableStateOf(true) }
    var controlsLocked by remember(videoId) { mutableStateOf(false) }
    var temporarySpeedActive by remember(videoId) { mutableStateOf(false) }
    var showTrackSettings by remember(player, videoId) { mutableStateOf(false) }
    var showSleepTimer by remember(player) { mutableStateOf(false) }
    val sessionState by session.state.collectAsStateWithLifecycle()
    var playerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragHint by remember(videoId) { mutableStateOf<String?>(null) }
    var controlsInteraction by remember(player, videoId) { mutableStateOf(0) }
    fun revealControls() {
        controlsVisible = true
        controlsInteraction += 1
    }
    val activity = remember(context) { context.findActivity() }
    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness ?: -1f
    }
    val originalOrientation = remember(activity) { activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    val setFullscreen: (Boolean) -> Unit = { enabled ->
        onFullscreenChanged(enabled)
        activity?.let { host ->
            host.requestedOrientation = if (enabled) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else originalOrientation
            val bars = WindowInsetsControllerCompat(host.window, host.window.decorView)
            if (enabled) {
                bars.hide(WindowInsetsCompat.Type.systemBars())
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                bars.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    // A queue transition can replace the video without leaving this composable.
    // If it happens in fullscreen, restore the host window before the next item renders.
    DisposableEffect(videoId, fullscreen) {
        onDispose {
            if (fullscreen) setFullscreen(false)
        }
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = originalOrientation
            activity?.window?.let { window ->
                val attributes = window.attributes
                attributes.screenBrightness = originalBrightness
                window.attributes = attributes
            }
            activity?.let { WindowInsetsControllerCompat(it.window, it.window.decorView).show(WindowInsetsCompat.Type.systemBars()) }
        }
    }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    LaunchedEffect(isPlaying) {
        onPipEligibleChanged(isPlaying)
    }
    DisposableEffect(videoId) {
        onDispose { onPipEligibleChanged(false) }
    }

    LaunchedEffect(player, videoId, sponsorBlockEnabled, sponsorBlockCategories) {
        sponsorSegments.clear()
        skippedStarts.clear()
        skipNotice = null
        if (sponsorBlockEnabled && sponsorBlockCategories.isNotEmpty()) {
            try {
                sponsorSegments.addAll(SponsorBlockClient().getSegments(videoId, sponsorBlockCategories))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Playback remains available if the optional community API is unavailable.
            }
        }
    }
    LaunchedEffect(player, sponsorBlockEnabled) {
        while (true) {
            if (sponsorBlockEnabled && player.isPlaying && player.currentMediaItem?.mediaId == videoId) {
                val current = player.currentPosition
                val segment = sponsorSegments.firstOrNull {
                    current >= it.startMs && current < it.endMs && it.startMs !in skippedStarts
                }
                if (segment != null) {
                    skippedStarts.add(segment.startMs)
                    player.seekTo(segment.endMs)
                    skipNotice = "Skipped ${segment.category.replace('_', ' ')} segment"
                }
            }
            delay(250)
        }
    }
    LaunchedEffect(skipNotice) {
        if (skipNotice != null) {
            delay(3_000)
            skipNotice = null
        }
    }
    LaunchedEffect(player) {
        while (true) {
            durationMs = player.duration.takeIf { it > 0L } ?: 0L
            if (!scrubbing) positionMs = player.currentPosition.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            bufferedMs = player.bufferedPosition
            delay(500)
        }
    }
    LaunchedEffect(controlsVisible, isPlaying, controlsLocked, controlsInteraction, speedMenu) {
        if (controlsVisible && isPlaying && !controlsLocked && !speedMenu) {
            delay(2_600)
            controlsVisible = false
        }
    }
    LaunchedEffect(dragHint) {
        if (dragHint != null) {
            delay(900)
            dragHint = null
        }
    }
    LaunchedEffect(player) {
        while (true) {
            delay(10_000)
            if (player.isPlaying && player.currentMediaItem?.mediaId == videoId) vm.savePosition(player.currentPosition, player.duration)
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (player.currentMediaItem?.mediaId == videoId) {
                    vm.positionMs = player.currentPosition
                    vm.savePosition(player.currentPosition, player.duration)
                }
            }
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && player.currentMediaItem?.mediaId == videoId) {
                    vm.savePosition(player.currentPosition, player.duration, ended = true)
                }
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && player.currentMediaItem?.mediaId == videoId) {
                vm.positionMs = player.currentPosition
                vm.savePosition(player.currentPosition, player.duration)
            }
        }
        player.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            if (player.currentMediaItem?.mediaId == videoId) {
                vm.positionMs = player.currentPosition
                vm.savePosition(player.currentPosition, player.duration)
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
        }
    }

    Box(
        (if (fullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            .background(Color.Black)
            .onSizeChanged { playerSize = it }
    ) {
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    this.player = player
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    keepScreenOn = true
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize()
        )
        if (!isInPip) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Video player gestures. Double tap either side to skip ten seconds. Swipe up or down on the left to change brightness, or on the right to change volume. Press and hold for temporary two times speed."
                }
                .pointerInput(player, videoId, playerSize, controlsLocked) {
                    if (controlsLocked || playerSize.width <= 0 || playerSize.height <= 0) return@pointerInput
                    var totalDx = 0f
                    var totalDy = 0f
                    var axis = 0
                    var leftSide = true
                    var startPosition = 0L
                    var startX = 0f
                    var startLevel = 0f
                    var pendingSeek: Long? = null
                    detectDragGestures(
                        onDragStart = { offset ->
                            leftSide = offset.x < playerSize.width / 2f
                            startX = offset.x
                            totalDx = 0f
                            totalDy = 0f
                            axis = 0
                            pendingSeek = null
                            startPosition = player.currentPosition.coerceAtLeast(0L)
                            dragHint = null
                            revealControls()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            if (axis == 0) {
                                if (abs(totalDx) > viewConfiguration.touchSlop || abs(totalDy) > viewConfiguration.touchSlop) {
                                    // Horizontal movement seeks; vertical movement adjusts the
                                    // left-side brightness or right-side system volume.
                                    axis = if (abs(totalDx) > abs(totalDy)) 1 else 2
                                    if (axis == 2) {
                                        startLevel = if (leftSide) {
                                            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                                        } else {
                                            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
                                            if (audioManager != null && max > 0) {
                                                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
                                            } else 0f
                                        }
                                    }
                                }
                            }
                            when (axis) {
                                1 -> {
                                    val duration = player.duration.coerceAtLeast(0L)
                                    if (duration > 0L) {
                                        val target = seekTarget(startPosition, totalDx, playerSize.width.toFloat(), duration)
                                        pendingSeek = target
                                        dragHint = "${formatPlayerTime(target)} / ${formatPlayerTime(duration)}"
                                    }
                                }
                                2 -> {
                                    val level = adjustLevel(startLevel, totalDy, playerSize.height.toFloat())
                                    if (leftSide) {
                                        activity?.window?.let { window ->
                                            val attrs = window.attributes
                                            attrs.screenBrightness = level.coerceIn(0.01f, 1f)
                                            window.attributes = attrs
                                        }
                                    } else {
                                        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
                                        if (audioManager != null && max > 0) {
                                            audioManager.setStreamVolume(
                                                AudioManager.STREAM_MUSIC,
                                                (level * max).roundToInt().coerceIn(0, max),
                                                0
                                            )
                                        }
                                    }
                                    dragHint = (if (leftSide) "Brightness " else "Volume ") + "${(level * 100).roundToInt()}%"
                                }
                            }
                        },
                        onDragEnd = {
                            if (axis == 1) {
                                pendingSeek?.let { target ->
                                    player.seekTo(target)
                                    positionMs = target
                                    vm.positionMs = target
                                }
                            }
                            pendingSeek = null
                            axis = 0
                            revealControls()
                        },
                        onDragCancel = {
                            pendingSeek = null
                            dragHint = null
                            axis = 0
                        }
                    )
                }
                .pointerInput(player, videoId, playerSize, controlsLocked) {
                    if (controlsLocked) {
                        detectTapGestures(onTap = { revealControls() })
                    } else {
                        detectTapGestures(
                            onPress = {
                                val original = player.playbackParameters
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    if (temporarySpeedActive) {
                                        player.playbackParameters = PlaybackParameters(original.speed, original.pitch)
                                        temporarySpeedActive = false
                                    }
                                }
                            },
                            onLongPress = {
                                val current = player.playbackParameters
                                player.playbackParameters = PlaybackParameters(2f, current.pitch)
                                temporarySpeedActive = true
                                revealControls()
                            },
                            onDoubleTap = { tapOffset ->
                                if (tapOffset.x < playerSize.width / 2f) {
                                    player.seekBack()
                                    dragHint = "−10 seconds"
                                } else {
                                    player.seekForward()
                                    dragHint = "+10 seconds"
                                }
                                revealControls()
                            },
                            onTap = {
                                if (controlsVisible) controlsVisible = false else revealControls()
                            }
                        )
                    }
                }
        )
        AnimatedVisibility(
            visible = (controlsVisible || controlsLocked) && !isInPip,
            enter = fadeIn(animationSpec = tween(140)),
            exit = fadeOut(animationSpec = tween(110))
        ) {
            // Keep the buttons clear of camera cutouts when the video fills the screen.
            Box(Modifier.fillMaxSize().then(if (fullscreen) Modifier.displayCutoutPadding() else Modifier)) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent, Color.Black.copy(alpha = 0.58f))
                    )
                )
            )
            if (controlsLocked) {
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.TopEnd
                ) {
                    IconButton(
                        onClick = { controlsLocked = false; revealControls() },
                        modifier = Modifier.padding(8.dp).background(Color.Black.copy(alpha = 0.58f), CircleShape)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = "Unlock player controls", tint = Color.White)
                    }
                }
            } else {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back to videos", tint = Color.White)
            }
            if (fullscreen) Text(
                title,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 64.dp, top = 20.dp, end = 216.dp),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                Modifier.align(Alignment.TopEnd).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showTrackSettings = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "Playback settings", tint = Color.White)
                }
                IconButton(onClick = { showSleepTimer = true }) {
                    Icon(Icons.Default.Schedule, contentDescription = "Sleep timer", tint = Color.White)
                }
                IconButton(onClick = { controlsLocked = true; revealControls() }) {
                    Icon(Icons.Default.Lock, contentDescription = "Lock player controls", tint = Color.White)
                }
                if (onEnterPip != null) {
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Play in picture-in-picture", tint = Color.White)
                    }
                }
            }
            Row(
                Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                IconButton(
                    onClick = { player.seekBack(); revealControls() },
                    modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.38f), CircleShape)
                ) {
                    Icon(Icons.Default.Replay10, contentDescription = "Back 10 seconds", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        if (player.isPlaying) player.pause() else player.play()
                        isPlaying = player.isPlaying
                        revealControls()
                    },
                    modifier = Modifier.size(58.dp).background(Color.Black.copy(alpha = 0.48f), CircleShape)
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(
                    onClick = { player.seekForward(); revealControls() },
                    modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.38f), CircleShape)
                ) {
                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White)
                }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PlayerSeekBar(
                    positionMs = positionMs,
                    bufferedMs = bufferedMs,
                    durationMs = durationMs,
                    onScrub = { scrubbing = true; positionMs = it; revealControls() },
                    onScrubEnd = { player.seekTo(positionMs); scrubbing = false }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${formatPlayerTime(positionMs)} / ${formatPlayerTime(durationMs)}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.weight(1f))
                    Box {
                        TextButton(onClick = { speedMenu = true; revealControls() }) {
                            Text(PlaybackSpeed.label(savedSpeed), color = Color.White)
                        }
                        DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                            PlaybackSpeed.OPTIONS.forEach { speed ->
                                DropdownMenuItem(
                                    text = { Text(PlaybackSpeed.label(speed)) },
                                    trailingIcon = if (speed == savedSpeed) {
                                        { Icon(Icons.Default.Check, contentDescription = "Selected") }
                                    } else null,
                                    onClick = {
                                        speedMenu = false
                                        scope.launch { preferences.setPlaybackSpeed(speed) }
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { setFullscreen(!fullscreen) }) {
                        Icon(
                            if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (fullscreen) "Exit full screen" else "Full screen",
                            tint = Color.White
                        )
                    }
                }
            }
            }
            }
        }
        if (temporarySpeedActive && !isInPip) {
            Text(
                "2×",
                modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.72f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        dragHint?.let { hint ->
            Text(
                hint,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium
            )
        }
        if (skipNotice != null && !isInPip) {
            Text(
                skipNotice.orEmpty(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp)
                    .background(Color.Black.copy(alpha = 0.58f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            title = { Text("Sleep timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (sessionState.sleepTimerRemainingMs > 0L) {
                            "Pauses playback in ${formatPlayerTime(sessionState.sleepTimerRemainingMs)}."
                        } else "Pause playback automatically after:",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(15, 30, 45, 60, 90).forEach { minutes ->
                        TextButton(
                            onClick = {
                                session.startSleepTimer(minutes * 60_000L)
                                showSleepTimer = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("$minutes minutes") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { session.cancelSleepTimer(); showSleepTimer = false }) {
                    Text(if (sessionState.sleepTimerRemainingMs > 0L) "Cancel timer" else "Close")
                }
            }
        )
    }
    if (showTrackSettings) {
        val videoChoices = player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_VIDEO }
            .flatMap { group ->
                (0 until group.length).filter { group.isTrackSupported(it) }.map { index ->
                    val format = group.getTrackFormat(index)
                    PlayerTrackOption(group, index, format.height.takeIf { it > 0 }?.let { "${it}p" } ?: "Video", group.isTrackSelected(index))
                }
            }
            .distinctBy { it.label }
            .sortedByDescending { it.label.removeSuffix("p").toIntOrNull() ?: 0 }
        val audioChoices = player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_AUDIO }
            .flatMap { group ->
                (0 until group.length).filter { group.isTrackSupported(it) }.map { index ->
                    val format = group.getTrackFormat(index)
                    val label = format.label?.takeIf { it.isNotBlank() }
                        ?: format.language?.takeIf { it.isNotBlank() }
                        ?: "Audio"
                    PlayerTrackOption(group, index, label, group.isTrackSelected(index))
                }
            }
        val textChoices = player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_TEXT }
            .flatMap { group ->
                (0 until group.length).filter { group.isTrackSupported(it) }.map { index ->
                    val format = group.getTrackFormat(index)
                    val label = format.label?.takeIf { it.isNotBlank() }
                        ?: format.language?.takeIf { it.isNotBlank() }
                        ?: "Subtitle"
                    PlayerTrackOption(group, index, label, group.isTrackSelected(index))
                }
            }
        AlertDialog(
            onDismissRequest = { showTrackSettings = false },
            title = { Text("Playback settings") },
            text = {
                Column(
                    Modifier.fillMaxWidth().height(360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Video quality", style = MaterialTheme.typography.titleSmall)
                    TextButton(
                        onClick = {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                                .build()
                            showTrackSettings = false
                        }
                    ) { Text("Auto · recommended") }
                    videoChoices.forEach { option ->
                        TextButton(
                            onClick = {
                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                                    .setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.index)))
                                    .build()
                                showTrackSettings = false
                            }
                        ) { Text("${if (option.selected) "✓  " else ""}${option.label}") }
                    }
                    HorizontalDivider()
                    Text("Audio", style = MaterialTheme.typography.titleSmall)
                    TextButton(
                        onClick = {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                .build()
                            showTrackSettings = false
                        }
                    ) { Text("Auto") }
                    audioChoices.forEach { option ->
                        TextButton(
                            onClick = {
                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                    .setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.index)))
                                    .build()
                                showTrackSettings = false
                            }
                        ) { Text("${if (option.selected) "✓  " else ""}${option.label}") }
                    }
                    HorizontalDivider()
                    Text("Subtitles", style = MaterialTheme.typography.titleSmall)
                    TextButton(
                        onClick = {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .build()
                            showTrackSettings = false
                        }
                    ) { Text("Off") }
                    textChoices.forEach { option ->
                        TextButton(
                            onClick = {
                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.index)))
                                    .build()
                                showTrackSettings = false
                            }
                        ) { Text("${if (option.selected) "✓  " else ""}${option.label}") }
                    }
                    if (videoChoices.isEmpty()) Text("No alternate video qualities were provided by this stream.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (audioChoices.isEmpty()) Text("No alternate audio tracks were provided by this stream.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (textChoices.isEmpty()) Text("No subtitle tracks were provided by this stream.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { showTrackSettings = false }) { Text("Done") } }
        )
    }
}

private data class PlayerTrackOption(
    val group: Tracks.Group,
    val index: Int,
    val label: String,
    val selected: Boolean
)

private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun formatPlayerTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1_000L
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainder = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainder) else "%d:%02d".format(minutes, remainder)
}

private fun compactVideoCount(count: Long): String = when {
    count >= 1_000_000_000L -> "%.1fB".format(count / 1_000_000_000.0)
    count >= 1_000_000L -> "%.1fM".format(count / 1_000_000.0)
    count >= 1_000L -> "%.1fK".format(count / 1_000.0)
    else -> count.toString()
}

private fun formatChannelCount(count: Long): String = when {
    count >= 1_000_000_000L -> "%.1fB".format(count / 1_000_000_000.0)
    count >= 1_000_000L -> "%.1fM".format(count / 1_000_000.0)
    count >= 1_000L -> "%.1fK".format(count / 1_000.0)
    else -> count.toString()
}
