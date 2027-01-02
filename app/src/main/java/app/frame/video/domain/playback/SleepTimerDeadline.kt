package app.frame.video.domain.playback

/** Wall-clock deadline helpers used to restore sleep timers after process recreation. */
object SleepTimerDeadline {
    fun remainingMs(deadlineAtMs: Long, nowMs: Long): Long =
        (deadlineAtMs - nowMs).coerceAtLeast(0L)
}
