package app.frame.video.ui

import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.frame.video.AppContainer
import app.frame.video.core.datastore.FramePreferences
import app.frame.video.data.worker.SubscriptionNotificationWorker
import app.frame.video.core.datastore.PipedConfig
import app.frame.video.domain.playback.PlaybackQueueEntry
import app.frame.video.domain.playback.PlaybackQueueMode
import app.frame.video.ui.components.MiniPlayer
import app.frame.video.ui.navigation.Routes
import app.frame.video.ui.screens.ChannelsScreen
import app.frame.video.ui.screens.SubscriptionsScreen
import app.frame.video.ui.screens.ChannelDetailScreen
import app.frame.video.ui.screens.DetailsScreen
import app.frame.video.ui.screens.DownloadsScreen
import app.frame.video.ui.screens.HistoryScreen
import app.frame.video.ui.screens.HomeScreen
import app.frame.video.ui.screens.ImportScreen
import app.frame.video.ui.screens.LikedScreen
import app.frame.video.ui.screens.LocalDownloadPlayerScreen
import app.frame.video.ui.screens.PlayerScreen
import app.frame.video.ui.screens.PlaylistDetailScreen
import app.frame.video.ui.screens.PlaylistsScreen
import app.frame.video.ui.screens.SearchScreen
import app.frame.video.ui.screens.SettingsScreen
import app.frame.video.ui.screens.LibraryScreen
import app.frame.video.ui.screens.ShortsScreen
import app.frame.video.ui.viewmodel.ImportViewModel
import app.frame.video.ui.viewmodel.ChannelDetailViewModel
import app.frame.video.ui.viewmodel.LibraryViewModel
import app.frame.video.ui.viewmodel.PlayerViewModel
import app.frame.video.ui.viewmodel.SearchViewModel
import app.frame.video.ui.viewmodel.DiscoveryViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrameApp(
    container: AppContainer,
    darkTheme: Boolean,
    dynamicColor: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    isInPip: Boolean = false,
    onEnterPip: () -> Unit = {},
    onPipEligibleChanged: (Boolean) -> Unit = {}
) {
    val nav = rememberNavController()
    var topMenuExpanded by remember { mutableStateOf(false) }
    var homeScrollRequest by remember { mutableStateOf(0) }
    var searchFocusRequest by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val library: LibraryViewModel = viewModel(factory = viewModelFactory { initializer { LibraryViewModel(container.library) } })
    val search: SearchViewModel = viewModel(factory = viewModelFactory { initializer { SearchViewModel(container.library, container.providerManager.metadataProvider("newpipe")!!) } })
    val discovery: DiscoveryViewModel = viewModel(factory = viewModelFactory { initializer { DiscoveryViewModel(container.library, container.channelProvider, container.providerManager.metadataProvider("newpipe")!!) } })
    val importVm: ImportViewModel = viewModel(factory = viewModelFactory { initializer { ImportViewModel(container.importer, container.contentResolver, container.metadataEnrichmentScheduler) } })
    val piped by container.preferences.pipedConfig.collectAsStateWithLifecycle(initialValue = PipedConfig(false, ""))
    val sponsorBlockEnabled by container.preferences.sponsorBlockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val sponsorBlockCategories by container.preferences.sponsorBlockCategories.collectAsStateWithLifecycle(initialValue = FramePreferences.DEFAULT_SPONSORBLOCK_CATEGORIES)
    val deArrowEnabled by container.preferences.deArrowEnabled.collectAsStateWithLifecycle(initialValue = false)
    val returnDislikeEnabled by container.preferences.returnDislikeEnabled.collectAsStateWithLifecycle(initialValue = false)
    val hideShorts by container.preferences.hideShorts.collectAsStateWithLifecycle(initialValue = false)
    val mutedKeywords by container.preferences.mutedKeywords.collectAsStateWithLifecycle(initialValue = "")
    val maxPerChannel by container.preferences.maxPerChannel.collectAsStateWithLifecycle(initialValue = 3)
    val autoplayEnabled by container.preferences.autoplayEnabled.collectAsStateWithLifecycle(initialValue = true)
    val subscriptionNotificationsEnabled by container.preferences.subscriptionNotificationsEnabled.collectAsStateWithLifecycle(initialValue = false)
    LaunchedEffect(subscriptionNotificationsEnabled) {
        if (subscriptionNotificationsEnabled) SubscriptionNotificationWorker.schedule(context)
        else SubscriptionNotificationWorker.cancel(context)
    }
    val accentPalette by container.preferences.accentPalette.collectAsStateWithLifecycle(initialValue = "red")
    val contentCountry by container.preferences.contentCountry.collectAsStateWithLifecycle(initialValue = "NP")
    LaunchedEffect(contentCountry) { app.frame.video.data.remote.newpipe.NewPipeClient.setContentCountry(contentCountry) }
    LaunchedEffect(autoplayEnabled) { container.playbackSession.setAutoplayEnabled(autoplayEnabled) }

    val items = listOf(
        NavItem(Routes.HOME, "Home", Icons.Default.Home),
        NavItem(Routes.SHORTS, "Shorts", Icons.Default.PlayArrow),
        NavItem(Routes.SEARCH, "Search", Icons.Default.Search),
        NavItem(Routes.SUBSCRIPTIONS, "Subscriptions", Icons.Default.Subscriptions),
        NavItem(Routes.LIBRARY, "Library", Icons.Default.VideoLibrary)
    )
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val isShortsDestination = destination?.hierarchy?.any { it.route == Routes.SHORTS } == true
    val isSearchDestination = destination?.hierarchy?.any { it.route == Routes.SEARCH } == true
    val isWatchDestination = destination?.hierarchy?.any { it.route == Routes.PLAYER || it.route == Routes.DETAILS || it.route == Routes.LOCAL_PLAYER } == true
    val isRootDestination = items.any { item -> destination?.hierarchy?.any { it.route == item.route } == true }
    val showNavigation = !isWatchDestination
    val sessionState by container.playbackSession.state.collectAsStateWithLifecycle()
    val openVideo = { id: String -> nav.navigate(Routes.player(id)) }
    val openImport = { nav.navigate(Routes.IMPORT) }
    val openSearch = { nav.navigate(Routes.SEARCH) }
    val miniEntry = sessionState.queue.current?.takeIf { it.videoId == sessionState.currentVideoId }
    val showMiniPlayer = !isInPip && !isWatchDestination && !isShortsDestination && miniEntry != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!isShortsDestination && !isSearchDestination && !isWatchDestination) TopAppBar(
                navigationIcon = {
                    if (!isRootDestination) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    if (isRootDestination) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("frame", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.8).sp)
                            Text("tube", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, letterSpacing = (-0.8).sp)
                        }
                    } else {
                        Text(
                            when (destination?.route) {
                                Routes.CHANNEL -> "Channel"
                                Routes.PLAYLIST -> "Playlist"
                                Routes.PLAYLISTS -> "Playlists"
                                Routes.HISTORY -> "History"
                                Routes.LIKED -> "Liked videos"
                                Routes.DOWNLOADS -> "Downloads"
                                Routes.SETTINGS -> "Settings"
                                Routes.IMPORT -> "Import"
                                else -> "FrameTube"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { nav.navigate(Routes.DOWNLOADS) }) {
                        Icon(Icons.Default.Download, contentDescription = "Downloads")
                    }
                    IconButton(onClick = { nav.navigate(Routes.HISTORY) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "History")
                    }
                    Box {
                        IconButton(onClick = { topMenuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = topMenuExpanded,
                            onDismissRequest = { topMenuExpanded = false },
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = 4.dp
                        ) {
                            DropdownMenuItem(
                                text = { Text("Subscriptions") },
                                leadingIcon = { Icon(Icons.Default.Subscriptions, contentDescription = null) },
                                onClick = { topMenuExpanded = false; nav.navigate(Routes.SUBSCRIPTIONS) }
                            )
                            DropdownMenuItem(
                                text = { Text("Playlists") },
                                leadingIcon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                                onClick = { topMenuExpanded = false; nav.navigate(Routes.PLAYLISTS) }
                            )
                            DropdownMenuItem(
                                text = { Text("Watch history") },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = { topMenuExpanded = false; nav.navigate(Routes.HISTORY) }
                            )
                            DropdownMenuItem(
                                text = { Text("Liked videos") },
                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                                onClick = { topMenuExpanded = false; nav.navigate(Routes.LIKED) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = { topMenuExpanded = false; nav.navigate(Routes.SETTINGS) }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column {
                if (showMiniPlayer && miniEntry != null) {
                    MiniPlayer(
                        title = miniEntry.title.ifBlank { sessionState.currentTitle ?: "Now playing" },
                        thumbnailUrl = miniEntry.thumbnailUrl,
                        isPlaying = sessionState.isPlaying,
                        positionMs = sessionState.positionMs,
                        durationMs = sessionState.durationMs,
                        onTogglePlay = { container.playbackSession.togglePlayback() },
                        onClose = { container.playbackSession.clearQueue() },
                        onOpen = { openVideo(miniEntry.videoId) }
                    )
                }
                if (showNavigation) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(76.dp)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        androidx.compose.foundation.layout.Row(
                            Modifier.fillMaxWidth().align(androidx.compose.ui.Alignment.BottomCenter)
                                .height(62.dp)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            items.forEachIndexed { index, item ->
                                val selected = destination?.hierarchy?.any { it.route == item.route } == true
                                if (index == 2) {
                                    androidx.compose.foundation.layout.Box(
                                        Modifier.weight(1f).height(62.dp),
                                        contentAlignment = androidx.compose.ui.Alignment.Center
                                    ) {
                                        androidx.compose.foundation.layout.Column(
                                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(top = 22.dp)
                                        ) {
                                            Text("Search", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                } else {
                                    androidx.compose.foundation.layout.Column(
                                        Modifier.weight(1f).height(62.dp)
                                            .clickable {
                                                if (item.route == Routes.HOME) {
                                                    if (!selected) {
                                                        nav.navigate(Routes.HOME) {
                                                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                                            launchSingleTop = true
                                                            // A deliberate Home tap should return to the top,
                                                            // not restore an old feed scroll position.
                                                            restoreState = false
                                                        }
                                                    }
                                                    homeScrollRequest += 1
                                                } else {
                                                    nav.navigate(item.route) {
                                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            },
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                                    ) {
                                        Icon(item.icon, contentDescription = item.label,
                                            tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp))
                                        Text(item.label, maxLines = 1, style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        androidx.compose.material3.FloatingActionButton(
                            onClick = {
                                if (isSearchDestination) searchFocusRequest += 1 else openSearch()
                            },
                            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter).size(44.dp),
                            shape = androidx.compose.foundation.shape.CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(4.dp, 4.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search videos", modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = nav, startDestination = Routes.HOME, modifier = Modifier.weight(1f)) {
                composable(Routes.HOME) {
                    HomeScreen(
                        library, discovery,
                        onOpenImport = { openImport() },
                        onOpenChannels = { nav.navigate(Routes.SUBSCRIPTIONS) },
                        onOpenSearch = { openSearch() },
                        onExploreTopic = { topic ->
                            search.setQuery(topic)
                            search.searchNow()
                            openSearch()
                        },
                        onOpenVideo = openVideo,
                        onOpenRecommendation = { id, videos ->
                            val entries = videos.map { PlaybackQueueEntry(it.videoId, it.title.orEmpty(), it.thumbnailUrl) }
                            val startIndex = entries.indexOfFirst { it.videoId == id }.coerceAtLeast(0)
                            container.playbackSession.setQueue(entries, PlaybackQueueMode.AUTOPLAY, startIndex)
                            openVideo(id)
                        },
                        onOpenShorts = { selectedId ->
                            val shorts = discovery.state.value.shortsVideos
                            val entries = shorts.map { PlaybackQueueEntry(it.videoId, it.title.orEmpty(), it.thumbnailUrl) }
                            val startIndex = selectedId?.let { id -> entries.indexOfFirst { it.videoId == id } }?.takeIf { it >= 0 } ?: 0
                            if (entries.isNotEmpty()) container.playbackSession.setQueue(entries, PlaybackQueueMode.SHORTS, startIndex)
                            nav.navigate(Routes.SHORTS)
                        },
                        hideShorts = hideShorts,
                        mutedKeywords = mutedKeywords,
                        maxPerChannel = maxPerChannel,
                        scrollToTopSignal = homeScrollRequest
                    )
                }
                composable(Routes.SHORTS) {
                    ShortsScreen(
                        discovery = discovery,
                        providers = container.providerManager,
                        library = container.library,
                        session = container.playbackSession,
                        onOpenVideo = openVideo,
                        onClose = {
                            nav.navigate(Routes.HOME) {
                                popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onOpenSearch = { openSearch() }
                    )
                }
                composable(Routes.SUBSCRIPTIONS) { SubscriptionsScreen(library, discovery, onImport = { openImport() }, onOpenChannel = { nav.navigate(Routes.channel(it)) }, onOpenVideo = openVideo) }
                composable(Routes.LIBRARY) {
                    LibraryScreen(
                        vm = library,
                        repository = container.library,
                        metadataProvider = container.providerManager.metadataProvider("newpipe")!!,
                        downloads = container.downloads,
                        onOpenVideo = openVideo,
                        onOpenChannel = { nav.navigate(Routes.channel(it)) },
                        onOpenPlaylist = { nav.navigate(Routes.playlist(it)) },
                        onPlayDownload = { id -> nav.navigate(Routes.localPlayer(id)) },
                        onImport = openImport
                    )
                }
                composable(Routes.PLAYLISTS) { PlaylistsScreen(library, onOpenPlaylist = { nav.navigate(Routes.playlist(it)) }, onImport = { openImport() }) }
                composable(Routes.CHANNEL) { entry ->
                    val id = entry.arguments?.getString("channelId").orEmpty()
                    val channelVm: ChannelDetailViewModel = viewModel(
                        key = "channel-$id",
                        factory = viewModelFactory { initializer { ChannelDetailViewModel(id, container.library, container.channelProvider) } }
                    )
                    ChannelDetailScreen(channelVm, openVideo)
                }
                composable(Routes.PLAYLIST) { entry ->
                    val playlistId = entry.arguments?.getString("playlistId").orEmpty()
                    val playFromPlaylist: (String?) -> Unit = { requestedId ->
                        scope.launch {
                            try {
                                val videos = container.library.playlistVideos(playlistId)
                                if (videos.isEmpty()) return@launch
                                val first = requestedId ?: videos.first().id
                                val entries = videos.map {
                                    PlaybackQueueEntry(it.id, it.title.orEmpty(), it.thumbnailUrl)
                                }
                                val startIndex = entries.indexOfFirst { it.videoId == first }.coerceAtLeast(0)
                                container.playbackSession.setQueue(entries, PlaybackQueueMode.USER, startIndex)
                                nav.navigate(Routes.player(first))
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                // Keep the playlist screen usable if its queue cannot be loaded.
                            }
                        }
                    }
                    PlaylistDetailScreen(
                        playlistId = playlistId,
                        vm = library,
                        onPlayVideo = { playFromPlaylist(it) },
                        onPlayAll = { playFromPlaylist(null) },
                        onDeleted = { nav.popBackStack() }
                    )
                }
                composable(Routes.HISTORY) {
                    HistoryScreen(
                        vm = library,
                        repository = container.library,
                        metadataProvider = container.providerManager.metadataProvider("newpipe")!!,
                        onOpenVideo = openVideo,
                        onImport = { openImport() }
                    )
                }
                composable(Routes.LIKED) { LikedScreen(library, openVideo, onImport = { openImport() }) }
                composable(Routes.SEARCH) {
                    SearchScreen(
                        search,
                        openVideo,
                        onOpenChannel = { url -> nav.navigate(Routes.channel(url)) },
                        onBack = { nav.popBackStack() },
                        focusSignal = searchFocusRequest
                    )
                }
                composable(Routes.DOWNLOADS) { DownloadsScreen(container.downloads) { id -> nav.navigate(Routes.localPlayer(id)) } }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        dynamicColor = dynamicColor,
                        onToggleDynamicColor = onToggleDynamicColor,
                        accentPalette = accentPalette,
                        contentCountry = contentCountry,
                        onSetContentCountry = { code -> scope.launch { container.preferences.setContentCountry(code) } },
                        onSetAccentPalette = { palette -> scope.launch { container.preferences.setAccentPalette(palette) } },
                        piped = piped,
                        onSetPiped = { enabled, url -> scope.launch { container.preferences.setPiped(enabled, url.trim()) } },
                        sponsorBlockEnabled = sponsorBlockEnabled,
                        sponsorBlockCategories = sponsorBlockCategories,
                        onSetSponsorBlock = { enabled, categories -> scope.launch { container.preferences.setSponsorBlock(enabled, categories) } },
                        deArrowEnabled = deArrowEnabled,
                        returnDislikeEnabled = returnDislikeEnabled,
                        onSetDeArrow = { enabled -> scope.launch { container.preferences.setDeArrow(enabled) } },
                        onSetReturnDislike = { enabled -> scope.launch { container.preferences.setReturnDislike(enabled) } },
                        hideShorts = hideShorts,
                        mutedKeywords = mutedKeywords,
                        maxPerChannel = maxPerChannel,
                        onSetFeedQuality = { hide, keywords, limit -> scope.launch { container.preferences.setFeedQuality(hide, keywords, limit) } },
                        autoplayEnabled = autoplayEnabled,
                        onSetAutoplayEnabled = { enabled -> scope.launch { container.preferences.setAutoplayEnabled(enabled) } },
                        subscriptionNotificationsEnabled = subscriptionNotificationsEnabled,
                        onSetSubscriptionNotificationsEnabled = { enabled -> scope.launch { container.preferences.setSubscriptionNotificationsEnabled(enabled) } },
                        onImport = { openImport() },
                        onDeleteData = { library.deleteAll { } }
                    )
                }
                composable(Routes.IMPORT) {
                    ImportScreen(importVm, onOpenLibrary = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } })
                }
                composable(Routes.DETAILS) { entry ->
                    val id = entry.arguments?.getString("videoId").orEmpty()
                    DetailsScreen(id, container.library, container.providerManager.metadataProvider("newpipe")!!, onPlay = { nav.navigate(Routes.player(id)) })
                }
                composable(Routes.PLAYER) { entry ->
                    val id = entry.arguments?.getString("videoId").orEmpty()
                    val vm: PlayerViewModel = viewModel(key = "player-$id", factory = viewModelFactory { initializer { PlayerViewModel(id, container.providerManager, container.library, container.communityMetadata) } })
                    PlayerScreen(
                        id,
                        vm,
                        container.playbackSession,
                        container.preferences,
                        onBack = { nav.popBackStack() },
                        onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                        onQueueItemChanged = { nextId ->
                            nav.navigate(Routes.player(nextId)) {
                                popUpTo(Routes.PLAYER) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        library = container.library,
                        downloadStore = container.downloads,
                        metadataProvider = container.providerManager.metadataProvider("newpipe")!!,
                        channelProvider = container.channelProvider,
                        onOpenChannel = { channelId -> nav.navigate(Routes.channel(channelId)) },
                        isInPip = isInPip,
                        onEnterPip = onEnterPip,
                        onPipEligibleChanged = onPipEligibleChanged,
                        commentProvider = container.commentProvider,
                        onOpenRelated = { relatedId -> openVideo(relatedId) }
                    )
                }
                composable(Routes.LOCAL_PLAYER) { entry ->
                    val id = entry.arguments?.getString("downloadId")?.toLongOrNull()
                    if (id != null) LocalDownloadPlayerScreen(id, container.downloads) { nav.popBackStack() } else Text("Invalid download")
                }
            }
        }
    }
}
