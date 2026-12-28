package app.frame.video.data.remote.newpipe

import android.util.Log
import org.json.JSONObject
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.services.youtube.ItagItem
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Description
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * InnerTube player fallback used when NewPipeExtractor's default VISIONOS
 * request rejects a video (currently common for Shorts). The IOS_PRODUCER
 * client returns an HLS manifest plus direct H.264/AAC adaptive tracks, which
 * covers both streaming and downloads without any account state.
 */
internal object FrameInnerTubeFallback {
    private const val TAG = "FrameTube"
    private const val PLAYER_URL = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
    private const val USER_AGENT =
        "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
    private const val CLIENT_VERSION = "0.147.945"
    private const val CLIENT_NAME = "92"
    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024

    fun streamInfo(videoId: String): StreamInfo? {
        val body = requestPlayer(videoId) ?: return null
        return parse(videoId, body)
    }

    private fun requestPlayer(videoId: String): String? {
        val payload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "IOS_PRODUCER")
                    put("clientVersion", CLIENT_VERSION)
                    put("deviceMake", "Apple")
                    put("deviceModel", "iPhone16,2")
                    put("osName", "iPhone")
                    put("osVersion", "18.3.2.22D82")
                    put("hl", "en")
                    put("gl", "US")
                    put("utcOffsetMinutes", 0)
                })
                put("user", JSONObject().apply { put("lockedSafetyMode", false) })
                put("request", JSONObject().apply {
                    put("internalExperimentFlags", org.json.JSONArray())
                    put("useSsl", true)
                })
            })
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            put("playbackContext", JSONObject().apply {
                put("contentPlaybackContext", JSONObject().apply {
                    put("html5Preference", "HTML5_PREF_WANTS")
                })
            })
        }.toString().toByteArray(Charsets.UTF_8)

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(PLAYER_URL).openConnection() as HttpURLConnection).apply {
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
                setRequestProperty("X-YouTube-Client-Name", CLIENT_NAME)
                setRequestProperty("X-YouTube-Client-Version", CLIENT_VERSION)
                setFixedLengthStreamingMode(payload.size)
            }
            connection.outputStream.use { it.write(payload) }
            val status = connection.responseCode
            if (status !in 200..299) {
                Log.d(TAG, "InnerTube fallback returned HTTP $status for $videoId")
                return null
            }
            connection.inputStream.use(::readLimited)
        } catch (error: IOException) {
            Log.d(TAG, "InnerTube fallback request failed for $videoId", error)
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parse(videoId: String, body: String): StreamInfo? = try {
        val root = JSONObject(body)
        val playability = root.optJSONObject("playabilityStatus")
        val status = playability?.optString("status").orEmpty()
        if (status.isNotEmpty() && status != "OK" && status != "LIVE_STREAM_OFFLINE") {
            Log.d(
                TAG,
                "InnerTube fallback could not play $videoId: $status ${playability?.optString("reason").orEmpty()}"
            )
            return null
        }
        val streaming = root.optJSONObject("streamingData") ?: return null
        val hlsUrl = streaming.optString("hlsManifestUrl").takeIf { it.isNotBlank() }
        val dashUrl = streaming.optString("dashManifestUrl").takeIf { it.isNotBlank() }
        val videoStreams = mutableListOf<VideoStream>()
        val audioStreams = mutableListOf<AudioStream>()
        val adaptive = streaming.optJSONArray("adaptiveFormats")
        if (adaptive != null) {
            for (index in 0 until adaptive.length()) {
                val format = adaptive.optJSONObject(index) ?: continue
                val url = format.optString("url")
                if (url.isBlank()) continue
                val mimeType = format.optString("mimeType")
                if (mimeType.startsWith("video/")) {
                    parseVideoFormat(format, url, mimeType)?.let(videoStreams::add)
                } else if (mimeType.startsWith("audio/")) {
                    parseAudioFormat(format, url, mimeType)?.let(audioStreams::add)
                }
            }
        }
        if (hlsUrl == null && dashUrl == null && videoStreams.isEmpty()) return null

        val details = root.optJSONObject("videoDetails")
        val url = "https://www.youtube.com/watch?v=$videoId"
        val info = StreamInfo(
            0,
            url,
            url,
            StreamType.VIDEO_STREAM,
            videoId,
            details?.optString("title").orEmpty(),
            0
        )
        info.setHlsUrl(hlsUrl.orEmpty())
        if (dashUrl != null) info.setDashMpdUrl(dashUrl)
        info.setVideoStreams(emptyList())
        info.setVideoOnlyStreams(videoStreams)
        info.setAudioStreams(audioStreams)
        info.setShortFormContent(false)
        if (details != null) {
            details.optString("lengthSeconds").toLongOrNull()?.let { info.setDuration(it) }
            details.optString("viewCount").toLongOrNull()?.let { info.setViewCount(it) }
            val author = details.optString("author")
            if (author.isNotBlank()) info.setUploaderName(author)
            val channelId = details.optString("channelId")
            if (channelId.isNotBlank()) info.setUploaderUrl("https://www.youtube.com/channel/$channelId")
            val description = details.optString("shortDescription")
            if (description.isNotBlank()) {
                info.setDescription(Description(description, Description.Type.PLAIN_TEXT))
            }
            val thumbnails = details.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            if (thumbnails != null) {
                val images = mutableListOf<Image>()
                for (index in 0 until thumbnails.length()) {
                    val thumb = thumbnails.optJSONObject(index) ?: continue
                    val thumbUrl = thumb.optString("url")
                    if (thumbUrl.isBlank()) continue
                    val width = thumb.optInt("width", Image.WIDTH_UNKNOWN)
                    val height = thumb.optInt("height", Image.HEIGHT_UNKNOWN)
                    images += Image(thumbUrl, height, width, Image.ResolutionLevel.fromHeight(height))
                }
                info.setThumbnails(images)
            }
        }
        info
    } catch (error: Exception) {
        Log.d(TAG, "InnerTube fallback could not parse response for $videoId", error)
        null
    }

    private fun parseVideoFormat(format: JSONObject, url: String, mimeType: String): VideoStream? {
        val itag = format.optInt("itag", -1)
        val mediaFormat = mimeFormat(mimeType, video = true) ?: return null
        val width = format.optInt("width", 0)
        val height = format.optInt("height", 0)
        val bitrate = format.optInt("bitrate", 0)
        val itagItem = ItagItem(itag, ItagItem.ItagType.VIDEO_ONLY, mediaFormat, 0).apply {
            setBitrate(bitrate)
            setWidth(width)
            setHeight(height)
            setFps(format.optInt("fps", -1))
            setQuality(format.optString("quality"))
            setCodec(format.optString("codec"))
            format.optJSONObject("indexRange")?.let { range ->
                setIndexStart(range.optInt("start", -1))
                setIndexEnd(range.optInt("end", -1))
            }
            format.optString("contentLength").toLongOrNull()?.let { setContentLength(it) }
            format.optString("lastModified").toLongOrNull()?.let { setLastModified(it) }
        }
        val resolution = format.optString("qualityLabel").takeIf { it.isNotBlank() }
            ?: if (height > 0) "${height}p" else VideoStream.RESOLUTION_UNKNOWN
        return VideoStream.Builder()
            .setId(itag.toString())
            .setContent(url, true)
            .setMediaFormat(mediaFormat)
            .setDeliveryMethod(DeliveryMethod.PROGRESSIVE_HTTP)
            .setIsVideoOnly(true)
            .setResolution(resolution)
            .setItagItem(itagItem)
            .build()
    }

    private fun parseAudioFormat(format: JSONObject, url: String, mimeType: String): AudioStream? {
        val itag = format.optInt("itag", -1)
        val mediaFormat = mimeFormat(mimeType, video = false) ?: return null
        val bitrate = format.optInt("bitrate", 0)
        val itagItem = ItagItem(itag, ItagItem.ItagType.AUDIO, mediaFormat, bitrate).apply {
            format.optJSONObject("indexRange")?.let { range ->
                setIndexStart(range.optInt("start", -1))
                setIndexEnd(range.optInt("end", -1))
            }
            format.optString("contentLength").toLongOrNull()?.let { setContentLength(it) }
            format.optString("lastModified").toLongOrNull()?.let { setLastModified(it) }
            setCodec(format.optString("codec"))
        }
        return AudioStream.Builder()
            .setId(itag.toString())
            .setContent(url, true)
            .setMediaFormat(mediaFormat)
            .setDeliveryMethod(DeliveryMethod.PROGRESSIVE_HTTP)
            .setAverageBitrate(bitrate)
            .setItagItem(itagItem)
            .build()
    }

    private fun mimeFormat(mimeType: String, video: Boolean): MediaFormat? = when {
        mimeType.startsWith("video/mp4") -> MediaFormat.MPEG_4
        mimeType.startsWith("video/webm") -> MediaFormat.WEBM
        mimeType.startsWith("audio/mp4") -> MediaFormat.M4A
        mimeType.startsWith("audio/webm") -> if (mimeType.contains("opus", ignoreCase = true)) {
            MediaFormat.WEBMA_OPUS
        } else {
            MediaFormat.WEBMA
        }
        else -> null
    }

    private fun readLimited(input: java.io.InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        input.use { stream ->
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_RESPONSE_BYTES) {
                    throw IOException("InnerTube fallback response exceeded the size limit")
                }
                output.write(buffer, 0, count)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
