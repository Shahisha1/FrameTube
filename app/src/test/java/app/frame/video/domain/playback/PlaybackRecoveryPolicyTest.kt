package app.frame.video.domain.playback

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRecoveryPolicyTest {
    @Test
    fun retriesExpiredStreamOnFirstAttempt() {
        assertTrue(PlaybackRecoveryPolicy.shouldRetry(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 0))
    }

    @Test
    fun retriesNetworkFailureAndTimeout() {
        assertTrue(PlaybackRecoveryPolicy.shouldRetry(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, 1))
        assertTrue(PlaybackRecoveryPolicy.shouldRetry(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, 1))
    }

    @Test
    fun stopsAfterMaxAttempts() {
        assertFalse(PlaybackRecoveryPolicy.shouldRetry(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 2))
    }

    @Test
    fun doesNotRetryDecoderErrors() {
        assertFalse(PlaybackRecoveryPolicy.shouldRetry(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, 0))
    }
}
