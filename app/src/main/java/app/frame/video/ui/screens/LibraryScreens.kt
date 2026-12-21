package app.frame.video.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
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
import app.frame.video.ui.components.PagedList
import app.frame.video.ui.components.VideoRow
import app.frame.video.ui.components.VideoThumbnail
import app.frame.video.ui.viewmodel.LibraryViewModel
import app.frame.video.ui.viewmodel.SearchViewModel
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.domain.LibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun ChannelsScreen(vm: LibraryViewModel, onImport: () -> Unit, onOpenChannel: (String) -> Unit) {
    val items = vm.channels.collectAsLazyPagingItems()
    Column(Modifier.fillMaxSize()) {
        LibraryHeading("YOUR NETWORK", "Channels", "Channels from your saved archive.")
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No channels yet", emptyHint = "Subscriptions from your Takeout appear here.", actionLabel = "Import Takeout", onAction = onImport) {
                ListItem(
                    headlineContent = { Text(it.title, maxLines = 1) },
                    supportingContent = { Text("Subscribed channel") },
                    leadingContent = {
                        if (!it.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = it.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(CircleShape)
                            )
                        } else {
                            Icon(Icons.Default.AccountCircle, null)
                        }
                    },
                    modifier = Modifier.clickable(onClickLabel = "Open channel") { onOpenChannel(it.id) }
                )
            }
        }
    }
}

