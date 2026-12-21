package app.frame.video.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChaptersTest {
    @Test
    fun parsesTimestampLines() {
        val chapters = parseChapters("0:00 Intro\n1:30 Setup\n10:05 Demo", null)
        assertEquals(listOf(0L, 90L, 605L), chapters.map { it.startSeconds })
        assertEquals(listOf("Intro", "Setup", "Demo"), chapters.map { it.title })
    }

    @Test
    fun requiresStartAtZero() {
        assertTrue(parseChapters("0:30 Intro\n1:30 Setup\n2:30 Demo", null).isEmpty())
    }

    @Test
    fun requiresAtLeastThree() {
        assertTrue(parseChapters("0:00 Intro\n1:30 Setup", null).isEmpty())
    }

    @Test
    fun ignoresChaptersPastDuration() {
        assertTrue(parseChapters("0:00 Intro\n1:00 Setup\n5:00 Later", 100L).isEmpty())
    }

    @Test
    fun supportsHours() {
        val chapters = parseChapters("0:00 Start\n1:02:03 Middle\n1:30:00 End", null)
        assertEquals(3_723L, chapters[1].startSeconds)
    }

    @Test
    fun nullDescriptionGivesEmpty() {
        assertTrue(parseChapters(null, 100L).isEmpty())
    }
}
