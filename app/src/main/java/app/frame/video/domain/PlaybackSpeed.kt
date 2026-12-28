package app.frame.video.domain

/** Playback speed choices shared by preferences, the player and tests. */
object PlaybackSpeed {
    val OPTIONS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

    fun normalize(value: Float): Float =
        OPTIONS.firstOrNull { kotlin.math.abs(it - value) < 0.01f } ?: 1f

    fun next(current: Float): Float {
        val index = OPTIONS.indexOf(normalize(current))
        return OPTIONS[(index + 1) % OPTIONS.size]
    }

    fun label(speed: Float): String {
        val normalized = normalize(speed)
        val text = if (normalized == normalized.toInt().toFloat()) normalized.toInt().toString()
        else normalized.toString().trimEnd('0').trimEnd('.')
        return "$text×"
    }
}