@Composable
fun PlaylistsScreen(vm: LibraryViewModel, onOpenPlaylist: (String) -> Unit, onImport: () -> Unit) {
    val items = vm.playlists.collectAsLazyPagingItems()
    var showCreate by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        LibraryHeading("YOUR COLLECTION", "Playlists", "Your saved video groups.")
        OutlinedButton(onClick = { error = null; showCreate = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("New playlist")
        }
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No playlists yet", emptyHint = "Create a playlist or import one from Takeout.", actionLabel = "Import Takeout", onAction = onImport) {
                ListItem(
                    headlineContent = { Text(it.title) },
                    supportingContent = { Text("Playlist") },
                    leadingContent = { Icon(Icons.Default.List, null) },
                    modifier = Modifier.clickable(onClickLabel = "Open playlist") { onOpenPlaylist(it.id) }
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
            Modifier.fillMaxWidth().height(176.dp).background(MaterialTheme.colorScheme.surfaceVariant)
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
                    style = MaterialTheme.typography.headlineSmall,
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
            Button(onClick = onPlayAll, enabled = items.itemCount > 0, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text("Play all", modifier = Modifier.padding(start = 4.dp))
            }
            OutlinedButton(onClick = { error = null; showAdd = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Add video", modifier = Modifier.padding(start = 4.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { title = playlist?.title.orEmpty(); description = playlist?.description.orEmpty(); error = null; showEdit = true }, enabled = playlist != null) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Text("Edit", modifier = Modifier.padding(start = 4.dp))
            }
            TextButton(onClick = { error = null; showDelete = true }, enabled = playlist != null) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("Delete", modifier = Modifier.padding(start = 4.dp), color = MaterialTheme.colorScheme.error)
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
    onImport: () -> Unit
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
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Text("Clear history", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No watch history", emptyHint = "Imported watch history appears here, newest first.", actionLabel = "Import Takeout", onAction = onImport) {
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
fun LikedScreen(vm: LibraryViewModel, onOpenVideo: (String) -> Unit, onImport: () -> Unit) {
    val items = vm.liked.collectAsLazyPagingItems()
    Column(Modifier.fillMaxSize()) {
        LibraryHeading("Liked videos", "Liked videos", "Videos you have marked as liked.")
        Box(Modifier.weight(1f)) {
            PagedList(items, key = { it.id }, emptyTitle = "No liked videos", emptyHint = "Frame has not found a verified liked-videos file in the Takeout formats it understands yet.", actionLabel = "Import Takeout", onAction = onImport) { VideoRow(it, onOpenVideo) }
        }
    }
}

@Composable
private fun LibraryHeading(kicker: String, title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
    ) {
        Text(kicker, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val online by vm.onlineResults.collectAsStateWithLifecycle()
    val loading by vm.onlineLoading.collectAsStateWithLifecycle()
    val loadingMore by vm.loadingMore.collectAsStateWithLifecycle()
    val error by vm.onlineError.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val recent by vm.recentSearches.collectAsStateWithLifecycle()
    val libraryItems = vm.results.collectAsLazyPagingItems()
    val searching = submittedQuery == query.trim() && submittedQuery.isNotBlank()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    LaunchedEffect(focusSignal) {
        if (focusSignal > 0) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            TextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                singleLine = true,
                placeholder = { Text("Search videos, channels and playlists") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                },
                shape = RoundedCornerShape(26.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.searchNow() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("videos" to "Videos", "channels" to "Channels", "playlists" to "Playlists").forEach { (value, label) ->
                FilterChip(
                    selected = filter == value,
                    onClick = { vm.selectFilter(value) },
                    label = { Text(label) },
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
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LazyColumn(Modifier.weight(1f)) {
            if (query.isBlank()) {
                if (recent.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 0.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                "Recent searches",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(top = 8.dp, bottom = 6.dp)
                            )
                            TextButton(onClick = vm::clearRecentSearches) { Text("Clear all") }
                        }
                    }
                    items(recent, key = { it.id }) { item ->
                        ListItem(
                            headlineContent = { Text(item.query) },
                            leadingContent = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingContent = {
                                IconButton(onClick = { vm.removeRecentSearch(item.query) }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Remove recent search")
                                }
                            },
                            modifier = Modifier.clickable { vm.useSuggestion(item.query) }
                        )
                    }
                } else {
                    item {
                        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Search videos, channels and playlists", style = MaterialTheme.typography.titleMedium)
                            Text("Your search history stays on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else if (!searching) {
                if (suggestions.isNotEmpty()) {
                    items(suggestions, key = { it }) { suggestion ->
                        ListItem(
                            headlineContent = { Text(suggestion) },
                            leadingContent = { Icon(Icons.Default.Search, contentDescription = null) },
                            modifier = Modifier.clickable { vm.useSuggestion(suggestion) }
                        )
                    }
                } else {
                    item { Text("Press Enter to search.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp)) }
                }
            } else {
                if (loading && online.items.isEmpty() && online.channels.isEmpty() && online.playlists.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (error != null && online.items.isEmpty() && online.channels.isEmpty() && online.playlists.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                            Button(onClick = vm::searchNow) { Text("Try again") }
                        }
                    }
                } else when (filter) {
                    "channels" -> {
                        if (online.channels.isEmpty()) item { Text("No channels found.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp)) }
                        items(online.channels, key = { it.url }) { channel ->
                            ListItem(
                                headlineContent = { Text(channel.title, maxLines = 2) },
                                supportingContent = { Text("YouTube channel") },
                                leadingContent = {
                                    if (!channel.thumbnailUrl.isNullOrBlank()) AsyncImage(
                                        model = channel.thumbnailUrl, contentDescription = null,
                                        modifier = Modifier.size(48.dp).clip(CircleShape)
                                    ) else Icon(Icons.Default.AccountCircle, null)
                                },
                                modifier = Modifier.clickable { onOpenChannel(channel.url) }
                            )
                        }
                    }
                    "playlists" -> {
                        if (online.playlists.isEmpty()) item { Text("No playlists found.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp)) }
                        items(online.playlists, key = { it.url }) { playlist ->
                            ListItem(
                                headlineContent = { Text(playlist.title, maxLines = 2) },
                                supportingContent = { Text("YouTube playlist") },
                                leadingContent = {
                                    if (!playlist.thumbnailUrl.isNullOrBlank()) VideoThumbnail(playlist.thumbnailUrl, Modifier.size(112.dp, 63.dp))
                                    else Icon(Icons.Default.List, null)
                                },
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(playlist.url)))
                                    }
                                }
                            )
                        }
                    }
                    else -> {
                        if (online.items.isEmpty()) item { Text("No videos found.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp)) }
                        items(online.items, key = { it.videoId }) { result ->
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
                if (online.nextPageToken != null) {
                    item {
                        Button(onClick = vm::loadMore, enabled = !loadingMore, modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                            if (loadingMore) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Load more")
                        }
                    }
                }
                item {
                    androidx.compose.material3.HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Saved in your library", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp))
                }
                if (libraryItems.itemCount == 0) {
                    item { Text("No saved videos match this search.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) }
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
    onImport: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val channels = vm.channels.collectAsLazyPagingItems()
    val feed by discovery.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Subscriptions", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Latest uploads from your channels",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onImport) { Text("Manage") }
            IconButton(onClick = discovery::refresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh subscriptions")
            }
        }

        if (channels.itemCount > 0) {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(channels.itemCount) { index ->
                    channels[index]?.let { channel ->
                        Column(
                            Modifier.width(68.dp).clickable { onOpenChannel(channel.id) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(56.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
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
            }
        } else {
            Text(
                "Your channels will appear here",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Latest", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                if (feed.videos.isEmpty()) " " else "${feed.videos.size} uploads",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when {
            feed.loading && feed.videos.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            feed.videos.isEmpty() -> EmptyState(
                "No recent uploads",
                "New public videos from your subscribed channels will appear here.",
                "Import subscriptions",
                onImport
            )
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, end = 12.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(feed.videos, key = { it.videoId }) { video ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenVideo(video.videoId) },
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            Modifier.width(148.dp).height(84.dp).clip(RoundedCornerShape(8.dp))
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
                            video.durationSeconds?.takeIf { it > 0L }?.let { duration ->
                                val label = if (duration >= 3600L) "%d:%02d:%02d".format(duration / 3600L, (duration % 3600L) / 60L, duration % 60L)
                                    else "%d:%02d".format(duration / 60L, duration % 60L)
                                Text(
                                    label,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                                        .background(Color.Black.copy(alpha = 0.88f), RoundedCornerShape(3.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                video.title?.takeIf { it.isNotBlank() } ?: "YouTube video",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                video.channelName ?: "Subscribed channel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            videoMetadataLine(video)?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
