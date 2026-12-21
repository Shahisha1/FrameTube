package app.frame.video.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.frame.video.FrameApplication
import app.frame.video.MainActivity
import app.frame.video.R
import app.frame.video.domain.provider.VideoMetadataResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

internal data class SubscriptionUpdateDecision(
    val knownVideoIds: Set<String>,
    val newVideos: List<VideoMetadataResult>,
    val isInitialBaseline: Boolean
)

internal object SubscriptionUpdatePolicy {
    fun evaluate(previousVideoIds: Set<String>?, latestVideos: List<VideoMetadataResult>, rememberLimit: Int = 50): SubscriptionUpdateDecision {
        val latest = latestVideos.distinctBy { it.videoId }.take(rememberLimit)
        val currentIds = latest.map { it.videoId }.toSet()
        if (previousVideoIds == null) return SubscriptionUpdateDecision(currentIds, emptyList(), true)
        return SubscriptionUpdateDecision(currentIds, latest.filterNot { it.videoId in previousVideoIds }, false)
    }
}

class SubscriptionNotificationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? FrameApplication ?: return Result.failure()
        val container = app.container
        if (!container.preferences.subscriptionNotificationsEnabled.first()) return Result.success()
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) return Result.success()

        createNotificationChannel()
        val channels = container.library.observeSubscribedChannels().first()
        if (channels.isEmpty()) return Result.success()

        val seenStore = applicationContext.getSharedPreferences(SEEN_PREFS, Context.MODE_PRIVATE)
        val gate = Semaphore(4)
        val transientFailure = AtomicBoolean(false)
        val decisions = coroutineScope {
            channels.map { channel ->
                async {
                    gate.withPermit {
                        val url = channel.channelUrl?.takeIf(String::isNotBlank)
                            ?: "https://www.youtube.com/channel/${channel.id}"
                        try {
                            val latest = withTimeoutOrNull(18_000L) {
                                container.channelProvider.getLatestVideos(url)
                            } ?: run {
                                transientFailure.set(true)
                                return@withPermit null
                            }
                            val key = key(channel.id)
                            val previous = if (seenStore.contains(key)) {
                                seenStore.getStringSet(key, emptySet())?.toSet().orEmpty()
                            } else null
                            channel.id to SubscriptionUpdatePolicy.evaluate(previous, latest)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            transientFailure.set(true)
                            null
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }

        val newUploads = decisions.flatMap { (channelId, decision) ->
            decision.newVideos.map { channelId to it }
        }
        if (newUploads.isNotEmpty()) postNotification(newUploads)

        val editor = seenStore.edit()
        decisions.forEach { (channelId, decision) -> editor.putStringSet(key(channelId), decision.knownVideoIds) }
        editor.apply()

        return if (transientFailure.get() && runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            applicationContext.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Subscription uploads", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "New public uploads from channels you follow"
                }
            )
        }
    }

    private fun postNotification(uploads: List<Pair<String, VideoMetadataResult>>) {
        val channelCount = uploads.map { it.first }.distinct().size
        val lines = uploads.take(5).map { (_, video) ->
            "${video.channelName ?: "A channel"} · ${video.title?.takeIf(String::isNotBlank) ?: "New video"}"
        }
        val summary = if (channelCount == 1) "New uploads from a subscribed channel" else "New uploads from $channelCount subscribed channels"
        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val inboxStyle = NotificationCompat.InboxStyle()
        inboxStyle.setSummaryText(summary)
        lines.forEach { inboxStyle.addLine(it) }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("New subscription uploads")
            .setContentText(summary)
            .setStyle(inboxStyle)
            .setNumber(uploads.size)
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission can be revoked between the check and notify call.
        }
    }

    private fun key(channelId: String) = "seen_$channelId"

    companion object {
        const val UNIQUE_WORK = "frame-subscription-upload-checks"
        private const val SEEN_PREFS = "frame_subscription_notification_state"
        private const val CHANNEL_ID = "subscription_uploads"
        private const val NOTIFICATION_ID = 7301
        private const val MAX_RETRIES = 3

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SubscriptionNotificationWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK, ExistingPeriodicWorkPolicy.KEEP, request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK)
        }
    }
}