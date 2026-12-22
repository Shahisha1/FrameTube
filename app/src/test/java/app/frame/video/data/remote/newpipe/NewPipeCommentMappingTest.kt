package app.frame.video.data.remote.newpipe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewPipeCommentMappingTest {
    @Test
    fun mapsBlankAuthorToUnknown() {
        val comment = mapComment("   ", null, "Hello", 3L, "1 day ago")
        assertEquals("Unknown", comment.author)
    }

    @Test
    fun trimsText() {
        val comment = mapComment("Creator", null, "  Great video \n", null, null)
        assertEquals("Great video", comment.text)
    }

    @Test
    fun nullLikeCountStaysNull() {
        val comment = mapComment("Creator", null, "Hi", null, null)
        assertNull(comment.likeCount)
    }

    @Test
    fun negativeLikeCountIsHidden() {
        val comment = mapComment("Creator", null, "Hi", -1L, null)
        assertNull(comment.likeCount)
    }

    @Test
    fun cleansBrTagsAndEscapedEntities() {
        assertEquals(
            "Line one\nLine two & three",
            cleanCommentText("Line one<br>Line two &amp; three")
        )
        assertEquals(
            "First\nSecond\n\nThird",
            cleanCommentText("First &lt;br/&gt; Second &lt;br /&gt; &lt;br&gt; Third")
        )
    }

    @Test
    fun stripsSimpleFormattingTags() {
        assertEquals("Bold and link", cleanCommentText("<b>Bold</b> and <a href=\"https://example.com\">link</a>"))
    }
}
