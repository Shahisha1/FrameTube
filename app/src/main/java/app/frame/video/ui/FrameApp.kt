package app.frame.video.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.key
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.core.view.WindowCompat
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
import app.frame.video.ui.components.FrameMenu
import app.frame.video.ui.components.FrameMenuItem
import app.frame.video.ui.components.LocalVideoActions
import app.frame.video.ui.components.VideoActions
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Surface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrameApp(
    container: AppContainer,
    darkTheme: Boolean,
    themeMode: String,
    dynamicColor: Boolean,
    onSetThemeMode: (String) -> Unit,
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
    val discovery: DiscoveryViewModel = viewModel(factory = viewModelFactory { initializer { DiscoveryViewModel(container.library, container.channelProvider, container.providerManager.metadataProvider("newpipe")!!, container.preferences) } })
    val importVm: ImportViewModel = viewModel(factory = viewModelFactory { initializer { ImportViewModel(container.importer, container.contentResolver, container.metadataEnrichmentScheduler) } })
    val piped by container.preferences.pipedConfig.collectAsStateWithLifecycle(initialValue = PipedConfig(false, ""))
    val sponsorBlockEnabled by container.preferences.sponsorBlockEnabled.collectAsStateWithLifecycle(initialValue = true)
    val sponsorBlockCategories by container.preferences.sponsorBlockCategories.collectAsStateWithLifecycle(initialValue = FramePreferences.DEFAULT_SPONSORBLOCK_CATEGORIES)
    val deArrowEnabled by container.preferences.deArrowEnabled.collectAsStateWithLifecycle(initialValue = false)
    val returnDislikeEnabled by container.preferences.returnDislikeEnabled.collectAsStateWithLifecycle(initialValue = false)
    val hideShorts by container.preferences.hideShorts.collectAsStateWithLifecycle(initialValue = false)
    val mutedKeywords by container.preferences.mutedKeywords.collectAsStateWithLifecycle(initialValue = "")
    val maxPerChannel by container.preferences.maxPerChannel.collectAsStateWithLifecycle(initialValue = 3)
    val autoplayEnabled by container.preferences.autoplayEnabled.collectAsStateWithLifecycle(initialValue = true)
    val subscriptionNotificationsEnabled by container.preferences.subscriptionNotificationsEnabled.collectAsStateWithLifecycle(initialValue = false)
    val personalizationEnabled by container.preferences.personalizationEnabled.collectAsStateWithLifecycle(initialValue = false)
    LaunchedEffect(personalizationEnabled) { discovery.setPersonalizationEnabled(personalizationEnabled) }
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
    val showNavigation = !isWatchDestination && !isShortsDestination
    val sessionState by container.playbackSession.state.collectAsStateWithLifecycle()
    val discoveryState by discovery.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    SideEffect {
        val window = (context as? android.app.Activity)?.window ?: return@SideEffect
        val darkBars = darkTheme || isShortsDestination
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkBars
            isAppearanceLightNavigationBars = !darkBars
        }
    }
    val openVideo: (String) -> Unit = { id ->
        container.playbackSession.setAudioOnly(false)
        nav.navigate(Routes.player(id)) { launchSingleTop = true }
    }
    val openImport = {
        nav.navigate(Routes.IMPORT) { launchSingleTop = true }
    }
    val openSearch = {
        if (isSearchDestination) {
            searchFocusRequest += 1
        } else {
            nav.navigate(Routes.SEARCH) {
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val miniEntry = sessionState.queue.current?.takeIf { it.videoId == sessionState.currentVideoId }
    val showMiniPlayer = !isInPip && !isWatchDestination && !isShortsDestination && miniEntry != null

    val videoActions = remember(container, discovery) {
        VideoActions(container.library, container.playbackSession, container.downloads, discovery::dismissRecommendation) { id ->
            nav.navigate(Routes.player(id)) { launchSingleTop = true }
            container.playbackSession.setAudioOnly(true)
        }
    }
    CompositionLocalProvider(LocalVideoActions provides videoActions) {
    Scaffold(
        containerColor = if (isShortsDestination) Color.Black else MaterialTheme.colorScheme.background,
        contentWindowInsets = if (isShortsDestination) androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) else androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isShortsDestination && !isSearchDestination && !isWatchDestination) {
                if (isRootDestination) {
                    Row(
                        Modifier.fillMaxWidth().height(72.dp).statusBarsPadding()
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text("frame", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.8).sp)
                            Text("tube", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFF5C7A), letterSpacing = (-0.8).sp)
                        }
                        IconButton(onClick = { nav.navigate(Routes.DOWNLOADS) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Download, contentDescription = "Downloads")
                        }
                        IconButton(onClick = { nav.navigate(Routes.HISTORY) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "History")
                        }
                        Box {
                            IconButton(onClick = { topMenuExpanded = true }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More options")
                            }
                            FrameMenu(topMenuExpanded, { topMenuExpanded = false }) {
                                fun open(route: String) { topMenuExpanded = false; nav.navigate(route) }
                                FrameMenuItem("Subscriptions", Icons.Default.Subscriptions) { open(Routes.SUBSCRIPTIONS) }
                                FrameMenuItem("Playlists", Icons.Default.VideoLibrary) { open(Routes.PLAYLISTS) }
                                FrameMenuItem("Watch history", Icons.Default.Refresh) { open(Routes.HISTORY) }
                                FrameMenuItem("Liked videos", Icons.Default.Favorite) { open(Routes.LIKED) }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                FrameMenuItem("Settings", Icons.Default.Settings) { open(Routes.SETTINGS) }
                            }
                        }
                    }
                } else {
                    Row(
                    Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isRootDestination) {
                        FloatingIconButton(
                            icon = Icons.Default.ArrowBack,
                            description = "Back",
                            onClick = { nav.popBackStack() }
                        )
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isRootDestination) {
                                Text("frame", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.8).sp)
                                Text("tube", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, letterSpacing = (-0.8).sp)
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
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (isRootDestination) {
                        FloatingIconButton(
                            icon = Icons.Default.Download,
                            description = "Downloads",
                            onClick = { nav.navigate(Routes.DOWNLOADS) }
                        )
                        FloatingIconButton(
                            icon = Icons.Default.Refresh,
                            description = "History",
                            onClick = { nav.navigate(Routes.HISTORY) }
                        )
                    }
                    Box {
                        FloatingIconButton(
                            icon = Icons.Default.MoreVert,
                            description = "More options",
                            onClick = { topMenuExpanded = true }
                        )
                        FrameMenu(topMenuExpanded, { topMenuExpanded = false }) {
                            fun open(route: String) { topMenuExpanded = false; nav.navigate(route) }
                            FrameMenuItem("Subscriptions", Icons.Default.Subscriptions) { open(Routes.SUBSCRIPTIONS) }
                            FrameMenuItem("Playlists", Icons.Default.VideoLibrary) { open(Routes.PLAYLISTS) }
                            FrameMenuItem("Watch history", Icons.Default.Refresh) { open(Routes.HISTORY) }
                            FrameMenuItem("Liked videos", Icons.Default.Favorite) { open(Routes.LIKED) }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            FrameMenuItem("Settings", Icons.Default.Settings) { open(Routes.SETTINGS) }
                        }
                    }
                }
                }
            }
        },
        bottomBar = {
            if (showMiniPlayer || showNavigation) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 0.dp, vertical = 0.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var lastMiniEntry by remember { mutableStateOf(miniEntry) }
                    if (miniEntry != null) lastMiniEntry = miniEntry
                    AnimatedVisibility(
                        visible = showMiniPlayer,
                        enter = slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(120)),
                        exit = fadeOut(tween(90))
                    ) {
                        lastMiniEntry?.let { entry ->
                            key(entry.videoId) {
                                MiniPlayer(
                                    player = container.playbackSession.player,
                                    title = entry.title.ifBlank { sessionState.currentTitle ?: "Now playing" },
                                    channelName = entry.channelName ?: sessionState.currentChannelName,
                                    isPlaying = sessionState.isPlaying,
                                    positionMs = sessionState.positionMs,
                                    durationMs = sessionState.durationMs,
                                    hasNext = sessionState.queue.hasNext,
                                    onTogglePlay = { container.playbackSession.togglePlayback() },
                                    onNext = { container.playbackSession.playNext() },
                                    onClose = { container.playbackSession.clearQueue() },
                                    onOpen = { openVideo(entry.videoId) }
                                )
                            }
                        }
                    }
                    if (showNavigation) Box(Modifier.fillMaxWidth().height(72.dp)) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(72.dp),
                            shape = RoundedCornerShape(0.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shadowElevation = 0.dp
                        ) {
                            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 5.dp)) {
                            val slot = maxWidth / items.size
                            val selectedIndex = items.indexOfFirst { item -> destination?.hierarchy?.any { it.route == item.route } == true }
                            var pillIndex by remember { mutableStateOf(0) }
                            if (selectedIndex >= 0 && items[selectedIndex].route != Routes.SEARCH) pillIndex = selectedIndex
                            val pillOffset by animateDpAsState(
                                targetValue = slot * pillIndex,
                                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                                label = "navPill"
                            )
                            val pillAlpha by animateFloatAsState(
                                targetValue = if (selectedIndex >= 0 && selectedIndex == pillIndex) 1f else 0f,
                                animationSpec = tween(120),
                                label = "navPillAlpha"
                            )
                            Box(
                                Modifier.align(Alignment.CenterStart).offset(x = pillOffset).width(slot).height(52.dp)
                                    .alpha(pillAlpha)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            )
                            Row(
                                Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items.forEach { item ->
                                    // Search keeps its label here; its icon is the raised button above.
                                    val isSearch = item.route == Routes.SEARCH
                                    val selected = destination?.hierarchy?.any { it.route == item.route } == true
                                    val contentColor by animateColorAsState(
                                        targetValue = when {
                                            selected && isSearch -> MaterialTheme.colorScheme.primary
                                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        animationSpec = tween(140),
                                        label = "navContent"
                                    )
                                    Column(
                                        Modifier.weight(1f).height(52.dp)
                                            .clip(RoundedCornerShape(26.dp))
                                            .clickable(role = Role.Tab) {
                                                when (item.route) {
                                                    Routes.HOME -> {
                                                        if (selected) {
                                                            homeScrollRequest += 1
                                                        } else {
                                                            nav.navigate(Routes.HOME) {
                                                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                                                launchSingleTop = true
                                                                restoreState = true
                                                            }
                                                        }
                                                    }
                                                    Routes.SEARCH -> {
                                                        if (isSearchDestination) searchFocusRequest += 1 else openSearch()
                                                    }
                                                    else -> {
                                                        nav.navigate(item.route) {
                                                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                }
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = if (isSearch) Arrangement.Bottom else Arrangement.Center
                                    ) {
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (selected) 1.12f else 1f,
                                            animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                                            label = "navIcon"
                                        )
                                        if (!isSearch) Icon(
                                            item.icon,
                                            contentDescription = item.label,
                                            tint = contentColor,
                                            modifier = Modifier.size(22.dp).scale(iconScale)
                                        )
                                        Text(
                                            item.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = contentColor
                                        )
                                    }
                                }
                            }
                            }
                        }
                        Box(
                            Modifier.align(Alignment.TopCenter).size(52.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable(role = Role.Button) {
                                    if (isSearchDestination) searchFocusRequest += 1 else openSearch()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search videos",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            NavHost(
                navController = nav,
                startDestination = Routes.HOME,
                modifier = Modifier.weight(1f),
                enterTransition = { fadeIn(tween(160, delayMillis = 30)) + scaleIn(tween(160, delayMillis = 30), initialScale = 0.97f) },
                exitTransition = { fadeOut(tween(70)) },
                popEnterTransition = { fadeIn(tween(140)) },
                popExitTransition = { fadeOut(tween(90)) }
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        library, discovery,
                        onOpenChannels = { nav.navigate(Routes.SUBSCRIPTIONS) },
                        onOpenSearch = { openSearch() },
                        onExploreTopic = { topic ->
                            search.setQuery(topic)
                            search.searchNow()
                            openSearch()
                        },
                        onOpenVideo = openVideo,
                        onOpenRecommendation = { id, videos ->
                            val entries = videos.map { PlaybackQueueEntry(it.videoId, it.title.orEmpty(), it.thumbnailUrl, it.channelName) }
                            val startIndex = entries.indexOfFirst { it.videoId == id }.coerceAtLeast(0)
                            container.playbackSession.setQueue(entries, PlaybackQueueMode.AUTOPLAY, startIndex)
                            openVideo(id)
                        },
                        onOpenShorts = { selectedId ->
                            val shorts = discovery.state.value.shortsVideos
                            val entries = shorts.map { PlaybackQueueEntry(it.videoId, it.title.orEmpty(), it.thumbnailUrl, it.channelName) }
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
                                restoreState = true
                            }
                        },
                        onOpenSearch = { openSearch() },
                        onOpenChannel = { channelId -> nav.navigate(Routes.channel(channelId)) },
                        commentProvider = container.commentProvider
                    )
                }
                composable(Routes.SUBSCRIPTIONS) { SubscriptionsScreen(library, discovery, onSearch = { openSearch() }, onOpenChannel = { nav.navigate(Routes.channel(it)) }, onOpenVideo = openVideo) }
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
                        onSearch = { openSearch() },
                        onOpenDownloads = { nav.navigate(Routes.DOWNLOADS) },
                        onOpenHistory = { nav.navigate(Routes.HISTORY) },
                        onOpenLiked = { nav.navigate(Routes.LIKED) },
                        onOpenPlaylists = { nav.navigate(Routes.PLAYLISTS) },
                        onOpenSubscriptions = { nav.navigate(Routes.SUBSCRIPTIONS) },
                        onOpenSettings = { nav.navigate(Routes.SETTINGS) }
                    )
                }
                composable(Routes.PLAYLISTS) { PlaylistsScreen(library, onOpenPlaylist = { nav.navigate(Routes.playlist(it)) }, onSearch = { openSearch() }) }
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
                        onSearch = { openSearch() }
                    )
                }
                composable(Routes.LIKED) { LikedScreen(library, openVideo, onSearch = { openSearch() }) }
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
                        themeMode = themeMode,
                        onSetThemeMode = onSetThemeMode,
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
                        personalizationEnabled = personalizationEnabled,
                        personalizationTopics = discoveryState.topicQueries,
                        onSetPersonalizationEnabled = { enabled -> scope.launch { container.preferences.setPersonalizationEnabled(enabled) } },
                        onExportPersonalizationData = {
                            val payload = org.json.JSONObject()
                                .put("format", "frametube-local-recommendation-topics")
                                .put("topics", org.json.JSONArray(discoveryState.topicQueries))
                                .toString(2)
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(android.content.Intent.EXTRA_TEXT, payload)
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, "Export recommendation topics"))
                        },
                        onClearPersonalizationData = {
                            discovery.clearPersonalizationCache()
                            scope.launch { container.preferences.setPersonalizationEnabled(false) }
                        },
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
                composable(
                    Routes.PLAYER,
                    enterTransition = { slideInVertically(tween(220)) { it / 5 } + fadeIn(tween(160)) },
                    popExitTransition = { slideOutVertically(tween(180)) { it / 5 } + fadeOut(tween(140)) }
                ) { entry ->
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
                    val id = entry.arguments?.getString("downloadId")
                    LaunchedEffect(id) { container.playbackSession.pause() }
                    if (id != null) LocalDownloadPlayerScreen(id, container.downloads) { nav.popBackStack() } else Text("Invalid download")
                }
            }
        }
    }
    }
}

@Composable
private fun FloatingIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
    }
}
