package app.frame.video.domain.playback

import androidx.media3.common.PlaybackException

/**
 * Decides whether a playback failure is worth one more stream resolution
 * attempt. Expired CDN URLs and transient connection failures are retried a
 * small fixed number of times; decoder and content errors are not.
 */
object PlaybackRecoveryPolicy {
    const val MAX_ATTEMPTS = 2

    fun shouldRetry(errorCode: Int, attempt: Int): Boolean {
        if (attempt >= MAX_ATTEMPTS) return false
        return when (errorCode) {
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> true
            else -> false
        }
    }
}
