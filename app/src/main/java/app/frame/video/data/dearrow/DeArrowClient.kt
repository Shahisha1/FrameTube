package app.frame.video.data.dearrow

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Optional DeArrow title lookup. The API is addressed by the first four hex
 * characters of the SHA-256 of the video ID; failures never block playback.
 */
class DeArrowClient(
    private val endpoint: String = "https://sponsor.ajay.app/api/branding"
) {
    suspend fun getTitle(videoId: String): String? {
        if (!VIDEO_ID.matches(videoId)) return null
        return try {
            withContext(Dispatchers.IO) {
                val prefix = sha256Hex(videoId).take(4)
                val connection = (URL("${endpoint.trimEnd('/')}/$prefix").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    setRequestProperty("User-Agent", "FrameTube/1.0")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val status = connection.responseCode
                    if (status == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
                    if (status !in 200..299) return@withContext null
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    pickTitle(body, videoId)
                } finally {
                    connection.disconnect()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

        private data class Candidate(val title: String, val votes: Int, val locked: Boolean)

        internal fun pickTitle(json: String, videoId: String): String? = try {
            val video = JSONObject(json).optJSONObject(videoId)
            val titles = video?.optJSONArray("titles")
            if (titles == null) null else {
                val candidates = buildList {
                    for (index in 0 until titles.length()) {
                        val entry = titles.optJSONObject(index) ?: continue
                        if (entry.optBoolean("original", false)) continue
                        val votes = entry.optInt("votes", -1)
                        if (votes < 0) continue
                        val raw = entry.optString("title").trim()
                        if (raw.isEmpty()) continue
                        val cleaned = raw.trimStart('>').trim()
                        if (cleaned.isEmpty()) continue
                        add(Candidate(cleaned, votes, entry.optBoolean("locked", false)))
                    }
                }
                candidates.maxWithOrNull(
                    compareBy<Candidate> { if (it.locked) 1 else 0 }.thenBy { it.votes }
                )?.title
            }
        } catch (_: Exception) {
            null
        }

        private fun sha256Hex(value: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
