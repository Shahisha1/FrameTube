package app.frame.video.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Player on top, details below. When [stickyPlayer] is true only the details scroll.
 * Only modifiers change between modes, so the player is never recreated.
 */
@Composable
fun WatchLayout(
    stickyPlayer: Boolean,
    showDetails: Boolean,
    modifier: Modifier = Modifier,
    player: @Composable () -> Unit,
    details: @Composable () -> Unit
) {
    val pageScroll = rememberScrollState()
    val detailsScroll = rememberScrollState()
    Column(
        modifier.fillMaxSize()
            .then(if (!stickyPlayer && showDetails) Modifier.verticalScroll(pageScroll) else Modifier)
    ) {
        player()
        if (showDetails) Column(
            Modifier.fillMaxWidth()
                .then(if (stickyPlayer) Modifier.weight(1f).verticalScroll(detailsScroll) else Modifier)
        ) { details() }
    }
}
