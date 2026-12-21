package app.frame.video.data.dislike

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DislikeVotes(val likes: Long, val dislikes: Long)

/**
 * Optional Return YouTube Dislike lookup. Only the video ID is sent to the
 * public API; missing or failed responses simply hide the dislike count.
 */
class ReturnYouTubeDislikeClient(
    private val endpoint: String = "https://returnyoutubedislikeapi.com/votes"
) {
    suspend fun getVotes(videoId: String): DislikeVotes? {
        if (!VIDEO_ID.matches(videoId)) return null
        return withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(videoId, Charsets.UTF_8.name())
            val connection = (URL("$endpoint?videoId=$encoded").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("User-Agent", "FrameTube/1.0")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val status = connection.responseCode
                if (status == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
                if (status !in 200..299) throw IOException("Return YouTube Dislike returned HTTP $status")
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseVotes(body)
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

        internal fun parseVotes(json: String): DislikeVotes? = try {
            val obj = JSONObject(json)
            if (obj.optBoolean("deleted", false)) {
                null
            } else {
                val likes = obj.optLong("likes", -1L)
                val dislikes = obj.optLong("dislikes", -1L)
                if (likes < 0L || dislikes < 0L) null else DislikeVotes(likes, dislikes)
            }
        } catch (_: Exception) {
            null
        }
    }
}
