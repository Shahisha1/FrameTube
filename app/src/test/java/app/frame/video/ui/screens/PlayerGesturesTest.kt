package app.frame.video.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerGesturesTest {
    @Test
    fun dragUpRaisesLevel() {
        assertEquals(0.6f, adjustLevel(0.5f, -100f, 1000f), 0.0001f)
    }

    @Test
    fun levelClampsAtBounds() {
        assertEquals(1f, adjustLevel(0.9f, -1000f, 1000f), 0.0001f)
        assertEquals(0f, adjustLevel(0.1f, 1000f, 1000f), 0.0001f)
    }

    @Test
    fun fullWidthDragSeeksNinetySeconds() {
        assertEquals(90_000L, seekTarget(0L, 1000f, 1000f, 600_000L))
    }

    @Test
    fun seekClampsToDuration() {
        assertEquals(600_000L, seekTarget(590_000L, 1000f, 1000f, 600_000L))
        assertEquals(0L, seekTarget(10_000L, -1000f, 1000f, 600_000L))
    }
    @Test
    fun zeroWidthDragDoesNotMoveSeekPosition() {
        assertEquals(12_000L, seekTarget(12_000L, 800f, 0f, 600_000L))
    }

    @Test
    fun zeroDurationCannotProduceInvalidSeekPosition() {
        assertEquals(0L, seekTarget(12_000L, 800f, 1000f, 0L))
    }

    @Test
    fun levelWithNoMeasuredHeightStaysWithinRange() {
        assertEquals(1f, adjustLevel(1.4f, -100f, 0f), 0.0001f)
    }

}
