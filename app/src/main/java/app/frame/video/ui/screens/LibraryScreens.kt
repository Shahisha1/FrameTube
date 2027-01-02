package app.frame.video.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import app.frame.video.data.local.VideoEntity
import app.frame.video.domain.LibraryRepository
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.ui.components.AccentHeader
import app.frame.video.ui.components.EmptyState
import app.frame.video.ui.components.FrameAvatar
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.components.FrameCard
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.components.PagedList
import app.frame.video.ui.components.VideoMenuButton
import app.frame.video.ui.components.VideoRow
import app.frame.video.ui.theme.frameColors
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import app.frame.video.ui.viewmodel.LibraryViewModel
import app.frame.video.ui.viewmodel.SearchViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun ChannelsScreen(
    vm: LibraryViewModel,
    onSearch: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onBack: () -> Unit
) {
    val items = vm.channels.collectAsLazyPagingItems()
    Column(Modifier.fillMaxSize().background(frameColors.bg)) {
        AccentHeader("Channels", onBack)
        Box(Modifier.weight(1f)) {
            PagedList(
                pagingItems = items,
                key = { it.id },
                emptyTitle = "No channels yet",
                emptyHint = "Subscribe to a channel and it appears here.",
                actionLabel = "Search videos",
                onAction = onSearch
            ) {
                FrameCard(
                    Modifier.fillMaxWidth(),
                    onClick = { onOpenChannel(it.id) },
                    onClickLabel = "Open channel"
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!it.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = it.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(CircleShape)
                            )
                        } else {
                            FrameAvatar(
                                imageUrl = null,
                                name = it.title,
                                size = 44.dp,
                                background = frameColors.accent,
                                textColor = Color.White
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(it.title, color = frameColors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Subscribed channel", color = frameColors.dim, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistsScreen(
    vm: LibraryViewModel,
    onOpenPlaylist: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit
) {
    val colors = frameColors
    val items = vm.playlists.collectAsLazyPagingItems()
    var showCreate by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader("Playlists", onBack)
        FrameButton(
            text = "New playlist",
            onClick = { error = null; showCreate = true },
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)
        )
        Box(Modifier.weight(1f)) {
            PagedList(
                pagingItems = items,
                key = { it.id },
                emptyTitle = "No playlists yet",
                emptyHint = "Create a playlist, or use Save to playlist on any video.",
                actionLabel = "Search videos",
                onAction = onSearch
            ) {
                FrameCard(
                    Modifier.fillMaxWidth(),
                    onClick = { onOpenPlaylist(it.id) },
                    onClickLabel = "Open playlist"
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.soft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.List, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(it.title, color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                it.description?.takeIf { d -> d.isNotBlank() } ?: "Playlist",
                                color = colors.dim,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text("›", color = colors.dim, fontSize = 20.sp)
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (optional)") })
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createPlaylist(title, description, onDone = {
                        showCreate = false; title = ""; description = ""; error = null
                    }, onError = { error = it })
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    vm: LibraryViewModel,
    onPlayVideo: (String) -> Unit,
    onPlayAll: () -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val colors = frameColors
    val playlist by remember(playlistId) { vm.playlist(playlistId) }.collectAsStateWithLifecycle(initialValue = null)
    val items = remember(playlistId) { vm.playlistVideos(playlistId) }.collectAsLazyPagingItems()
    var showAdd by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var videoInput by remember { mutableStateOf("") }
    var title by remember(playlist?.title) { mutableStateOf(playlist?.title.orEmpty()) }
    var description by remember(playlist?.description) { mutableStateOf(playlist?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val cover = if (items.itemCount > 0) items[0]?.thumbnailUrl else null
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader(playlist?.title ?: "Playlist", onBack)
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                .height(148.dp).clip(RoundedCornerShape(16.dp))
                .background(colors.skeleton)
        ) {
            if (!cover.isNullOrBlank()) {
                AsyncImage(
                    model = cover,
                    contentDescription = "Playlist cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)))
                )
            )
            Column(
                Modifier.align(Alignment.BottomStart).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "${items.itemCount} videos",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }
        }
        if (!playlist?.description.isNullOrBlank()) {
            Text(
                playlist?.description.orEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
                color = colors.dim,
                fontSize = 13.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FrameButton(
                text = "Play all",
                onClick = onPlayAll,
                enabled = items.itemCount > 0,
                modifier = Modifier.weight(1f)
            )
            FrameButton(
                text = "Add video",
                onClick = { error = null; showAdd = true },
                modifier = Modifier.weight(1f),
                container = colors.card,
                contentColor = colors.fg
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { title = playlist?.title.orEmpty(); description = playlist?.description.orEmpty(); error = null; showEdit = true }, enabled = playlist != null) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Edit", modifier = Modifier.padding(start = 4.dp))
            }
            TextButton(onClick = { error = null; showDelete = true }, enabled = playlist != null) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                Text("Delete", modifier = Modifier.padding(start = 4.dp), color = MaterialTheme.colorScheme.error)
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) }
        Box(Modifier.weight(1f)) {
            PagedList(
                pagingItems = items,
                key = { it.id },
                emptyTitle = "Nothing here yet",
                emptyHint = "Add a YouTube video ID or link, or save a video from the player."
            ) {
                VideoRow(it, onPlayVideo, trailingContent = {
                    IconButton(onClick = { vm.removeVideoFromPlaylist(playlistId, it.id) { message -> error = message } }) {
                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove from playlist", tint = frameColors.dim)
                    }
                })
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add video") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = videoInput, onValueChange = { videoInput = it }, label = { Text("YouTube URL or video ID") }, singleLine = true)
                    Text("Frame saves the video to this playlist on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.addVideoToPlaylist(playlistId, videoInput, onDone = { added ->
                        if (added) { showAdd = false; videoInput = ""; error = null }
                        else error = "This video is already in the playlist."
                    }, onError = { error = it })
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    if (showEdit) {
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("Edit playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updatePlaylist(playlistId, title, description, onDone = { showEdit = false; error = null }, onError = { error = it })
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel") } }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete playlist?") },
            text = { Text("This removes the playlist and its list of videos. It does not delete the videos from your library.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePlaylist(playlistId, onDone = onDeleted, onError = { error = it; showDelete = false })
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun HistoryScreen(
    vm: LibraryViewModel,
    repository: LibraryRepository,
    metadataProvider: VideoProvider,
    onOpenVideo: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit
) {
    val colors = frameColors
    val items = vm.history.collectAsLazyPagingItems()
    val visibleHistory = items.itemSnapshotList.items
    val attemptedMetadata = remember { mutableSetOf<String>() }
    LaunchedEffect(visibleHistory) {
        visibleHistory
            .filter { it.title == it.id || it.thumbnailUrl.isNullOrBlank() }
            .take(12)
            .filter { attemptedMetadata.add(it.id) }
            .forEach { video ->
                try {
                    val metadata = withTimeoutOrNull(8_000) {
                        metadataProvider.getVideoMetadata(video.id)
                    }
                    val title = metadata?.title?.takeIf { it.isNotBlank() && it != video.id }
                    val thumbnail = metadata?.thumbnailUrl
                    if (title != null || !thumbnail.isNullOrBlank()) {
                        repository.ensureVideo(video.id, title, thumbnail)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // A metadata lookup must never make local history unavailable.
                }
            }
    }
    var showClear by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader(
            title = "Watch history",
            onBack = onBack,
            action = if (items.itemCount > 0) {
                {
                    Box(
                        Modifier.height(44.dp).clip(RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button) { showClear = true }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Clear all", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else null
        )
        Box(Modifier.weight(1f)) {
            PagedList(
                pagingItems = items,
                key = { it.id },
                emptyTitle = "Nothing here yet",
                emptyHint = "Videos you watch show up here, newest first.",
                actionLabel = "Browse videos",
                onAction = onSearch
            ) {
                VideoRow(it, onOpenVideo, trailingContent = {
                    IconButton(onClick = { vm.removeHistoryEntry(it.id) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove from watch history", tint = frameColors.dim, modifier = Modifier.size(20.dp))
                    }
                })
            }
        }
    }
    if (showClear) AlertDialog(
        onDismissRequest = { showClear = false },
        title = { Text("Clear watch history?") },
        text = { Text("This removes your local watch history and saved playback positions on this device. Your playlists, likes, subscriptions and downloads stay.") },
        confirmButton = {
            TextButton(onClick = { showClear = false; vm.clearHistory() }) { Text("Clear") }
        },
        dismissButton = { TextButton(onClick = { showClear = false }) { Text("Cancel") } }
    )
}

@Composable
fun LikedScreen(
    vm: LibraryViewModel,
    onOpenVideo: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit
) {
    val colors = frameColors
    val items = vm.liked.collectAsLazyPagingItems()
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader("Liked videos", onBack)
        Box(Modifier.weight(1f)) {
            PagedList(
                pagingItems = items,
                key = { it.id },
                emptyTitle = "Nothing here yet",
                emptyHint = "Tap Like on a video to keep it here.",
                actionLabel = "Search videos",
                onAction = onSearch
            ) { VideoRow(it, onOpenVideo) }
        }
    }
}

@Composable
private fun FrameListCard(
    onClick: () -> Unit,
    onClickLabel: String,
    headlineContent: @Composable () -> Unit,
    supportingContent: @Composable () -> Unit,
    leadingContent: @Composable () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null
) {
    FrameCard(
        Modifier.fillMaxWidth(),
        onClick = onClick,
        onClickLabel = onClickLabel
    ) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leadingContent()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                headlineContent()
                supportingContent()
            }
            trailingContent?.invoke()
        }
    }
}

@Composable
private fun SearchMessagePanel(title: String, hint: String) {
    val colors = frameColors
    FrameCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(hint, color = colors.dim, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
fun SearchScreen(
    vm: SearchViewModel,
    onOpenVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onBack: () -> Unit = {},
    focusSignal: Int = 0
) {
    val colors = frameColors
    val context = LocalContext.current
    val query by vm.query.collectAsStateWithLifecycle()
    val submittedQuery by vm.submittedQuery.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val online by vm.onlineResults.collectAsStateWithLifecycle()
    val loading by vm.onlineLoading.collectAsStateWithLifecycle()
    val loadingMore by vm.loadingMore.collectAsStateWithLifecycle()
    val error by vm.onlineError.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val recent by vm.recentSearches.collectAsStateWithLifecycle()
    val libraryItems = vm.results.collectAsLazyPagingItems()
    val searching = submittedQuery == query.trim() && submittedQuery.isNotBlank()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val submitSearch: () -> Unit = {
        keyboardController?.hide()
        vm.searchNow()
    }
    val chooseSuggestion: (String) -> Unit = { value ->
        keyboardController?.hide()
        vm.useSuggestion(value)
    }

    LaunchedEffect(focusSignal) {
        if (focusSignal > 0) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp))
                    .background(colors.card).border(1.dp, colors.line, RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = vm::setQuery,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.Normal),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                    decorationBox = { inner ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text("Search FrameTube", color = colors.dim, fontSize = 15.sp, maxLines = 1)
                                }
                                inner()
                            }
                            if (query.isNotEmpty()) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = colors.dim,
                                    modifier = Modifier.size(20.dp).clickable(role = Role.Button) { vm.setQuery("") }
                                )
                            }
                        }
                    }
                )
            }
            Box(
                Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(colors.accent)
                    .clickable(role = Role.Button, onClick = submitSearch)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Search", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (searching) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("videos" to "Videos", "channels" to "Channels", "playlists" to "Playlists").forEach { (value, label) ->
                    FrameFilterChip(
                        label = label,
                        selected = filter == value,
                        onClick = { vm.selectFilter(value) }
                    )
                }
            }
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 24.dp)
        ) {
            if (query.isBlank()) {
                if (recent.isNotEmpty()) {
                    item(key = "recent-header") {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Recent searches",
                                color = colors.fg,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp)
                            )
                            Text(
                                "Clear all",
                                color = colors.accentText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(role = Role.Button, onClick = vm::clearRecentSearches)
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                            )
                        }
                    }
                    items(recent, key = { it.id }) { item ->
                        Row(
                            Modifier.fillMaxWidth().height(44.dp).clickable(role = Role.Button) { chooseSuggestion(item.query) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                item.query,
                                color = colors.fg,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { vm.removeRecentSearch(item.query) }, modifier = Modifier.size(44.dp)) {
                                Text("✕", color = colors.dim, fontSize = 14.sp)
                            }
                        }
                    }
                } else {
                    item(key = "search-empty") {
                        Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Search FrameTube", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Find videos, channels and playlists. Suggestions appear as you type, and your recent searches stay on this device.",
                                color = colors.dim,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            } else if (!searching) {
                if (suggestions.isNotEmpty()) {
                    items(suggestions, key = { it }) { suggestion ->
                        Row(
                            Modifier.fillMaxWidth().height(44.dp).clickable(role = Role.Button) { chooseSuggestion(suggestion) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = colors.dim, modifier = Modifier.size(18.dp))
                            Text(
                                suggestion,
                                color = colors.fg,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    item(key = "search-submit") {
                        Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Press Search to look for “${query.trim()}”.",
                                color = colors.dim,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                            FrameButton(text = "Search for “${query.trim()}”", onClick = submitSearch)
                        }
                    }
                }
            } else {
                if (loading && online.items.isEmpty() && online.channels.isEmpty() && online.playlists.isEmpty()) {
                    item(key = "search-loading") {
                        Column(
                            Modifier.fillMaxWidth().padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 3.dp, color = colors.accent)
                            Text("Searching…", color = colors.dim, fontSize = 14.sp)
                        }
                    }
                } else if (error != null && online.items.isEmpty() && online.channels.isEmpty() && online.playlists.isEmpty()) {
                    item(key = "search-error") {
                        FrameCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Search failed", color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(error.orEmpty(), color = colors.dim, fontSize = 13.sp, lineHeight = 18.sp)
                                FrameButton(text = "Try again", onClick = vm::searchNow)
                            }
                        }
                    }
                } else when (filter) {
                    "channels" -> {
                        if (online.channels.isEmpty()) item(key = "no-channels") {
                            SearchMessagePanel("No channels found", "Try a different name or check the spelling.")
                        }
                        items(online.channels, key = { it.url }) { channel ->
                            FrameListCard(
                                onClick = { onOpenChannel(channel.url) },
                                onClickLabel = "Open channel",
                                headlineContent = { Text(channel.title, color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text("YouTube channel", color = colors.dim, fontSize = 12.sp) },
                                leadingContent = {
                                    if (!channel.thumbnailUrl.isNullOrBlank()) AsyncImage(
                                        model = channel.thumbnailUrl, contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                    ) else FrameAvatar(null, channel.title, 44.dp, background = colors.accent, textColor = Color.White)
                                }
                            )
                        }
                    }
                    "playlists" -> {
                        if (online.playlists.isEmpty()) item(key = "no-playlists") {
                            SearchMessagePanel("No playlists found", "Try a different title or switch to Videos.")
                        }
                        items(online.playlists, key = { it.url }) { playlist ->
                            FrameListCard(
                                onClick = {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(playlist.url)))
                                    }
                                },
                                onClickLabel = "Open playlist on YouTube",
                                headlineContent = { Text(playlist.title, color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text("YouTube playlist", color = colors.dim, fontSize = 12.sp) },
                                leadingContent = {
                                    Box(
                                        Modifier.size(112.dp, 63.dp).clip(RoundedCornerShape(10.dp)).background(colors.skeleton),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!playlist.thumbnailUrl.isNullOrBlank()) AsyncImage(
                                            model = playlist.thumbnailUrl, contentDescription = null,
                                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                                        ) else Icon(Icons.Default.List, null, tint = colors.dim)
                                    }
                                }
                            )
                        }
                    }
                    else -> {
                        if (online.items.isEmpty()) item(key = "no-videos") {
                            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "No matches for “${submittedQuery.trim()}”.",
                                    color = colors.fg,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        "Clear search",
                                        color = colors.accentText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable(role = Role.Button) { vm.setQuery("") }
                                    )
                                    if (online.channels.isNotEmpty() || online.playlists.isNotEmpty()) {
                                        Text(
                                            "Try another tab",
                                            color = colors.dim,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                        items(online.items, key = { it.videoId }) { result ->
                            VideoRow(
                                VideoEntity(
                                    id = result.videoId,
                                    title = result.title?.takeIf { it.isNotBlank() } ?: "YouTube video",
                                    channelId = result.channelId,
                                    thumbnailUrl = result.thumbnailUrl,
                                    durationSeconds = result.durationSeconds,
                                    source = "YOUTUBE"
                                ),
                                onOpenVideo,
                                channelName = result.channelName,
                                channelAvatarUrl = result.channelAvatarUrl,
                                metadataLine = videoMetadataLine(result),
                                showCard = false
                            )
                        }
                    }
                }
                if (online.nextPageToken != null) {
                    item(key = "search-load-more") {
                        FrameButton(
                            text = if (loadingMore) "Loading…" else "Load more",
                            onClick = vm::loadMore,
                            enabled = !loadingMore,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }
                item(key = "saved-header") {
                    Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                        Text(
                            "Saved in your library",
                            color = colors.fg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
                if (libraryItems.itemCount == 0) {
                    item(key = "saved-empty") {
                        Text(
                            "No saved videos match this search.",
                            color = colors.dim,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                } else {
                    items(count = libraryItems.itemCount, key = { index -> "saved-${libraryItems.peek(index)?.id ?: index}" }) { index ->
                        libraryItems[index]?.let { VideoRow(it, onOpenVideo) }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    vm: LibraryViewModel,
    discovery: DiscoveryViewModel,
    onSearch: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val colors = frameColors
    val channels by vm.subscribedChannels.collectAsStateWithLifecycle()
    val feed by discovery.state.collectAsStateWithLifecycle()

    PullToRefreshBox(
        isRefreshing = feed.loading,
        onRefresh = discovery::refresh,
        modifier = Modifier.fillMaxSize().background(colors.bg)
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item(key = "subs-title") {
                Text(
                    "Subscriptions",
                    color = colors.fg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }
            if (channels.isEmpty()) {
                item(key = "subs-empty-channels") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No channels yet", color = colors.fg, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("Subscribe on any video to see it here.", color = colors.dim, fontSize = 14.sp)
                        FrameButton(text = "Find channels", onClick = onSearch, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            } else {
                item(key = "subs-channels") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        items(channels, key = { it.id }) { channel ->
                            Column(
                                Modifier.width(68.dp).clickable(role = Role.Button, onClickLabel = "Open ${channel.title}") { onOpenChannel(channel.id) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!channel.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = channel.thumbnailUrl,
                                        contentDescription = channel.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(60.dp).clip(CircleShape)
                                    )
                                } else {
                                    FrameAvatar(
                                        imageUrl = null,
                                        name = channel.title,
                                        size = 60.dp,
                                        background = colors.accent,
                                        textColor = Color.White
                                    )
                                }
                                Text(
                                    channel.title,
                                    color = colors.fg,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            if (feed.loading && feed.videos.isEmpty()) {
                item(key = "subs-loading") {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(strokeWidth = 3.dp, color = colors.accent)
                    }
                }
            } else if (feed.videos.isEmpty()) {
                item(key = "subs-empty-videos") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No recent uploads", color = colors.fg, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "New public videos from your subscribed channels will appear here.",
                            color = colors.dim,
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        FrameButton(text = "Find channels", onClick = onSearch)
                    }
                }
            } else {
                items(feed.videos, key = { it.videoId }) { video ->
                    HomeVideoItem(
                        videoId = video.videoId,
                        title = video.title?.takeIf { it.isNotBlank() } ?: "Untitled video",
                        thumbnail = video.thumbnailUrl,
                        channel = video.channelName ?: "YouTube",
                        duration = video.durationSeconds,
                        channelAvatar = video.channelAvatarUrl,
                        metadataLine = videoMetadataLine(video),
                        onClick = { onOpenVideo(video.videoId) }
                    )
                }
            }
        }
    }
}
