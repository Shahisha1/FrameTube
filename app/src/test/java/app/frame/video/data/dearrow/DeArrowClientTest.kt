package app.frame.video.data.dearrow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeArrowClientTest {
    private val videoId = "dQw4w9WgXcQ"

    private fun wrapped(titles: String) = """{"$videoId":{"titles":$titles}}"""

    @Test
    fun picksLockedTitleFirst() {
        val json = wrapped(
            """[{"title":"A","votes":5,"locked":false,"original":false},{"title":"B","votes":0,"locked":true,"original":false}]"""
        )
        assertEquals("B", DeArrowClient.pickTitle(json, videoId))
    }

    @Test
    fun picksHighestVotedWhenNoneLocked() {
        val json = wrapped(
            """[{"title":"A","votes":5,"locked":false,"original":false},{"title":"C","votes":2,"locked":false,"original":false}]"""
        )
        assertEquals("A", DeArrowClient.pickTitle(json, videoId))
    }

    @Test
    fun skipsOriginalAndNegativeVotes() {
        val json = wrapped(
            """[{"title":"A","votes":9,"locked":false,"original":true},{"title":"B","votes":-1,"locked":true,"original":false}]"""
        )
        assertNull(DeArrowClient.pickTitle(json, videoId))
    }

    @Test
    fun stripsNoAutoformatMarker() {
        val json = wrapped("""[{"title":">iPhone","votes":1,"locked":false,"original":false}]""")
        assertEquals("iPhone", DeArrowClient.pickTitle(json, videoId))
    }

    @Test
    fun missingVideoKeyReturnsNull() {
        val json = """{"otherVideo1":{"titles":[{"title":"A","votes":1,"locked":false,"original":false}]}}"""
        assertNull(DeArrowClient.pickTitle(json, videoId))
    }
}
