package app.frame.video.ui.components

import android.view.LayoutInflater
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import app.frame.video.R
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Floating bar above the bottom navigation that keeps the video running.
 * Tap or swipe up to open it; swipe sideways to close it.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
fun MiniPlayer(
    player: Player,
    title: String,
    channelName: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasNext: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit
) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val open by rememberUpdatedState(onOpen)
    val close by rememberUpdatedState(onClose)
    Surface(
        modifier = Modifier.fillMaxWidth()
            .offset { IntOffset(dragX.value.roundToInt(), 0) }
            .alpha(1f - (abs(dragX.value) / 900f).coerceIn(0f, 0.7f))
            .pointerInput(Unit) {
                var totalY = 0f
                detectDragGestures(
                    onDragStart = { totalY = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        totalY += amount.y
                        scope.launch { dragX.snapTo(dragX.value + amount.x) }
                    },
                    onDragEnd = {
                        when {
                            abs(dragX.value) > size.width * 0.35f -> close()
                            totalY < -48.dp.toPx() -> { scope.launch { dragX.snapTo(0f) }; open() }
                            else -> scope.launch { dragX.animateTo(0f, spring()) }
                        }
                    },
                    onDragCancel = { scope.launch { dragX.animateTo(0f, spring()) } }
                )
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = "Open player", onClick = onOpen)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(88.dp, 50.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black)) {
                    AndroidView(
                        factory = {
                            (LayoutInflater.from(it).inflate(R.layout.mini_player_view, null) as PlayerView)
                                .apply { this.player = player }
                        },
                        onRelease = { it.player = null },
                        modifier = Modifier.fillMaxSize()
                    )
                    // Taps belong to the bar, not the video view.
                    Box(Modifier.fillMaxSize().clickable(onClickLabel = "Open player", onClick = onOpen))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        title.ifBlank { "Now playing" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        channelName?.takeIf { it.isNotBlank() } ?: "Now playing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                }
                if (hasNext) IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Play next video")
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close mini-player")
                }
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                Box(Modifier.fillMaxWidth(progress).height(2.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
    }
}
