package app.frame.video.ui.screens

/** Full-height vertical drag changes brightness or volume by the full 0..1 range. */
fun adjustLevel(current: Float, dragDeltaPx: Float, heightPx: Float): Float {
    if (heightPx <= 0f) return current.coerceIn(0f, 1f)
    return (current - dragDeltaPx / heightPx).coerceIn(0f, 1f)
}

/** Full-width horizontal drag seeks by 90 seconds, clamped to the video. */
fun seekTarget(positionMs: Long, dragDeltaPx: Float, widthPx: Float, durationMs: Long): Long {
    if (durationMs <= 0L) return 0L
    val start = positionMs.coerceIn(0L, durationMs)
    if (widthPx <= 0f) return start
    val delta = (dragDeltaPx / widthPx) * 90_000f
    return (start + delta.toLong()).coerceIn(0L, durationMs)
}
