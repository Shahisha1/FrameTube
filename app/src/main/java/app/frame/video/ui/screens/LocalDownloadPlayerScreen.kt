package app.frame.video.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import androidx.media3.common.util.UnstableApi
import app.frame.video.data.download.DownloadItem
import app.frame.video.data.download.DownloadStore
import app.frame.video.ui.components.AccentHeader
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.theme.frameColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun LocalDownloadPlayerScreen(videoId: String, store: DownloadStore, onBack: () -> Unit) {
    val colors = frameColors
    val context = LocalContext.current
    val item by produceState<DownloadItem?>(initialValue = null, videoId) {
        value = withContext(Dispatchers.IO) { store.item(videoId) }
    }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader("Offline video", onBack)
        if (item == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            return@Column
        }
        if (item?.complete != true) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("This file is not ready yet.", color = colors.dim, fontSize = 14.sp)
            }
            return@Column
        }
        val player = remember(videoId) {
            ExoPlayer.Builder(context)
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                    true
                )
                .build().apply {
                    val sources = ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context))
                    fun source(file: File) = sources.createMediaSource(MediaItem.fromUri(Uri.fromFile(file)))
                    val video = source(store.videoFile(videoId))
                    val audio = store.audioFile(videoId)
                    setMediaSource(if (audio.exists()) MergingMediaSource(video, source(audio)) else video)
                    prepare()
                    playWhenReady = true
                }
        }
        DisposableEffect(player) { onDispose { player.release() } }
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                item?.title?.takeIf { it.isNotBlank() } ?: "Offline video",
                color = colors.fg,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(androidx.compose.ui.graphics.Color.Black)
            ) {
                AndroidView(
                    factory = { PlayerView(it).apply { this.player = player } },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text("Saved on this device and kept out of your public gallery.", color = colors.dim, fontSize = 13.sp)
            FrameButton(text = "Back to downloads", onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}
