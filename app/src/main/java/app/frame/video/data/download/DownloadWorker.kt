package app.frame.video.data.download

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.frame.video.data.remote.newpipe.NewPipeClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads one video. Uses a combined file when YouTube offers a good one,
 * otherwise separate video and audio files that are merged at playback.
 * Partial files are kept, so a retry continues where it stopped.
 */
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val store = DownloadStore(context)

    private class Source(val url: String, val itag: Int)
    private class Plan(val video: Source, val audio: Source?)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val videoId = inputData.getString(KEY_VIDEO_ID) ?: return@withContext Result.failure()
        try {
            val plan = plan(NewPipeClient.stream(videoId))
            val previous = store.item(videoId) ?: return@withContext Result.success()
            // A different stream cannot continue an old partial file.
            if (previous.videoItag != plan.video.itag) store.videoFile(videoId).delete()
            if (previous.audioItag != (plan.audio?.itag ?: -1)) store.audioFile(videoId).delete()
            store.update(videoId) {
                it.copy(status = DownloadStatus.RUNNING, error = null, videoItag = plan.video.itag, audioItag = plan.audio?.itag ?: -1)
            }
            val videoSize = sizeOf(plan.video.url)
            val audioSize = plan.audio?.let { sizeOf(it.url) } ?: 0L
            store.update(videoId) { it.copy(totalBytes = videoSize + audioSize) }
            fetch(plan.video.url, store.videoFile(videoId), videoSize)
            plan.audio?.let { fetch(it.url, store.audioFile(videoId), audioSize) }
            store.update(videoId) { it.copy(status = DownloadStatus.DONE) }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w("FrameTube", "Download failed for $videoId", error)
            val retry = error is IOException && runAttemptCount < MAX_RETRIES
            val exists = store.update(videoId) {
                if (retry) it.copy(status = DownloadStatus.QUEUED)
                else it.copy(status = DownloadStatus.FAILED, error = error.message ?: "Download failed.")
            }
            when {
                !exists -> Result.success()
                retry -> Result.retry()
                else -> Result.failure()
            }
        }
    }

    private fun plan(info: StreamInfo): Plan {
        fun usable(stream: Stream) =
            stream.isUrl && stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && stream.content.startsWith("https://")

        val combined = info.videoStreams.filter { usable(it) }.maxByOrNull { it.height }
        val video = info.videoOnlyStreams
            .filter { usable(it) && it.format == MediaFormat.MPEG_4 && it.height <= MAX_HEIGHT }
            .maxByOrNull { it.height }
        val audio = info.audioStreams
            .filter { usable(it) && it.format == MediaFormat.M4A }
            .maxByOrNull { it.averageBitrate }
        return when {
            video != null && audio != null && video.height > (combined?.height ?: 0) ->
                Plan(Source(video.content, video.itag), Source(audio.content, audio.itag))
            combined != null -> Plan(Source(combined.content, combined.itag), null)
            else -> throw IllegalStateException("YouTube offers no file that can be saved for this video.")
        }
    }

    private fun open(url: String, from: Long, to: Long): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("Range", "bytes=$from-$to")
        }

    private fun sizeOf(url: String): Long {
        val connection = open(url, 0L, 0L)
        try {
            if (connection.responseCode != 206) throw IOException("Server refused the download (${connection.responseCode}).")
            return connection.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                ?: throw IOException("Server did not report the file size.")
        } finally {
            connection.disconnect()
        }
    }

    /** Requests the file in ranges, which YouTube serves much faster than one long request. */
    private suspend fun fetch(url: String, target: File, size: Long) = withContext(Dispatchers.IO) {
        if (target.length() > size) target.delete()
        val buffer = ByteArray(64 * 1024)
        while (target.length() < size) {
            ensureActive()
            val from = target.length()
            val connection = open(url, from, minOf(from + CHUNK_BYTES, size) - 1)
            try {
                if (connection.responseCode != 206) throw IOException("Server refused the download (${connection.responseCode}).")
                connection.inputStream.use { input ->
                    FileOutputStream(target, true).use { output ->
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            if (target.length() <= from) throw IOException("The download stalled.")
        }
    }

    companion object {
        const val KEY_VIDEO_ID = "video_id"
        private const val CHUNK_BYTES = 4L * 1024 * 1024
        private const val MAX_HEIGHT = 1080
        private const val MAX_RETRIES = 6
    }
}
