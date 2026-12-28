package app.frame.video.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val SeekRed = Color(0xFFFF0033)

/** Thin seek bar with a round thumb and the buffered amount behind the played part. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    onScrub: (Long) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val end = durationMs.coerceAtLeast(1L).toFloat()
    val played = (positionMs / end).coerceIn(0f, 1f)
    val buffered = (bufferedMs / end).coerceIn(0f, 1f)
    Slider(
        value = positionMs.toFloat().coerceIn(0f, end),
        onValueChange = { onScrub(it.toLong()) },
        onValueChangeFinished = onScrubEnd,
        valueRange = 0f..end,
        enabled = durationMs > 0L,
        modifier = modifier.semantics { contentDescription = "Seek bar" },
        thumb = { Box(Modifier.size(14.dp).background(SeekRed, CircleShape)) },
        track = {
            Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
                Box(Modifier.fillMaxWidth(buffered).fillMaxHeight().background(Color.White.copy(alpha = 0.5f)))
                Box(Modifier.fillMaxWidth(played).fillMaxHeight().background(SeekRed))
            }
        }
    )
}
