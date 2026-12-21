package app.frame.video.domain

data class Chapter(val startSeconds: Long, val title: String)

private val CHAPTER_LINE = Regex("""^(?:(\d+):)?(\d{1,2}):(\d{2})\s+(.+)$""")
private val LEADING_MARKERS = Regex("""^[\s\-–—•*]+""")

/**
 * Extracts chapter timestamps from a video description. A description only
 * yields chapters when it has at least three strictly increasing entries,
 * starts at 0:00 and (when duration is known) stays within the video.
 */
fun parseChapters(description: String?, durationSeconds: Long?): List<Chapter> {
    if (description.isNullOrBlank()) return emptyList()
    val parsed = description.lineSequence()
        .map { it.trim().replaceFirst(LEADING_MARKERS, "") }
        .mapNotNull { line ->
            val match = CHAPTER_LINE.matchEntire(line) ?: return@mapNotNull null
            val hours = match.groupValues[1].takeIf { it.isNotEmpty() }?.toLongOrNull() ?: 0L
            val minutes = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
            val seconds = match.groupValues[3].toLongOrNull() ?: return@mapNotNull null
            if (minutes >= 60 || seconds >= 60) return@mapNotNull null
            val title = match.groupValues[4].trim()
            if (title.isEmpty()) return@mapNotNull null
            Chapter(hours * 3_600 + minutes * 60 + seconds, title)
        }
        .toList()
    if (parsed.size < 3) return emptyList()
    if (parsed.first().startSeconds != 0L) return emptyList()
    if (!parsed.zipWithNext().all { (first, second) -> second.startSeconds > first.startSeconds }) return emptyList()
    val withinDuration = if (durationSeconds != null && durationSeconds > 0L) {
        parsed.filter { it.startSeconds < durationSeconds }
    } else {
        parsed
    }
    return if (withinDuration.size >= 3) withinDuration else emptyList()
}
