package app.frame.video.data.download

import android.app.DownloadManager
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class DownloadStatus { QUEUED, RUNNING, DONE, FAILED }

data class DownloadItem(
    val videoId: String,
    val title: String,
    val status: DownloadStatus,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val error: String? = null,
    val addedAt: Long = 0L,
    val videoItag: Int = -1,
    val audioItag: Int = -1
) {
    val progress: Float get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    val complete: Boolean get() = status == DownloadStatus.DONE
}

/**
 * FrameTube-owned downloads, kept in internal storage. Other apps and the file
 * manager cannot see them, and uninstalling the app removes them.
 */
class DownloadStore(context: Context) {
    private val app = context.applicationContext
    private val dir = File(app.filesDir, "downloads")

    fun videoFile(videoId: String) = File(dir, "$videoId.video")
    fun audioFile(videoId: String) = File(dir, "$videoId.audio")
    private fun metaFile(videoId: String) = File(dir, "$videoId.json")

    /** Returns false when the video is already saved or on its way. */
    suspend fun enqueueVideo(videoId: String, title: String): Boolean = withContext(Dispatchers.IO) {
        require(VIDEO_ID.matches(videoId)) { "This video cannot be downloaded." }
        val existing = item(videoId)
        if (existing != null && existing.status != DownloadStatus.FAILED) return@withContext false
        write(
            DownloadItem(
                videoId, title.trim().ifBlank { "FrameTube video" }, DownloadStatus.QUEUED,
                addedAt = System.currentTimeMillis()
            )
        )
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf(DownloadWorker.KEY_VIDEO_ID to videoId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(workName(videoId), ExistingWorkPolicy.REPLACE, request)
        true
    }

    fun list(): List<DownloadItem> {
        migrateLegacy()
        return dir.listFiles { file -> file.name.endsWith(".json") }.orEmpty()
            .mapNotNull { item(it.name.removeSuffix(".json")) }
            .sortedByDescending { it.addedAt }
    }

    fun item(videoId: String): DownloadItem? = synchronized(LOCK) { try {
        val json = JSONObject(metaFile(videoId).readText())
        DownloadItem(
            videoId = videoId,
            title = json.getString("title"),
            status = DownloadStatus.valueOf(json.getString("status")),
            downloadedBytes = videoFile(videoId).length() + audioFile(videoId).length(),
            totalBytes = json.optLong("total"),
            error = json.optString("error").ifBlank { null },
            addedAt = json.optLong("added"),
            videoItag = json.optInt("videoItag", -1),
            audioItag = json.optInt("audioItag", -1)
        )
    } catch (_: Exception) {
        null
    } }

    fun write(item: DownloadItem): Unit = synchronized(LOCK) {
        dir.mkdirs()
        val json = JSONObject()
            .put("title", item.title).put("status", item.status.name)
            .put("total", item.totalBytes).put("error", item.error.orEmpty())
            .put("added", item.addedAt)
            .put("videoItag", item.videoItag).put("audioItag", item.audioItag)
        val temp = File(dir, "${item.videoId}.tmp")
        temp.writeText(json.toString())
        temp.renameTo(metaFile(item.videoId))
    }

    /** Updates a download unless the user has removed it meanwhile. */
    fun update(videoId: String, change: (DownloadItem) -> DownloadItem): Boolean = synchronized(LOCK) {
        val current = item(videoId) ?: return false
        write(change(current))
        true
    }

    fun remove(videoId: String) {
        WorkManager.getInstance(app).cancelUniqueWork(workName(videoId))
        synchronized(LOCK) {
            metaFile(videoId).delete()
            videoFile(videoId).delete()
            audioFile(videoId).delete()
        }
    }

    /** Moves finished downloads made by earlier versions from shared app files into internal storage. */
    private fun migrateLegacy(): Unit = synchronized(LOCK) {
        val prefs = app.getSharedPreferences("frame_downloads", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("download_ids", emptySet()).orEmpty()
        if (ids.isEmpty()) return
        val manager = app.getSystemService(DownloadManager::class.java)
        val remaining = ids.toMutableSet()
        ids.forEach { raw ->
            val id = raw.toLongOrNull() ?: return@forEach
            try {
                manager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use
                    fun text(column: String) = cursor.getString(cursor.getColumnIndexOrThrow(column)).orEmpty()
                    val videoId = text(DownloadManager.COLUMN_DESCRIPTION).substringAfter("FrameTube offline video:", "")
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    if (status != DownloadManager.STATUS_SUCCESSFUL || !VIDEO_ID.matches(videoId)) return@use
                    val uri = manager.getUriForDownloadedFile(id) ?: return@use
                    dir.mkdirs()
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        videoFile(videoId).outputStream().use { input.copyTo(it) }
                    } ?: return@use
                    write(
                        DownloadItem(
                            videoId, text(DownloadManager.COLUMN_TITLE), DownloadStatus.DONE,
                            totalBytes = videoFile(videoId).length(), addedAt = System.currentTimeMillis()
                        )
                    )
                    manager.remove(id)
                    remaining.remove(raw)
                }
            } catch (_: Exception) {
                // Leave the old file where it is and try again next time.
            }
        }
        prefs.edit().putStringSet("download_ids", remaining).apply()
    }

    private fun workName(videoId: String) = "download-$videoId"

    private companion object {
        val LOCK = Any()
        val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
    }
}
