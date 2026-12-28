package app.frame.video.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSpeedTest {
    @Test
    fun optionsCycleAndWrapAround() {
        assertEquals(0.75f, PlaybackSpeed.next(0.5f), 0.001f)
        assertEquals(1f, PlaybackSpeed.next(0.75f), 0.001f)
        assertEquals(2f, PlaybackSpeed.next(1.75f), 0.001f)
        assertEquals(0.25f, PlaybackSpeed.next(2f), 0.001f)
    }

    @Test
    fun supportsQuarterSpeedThroughTwoTimes() {
        assertEquals(0.25f, PlaybackSpeed.OPTIONS.first(), 0.001f)
        assertEquals(2f, PlaybackSpeed.OPTIONS.last(), 0.001f)
        assertEquals(0.5f, PlaybackSpeed.next(0.25f), 0.001f)
    }

    @Test
    fun normalizeFallsBackToNormalSpeedForUnknownValues() {
        assertEquals(1f, PlaybackSpeed.normalize(3f), 0.001f)
        assertEquals(1f, PlaybackSpeed.normalize(Float.NaN), 0.001f)
        assertEquals(1.25f, PlaybackSpeed.normalize(1.2501f), 0.001f)
    }

    @Test
    fun labelsDropTrailingZeroes() {
        assertEquals("1×", PlaybackSpeed.label(1f))
        assertEquals("2×", PlaybackSpeed.label(2f))
        assertEquals("0.75×", PlaybackSpeed.label(0.75f))
        assertEquals("1.25×", PlaybackSpeed.label(1.25f))
        assertEquals("1.5×", PlaybackSpeed.label(1.5f))
    }
}
