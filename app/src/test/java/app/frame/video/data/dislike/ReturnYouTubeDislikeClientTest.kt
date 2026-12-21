package app.frame.video.data.dislike

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReturnYouTubeDislikeClientTest {
    @Test
    fun parsesLikesAndDislikes() {
        val votes = ReturnYouTubeDislikeClient.parseVotes(
            """{"id":"dQw4w9WgXcQ","likes":10,"dislikes":2,"rating":4.3,"viewCount":100,"deleted":false}"""
        )
        assertEquals(DislikeVotes(10, 2), votes)
    }

    @Test
    fun deletedReturnsNull() {
        assertNull(
            ReturnYouTubeDislikeClient.parseVotes(
                """{"id":"dQw4w9WgXcQ","likes":10,"dislikes":2,"deleted":true}"""
            )
        )
    }

    @Test
    fun negativeDislikesReturnsNull() {
        assertNull(
            ReturnYouTubeDislikeClient.parseVotes(
                """{"id":"dQw4w9WgXcQ","likes":10,"dislikes":-1,"deleted":false}"""
            )
        )
    }

    @Test
    fun malformedReturnsNull() {
        assertNull(ReturnYouTubeDislikeClient.parseVotes("not json"))
    }
}
