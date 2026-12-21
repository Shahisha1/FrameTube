package app.frame.video.data.download

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import app.frame.video.data.remote.newpipe.NewPipeClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class DownloadItem(
    val id: Long, val title: String, val status: Int,
    val downloadedBytes: Long, val totalBytes: Long, val reason: Int,
    val uri: Uri?, val videoId: String?
) {
    val progress: Float get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val complete: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL && uri != null
}

/** FrameTube-owned downloads: app-specific storage, not the public Downloads folder/gallery. */
class DownloadStore(context: Context) {
    private val app = context.applicationContext
    private val manager = app.getSystemService(DownloadManager::class.java)
    private val prefs = app.getSharedPreferences("frame_downloads", Context.MODE_PRIVATE)

    suspend fun enqueueVideo(videoId: String, title: String): Long = withContext(Dispatchers.IO) {
        require(VIDEO_ID.matches(videoId)) { "This video cannot be downloaded." }
        val info = NewPipeClient.stream(videoId)
        // DownloadManager handles one file, not DASH/HLS manifests. Choose a progressive
        // stream that already contains both audio and video.
        val stream = info.getVideoStreams().filterNot { it.isVideoOnly() }.maxByOrNull { it.getHeight() }
            ?: throw IllegalStateException("No single-file offline stream is available for this video.")
        val rawUrl = stream.getUrl()?.takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: throw IllegalStateException("The source did not provide a secure download stream.")
        val mimeType = stream.getFormat()?.mimeType?.let { candidate -> candidate.takeIf { it.startsWith("video/") } } ?: "video/mp4"
        val extension = when (mimeType.lowercase(Locale.ROOT)) {
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            else -> "mp4"
        }
        val safeTitle = title.trim().ifBlank { "FrameTube video" }
            .replace(Regex("[^A-Za-z0-9._ -]"), "").replace(Regex("\\s+"), "_")
            .take(72).ifBlank { "FrameTube_video" }
        val request = DownloadManager.Request(Uri.parse(rawUrl))
            .setTitle(title.trim().ifBlank { "FrameTube video" })
            .setDescription("FrameTube offline video:$videoId")
            .setMimeType(mimeType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(app, Environment.DIRECTORY_MOVIES, "${System.currentTimeMillis()}_${safeTitle}.$extension")
        val id = manager.enqueue(request)
        synchronized(this@DownloadStore) {
            val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
            ids.add(id.toString())
            prefs.edit().putStringSet(KEY_IDS, ids).apply()
        }
        id
    }

    fun list(): List<DownloadItem> = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
        .mapNotNull { it.toLongOrNull()?.let(::query) }.sortedByDescending { it.id }

    fun uri(id: Long): Uri? = manager.getUriForDownloadedFile(id)

    fun remove(id: Long) {
        manager.remove(id)
        synchronized(this) {
            val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
            ids.remove(id.toString())
            prefs.edit().putStringSet(KEY_IDS, ids).apply()
        }
    }

    private fun query(id: Long): DownloadItem? {
        val cursor = manager.query(DownloadManager.Query().setFilterById(id)) ?: return null
        return cursor.use {
            if (!it.moveToFirst()) return null
            val status = it.int(DownloadManager.COLUMN_STATUS)
            val description = it.string(DownloadManager.COLUMN_DESCRIPTION).orEmpty()
            val videoId = description.substringAfter("FrameTube offline video:", "").takeIf { VIDEO_ID.matches(it) }
            DownloadItem(
                id, it.string(DownloadManager.COLUMN_TITLE).orEmpty(), status,
                it.long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                it.long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                it.int(DownloadManager.COLUMN_REASON),
                if (status == DownloadManager.STATUS_SUCCESSFUL) manager.getUriForDownloadedFile(id) else null,
                videoId
            )
        }
    }

    private fun Cursor.string(column: String): String? = getColumnIndex(column).takeIf { it >= 0 }?.let { getString(it) }
    private fun Cursor.int(column: String): Int = getColumnIndex(column).takeIf { it >= 0 }?.let { getInt(it) } ?: 0
    private fun Cursor.long(column: String): Long = getColumnIndex(column).takeIf { it >= 0 }?.let { getLong(it) } ?: 0L

    private companion object {
        const val KEY_IDS = "download_ids"
        val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
    }
}
