package app.frame.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.frame.video.ui.components.WatchLayout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlayerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun playerStaysOnScreenWhileDetailsScroll() {
        compose.setContent {
            WatchLayout(
                stickyPlayer = true,
                showDetails = true,
                player = { Box(Modifier.fillMaxWidth().height(200.dp)) { Text("Player") } },
                details = { repeat(60) { Text("Detail $it", Modifier.height(48.dp)) } }
            )
        }
        compose.onNodeWithText("Detail 59").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Player").assertIsDisplayed()
    }

    @Test fun skipButtonsMoveTenSeconds() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val app = instrumentation.targetContext.applicationContext as FrameApplication
            val player = app.container.playbackSession.player
            assertEquals(10_000L, player.seekBackIncrement)
            assertEquals(10_000L, player.seekForwardIncrement)
        }
    }
}
