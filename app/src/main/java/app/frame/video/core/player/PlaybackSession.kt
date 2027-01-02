package app.frame.video.core.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import app.frame.video.core.provider.PlaybackResolution
import app.frame.video.core.provider.PlaybackState
import app.frame.video.core.provider.ProviderManager
import app.frame.video.domain.playback.PlaybackQueue
import app.frame.video.domain.playback.PlaybackQueueEntry
import app.frame.video.domain.playback.PlaybackQueueMode
import app.frame.video.domain.playback.PlaybackRepeatMode
import app.frame.video.domain.playback.PlaybackQueueSnapshot
import app.frame.video.domain.playback.PlaybackCompletionPolicy
import app.frame.video.domain.playback.PlaybackRecoveryPolicy
import app.frame.video.domain.playback.SleepTimerDeadline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect

data class PlaybackSessionState(
    val currentVideoId: String? = null,
    val currentTitle: String? = null,
    val currentChannelName: String? = null,
    val sourceLabel: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: PlaybackQueueSnapshot = PlaybackQueueSnapshot(),
    val sleepTimerRemainingMs: Long = 0L,
    val repeatMode: PlaybackRepeatMode = PlaybackRepeatMode.OFF,
    val error: String? = null
)

/**
 * App-scoped playback owner shared by the normal player and Shorts.
 * Screens attach surfaces to this player; they must never release it.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class PlaybackSession(
    context: Context,
    private val providers: ProviderManager
) {
    private val loadControl = DefaultLoadControl.Builder()
        // Start quickly on mobile links, then keep a useful reserve for short drops.
        .setBufferDurationsMs(15_000, 50_000, 1_000, 2_000)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setLoadControl(loadControl)
        // The buttons, double-tap and notification all promise 10 seconds.
        .setSeekBackIncrementMs(10_000)
        .setSeekForwardIncrementMs(10_000)
        .build()
    /** Stable Media3 interface exposed to UI and the media-session service. */
    val player: Player get() = exoPlayer
    private val appContext = context.applicationContext

    private val queue = PlaybackQueue()
    // Videos the user queued by hand. They survive the queue being rebuilt when another video is opened.
    private val userQueued = LinkedHashMap<String, PlaybackQueueEntry>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackSessionState())
    val state: StateFlow<PlaybackSessionState> = _state.asStateFlow()
    private val playing = MutableStateFlow(false)
    private var resolutionJob: Job? = null
    private var prefetchJob: Job? = null
    private var requestGeneration = 0
    private var recoveryAttempts = 0
    private var recoveryVideoId: String? = null
    private var autoplayEnabled = true
    private var audioOnlyRequested = false
    private var sleepTimerJob: Job? = null
    private val sleepTimerPreferences = appContext.getSharedPreferences("playback_session", Context.MODE_PRIVATE)
    private val sleepTimerDeadlineKey = "sleep_timer_deadline_at_ms"

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing.value = isPlaying
            publish()
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            publish()
            if (playbackState == Player.STATE_ENDED) advanceAfterCompletion()
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publish()
        override fun onPlayerError(error: PlaybackException) {
            Log.w("FrameTube", "Player error ${error.errorCodeName} for ${player.currentMediaItem?.mediaId}", error)
            val currentId = player.currentMediaItem?.mediaId
            val entry = queue.snapshot().entries.firstOrNull { it.videoId == currentId } ?: queue.snapshot().current
            if (entry != null && PlaybackRecoveryPolicy.shouldRetry(error.errorCode, recoveryAttempts)) {
                recoveryAttempts += 1
                recoverPlayback(entry, player.currentPosition.coerceAtLeast(0L))
                return
            }
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                error = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                    PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                    PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                        "Check your internet connection and try again."
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ->
                        "This video couldn't be played on this device. Try again or choose another video."
                    else -> "Playback stopped unexpectedly. Try again."
                }
            )
        }
    }

    init {
        exoPlayer.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        exoPlayer.setHandleAudioBecomingNoisy(true)
        player.addListener(listener)
        restoreSleepTimer()
        scope.launch {
            // Only tick the position clock while audio/video is actually playing.
            playing.collect { isPlaying ->
                if (!isPlaying) {
                    publish()
                } else {
                    while (isActive && playing.value) {
                        publish()
                        delay(400)
                    }
                }
            }
        }
    }

    fun setQueue(
        entries: List<PlaybackQueueEntry>,
        mode: PlaybackQueueMode,
        startIndex: Int = 0
    ) {
        queue.replace(entries, startIndex, mode)
        keepUserQueued()
        publish()
    }

    fun addToQueue(entry: PlaybackQueueEntry, playNext: Boolean = false) {
        if (entry.videoId == queue.snapshot().current?.videoId) return
        userQueued.remove(entry.videoId)
        if (playNext) {
            val later = userQueued.values.toList()
            userQueued.clear()
            userQueued[entry.videoId] = entry
            later.forEach { userQueued[it.videoId] = it }
        } else userQueued[entry.videoId] = entry
        keepUserQueued()
        queue.snapshot().current?.let(::prefetchNext)
        publish()
    }

    private fun keepUserQueued() {
        val snapshot = queue.snapshot()
        if (snapshot.mode == PlaybackQueueMode.SHORTS) return
        snapshot.current?.let { userQueued.remove(it.videoId) }
        queue.insertAfterCurrent(userQueued.values.toList())
    }

    fun playSingle(entry: PlaybackQueueEntry, source: PlaybackResolution.Ready, positionMs: Long = 0L) {
        invalidatePendingResolution()
        resetRecovery(entry.videoId)
        queue.replace(listOf(entry), 0, PlaybackQueueMode.SINGLE)
        applyResolved(entry, source, positionMs)
    }

    fun playQueued(entry: PlaybackQueueEntry, source: PlaybackResolution.Ready, positionMs: Long = 0L) {
        invalidatePendingResolution()
        resetRecovery(entry.videoId)
        val selected = if (queue.select(entry.videoId)) {
            queue.snapshot().current ?: entry
        } else {
            queue.replace(listOf(entry), 0, PlaybackQueueMode.SINGLE)
            entry
        }
        keepUserQueued()
        applyResolved(selected, source, positionMs)
    }

    fun appendToQueue(entries: List<PlaybackQueueEntry>) {
        queue.append(entries)
        queue.snapshot().current?.let(::prefetchNext)
        publish()
    }

    fun removeFromQueue(index: Int) {
        val before = queue.snapshot()
        before.entries.getOrNull(index)?.let { userQueued.remove(it.videoId) }
        val updated = queue.removeAt(index)
        if (before.current?.videoId != updated.current?.videoId && updated.current != null) {
            requestQueueEntry(updated.current!!)
        } else publish()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        queue.move(fromIndex, toIndex)
        publish()
    }

    fun playNext() {
        val next = queue.next() ?: return
        requestQueueEntry(next)
    }

    fun playQueueItem(index: Int) {
        val entry = queue.snapshot().entries.getOrNull(index) ?: return
        if (queue.select(entry.videoId)) requestQueueEntry(entry)
    }

    fun shuffleUpcomingQueue() {
        queue.shuffleUpcoming()
        publish()
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            PlaybackRepeatMode.OFF -> PlaybackRepeatMode.ALL
            PlaybackRepeatMode.ALL -> PlaybackRepeatMode.ONE
            PlaybackRepeatMode.ONE -> PlaybackRepeatMode.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        autoplayEnabled = enabled
    }

    fun startSleepTimer(durationMs: Long) {
        val duration = durationMs.coerceIn(60_000L, 4 * 60 * 60 * 1_000L)
        val deadline = System.currentTimeMillis() + duration
        sleepTimerPreferences.edit().putLong(sleepTimerDeadlineKey, deadline).apply()
        scheduleSleepTimer(deadline)
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerDeadlineAtMs = 0L
        sleepTimerPreferences.edit().remove(sleepTimerDeadlineKey).apply()
        _state.value = _state.value.copy(sleepTimerRemainingMs = 0L)
    }

    private var sleepTimerDeadlineAtMs = 0L

    private fun restoreSleepTimer() {
        val deadline = sleepTimerPreferences.getLong(sleepTimerDeadlineKey, 0L)
        if (SleepTimerDeadline.remainingMs(deadline, System.currentTimeMillis()) > 0L) {
            scheduleSleepTimer(deadline)
        } else {
            sleepTimerPreferences.edit().remove(sleepTimerDeadlineKey).apply()
        }
    }

    private fun scheduleSleepTimer(deadlineAtMs: Long) {
        sleepTimerJob?.cancel()
        sleepTimerDeadlineAtMs = deadlineAtMs
        sleepTimerJob = scope.launch {
            while (true) {
                val remaining = SleepTimerDeadline.remainingMs(deadlineAtMs, System.currentTimeMillis())
                _state.value = _state.value.copy(sleepTimerRemainingMs = remaining)
                if (remaining == 0L) break
                delay(minOf(1_000L, remaining))
            }
            sleepTimerPreferences.edit().remove(sleepTimerDeadlineKey).apply()
            sleepTimerDeadlineAtMs = 0L
            player.pause()
            publish()
            sleepTimerJob = null
        }
    }

    fun retryCurrent() {
        val entry = queue.snapshot().current ?: return
        // A manual retry starts a fresh retry budget and must not reuse an expired CDN URL.
        recoveryVideoId = entry.videoId
        recoveryAttempts = 0
        recoverPlayback(entry, player.currentPosition.coerceAtLeast(0L))
    }

    fun playPrevious() {
        if (player.currentPosition > 5_000L) {
            player.seekTo(0L)
            publish()
            return
        }
        val previous = queue.previous() ?: return
        requestQueueEntry(previous)
    }

    fun pause() {
        player.pause()
        publish()
    }

    fun resume() {
        ensurePlaybackService()
        player.play()
        publish()
    }

    fun togglePlayback() {
        if (player.isPlaying) pause() else resume()
    }

    /** Hide the video track while keeping audio playback active. */
    fun setAudioOnly(enabled: Boolean) {
        audioOnlyRequested = enabled
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, enabled)
            .build()
    }

    /** Refreshes the active queue item and Android media-session metadata without restarting playback. */
    fun updateCurrentMetadata(videoId: String, title: String, thumbnailUrl: String?, channelName: String? = null) {
        val snapshot = queue.snapshot()
        val index = snapshot.entries.indexOfFirst { it.videoId == videoId }
        if (index < 0 || title.isBlank()) return
        val entries = snapshot.entries.toMutableList()
        val updatedEntry = entries[index].copy(
            title = title,
            thumbnailUrl = thumbnailUrl ?: entries[index].thumbnailUrl,
            channelName = channelName?.takeIf { it.isNotBlank() } ?: entries[index].channelName
        )
        entries[index] = updatedEntry
        queue.replace(entries, snapshot.currentIndex, snapshot.mode)

        val currentItem = player.currentMediaItem
        if (currentItem?.mediaId == videoId) {
            player.replaceMediaItem(
                player.currentMediaItemIndex,
                currentItem.buildUpon().setMediaMetadata(mediaMetadata(updatedEntry)).build()
            )
        }
        _state.value = _state.value.copy(currentTitle = title, currentChannelName = updatedEntry.channelName, queue = queue.snapshot())
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
        publish()
    }

    fun clearQueue() {
        userQueued.clear()
        queue.clear()
        cancelSleepTimer()
        player.stop()
        player.clearMediaItems()
        _state.value = PlaybackSessionState(queue = queue.snapshot())
    }

    fun release() {
        invalidatePendingResolution()
        sleepTimerJob?.cancel()
        // Keep the persisted deadline so a recreated session can resume the countdown.
        player.removeListener(listener)
        scope.cancel()
        exoPlayer.release()
    }

    private fun advanceAfterCompletion() {
        val snapshot = queue.snapshot()
        if (snapshot.current != null &&
            PlaybackCompletionPolicy.shouldRepeatCurrent(snapshot.mode, _state.value.repeatMode)
        ) {
            player.seekTo(0L)
            player.play()
            publish()
            return
        }
        if (!PlaybackCompletionPolicy.shouldAdvance(snapshot.mode, autoplayEnabled, _state.value.repeatMode)) {
            publish()
            return
        }
        val next = queue.next()
        if (next != null) {
            requestQueueEntry(next)
        } else if (
            PlaybackCompletionPolicy.shouldRepeatQueue(snapshot.mode, _state.value.repeatMode) &&
            snapshot.entries.isNotEmpty()
        ) {
            val first = snapshot.entries.first()
            queue.select(first.videoId)
            requestQueueEntry(first)
        } else publish()
    }

    private fun requestQueueEntry(entry: PlaybackQueueEntry) {
        invalidatePendingResolution()
        val generation = requestGeneration
        resolutionJob = scope.launch {
            try {
                when (val result = resolvePlayback(entry.videoId)) {
                    is PlaybackResolution.Ready -> {
                        if (generation == requestGeneration) applyResolved(entry, result, 0L)
                    }
                    is PlaybackResolution.Failed -> {
                        if (generation == requestGeneration) {
                            _state.value = _state.value.copy(
                                currentVideoId = entry.videoId,
                                currentTitle = entry.title,
                                isPlaying = false,
                                isBuffering = false,
                                error = result.message,
                                queue = queue.snapshot()
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == requestGeneration) {
                    _state.value = _state.value.copy(
                        currentVideoId = entry.videoId,
                        currentTitle = entry.title,
                        isPlaying = false,
                        isBuffering = false,
                        error = error.message ?: "Could not resolve the next video.",
                        queue = queue.snapshot()
                    )
                }
            }
        }
    }

    private suspend fun resolvePlayback(videoId: String): PlaybackResolution =
        withTimeoutOrNull(25_000L) { providers.resolvePlayback(videoId) }
            ?: PlaybackResolution.Failed(
                PlaybackState.NETWORK_ERROR,
                "Playback source lookup timed out. Check your connection and try again."
            )

    private fun invalidatePendingResolution() {
        requestGeneration += 1
        resolutionJob?.cancel()
        resolutionJob = null
    }

    private fun resetRecovery(videoId: String) {
        if (recoveryVideoId != videoId) {
            recoveryVideoId = videoId
            recoveryAttempts = 0
        }
    }

    private fun recoverPlayback(entry: PlaybackQueueEntry, positionMs: Long) {
        invalidatePendingResolution()
        providers.invalidatePlayback(entry.videoId)
        val generation = requestGeneration
        _state.value = _state.value.copy(
            currentVideoId = entry.videoId,
            currentTitle = entry.title,
            isPlaying = false,
            isBuffering = true,
            error = null,
            queue = queue.snapshot()
        )
        resolutionJob = scope.launch {
            try {
                when (val result = resolvePlayback(entry.videoId)) {
                    is PlaybackResolution.Ready -> if (generation == requestGeneration) {
                        applyResolved(entry, result, positionMs)
                    }
                    is PlaybackResolution.Failed -> if (generation == requestGeneration) {
                        _state.value = _state.value.copy(
                            currentVideoId = entry.videoId,
                            currentTitle = entry.title,
                            isPlaying = false,
                            isBuffering = false,
                            error = result.message,
                            queue = queue.snapshot()
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == requestGeneration) {
                    _state.value = _state.value.copy(
                        currentVideoId = entry.videoId,
                        currentTitle = entry.title,
                        isPlaying = false,
                        isBuffering = false,
                        error = "Playback couldn't start. Check your connection and try again.",
                        queue = queue.snapshot()
                    )
                }
            }
        }
    }

    private fun applyResolved(
        entry: PlaybackQueueEntry,
        source: PlaybackResolution.Ready,
        positionMs: Long
    ) {
        userQueued.remove(entry.videoId)
        resetRecovery(entry.videoId)
        // A newly loaded video returns to normal video playback after audio-only mode.
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnlyRequested)
            .build()
        val current = player.currentMediaItem
        // A freshly resolved address for the video already playing must not restart it.
        // After an error the player is idle, so a retry still loads the new address.
        val sameSource = current?.mediaId == entry.videoId &&
            player.playbackState != Player.STATE_IDLE

        if (sameSource) {
            if (positionMs > 0L && kotlin.math.abs(player.currentPosition - positionMs) > 1_500L) {
                player.seekTo(positionMs)
            }
        } else {
            val item = MediaItem.Builder()
                .setMediaId(entry.videoId)
                .setUri(source.uri)
                .setMediaMetadata(mediaMetadata(entry))
                .apply { source.mimeType?.let { setMimeType(it) } }
                .build()
            player.setMediaItem(item, positionMs.coerceAtLeast(0L))
            player.prepare()
        }
        ensurePlaybackService()
        player.play()
        _state.value = _state.value.copy(
            currentVideoId = entry.videoId,
            currentTitle = entry.title,
            sourceLabel = source.sourceLabel,
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition,
            durationMs = player.duration.coerceAtLeast(0L),
            queue = queue.snapshot(),
            error = null
        )
        prefetchNext(entry)
    }

    /**
     * Resolve the next regular queue item while the current video plays.
     * The provider cache makes the later skip feel immediate without delaying
     * the current video's startup.
     */
    private fun prefetchNext(current: PlaybackQueueEntry) {
        prefetchJob?.cancel()
        val snapshot = queue.snapshot()
        if (snapshot.mode !in setOf(PlaybackQueueMode.USER, PlaybackQueueMode.AUTOPLAY)) return
        val next = snapshot.entries.getOrNull(snapshot.currentIndex + 1) ?: return
        if (next.videoId == current.videoId) return
        prefetchJob = scope.launch {
            try {
                withTimeoutOrNull(10_000L) {
                    providers.prefetchPlayback(next.videoId)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.d("FrameTube", "Next video prefetch skipped", error)
            }
        }
    }

    private fun mediaMetadata(entry: PlaybackQueueEntry): MediaMetadata =
        MediaMetadata.Builder()
            .setTitle(entry.title.ifBlank { "Now playing" })
            .setArtist(entry.channelName.orEmpty())
            .apply {
                entry.thumbnailUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }?.let {
                    setArtworkUri(Uri.parse(it))
                }
            }
            .build()

    private fun ensurePlaybackService() {
        try {
            ContextCompat.startForegroundService(appContext, Intent(appContext, PlaybackService::class.java))
        } catch (_: Exception) {
            // Playback itself continues even if the platform blocks the service start.
        }
    }

    private fun publish() {
        val current = player.currentMediaItem
        _state.value = _state.value.copy(
            currentVideoId = current?.mediaId ?: _state.value.currentVideoId,
            currentTitle = queue.snapshot().current?.title ?: _state.value.currentTitle,
            currentChannelName = queue.snapshot().current?.channelName,
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.coerceAtLeast(0L),
            queue = queue.snapshot()
        )
    }
}
