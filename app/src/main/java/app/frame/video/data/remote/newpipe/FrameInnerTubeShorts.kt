package app.frame.video.data.remote.newpipe

import android.util.Log
import app.frame.video.domain.provider.MetadataAvailability
import app.frame.video.domain.provider.VideoMetadataResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * InnerTube WEB search for Shorts. NewPipeExtractor does not understand the
 * Shorts search filter or YouTube's shortsLockupViewModel shelf, so its
 * "shorts" searches come back empty and the feed falls back to a couple of
 * loose #shorts videos. The WEB search endpoint returns the full Shorts shelf
 * plus a continuation token without an account or API key.
 */
internal object FrameInnerTubeShorts {
    private const val TAG = "FrameTube"
    private const val SEARCH_URL = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val CLIENT_VERSION = "2.20260805.01.00"
    private const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
    private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

    data class Page(
        val items: List<VideoMetadataResult>,
        val nextToken: String?
    )

    suspend fun search(query: String, continuation: String? = null): Page = withContext(Dispatchers.IO) {
        val body = request(query, continuation)
        parse(body)
    }

    private fun request(query: String, continuation: String?): String {
        val payload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB")
                    put("clientVersion", CLIENT_VERSION)
                    put("hl", "en")
                    put("gl", "US")
                    put("utcOffsetMinutes", 0)
                })
                put("user", JSONObject().apply { put("lockedSafetyMode", false) })
                put("request", JSONObject().apply {
                    put("internalExperimentFlags", JSONArray())
                    put("useSsl", true)
                })
            })
            if (!continuation.isNullOrBlank()) {
                put("continuation", continuation)
            } else {
                put("query", query)
            }
        }.toString().toByteArray(Charsets.UTF_8)

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(SEARCH_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
                setRequestProperty("Origin", "https://www.youtube.com")
                setRequestProperty("Referer", "https://www.youtube.com/")
                setRequestProperty("X-YouTube-Client-Name", "1")
                setRequestProperty("X-YouTube-Client-Version", CLIENT_VERSION)
                setFixedLengthStreamingMode(payload.size)
            }
            connection.outputStream.use { it.write(payload) }
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IOException("InnerTube Shorts search returned HTTP $status")
            }
            return connection.inputStream.use(::readLimited)
        } catch (error: IOException) {
            Log.d(TAG, "InnerTube Shorts search failed for '$query'", error)
            throw error
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parse(body: String): Page {
        val root = JSONObject(body)
        val items = ArrayList<VideoMetadataResult>()
        val seen = HashSet<String>()
        collectItems(root, items, seen)
        return Page(items, findContinuationToken(root))
    }

    private fun collectItems(value: Any?, items: MutableList<VideoMetadataResult>, seen: MutableSet<String>) {
        when (value) {
            is JSONObject -> {
                value.optJSONObject("shortsLockupViewModel")?.let { lockup ->
                    parseLockup(lockup)?.let { item ->
                        if (seen.add(item.videoId)) items += item
                    }
                }
                val keys = value.keys()
                while (keys.hasNext()) {
                    collectItems(value.opt(keys.next()), items, seen)
                }
            }
            is JSONArray -> {
                for (index in 0 until value.length()) {
                    collectItems(value.opt(index), items, seen)
                }
            }
        }
    }

    private fun parseLockup(lockup: JSONObject): VideoMetadataResult? {
        val onTap = lockup.optJSONObject("onTap")
            ?.optJSONObject("innertubeCommand")
            ?.optJSONObject("reelWatchEndpoint")
        var videoId = onTap?.optString("videoId").orEmpty()
        if (!VIDEO_ID.matches(videoId)) {
            videoId = lockup.optString("entityId").removePrefix("shorts-shelf-item-")
        }
        if (!VIDEO_ID.matches(videoId)) return null

        val overlay = lockup.optJSONObject("overlayMetadata")
        val title = overlay?.optJSONObject("primaryText")?.optString("content").orEmpty()
            .ifBlank { lockup.optString("accessibilityText").substringBefore(", ") }
            .takeIf { it.isNotBlank() }

        val sources = lockup.optJSONObject("thumbnailViewModel")
            ?.optJSONObject("thumbnailViewModel")
            ?.optJSONObject("image")
            ?.optJSONArray("sources")
        var bestThumbnail: String? = null
        var bestArea = -1L
        if (sources != null) {
            for (index in 0 until sources.length()) {
                val source = sources.optJSONObject(index) ?: continue
                val url = source.optString("url").takeIf { it.isNotBlank() } ?: continue
                val area = source.optInt("width", 0).toLong() * source.optInt("height", 0)
                if (area > bestArea) {
                    bestArea = area
                    bestThumbnail = url
                }
            }
        }
        return VideoMetadataResult(
            videoId = videoId,
            title = title,
            channelId = null,
            thumbnailUrl = bestThumbnail ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            availability = MetadataAvailability.AVAILABLE,
            isShortFormContent = true
        )
    }

    private fun findContinuationToken(root: JSONObject): String? {
        val tokens = ArrayList<String>()
        collectContinuationTokens(root, tokens)
        return tokens.lastOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun collectContinuationTokens(value: Any?, tokens: MutableList<String>) {
        when (value) {
            is JSONObject -> {
                value.optJSONObject("continuationItemRenderer")?.let { renderer ->
                    val endpointToken = renderer.optJSONObject("continuationEndpoint")
                        ?.optJSONObject("continuationCommand")
                        ?.optString("token")
                        ?.takeIf { it.isNotBlank() }
                    val buttonToken = renderer.optJSONObject("button")
                        ?.optJSONObject("buttonRenderer")
                        ?.optJSONObject("command")
                        ?.optJSONObject("continuationCommand")
                        ?.optString("token")
                        ?.takeIf { it.isNotBlank() }
                    (endpointToken ?: buttonToken)?.let(tokens::add)
                }
                val keys = value.keys()
                while (keys.hasNext()) {
                    collectContinuationTokens(value.opt(keys.next()), tokens)
                }
            }
            is JSONArray -> {
                for (index in 0 until value.length()) {
                    collectContinuationTokens(value.opt(index), tokens)
                }
            }
        }
    }

    private fun readLimited(input: java.io.InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        input.use { stream ->
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_RESPONSE_BYTES) {
                    throw IOException("InnerTube Shorts response exceeded the size limit")
                }
                output.write(buffer, 0, count)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
