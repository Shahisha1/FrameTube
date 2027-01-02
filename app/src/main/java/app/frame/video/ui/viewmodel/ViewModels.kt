package app.frame.video.ui.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import app.frame.video.core.provider.PlaybackResolution
import app.frame.video.core.datastore.FramePreferences
import app.frame.video.data.repository.RoomLibraryRepository
import app.frame.video.domain.provider.VideoMetadataResult
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.domain.provider.ChannelProvider
import app.frame.video.domain.provider.ChannelProfile
import app.frame.video.domain.provider.ChannelPageData
import app.frame.video.domain.provider.PlaylistSearchResult
import app.frame.video.data.worker.MetadataEnrichmentScheduler
import app.frame.video.core.provider.PlaybackState
import app.frame.video.core.provider.ProviderManager
import app.frame.video.domain.CommunityMetadataRepository
import app.frame.video.domain.CommunityVotes
import app.frame.video.data.importer.TakeoutImportResult
import app.frame.video.data.importer.TakeoutImporter
import app.frame.video.data.importer.TakeoutParser
import app.frame.video.data.local.VideoEntity
import app.frame.video.data.local.ChannelEntity
import app.frame.video.data.local.SearchHistoryEntity
import app.frame.video.data.local.PlaylistEntity
import app.frame.video.domain.ContinueCard
import app.frame.video.domain.LibraryCounts
import app.frame.video.domain.LibraryRepository
import app.frame.video.domain.PlaybackProgress
import app.frame.video.domain.VideoSearchSort
import app.frame.video.domain.mergeSearchPages
import app.frame.video.domain.provider.VideoSearchResult
import app.frame.video.domain.isShortsCandidate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class LibraryViewModel(private val repo: LibraryRepository) : ViewModel() {
    private companion object {
        val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")
        val VIDEO_URL_ID = Regex("(?:v=|youtu\\.be/|shorts/)([A-Za-z0-9_-]{11})")
    }
    val history = repo.pagedHistory().cachedIn(viewModelScope)
    val liked = repo.pagedLiked().cachedIn(viewModelScope)
    val channels = repo.pagedChannels().cachedIn(viewModelScope)
    val subscribedChannels: StateFlow<List<ChannelEntity>> =
        repo.observeSubscribedChannels().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val playlists = repo.pagedPlaylists().cachedIn(viewModelScope)
    val counts: StateFlow<LibraryCounts> =
        repo.observeCounts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryCounts())
    val recent: StateFlow<List<VideoEntity>> =
        repo.observeRecentHistory(10).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val continueWatching: StateFlow<List<ContinueCard>> =
        repo.observeRecentHistoryEntries(40)
            .map { entries ->
                if (entries.isEmpty()) {
                    emptyList()
                } else {
                    try {
                        val videos = repo.getVideos(entries.map { it.videoId }.distinct())
                        val byId = videos.associateBy { it.id }
                        app.frame.video.domain.continueWatching(entries, byId, limit = 10).mapNotNull { item ->
                            val video = byId[item.videoId] ?: return@mapNotNull null
                            val title = video.title.takeIf { it.isNotBlank() && it != video.id } ?: "Untitled video"
                            val thumbnail = video.thumbnailUrl?.takeIf { it.isNotBlank() }
                                ?: "https://i.ytimg.com/vi/${video.id}/hqdefault.jpg"
                            ContinueCard(item.videoId, title, thumbnail, item.progress)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun playlistVideos(id: String) = repo.pagedPlaylistVideos(id).cachedIn(viewModelScope)
    fun playlist(id: String) = repo.observePlaylist(id)
    fun createPlaylist(title: String, description: String, onDone: () -> Unit, onError: (String) -> Unit) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) { onError("Playlist name cannot be empty."); return }
        viewModelScope.launch {
            try {
                repo.savePlaylist(PlaylistEntity(UUID.randomUUID().toString(), cleanTitle, description.trim().ifBlank { null }))
                onDone()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { onError(error.message ?: "Could not create playlist.") }
        }
    }

    fun updatePlaylist(id: String, title: String, description: String, onDone: () -> Unit, onError: (String) -> Unit) {
        if (id == RoomLibraryRepository.WATCH_LATER_PLAYLIST_ID) { onError("Watch later is a system list and cannot be renamed."); return }
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) { onError("Playlist name cannot be empty."); return }
        viewModelScope.launch {
            try {
                repo.updatePlaylist(id, cleanTitle, description.trim().ifBlank { null })
                onDone()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { onError(error.message ?: "Could not update playlist.") }
        }
    }

    fun deletePlaylist(id: String, onDone: () -> Unit, onError: (String) -> Unit) {
        if (id == RoomLibraryRepository.WATCH_LATER_PLAYLIST_ID) { onError("Watch later is a system list and cannot be deleted."); return }
        viewModelScope.launch {
            try { repo.deletePlaylist(id); onDone() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { onError(error.message ?: "Could not delete playlist.") }
        }
    }

    fun addVideoToPlaylist(playlistId: String, input: String, onDone: (Boolean) -> Unit, onError: (String) -> Unit) {
        val value = input.trim()
        val videoId = if (VIDEO_ID.matches(value)) value else VIDEO_URL_ID.find(value)?.groupValues?.getOrNull(1)
        if (videoId == null) { onError("Enter an 11-character video ID or a YouTube video URL."); return }
        viewModelScope.launch {
            try {
                repo.ensureVideo(videoId, null, null)
                onDone(repo.addVideoToPlaylist(playlistId, videoId))
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { onError(error.message ?: "Could not add this video.") }
        }
    }

    fun removeVideoFromPlaylist(playlistId: String, videoId: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            try { repo.removeVideoFromPlaylist(playlistId, videoId) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { onError(error.message ?: "Could not remove this video.") }
        }
    }

    fun removeHistoryEntry(videoId: String) {
        viewModelScope.launch {
            try { repo.deleteHistoryEntry(videoId) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* History removal is best-effort. */ }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            try { repo.clearHistory() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* History removal is best-effort. */ }
        }
    }

    fun deleteAll(onDone: () -> Unit) { viewModelScope.launch { repo.deleteAll(); onDone() } }
}

class SearchViewModel(
    private val repo: LibraryRepository,
    private val onlineProvider: VideoProvider
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query
    private val _submittedQuery = MutableStateFlow("")
    val submittedQuery: StateFlow<String> = _submittedQuery
    private val _filter = MutableStateFlow("videos")
    val filter: StateFlow<String> = _filter
    private val _sortMode = MutableStateFlow(VideoSearchSort.RELEVANCE)
    val sortMode: StateFlow<VideoSearchSort> = _sortMode
    fun selectSort(mode: VideoSearchSort) { _sortMode.value = mode }
    private val _onlineResults = MutableStateFlow(app.frame.video.domain.provider.VideoSearchResult(emptyList(), null))
    val onlineResults: StateFlow<app.frame.video.domain.provider.VideoSearchResult> = _onlineResults
    private val _onlineLoading = MutableStateFlow(false)
    val onlineLoading: StateFlow<Boolean> = _onlineLoading
    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore
    private val _onlineError = MutableStateFlow<String?>(null)
    val onlineError: StateFlow<String?> = _onlineError
    private val _suggestions = MutableStateFlow<List<String>>(emptyList())
    val suggestions: StateFlow<List<String>> = _suggestions
    val recentSearches: StateFlow<List<SearchHistoryEntity>> =
        repo.observeSearchHistory(8).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var suggestionJob: Job? = null
    private var requestGeneration: Int = 0
    private var suggestionGeneration: Int = 0

    fun setQuery(q: String) {
        _query.value = q
        if (q.trim() != _submittedQuery.value) {
            requestGeneration += 1
            searchJob?.cancel()
            loadMoreJob?.cancel()
            _loadingMore.value = false
            _onlineResults.value = app.frame.video.domain.provider.VideoSearchResult(emptyList(), null)
            _onlineError.value = null
            _onlineLoading.value = false
        }
        suggestionJob?.cancel()
        val generation = ++suggestionGeneration
        _suggestions.value = emptyList()
        val term = q.trim()
        if (term.length >= 2 && term != _submittedQuery.value) {
            suggestionJob = viewModelScope.launch {
                delay(280)
                try {
                    val results = withTimeoutOrNull(5_000L) { onlineProvider.suggestions(term) }.orEmpty()
                    if (suggestionGeneration == generation &&
                        _query.value.trim() == term &&
                        _submittedQuery.value != term
                    ) {
                        _suggestions.value = results
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    if (suggestionGeneration == generation) _suggestions.value = emptyList()
                }
            }
        }
    }

    fun selectFilter(value: String) {
        if (value !in setOf("videos", "channels", "playlists")) return
        if (_filter.value == value) return
        _filter.value = value
        if (_submittedQuery.value.isNotBlank() && _query.value.trim() == _submittedQuery.value) searchNow()
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            try { repo.deleteSearchQuery(query) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Recent searches are best-effort. */ }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            try { repo.clearSearchHistory() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Recent searches are best-effort. */ }
        }
    }

    fun useSuggestion(value: String) {
        _query.value = value
        _suggestions.value = emptyList()
        searchNow()
    }

    fun searchNow() {
        val term = _query.value.trim()
        if (term.isBlank()) return
        suggestionJob?.cancel()
        _suggestions.value = emptyList()
        val generation = ++requestGeneration
        val selectedFilter = _filter.value
        searchJob?.cancel()
        loadMoreJob?.cancel()
        _loadingMore.value = false
        _submittedQuery.value = term
        _onlineResults.value = app.frame.video.domain.provider.VideoSearchResult(emptyList(), null)
        _onlineError.value = null
        searchJob = viewModelScope.launch {
            _onlineLoading.value = true
            try {
                repo.recordSearchQuery(term)
                val result = withTimeoutOrNull(20_000L) {
                    onlineProvider.searchVideos(term, contentFilter = selectedFilter)
                } ?: VideoSearchResult(emptyList(), null, "Search timed out. Check your connection and try again.")
                if (requestGeneration == generation && _submittedQuery.value == term && _filter.value == selectedFilter) {
                    _onlineResults.value = result
                    _onlineError.value = result.errorMessage
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestGeneration == generation) _onlineError.value = "Search failed: ${error.message ?: error.javaClass.simpleName}"
            } finally {
                if (requestGeneration == generation) _onlineLoading.value = false
            }
        }
    }

    fun loadMore() {
        val token = _onlineResults.value.nextPageToken ?: return
        if (_loadingMore.value || _onlineLoading.value) return
        val generation = requestGeneration
        val term = _submittedQuery.value
        val selectedFilter = _filter.value
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _loadingMore.value = true
            try {
                val page = withTimeoutOrNull(15_000L) {
                    onlineProvider.searchVideos(term, token, selectedFilter)
                }
                if (generation == requestGeneration && term == _submittedQuery.value && selectedFilter == _filter.value) {
                    if (page == null) {
                        _onlineError.value = "Loading more results timed out. Try again."
                    } else {
                        _onlineResults.value = mergeSearchPages(_onlineResults.value, page)
                        _onlineError.value = page.errorMessage
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == requestGeneration) _onlineError.value = "Could not load more results. Try again."
            } finally {
                if (generation == requestGeneration) _loadingMore.value = false
            }
        }
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val results: Flow<PagingData<VideoEntity>> = _query
        .debounce(200)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { if (it.isEmpty()) flowOf(PagingData.empty<VideoEntity>()) else repo.searchVideos(it) }
        .cachedIn(viewModelScope)
}
data class SubscriptionFeedUiState(
    val loading: Boolean = false,
    val videos: List<VideoMetadataResult> = emptyList(),
    val error: String? = null,
    val discoveredVideos: List<VideoMetadataResult> = emptyList(),
    val discoveryLoading: Boolean = false,
    val discoveryLoadingMore: Boolean = false,
    val discoveryHasMore: Boolean = false,
    val discoveryError: String? = null,
    val discoveryMoreError: String? = null,
    val discoveryContext: String? = null,
    val shortsVideos: List<VideoMetadataResult> = emptyList(),
    val shortsLoading: Boolean = false,
    val shortsError: String? = null,
    val shortsLoadingMore: Boolean = false,
    val topicQueries: List<String> = emptyList(),
    val topicVideos: Map<String, List<VideoMetadataResult>> = emptyMap(),
    val topicNextTokens: Map<String, String> = emptyMap(),
    val topicLoading: String? = null,
    val topicLoadingMore: String? = null,
    val topicError: String? = null,
    val topicMoreErrors: Map<String, String> = emptyMap(),
    val subscriptionNextPages: Map<String, String> = emptyMap(),
    val subscriptionLoadingMore: Boolean = false,
    val subscriptionMoreError: String? = null
)

class DiscoveryViewModel(
    private val repo: LibraryRepository,
    private val channelProvider: ChannelProvider,
    private val videoProvider: VideoProvider,
    private val preferences: FramePreferences
) : ViewModel() {
    // Starts as loading so Home never flashes "no videos" before the first request.
    private val _state = MutableStateFlow(SubscriptionFeedUiState(discoveryLoading = true))
    val state: StateFlow<SubscriptionFeedUiState> = _state

    private data class DiscoverySource(
        val query: String,
        var nextPageToken: String?,
        var fetched: Boolean = true
    )

    private data class DiscoveryBatch(
        val items: List<VideoMetadataResult>,
        val hasMore: Boolean,
        val error: String? = null
    )

    private var feedLoadJob: Job? = null
    private var discoveryLoadJob: Job? = null
    private var discoveryMoreJob: Job? = null
    private var shortsLoadJob: Job? = null
    private var shortsMoreJob: Job? = null
    // Each entry is a search and the page to fetch next. Used entries go to the back, so the feed keeps going.
    private val shortsSources = ArrayDeque<Pair<String, String?>>(
        listOf(
            "funny shorts", "music shorts", "gaming shorts", "sports shorts", "food shorts",
            "tech shorts", "travel shorts", "comedy shorts", "dance shorts", "animal shorts"
        ).map { it to null }
    )
    private var topicLoadJob: Job? = null
    private var topicMoreJob: Job? = null
    private var topicRequestGeneration = 0
    private var subscriptionMoreJob: Job? = null
    private var discoveryGeneration = 0
    private var discoverySources: MutableList<DiscoverySource> = mutableListOf()
    private var discoveryExtraQueries: List<String> = emptyList()
    private var discoveryExtraIndex = 0
    private var lastDiscoveryRefreshAt = 0L
    private var personalizationEnabled = false
    private var signalTitles: List<String> = emptyList()
    private var signalSearches: List<String> = emptyList()
    private var signalLiked: List<String> = emptyList()
    private val dismissedIds = MutableStateFlow<Set<String>>(emptySet())

    init {
        viewModelScope.launch {
            preferences.dismissedRecommendationIds.collectLatest { dismissedIds.value = it }
        }
        viewModelScope.launch {
            repo.observeSubscribedChannels().collectLatest { channels ->
                feedLoadJob?.cancel()
                feedLoadJob = launch { loadFeed(channels) }
            }
        }
        // Load once. Watching, searching or liking must not replace the feed under the user;
        // new signals apply on the next refresh.
        discoveryLoadJob = viewModelScope.launch { loadDiscoveryFromSignals() }
    }

    private suspend fun loadDiscoveryFromSignals() = loadDiscovery(
        repo.observeRecentHistory(12).first(),
        repo.observeSearchHistory(12).first().map { it.query },
        repo.observeLikedVideos().first()
    )

    fun ensureShortsLoaded() {
        // The subscriptions feed may still be extracting channel Shorts. Let that
        // request finish before starting the generic fallback search.
        if (feedLoadJob?.isActive == true || _state.value.loading) return
        startFallbackShorts()
    }

    private fun startFallbackShorts() {
        if (_state.value.shortsVideos.isNotEmpty() || shortsLoadJob?.isActive == true) return
        _state.value = _state.value.copy(shortsLoading = true, shortsError = null)
        shortsLoadJob = viewModelScope.launch { loadFallbackShorts() }
    }

    fun setPersonalizationEnabled(enabled: Boolean) {
        if (personalizationEnabled == enabled) return
        personalizationEnabled = enabled
        refresh()
    }

    fun clearPersonalizationCache() {
        dismissedIds.value = emptySet()
        _state.value = _state.value.copy(topicQueries = emptyList(), discoveryContext = null)
        viewModelScope.launch { preferences.clearDismissedRecommendations() }
    }

    fun dismissRecommendation(videoId: String) {
        if (videoId.isBlank()) return
        dismissedIds.value = dismissedIds.value + videoId
        _state.value = _state.value.copy(
            videos = _state.value.videos.filterNot { it.videoId == videoId },
            discoveredVideos = _state.value.discoveredVideos.filterNot { it.videoId == videoId },
            shortsVideos = _state.value.shortsVideos.filterNot { it.videoId == videoId },
            topicVideos = _state.value.topicVideos.mapValues { (_, videos) -> videos.filterNot { it.videoId == videoId } }
        )
        viewModelScope.launch { preferences.dismissRecommendation(videoId) }
    }

    fun refreshIfStale() {
        if (System.currentTimeMillis() - lastDiscoveryRefreshAt >= 300000L) refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            // Invalidate every in-flight request before starting a fresh feed.
            // This prevents older topic or Shorts responses from overwriting it.
            feedLoadJob?.cancel()
            discoveryLoadJob?.cancel()
            discoveryMoreJob?.cancel()
            shortsLoadJob?.cancel()
            shortsMoreJob?.cancel()
            subscriptionMoreJob?.cancel()
            topicLoadJob?.cancel()
            topicMoreJob?.cancel()
            discoveryGeneration += 1
            topicRequestGeneration += 1
            _state.value = _state.value.copy(
                topicLoading = null,
                topicLoadingMore = null,
                topicMoreErrors = emptyMap(),
                shortsLoadingMore = false
            )
            feedLoadJob = launch { loadFeed(repo.observeSubscribedChannels().first()) }
            discoveryLoadJob = launch { loadDiscoveryFromSignals() }
        }
    }

    private fun hasMoreDiscovery(): Boolean =
        discoverySources.any { !it.fetched || it.nextPageToken != null } ||
            discoveryExtraIndex < discoveryExtraQueries.size

    /** Appends another page of discovery results so Home keeps scrolling like a feed. */
    fun loadMoreDiscovery() {
        val current = _state.value
        if (current.discoveryLoading || current.discoveryLoadingMore || !current.discoveryHasMore ||
            current.discoveredVideos.isEmpty()
        ) return
        val generation = discoveryGeneration
        discoveryMoreJob?.cancel()
        discoveryMoreJob = viewModelScope.launch {
            _state.value = _state.value.copy(discoveryLoadingMore = true, discoveryMoreError = null)
            try {
                val seen = _state.value.discoveredVideos.mapTo(HashSet()) { it.videoId }
                var fresh: List<VideoMetadataResult> = emptyList()
                var more = hasMoreDiscovery()
                var lastError: String? = null
                var rounds = 0
                while (fresh.isEmpty() && more && rounds < 4) {
                    rounds += 1
                    val batch = fetchNextDiscoveryBatch()
                    if (generation != discoveryGeneration) return@launch
                    fresh = batch.items.filter { it.videoId !in dismissedIds.value && seen.add(it.videoId) }
                    more = batch.hasMore
                    lastError = batch.error
                    if (fresh.isEmpty() && batch.error != null) break
                }
                if (generation == discoveryGeneration) {
                    val exhaustedWithoutResults = fresh.isEmpty()
                    fresh = app.frame.video.domain.HomeRecommendationEngine.rank(
                        fresh, signalTitles, signalSearches, limit = fresh.size, likedTitles = signalLiked
                    )
                    _state.value = _state.value.copy(
                        discoveryLoadingMore = false,
                        discoveredVideos = _state.value.discoveredVideos + fresh,
                        // Keep failed sources retryable. The UI pauses auto-pagination while an error is shown.
                        discoveryHasMore = more,
                        discoveryMoreError = if (exhaustedWithoutResults) {
                            lastError ?: "No new videos were returned. Try again."
                        } else null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == discoveryGeneration) {
                    _state.value = _state.value.copy(
                        discoveryLoadingMore = false,
                        discoveryMoreError = "Could not load more videos. Check your connection and try again."
                    )
                }
            }
        }
    }

    private suspend fun fetchNextDiscoveryBatch(): DiscoveryBatch {
        var active = discoverySources.filter { !it.fetched || it.nextPageToken != null }
        while (active.size < 2 && discoveryExtraIndex < discoveryExtraQueries.size) {
            val query = discoveryExtraQueries[discoveryExtraIndex++]
            val source = DiscoverySource(query, null, fetched = false)
            discoverySources += source
            active = active + source
        }
        if (active.isEmpty()) return DiscoveryBatch(emptyList(), hasMoreDiscovery())
        val selected = active.take(2)
        val gate = Semaphore(2)
        val results = coroutineScope {
            selected.map { source ->
                async {
                    gate.withPermit {
                        val response = withTimeoutOrNull(12_000) {
                            videoProvider.searchVideos(source.query, pageToken = source.nextPageToken)
                        }
                        Triple(source, response?.nextPageToken, response)
                    }
                }
            }.awaitAll()
        }
        val batches = mutableListOf<List<VideoMetadataResult>>()
        var error: String? = null
        results.forEach { (source, nextToken, response) ->
            source.fetched = true
            if (response == null) {
                // Keep a failed first-page query queued, or retain its current page token.
                source.fetched = source.nextPageToken != null
                error = error ?: "Could not reach a discovery source. Try again."
            } else {
                response.errorMessage?.let { error = it }
                source.nextPageToken = nextToken
                if (nextToken == null) discoverySources.remove(source)
                if (response.items.isNotEmpty()) batches += response.items
            }
        }
        val blended = app.frame.video.domain.HomeRecommendationEngine.interleave(batches, limit = 48)
        return DiscoveryBatch(blended, hasMoreDiscovery(), error)
    }

    /** Loads a topic chip on demand. Force refresh keeps the old list if the request fails. */
    fun loadTopic(query: String, forceRefresh: Boolean = false) {
        val term = query.trim()
        if (term.isEmpty() || (!forceRefresh && (_state.value.topicLoading == term || term in _state.value.topicVideos))) return
        val generation = ++topicRequestGeneration
        topicLoadJob?.cancel()
        topicMoreJob?.cancel()
        _state.value = _state.value.copy(
            topicLoading = term,
            topicLoadingMore = null,
            topicError = null,
            topicMoreErrors = _state.value.topicMoreErrors - term
        )
        topicLoadJob = viewModelScope.launch {
            try {
                val response = withTimeoutOrNull(12_000) { videoProvider.searchVideos(term) }
                val items = response?.items.orEmpty()
                    .filterNot { it.videoId in dismissedIds.value }
                    .distinctBy { it.videoId }
                if (topicRequestGeneration == generation) {
                    val existing = _state.value.topicVideos[term].orEmpty()
                    val tokens = _state.value.topicNextTokens.toMutableMap()
                    if (response != null) {
                        response.nextPageToken?.let { tokens[term] = it } ?: tokens.remove(term)
                    }
                    val visibleItems = if (items.isNotEmpty() || existing.isEmpty()) items else existing
                    _state.value = _state.value.copy(
                        topicLoading = null,
                        topicVideos = _state.value.topicVideos + (term to visibleItems),
                        topicNextTokens = tokens,
                        topicError = if (items.isEmpty()) response?.errorMessage ?: "No videos were returned for this topic." else null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (topicRequestGeneration == generation) {
                    _state.value = _state.value.copy(
                        topicLoading = null,
                        topicError = "Could not load this topic. Check your connection and try again."
                    )
                }
            }
        }
    }

    fun refreshTopic(query: String) = loadTopic(query, forceRefresh = true)

    /** Appends a topic page. Failed pages keep their token so the user can retry. */
    fun loadMoreTopic(query: String) {
        val term = query.trim()
        val token = _state.value.topicNextTokens[term] ?: return
        if (term.isEmpty() || _state.value.topicLoading == term || _state.value.topicLoadingMore == term) return
        if (term !in _state.value.topicVideos) return
        val generation = topicRequestGeneration
        topicMoreJob?.cancel()
        _state.value = _state.value.copy(
            topicLoadingMore = term,
            topicMoreErrors = _state.value.topicMoreErrors - term
        )
        topicMoreJob = viewModelScope.launch {
            try {
                val response = withTimeoutOrNull(12_000) {
                    videoProvider.searchVideos(term, pageToken = token)
                }
                if (generation != topicRequestGeneration) return@launch
                if (response == null) {
                    _state.value = _state.value.copy(
                        topicLoadingMore = null,
                        topicMoreErrors = _state.value.topicMoreErrors +
                            (term to "This topic timed out. Check your connection and try again.")
                    )
                    return@launch
                }
                val existing = _state.value.topicVideos[term].orEmpty()
                val seen = existing.mapTo(HashSet()) { it.videoId }
                val fresh = response.items.filter { it.videoId !in dismissedIds.value && it.videoId.isNotBlank() && seen.add(it.videoId) }
                val tokens = _state.value.topicNextTokens.toMutableMap()
                if (response.nextPageToken != null && response.nextPageToken != token) {
                    tokens[term] = response.nextPageToken
                } else {
                    tokens.remove(term)
                }
                val errors = if (response.errorMessage != null) {
                    _state.value.topicMoreErrors + (term to response.errorMessage)
                } else {
                    _state.value.topicMoreErrors - term
                }
                _state.value = _state.value.copy(
                    topicLoadingMore = null,
                    topicVideos = if (fresh.isEmpty()) _state.value.topicVideos
                        else _state.value.topicVideos + (term to (existing + fresh)),
                    topicNextTokens = tokens,
                    topicMoreErrors = errors,
                    topicError = if (response.errorMessage != null && existing.isEmpty()) response.errorMessage else _state.value.topicError
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == topicRequestGeneration) {
                    _state.value = _state.value.copy(
                        topicLoadingMore = null,
                        topicMoreErrors = _state.value.topicMoreErrors +
                            (term to "Could not load more videos. Try again.")
                    )
                }
            }
        }
    }

    private suspend fun loadDiscovery(
        history: List<VideoEntity>,
        searches: List<String>,
        likedVideos: List<VideoEntity>
    ) {
        val dismissed = preferences.dismissedRecommendationIds.first().also { dismissedIds.value = it }
        lastDiscoveryRefreshAt = System.currentTimeMillis()
        val titles = if (personalizationEnabled) history.mapNotNull { it.title.takeIf(String::isNotBlank) } else emptyList()
        val activeSearches = if (personalizationEnabled) searches else emptyList()
        val likedTitles = if (personalizationEnabled) likedVideos.mapNotNull { it.title.takeIf(String::isNotBlank) } else emptyList()
        // Keep inferred viewing interests on-device. The network only receives
        // generic discovery requests; local history and searches rank the returned
        // candidate pool without uploading a taste profile.
        val personalQueries = app.frame.video.domain.HomeRecommendationEngine
            .buildQueries(titles, activeSearches, likedTitles = likedTitles)
            .filterNot { it in app.frame.video.domain.HomeRecommendationEngine.candidateQueries() }
        signalTitles = titles
        signalSearches = activeSearches
        signalLiked = likedTitles
        val queries = app.frame.video.domain.HomeRecommendationEngine.candidateQueries()
        val context = personalQueries.firstOrNull()
        discoveryGeneration += 1
        val generation = discoveryGeneration
        discoveryMoreJob?.cancel()
        _state.value = _state.value.copy(
            discoveryLoading = true,
            discoveryLoadingMore = false,
            discoveryError = null,
            discoveryMoreError = null
        )

        try {
            // Bound concurrency: several independent topic searches run together,
            // without opening an unbounded number of extractor requests.
            val gate = Semaphore(3)
            val responses = coroutineScope {
                queries.map { query ->
                    async {
                        gate.withPermit {
                            val response = withTimeoutOrNull(12_000) {
                                videoProvider.searchVideos(query)
                            }
                            query to response
                        }
                    }
                }.awaitAll()
            }

            val blended = app.frame.video.domain.HomeRecommendationEngine.interleave(
                batches = responses.mapNotNull { (_, response) -> response?.items },
                limit = 48
            )
            val visibleCandidates = app.frame.video.domain.HomeRecommendationEngine.excludeDismissed(blended, dismissed)
            val videos = app.frame.video.domain.HomeRecommendationEngine.rank(
                candidates = visibleCandidates,
                recentTitles = titles,
                recentSearches = activeSearches,
                limit = 36,
                likedTitles = likedTitles
            )
            if (generation != discoveryGeneration) return
            if (videos.isEmpty() && _state.value.discoveredVideos.isNotEmpty()) {
                // A failed refresh must not wipe a feed that is already on screen.
                _state.value = _state.value.copy(
                    discoveryLoading = false,
                    discoveryError = "Could not refresh. Showing the videos loaded earlier."
                )
                return
            }
            discoveryExtraQueries = app.frame.video.domain.HomeRecommendationEngine.moreCandidateQueries()
            discoveryExtraIndex = 0
            val perQuery = responses.mapNotNull { (query, response) ->
                response?.let { query to app.frame.video.domain.HomeRecommendationEngine.excludeDismissed(it.items, dismissed) }
            }.toMap()
            val perQueryTokens = responses.mapNotNull { (query, response) ->
                response?.nextPageToken?.let { query to it }
            }.toMap()
            discoverySources = responses.mapNotNull { (query, response) ->
                response?.nextPageToken?.let { DiscoverySource(query, it, fetched = true) }
            }.toMutableList()
            val error = responses.mapNotNull { (_, response) -> response?.errorMessage }.firstOrNull()
            val timedOut = responses.any { it.second == null }

            _state.value = _state.value.copy(
                discoveryLoading = false,
                discoveryLoadingMore = false,
                discoveredVideos = videos,
                discoveryHasMore = hasMoreDiscovery(),
                discoveryError = if (videos.isEmpty()) {
                    error ?: if (timedOut) {
                        "Discovery took too long. Check your connection and try again."
                    } else {
                        "No public videos were returned. Try refreshing or search for a topic."
                    }
                } else null,
                discoveryMoreError = null,
                discoveryContext = if (personalizationEnabled) {
                    context?.let { "Based on: $it" } ?: "Picked for you"
                } else "Popular and trending",
                topicQueries = personalQueries,
                topicVideos = perQuery,
                topicNextTokens = perQueryTokens,
                topicLoading = null,
                topicLoadingMore = null,
                topicError = null
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (generation == discoveryGeneration) {
                _state.value = _state.value.copy(
                    discoveryLoading = false,
                    discoveryLoadingMore = false,
                    topicLoading = null,
                    discoveryError = "Could not load discovery videos. Check your connection and try again."
                )
            }
        }
    }

    private suspend fun loadFeed(channels: List<ChannelEntity>) {
        val dismissed = preferences.dismissedRecommendationIds.first().also { dismissedIds.value = it }
        if (channels.isEmpty()) {
            _state.value = _state.value.copy(
                loading = false,
                videos = emptyList(),
                error = null,
                shortsLoading = true,
                subscriptionNextPages = emptyMap(),
                subscriptionLoadingMore = false,
                subscriptionMoreError = null
            )
            startFallbackShorts()
            return
        }
        subscriptionMoreJob?.cancel()
        _state.value = _state.value.copy(
            loading = true,
            error = null,
            subscriptionNextPages = emptyMap(),
            subscriptionLoadingMore = false,
            subscriptionMoreError = null
        )
        val gate = Semaphore(3)
        val pages = coroutineScope {
            channels.map { channel ->
                async {
                    gate.withPermit {
                        val url = channel.channelUrl?.takeIf { it.isNotBlank() }
                            ?: "https://www.youtube.com/channel/" + channel.id
                        val page = try {
                            withTimeoutOrNull(20_000) { channelProvider.getChannelPage(url) }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            null
                        }
                        channel.id to page
                    }
                }
            }.awaitAll()
        }
        val videos = app.frame.video.domain.HomeRecommendationEngine.appendUniqueVideos(
            emptyList(), pages.flatMap { it.second?.videos.orEmpty() }
        ).filterNot { it.videoId in dismissed }.take(60)
        val shorts = pages.flatMap { it.second?.shorts.orEmpty() }
            .distinctBy { it.videoId }
            .filterNot { it.videoId in dismissed }
            .take(60)
        val nextPages = pages.mapNotNull { (channelId, page) ->
            page?.videosNextPage?.let { channelId to it }
        }.toMap()
        _state.value = _state.value.copy(
            loading = false,
            videos = videos,
            error = if (videos.isEmpty()) "Could not load public videos from your saved channels. Check your connection and try again." else null,
            shortsVideos = shorts,
            shortsLoading = shorts.isEmpty(),
            shortsError = null,
            subscriptionNextPages = nextPages
        )
        if (shorts.isEmpty()) startFallbackShorts()
    }

    fun loadMoreSubscriptions() {
        val current = _state.value
        if (current.loading || current.subscriptionLoadingMore || current.subscriptionNextPages.isEmpty()) return
        val tokens = current.subscriptionNextPages
        subscriptionMoreJob?.cancel()
        subscriptionMoreJob = viewModelScope.launch {
            val dismissed = preferences.dismissedRecommendationIds.first().also { dismissedIds.value = it }
            _state.value = _state.value.copy(subscriptionLoadingMore = true, subscriptionMoreError = null)
            try {
                val gate = Semaphore(3)
                val pages = coroutineScope {
                    tokens.map { (channelId, token) ->
                        async {
                            gate.withPermit {
                                val page = try {
                                    withTimeoutOrNull(15_000L) { channelProvider.loadMoreTab(token) }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    null
                                }
                                Triple(channelId, token, page)
                            }
                        }
                    }.awaitAll()
                }
                val latest = _state.value
                val nextPages = latest.subscriptionNextPages.toMutableMap()
                val incoming = mutableListOf<VideoMetadataResult>()
                var failed = false
                pages.forEach { (channelId, _, page) ->
                    if (page == null) {
                        failed = true
                    } else {
                        incoming += page.videos.filterNot { it.videoId in dismissed }
                        page.nextPageToken?.let { nextPages[channelId] = it } ?: nextPages.remove(channelId)
                    }
                }
                val merged = app.frame.video.domain.HomeRecommendationEngine.appendUniqueVideos(latest.videos, incoming)
                _state.value = latest.copy(
                    videos = merged,
                    subscriptionNextPages = nextPages,
                    subscriptionLoadingMore = false,
                    subscriptionMoreError = if (failed) {
                        "Some channel uploads could not be loaded. Try again."
                    } else if (incoming.isEmpty() && nextPages.isNotEmpty()) {
                        "No new uploads were returned. You can try again."
                    } else null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    subscriptionLoadingMore = false,
                    subscriptionMoreError = "Could not load more uploads. Check your connection and try again."
                )
            }
        }
    }

    fun loadMoreShorts() {
        if (_state.value.shortsVideos.isEmpty() || shortsMoreJob?.isActive == true) return
        shortsMoreJob = viewModelScope.launch {
            _state.value = _state.value.copy(shortsLoadingMore = true)
            try {
                var added = false
                var rounds = 0
                while (!added && rounds++ < 3) {
                    val (query, token) = shortsSources.removeFirst()
                    val result = withTimeoutOrNull(15_000) {
                        videoProvider.searchVideos(query, pageToken = token, contentFilter = "shorts")
                    }
                    shortsSources.addLast(query to result?.nextPageToken)
                    val known = _state.value.shortsVideos.mapTo(mutableSetOf()) { it.videoId }
                    val fresh = result?.items.orEmpty().filter { it.videoId !in dismissedIds.value && known.add(it.videoId) }
                    if (fresh.isNotEmpty()) {
                        _state.value = _state.value.copy(shortsVideos = _state.value.shortsVideos + fresh)
                        added = true
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The Shorts already loaded stay usable; the next swipe tries again.
            } finally {
                _state.value = _state.value.copy(shortsLoadingMore = false)
            }
        }
    }

    /**
     * Some channels do not expose a Shorts tab. NewPipe's Shorts search filter
     * is itself the signal here: search result metadata often omits the Shorts
     * flag and duration, so applying a second metadata filter discarded valid
     * results and left the pager empty.
     */
    private suspend fun loadFallbackShorts() {
        val dismissed = preferences.dismissedRecommendationIds.first().also { dismissedIds.value = it }
        _state.value = _state.value.copy(shortsLoading = true, shortsError = null)
        try {
            // A single generic "shorts" query can return sparse or inconsistent
            // results. Blend a few focused searches, then keep only short-form
            // candidates so the vertical feed has a useful starting queue.
            val queries = listOf("shorts", "youtube shorts", "trending shorts", "viral shorts")
            val gate = Semaphore(3)
            val responses = coroutineScope {
                queries.map { query ->
                    async {
                        gate.withPermit {
                            withTimeoutOrNull(15_000) { videoProvider.searchVideos(query, contentFilter = "shorts") }
                        }
                    }
                }.awaitAll()
            }
            val filteredBatches = responses.map { response ->
                response?.items.orEmpty()
            }
            var shorts = app.frame.video.domain.HomeRecommendationEngine.interleave(
                batches = filteredBatches,
                limit = 48
            ).distinctBy { it.videoId }.filterNot { it.videoId in dismissed }.take(40)

            // Some extractor versions do not support the Shorts search filter.
            // Retry without it, then retain only explicitly flagged or short-duration items.
            if (shorts.isEmpty()) {
                val broadResponses = coroutineScope {
                    queries.take(3).map { query ->
                        async {
                            gate.withPermit {
                                withTimeoutOrNull(12_000) { videoProvider.searchVideos(query) }
                            }
                        }
                    }.awaitAll()
                }
                shorts = app.frame.video.domain.HomeRecommendationEngine.interleave(
                    batches = broadResponses.map { response ->
                        response?.items.orEmpty().filter { it.isShortsCandidate() }
                    },
                    limit = 48
                ).distinctBy { it.videoId }.filterNot { it.videoId in dismissed }.take(40)
            }
            val error = responses.mapNotNull { it?.errorMessage }.firstOrNull()
            val timedOut = responses.all { it == null }
            _state.value = _state.value.copy(
                shortsLoading = false,
                shortsVideos = shorts,
                shortsError = if (shorts.isEmpty()) {
                    error ?: if (timedOut) {
                        "Shorts search timed out. Check your connection and try again."
                    } else {
                        "No videos were identified as Shorts. Try refreshing later."
                    }
                } else null
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                shortsLoading = false,
                shortsError = "Could not load Shorts. Check your connection and try again."
            )
        }
    }
}

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data class Reading(val sourceName: String) : ImportUiState
    data class Preview(val sourceName: String, val parsed: TakeoutParser.Parsed) : ImportUiState
    data object Saving : ImportUiState
    data class Done(val result: TakeoutImportResult) : ImportUiState
    data class Failed(val message: String) : ImportUiState
}

class ImportViewModel(
    private val importer: TakeoutImporter,
    private val contentResolver: ContentResolver,
    private val metadataEnrichment: MetadataEnrichmentScheduler
) : ViewModel() {
    private val _state = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val state: StateFlow<ImportUiState> = _state
    private var job: Job? = null

    fun onPicked(uri: Uri, sourceName: String) {
        job?.cancel()
        _state.value = ImportUiState.Reading(sourceName)
        job = viewModelScope.launch {
            try {
                val parsed = importer.parse { contentResolver.openInputStream(uri) ?: error("Could not open the selected file.") }
                _state.value = if (parsed.result.filesFound.isEmpty())
                    ImportUiState.Failed("No supported YouTube files were found in this archive. Frame looks for subscriptions, playlists and activity history files.")
                else ImportUiState.Preview(sourceName, parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ImportUiState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Safe while reading (nothing written yet). Not offered while saving, because saving is one atomic transaction. */
    fun cancel() {
        if (_state.value is ImportUiState.Reading || _state.value is ImportUiState.Preview) {
            job?.cancel()
            _state.value = ImportUiState.Idle
        }
    }

    fun confirm() {
        val s = _state.value as? ImportUiState.Preview ?: return
        _state.value = ImportUiState.Saving
        job = viewModelScope.launch {
            try {
                val result = importer.commit(s.parsed, s.sourceName)
                metadataEnrichment.schedule()
                _state.value = ImportUiState.Done(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ImportUiState.Failed("Saving failed, nothing was changed: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    fun reset() { _state.value = ImportUiState.Idle }
}

sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data class Ready(val source: PlaybackResolution.Ready) : PlayerUiState
    data class Failed(val state: PlaybackState, val message: String) : PlayerUiState
}

class PlayerViewModel(
    private val videoId: String,
    private val providers: ProviderManager,
    private val library: LibraryRepository,
    private val community: CommunityMetadataRepository? = null
) : ViewModel() {
    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val state: StateFlow<PlayerUiState> = _state
    var positionMs: Long = 0
    private var historyEntryId: Long? = null
    private var loadJob: Job? = null
    private var loadGeneration = 0
    private val _communityTitle = MutableStateFlow<String?>(null)
    val communityTitle: StateFlow<String?> = _communityTitle
    private val _votes = MutableStateFlow<CommunityVotes?>(null)
    val votes: StateFlow<CommunityVotes?> = _votes
    private var communityTitleRequested = false
    private var votesRequested = false

    init { load() }

    fun load() {
        val generation = ++loadGeneration
        loadJob?.cancel()
        _state.value = PlayerUiState.Loading
        loadJob = viewModelScope.launch {
            try {
                val result = withTimeoutOrNull(25_000L) { providers.resolvePlayback(videoId) }
                    ?: PlaybackResolution.Failed(
                        PlaybackState.NETWORK_ERROR,
                        "Playback source lookup timed out. Check your connection and try again."
                    )
                if (generation != loadGeneration) return@launch
                when (result) {
                    is PlaybackResolution.Ready -> {
                        if (positionMs == 0L) positionMs = PlaybackProgress.resumePositionMs(savedPositionSeconds())
                        recordPlayOnce()
                        if (generation == loadGeneration) _state.value = PlayerUiState.Ready(result)
                    }
                    is PlaybackResolution.Failed -> {
                        _state.value = PlayerUiState.Failed(result.state, result.message)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == loadGeneration) {
                    _state.value = PlayerUiState.Failed(
                        PlaybackState.NETWORK_ERROR,
                        error.message?.takeIf { it.isNotBlank() }
                            ?: "Could not load this video. Check your connection and try again."
                    )
                }
            }
        }
    }

    fun savePosition(currentPositionMs: Long, durationMs: Long, ended: Boolean = false) {
        val seconds = PlaybackProgress.secondsToSave(currentPositionMs, durationMs, ended)
        if (seconds == 0L) positionMs = 0L
        val entryId = historyEntryId ?: return
        viewModelScope.launch {
            withContext(NonCancellable) {
                try { library.updatePlayPosition(entryId, seconds) }
                catch (_: Exception) { /* Progress must never interrupt playback. */ }
            }
        }
    }

    /** Optional community title lookup, cached per ViewModel/video ID. */
    fun loadCommunityTitle() {
        val repository = community ?: return
        if (communityTitleRequested) return
        communityTitleRequested = true
        viewModelScope.launch {
            try {
                _communityTitle.value = repository.title(videoId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _communityTitle.value = null
            }
        }
    }

    /** Optional community rating lookup, cached per ViewModel/video ID. */
    fun loadVotes() {
        val repository = community ?: return
        if (votesRequested) return
        votesRequested = true
        viewModelScope.launch {
            try {
                _votes.value = repository.votes(videoId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _votes.value = null
            }
        }
    }

    fun failPlayback(message: String) { _state.value = PlayerUiState.Failed(PlaybackState.NETWORK_ERROR, message) }

    private suspend fun savedPositionSeconds(): Long? = try {
        library.lastPositionSeconds(videoId)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private suspend fun recordPlayOnce() {
        if (historyEntryId != null) return
        try {
            library.ensureVideo(videoId, null, null)
            historyEntryId = library.recordPlay(videoId, positionMs / 1_000L)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Playback remains available if local history cannot be written.
        }
    }
}

data class ChannelPageUiState(
    val loading: Boolean = true,
    val profile: ChannelProfile? = null,
    val videos: List<VideoMetadataResult> = emptyList(),
    val shorts: List<VideoMetadataResult> = emptyList(),
    val playlists: List<PlaylistSearchResult> = emptyList(),
    val videosNextPage: String? = null,
    val shortsNextPage: String? = null,
    val playlistsNextPage: String? = null,
    val loadingMoreTab: String? = null,
    val loadMoreError: String? = null,
    val error: String? = null
)

class ChannelDetailViewModel(
    private val channelId: String,
    private val library: LibraryRepository,
    private val provider: ChannelProvider
) : ViewModel() {
    private val _state = MutableStateFlow(ChannelPageUiState())
    val state: StateFlow<ChannelPageUiState> = _state
    val subscribed: StateFlow<Boolean> = library.observeIsSubscribed(channelId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    init { load() }

    fun load() {
        loadJob?.cancel()
        loadMoreJob?.cancel()
        _state.value = _state.value.copy(loading = true, error = null, loadingMoreTab = null, loadMoreError = null)
        loadJob = viewModelScope.launch {
            try {
                val saved = library.getChannel(channelId)
                val url = saved?.channelUrl?.takeIf { it.isNotBlank() } ?: when {
                    channelId.startsWith("https://", ignoreCase = true) ||
                        channelId.startsWith("http://", ignoreCase = true) -> channelId
                    channelId.startsWith("@") -> "https://www.youtube.com/$channelId"
                    else -> "https://www.youtube.com/channel/$channelId"
                }
                val page = provider.getChannelPage(url)
                val profile = page.profile
                library.saveChannel(
                    ChannelEntity(
                        id = profile.id,
                        title = profile.name,
                        channelUrl = profile.url,
                        thumbnailUrl = profile.avatarUrl,
                        importedAt = saved?.importedAt
                    )
                )
                _state.value = ChannelPageUiState(
                    loading = false,
                    profile = profile,
                    videos = page.videos,
                    shorts = page.shorts,
                    playlists = page.playlists,
                    videosNextPage = page.videosNextPage,
                    shortsNextPage = page.shortsNextPage,
                    playlistsNextPage = page.playlistsNextPage,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = error.message?.takeIf { it.isNotBlank() }
                        ?: "Could not load this channel. Check your connection and try again."
                )
            }
        }
    }

    fun loadMore(tab: String) {
        if (tab !in setOf("videos", "shorts", "playlists")) return
        val current = _state.value
        val token = when (tab) {
            "videos" -> current.videosNextPage
            "shorts" -> current.shortsNextPage
            else -> current.playlistsNextPage
        } ?: return
        if (current.loading || current.loadingMoreTab != null) return
        loadMoreJob?.cancel()
        _state.value = current.copy(loadingMoreTab = tab, loadMoreError = null)
        loadMoreJob = viewModelScope.launch {
            try {
                val page = withTimeoutOrNull(20_000L) { provider.loadMoreTab(token) }
                    ?: throw IllegalStateException("This channel page timed out. Try again.")
                val latest = _state.value
                if (latest.loadingMoreTab != tab) return@launch
                _state.value = latest.copy(
                    videos = if (tab == "videos") (latest.videos + page.videos).distinctBy { it.videoId } else latest.videos,
                    shorts = if (tab == "shorts") (latest.shorts + page.shorts).distinctBy { it.videoId } else latest.shorts,
                    playlists = if (tab == "playlists") (latest.playlists + page.playlists).distinctBy { it.url } else latest.playlists,
                    videosNextPage = if (tab == "videos") page.nextPageToken else latest.videosNextPage,
                    shortsNextPage = if (tab == "shorts") page.nextPageToken else latest.shortsNextPage,
                    playlistsNextPage = if (tab == "playlists") page.nextPageToken else latest.playlistsNextPage,
                    loadingMoreTab = null,
                    loadMoreError = null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    loadingMoreTab = null,
                    loadMoreError = error.message?.takeIf { it.isNotBlank() } ?: "Could not load more items. Try again."
                )
            }
        }
    }

    fun toggleSubscription() {
        viewModelScope.launch {
            try {
                val next = !subscribed.value
                library.setSubscribed(channelId, next)
                val profileId = state.value.profile?.id
                if (!profileId.isNullOrBlank() && profileId != channelId) library.setSubscribed(profileId, next)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { /* Subscription state remains backed by Room. */ }
        }
    }
}
