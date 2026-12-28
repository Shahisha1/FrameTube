package app.frame.video.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import app.frame.video.ui.components.EmptyState
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.components.PagedList
import app.frame.video.ui.components.VideoRow
import app.frame.video.ui.components.VideoMenuButton
import app.frame.video.ui.components.VideoThumbnail
import app.frame.video.ui.viewmodel.LibraryViewModel
import app.frame.video.ui.viewmodel.SearchViewModel
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.VideoSearchSort
import app.frame.video.domain.sortSearchVideos
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.domain.LibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun ChannelsScreen(vm: LibraryViewModel, onSearch: () -> Unit, onOpenChannel: (String) -> Unit) {
    val items = vm.channels.collectAsLazyPagingItems()
    Column(Modifier.fillMaxSize()) {
        LibraryHeading("YOUR NETWORK", "Channels", "Channels from your saved archive.")
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No channels yet", emptyHint = "Subscribe to a channel and it appears here.", actionLabel = "Search videos", onAction = onSearch) {
                FrameListCard(onClick = { onOpenChannel(it.id) }, onClickLabel = "Open channel",
                    headlineContent = { Text(it.title, maxLines = 1, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text("Subscribed channel") },
                    leadingContent = {
                        if (!it.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = it.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(46.dp).clip(CircleShape)
                            )
                        } else {
                            Surface(Modifier.size(46.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Icon(Icons.Default.AccountCircle, null, modifier = Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun PlaylistsScreen(vm: LibraryViewModel, onOpenPlaylist: (String) -> Unit, onSearch: () -> Unit) {
    val items = vm.playlists.collectAsLazyPagingItems()
    var showCreate by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        LibraryHeading("YOUR COLLECTION", "Playlists", "Your saved video groups.")
        FilledTonalButton(
            onClick = { error = null; showCreate = true },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("New playlist", modifier = Modifier.padding(start = 6.dp))
        }
        Box(Modifier.weight(1f).padding(top = 6.dp)) {
            PagedList(items, key = { it.id }, emptyTitle = "No playlists yet", emptyHint = "Create a playlist, or use Save to playlist on any video.", actionLabel = "Search videos", onAction = onSearch) {
                FrameListCard(onClick = { onOpenPlaylist(it.id) }, onClickLabel = "Open playlist",
                    headlineContent = { Text(it.title, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text("Playlist") },
                    leadingContent = {
                        Surface(Modifier.size(46.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Icon(Icons.Default.List, null, modifier = Modifier.padding(11.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                )
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New playlist") },
            text = {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (optional)") })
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
    onDeleted: () -> Unit
) {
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
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                .height(188.dp).clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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
                Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("PLAYLIST", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f))
                Text(
                    playlist?.title ?: "Playlist",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 2
                )
                Text(
                    "${items.itemCount} videos",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
        }
        if (!playlist?.description.isNullOrBlank()) {
            Text(
                playlist?.description.orEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )
        }
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPlayAll,
                enabled = items.itemCount > 0,
                modifier = Modifier.weight(1f).height(46.dp),
                shape = CircleShape
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text("Play all", modifier = Modifier.padding(start = 4.dp))
            }
            OutlinedButton(
                onClick = { error = null; showAdd = true },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Add video", modifier = Modifier.padding(start = 4.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (playlistId != app.frame.video.data.repository.RoomLibraryRepository.WATCH_LATER_PLAYLIST_ID) {
                TextButton(onClick = { title = playlist?.title.orEmpty(); description = playlist?.description.orEmpty(); error = null; showEdit = true }, enabled = playlist != null) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Text("Edit", modifier = Modifier.padding(start = 4.dp))
                }
                TextButton(onClick = { error = null; showDelete = true }, enabled = playlist != null) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text("Delete", modifier = Modifier.padding(start = 4.dp), color = MaterialTheme.colorScheme.error)
                }
            } else {
                Text("Saved on this device", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) }
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "This playlist is empty", emptyHint = "Add a YouTube video ID or link, or save a video from the player.") {
                VideoRow(it, onPlayVideo) {
                    IconButton(onClick = { vm.removeVideoFromPlaylist(playlistId, it.id) { error = it } }) {
                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove from playlist", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add video") },
            text = {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(value = videoInput, onValueChange = { videoInput = it }, label = { Text("YouTube URL or video ID") }, singleLine = true)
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
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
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
    onSearch: () -> Unit
) {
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
    Column(Modifier.fillMaxSize()) {
        LibraryHeading("History", "Watch history", "Videos you have watched on this device or imported.")
        if (items.itemCount > 0) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showClear = true }) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Clear history", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No watch history", emptyHint = "Videos you watch appear here, newest first.", actionLabel = "Search videos", onAction = onSearch) {
                VideoRow(it, onOpenVideo, trailingContent = {
                    IconButton(onClick = { vm.removeHistoryEntry(it.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove from watch history")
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
fun LikedScreen(vm: LibraryViewModel, onOpenVideo: (String) -> Unit, onSearch: () -> Unit) {
    val items = vm.liked.collectAsLazyPagingItems()
    Column(Modifier.fillMaxSize()) {
        LibraryHeading("Liked videos", "Liked videos", "Videos you have marked as liked.")
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No liked videos", emptyHint = "Tap like on a video to keep it here.", actionLabel = "Search videos", onAction = onSearch) { VideoRow(it, onOpenVideo) }
        }
    }
}

@Composable
private fun LibraryHeading(kicker: String, title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(kicker, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = headlineContent,
            supportingContent = supportingContent,
            leadingContent = leadingContent,
            trailingContent = trailingContent,
            modifier = Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick)
        )
    }
}

@Composable
private fun SearchMessagePanel(title: String, hint: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val query by vm.query.collectAsStateWithLifecycle()
    val submittedQuery by vm.submittedQuery.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val sortMode by vm.sortMode.collectAsStateWithLifecycle()
    val online by vm.onlineResults.collectAsStateWithLifecycle()
    val sortedOnlineItems = remember(online.items, sortMode) {
        sortSearchVideos(online.items, sortMode)
    }
    val loading by vm.onlineLoading.collectAsStateWithLifecycle()
    val loadingMore by vm.loadingMore.collectAsStateWithLifecycle()
    val error by vm.onlineError.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val recent by vm.recentSearches.collectAsStateWithLifecycle()
    val libraryItems = vm.results.collectAsLazyPagingItems()
    val searching = submittedQuery == query.trim() && submittedQuery.isNotBlank()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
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

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.weight(1f).height(48.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .focusRequester(focusRequester),
                singleLine = true,
                placeholder = { Text("Search FrameTube", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                },
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    disabledContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )
            Button(
                onClick = submitSearch,
                modifier = Modifier.height(48.dp),
                shape = CircleShape
            ) {
                Text("Search")
            }
        }
        if (searching) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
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
            if (filter == "videos") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sort", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        VideoSearchSort.RELEVANCE to "Relevant",
                        VideoSearchSort.MOST_VIEWED to "Views",
                        VideoSearchSort.LONGEST to "Longest",
                        VideoSearchSort.SHORTEST to "Shortest"
                    ).forEach { (mode, label) ->
                        FrameFilterChip(label, selected = sortMode == mode, onClick = { vm.selectSort(mode) })
                    }
                }
            }
        }
        LazyColumn(Modifier.weight(1f).navigationBarsPadding()) {
            if (query.isBlank()) {
                if (recent.isNotEmpty()) {
                    item(key = "recent-header") {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Recent searches",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp)
                            )
                            TextButton(onClick = vm::clearRecentSearches) { Text("Clear all") }
                        }
                    }
                    items(recent, key = { it.id }) { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { chooseSuggestion(item.query) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.padding(10.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(item.query, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { vm.removeRecentSearch(item.query) }) {
                                Icon(Icons.Default.Clear, contentDescription = "Remove recent search")
                            }
                        }
                    }
                } else {
                    item(key = "search-empty") {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Search FrameTube", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Find videos, channels and playlists. Suggestions appear as you type, and your recent searches stay on this device.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (!searching) {
                if (suggestions.isNotEmpty()) {
                    items(suggestions, key = { it }) { suggestion ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { chooseSuggestion(suggestion) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.padding(10.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(suggestion, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    item(key = "search-submit") {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Ready to search", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Press Enter or tap below to search for “${query.trim()}”.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = submitSearch, shape = CircleShape) { Text("Search") }
                            }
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
                            CircularProgressIndicator(strokeWidth = 3.dp)
                            Text("Searching…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else if (error != null && online.items.isEmpty() && online.channels.isEmpty() && online.playlists.isEmpty()) {
                    item(key = "search-error") {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Search failed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                                Text(error.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                Button(onClick = vm::searchNow, shape = CircleShape) { Text("Try again") }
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
                                headlineContent = { Text(channel.title, maxLines = 2, style = MaterialTheme.typography.titleMedium) },
                                supportingContent = { Text("YouTube channel") },
                                leadingContent = {
                                    if (!channel.thumbnailUrl.isNullOrBlank()) AsyncImage(
                                        model = channel.thumbnailUrl, contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(CircleShape)
                                    ) else Surface(Modifier.size(46.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                        Icon(Icons.Default.AccountCircle, null, modifier = Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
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
                                headlineContent = { Text(playlist.title, maxLines = 2, style = MaterialTheme.typography.titleMedium) },
                                supportingContent = { Text("YouTube playlist") },
                                leadingContent = {
                                    if (!playlist.thumbnailUrl.isNullOrBlank()) VideoThumbnail(playlist.thumbnailUrl, Modifier.size(108.dp, 62.dp))
                                    else Surface(Modifier.size(108.dp, 62.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Icon(Icons.Default.List, null, modifier = Modifier.padding(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            )
                        }
                    }
                    else -> {
                        if (online.items.isEmpty()) item(key = "no-videos") {
                            SearchMessagePanel("No videos found", "Try a different word, or check Channels and Playlists.")
                        }
                        items(sortedOnlineItems, key = { it.videoId }) { result ->
                            VideoRow(
                                app.frame.video.data.local.VideoEntity(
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
                                metadataLine = videoMetadataLine(result)
                            )
                        }
                    }
                }
                if (error != null && (online.items.isNotEmpty() || online.channels.isNotEmpty() || online.playlists.isNotEmpty())) {
                    item(key = "search-pagination-error") {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(error.orEmpty(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                TextButton(onClick = vm::loadMore) { Text("Retry") }
                            }
                        }
                    }
                }
                if (online.nextPageToken != null) {
                    item(key = "search-load-more") {
                        Button(
                            onClick = vm::loadMore,
                            enabled = !loadingMore,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(46.dp),
                            shape = CircleShape
                        ) {
                            if (loadingMore) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Text("Loading…", modifier = Modifier.padding(start = 8.dp))
                            } else Text("Load more")
                        }
                    }
                }
                item(key = "saved-header") {
                    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Text(
                            "Saved in your library",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
                if (libraryItems.itemCount == 0) {
                    item(key = "saved-empty") {
                        Text(
                            "No saved videos match this search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    items(count = libraryItems.itemCount) { index -> libraryItems[index]?.let { VideoRow(it, onOpenVideo) } }
                }
            }
        }
    }
}

@Composable
fun SubscriptionsScreen(
    vm: LibraryViewModel,
    discovery: DiscoveryViewModel,
    onSearch: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val channels by vm.subscribedChannels.collectAsStateWithLifecycle()
    val feed by discovery.state.collectAsStateWithLifecycle()
    var selectedChannelId by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val visibleVideos = remember(feed.videos, selectedChannelId) {
        if (selectedChannelId == null) feed.videos else feed.videos.filter { it.channelId == selectedChannelId }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Subscriptions",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = {
                    val payload = org.json.JSONArray().apply {
                        channels.forEach { channel ->
                            put(
                                org.json.JSONObject()
                                    .put("id", channel.id)
                                    .put("title", channel.title)
                                    .put(
                                        "url",
                                        channel.channelUrl?.takeIf { it.isNotBlank() }
                                            ?: "https://www.youtube.com/channel/${channel.id}"
                                    )
                            )
                        }
                    }.toString(2)
                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "FrameTube subscriptions")
                        putExtra(android.content.Intent.EXTRA_TEXT, payload)
                    }
                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Export subscriptions"))
                },
                enabled = channels.isNotEmpty()
            ) { Icon(Icons.Default.Share, contentDescription = "Export subscriptions") }
            IconButton(onClick = discovery::refresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh subscriptions")
            }
        }

        if (channels.isNotEmpty()) {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(channels, key = { it.id }) { channel ->
                    Column(
                        Modifier.width(68.dp).clickable(
                            role = Role.Button,
                            onClickLabel = "Open ${channel.title} channel",
                            onClick = { onOpenChannel(channel.id) }
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier.size(60.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!channel.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = channel.thumbnailUrl,
                                    contentDescription = channel.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Text(channel.title.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Text(
                            channel.title,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all-subscriptions") {
                    FrameFilterChip("All", selected = selectedChannelId == null, onClick = { selectedChannelId = null })
                }
                items(channels, key = { "filter-${it.id}" }) { channel ->
                    FrameFilterChip(
                        label = channel.title,
                        selected = selectedChannelId == channel.id,
                        onClick = { selectedChannelId = if (selectedChannelId == channel.id) null else channel.id }
                    )
                }
            }
        } else {
            EmptyState(
                "No channels yet",
                "Subscribe to a channel from a video to see its uploads here.",
                "Find channels",
                onSearch
            )
        }

        when {
            feed.loading && feed.videos.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            feed.videos.isEmpty() && feed.error != null -> EmptyState(
                "Could not load uploads",
                feed.error.orEmpty(),
                "Try again",
                discovery::refresh
            )
            visibleVideos.isEmpty() -> EmptyState(
                if (selectedChannelId == null) "No recent uploads" else "No recent uploads from this channel",
                if (selectedChannelId == null) "New public videos from your subscribed channels will appear here." else "Try another channel or switch back to All.",
                when {
                    selectedChannelId == null -> "Find channels"
                    feed.subscriptionNextPages.isNotEmpty() -> "Load more uploads"
                    else -> "Show all uploads"
                },
                when {
                    selectedChannelId == null -> onSearch
                    feed.subscriptionNextPages.isNotEmpty() -> discovery::loadMoreSubscriptions
                    else -> { { selectedChannelId = null } }
                }
            )
            else -> LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(visibleVideos, key = { it.videoId }) { video ->
                    HomeVideoItem(
                        videoId = video.videoId,
                        title = video.title?.takeIf { it.isNotBlank() } ?: "YouTube video",
                        thumbnail = video.thumbnailUrl,
                        channel = video.channelName ?: "Subscribed channel",
                        duration = video.durationSeconds,
                        channelAvatar = video.channelAvatarUrl,
                        metadataLine = videoMetadataLine(video),
                        onClick = { onOpenVideo(video.videoId) }
                    )
                }
                if (feed.subscriptionNextPages.isNotEmpty() || feed.subscriptionLoadingMore) {
                    item(key = "subscriptions-load-more") {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            feed.subscriptionMoreError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = discovery::loadMoreSubscriptions,
                                enabled = !feed.subscriptionLoadingMore,
                                shape = CircleShape
                            ) {
                                if (feed.subscriptionLoadingMore) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text(if (feed.subscriptionMoreError != null) "Try again" else "Load more uploads")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineVideoRow(video: VideoMetadataResult, onOpenVideo: (String) -> Unit) {
    ListItem(
        headlineContent = { Text(video.title ?: "YouTube video", maxLines = 2) },
        supportingContent = { Text("YouTube · NewPipe Extractor") },
        leadingContent = {
            if (!video.thumbnailUrl.isNullOrBlank()) {
                VideoThumbnail(video.thumbnailUrl, Modifier.size(116.dp, 66.dp))
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
            }
        },
        modifier = Modifier.clickable(onClickLabel = "Open video") { onOpenVideo(video.videoId) }
    )
}
