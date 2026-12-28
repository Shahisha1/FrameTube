package app.frame.video.domain

import app.frame.video.domain.provider.VideoMetadataResult
import java.util.Locale
import kotlin.math.pow

/** Local, recency-weighted discovery signals. No profile data leaves the device. */
object HomeRecommendationEngine {
    private val ignoredWords = setOf("a","an","and","are","as","at","be","been","but","by","for","from","how","i","in","into","is","it","its","my","of","on","or","our","the","their","this","to","was","we","what","when","with","you","your","me","vs","video","videos","watch","watching","official","full","episode","part","shorts","short","new","best","top","trailer","review","reaction","explained")
    private val shortTerms = setOf("pc","ai","vr","tv","ui","ux","os","gpu","cpu","rpg","fps","api","sql","mac","ios")
    private val numeric = Regex("^[0-9]+$")
    // Only generic requests build the remote candidate pool. User-specific interests
    // are derived and applied locally by rank().
    private val fallback = listOf("popular videos", "trending videos")
    private val moreFallback = listOf(
        "movies", "music videos", "gaming videos", "latest news", "sports highlights",
        "educational videos", "podcasts", "comedy clips", "technology videos",
        "cooking recipes", "travel videos", "science videos"
    )

    fun candidateQueries(): List<String> = fallback

    /** Generic queries used to keep the Home feed loading after the first page. */
    fun moreCandidateQueries(): List<String> = moreFallback

    fun buildQueries(
        recentTitles: List<String>,
        recentSearches: List<String> = emptyList(),
        maxPersonalizedQueries: Int = 3,
        likedTitles: List<String> = emptyList()
    ): List<String> {
        val searchScores = linkedMapOf<String, Double>()
        val titleScores = linkedMapOf<String, Double>()
        val likedScores = linkedMapOf<String, Double>()
        fun add(target: MutableMap<String, Double>, text: String, weight: Double) {
            val words = tokenize(text).take(12)
            if (words.size == 1) target[words[0]] = (target[words[0]] ?: 0.0) + weight
            for (size in 2..3) {
                if (words.size < size) continue
                for (start in 0..words.size - size) {
                    val phrase = words.subList(start, start + size).joinToString(" ")
                    target[phrase] = (target[phrase] ?: 0.0) + weight * if (size == 3) 1.15 else 1.0
                }
            }
        }
        recentSearches.take(12).forEachIndexed { i, q -> add(searchScores, q, 2.8 * decay(i)) }
        recentTitles.take(12).forEachIndexed { i, title -> add(titleScores, title, decay(i)) }
        likedTitles.take(12).forEachIndexed { i, title -> add(likedScores, title, 1.8 * decay(i)) }
        val scores = linkedMapOf<String, Double>()
        (searchScores.keys + titleScores.keys + likedScores.keys).forEach { key ->
            scores[key] = (searchScores[key] ?: 0.0) +
                (titleScores[key] ?: 0.0) + (likedScores[key] ?: 0.0)
        }
        // Ties keep insertion order: newer items first, and the start of a title before its tail.
        val comparator = compareByDescending<Map.Entry<String, Double>> { it.value }
        val ranked = scores.entries.sortedWith(comparator).map { it.key }
        val limit = maxPersonalizedQueries.coerceIn(0, 6)
        if (limit == 0) return fallback.toList()
        val selected = mutableListOf<String>()
        // Keep both recent searches and recent watch titles represented when both exist.
        if (limit >= 2) {
            val topSearch = searchScores.entries.sortedWith(comparator).firstOrNull()?.key
            val topTitle = titleScores.entries.sortedWith(comparator).map { it.key }
                .firstOrNull { topSearch == null || !sharesWord(topSearch, it) }
            if (topSearch != null && topTitle != null && topSearch != topTitle) {
                selected += topSearch
                selected += topTitle
            }
        }
        // Each topic chip must add something: skip phrases that repeat a word already covered.
        ranked.forEach { candidate ->
            if (selected.size < limit && selected.none { sharesWord(it, candidate) }) selected += candidate
        }
        return (selected + fallback).distinct()
    }

    fun rank(
        candidates: List<VideoMetadataResult>,
        recentTitles: List<String>,
        recentSearches: List<String>,
        limit: Int = 36,
        maxPerChannel: Int = 3,
        likedTitles: List<String> = emptyList()
    ): List<VideoMetadataResult> {
        if (limit <= 0 || candidates.isEmpty()) return emptyList()
        val weights = mutableMapOf<String, Double>()
        recentSearches.take(12).forEachIndexed { i, q -> tokenize(q).forEach { weights[it] = (weights[it] ?: 0.0) + 3.0 * decay(i) } }
        recentTitles.take(12).forEachIndexed { i, title -> tokenize(title).forEach { weights[it] = (weights[it] ?: 0.0) + 1.1 * decay(i) } }
        likedTitles.take(12).forEachIndexed { i, title -> tokenize(title).forEach { weights[it] = (weights[it] ?: 0.0) + 2.0 * decay(i) } }
        val ranked = candidates.mapIndexed { index, video ->
            val words = tokenize(video.title.orEmpty())
            val score = words.sumOf { weights[it] ?: 0.0 } / (1.0 + (words.size.coerceAtLeast(1) - 1) * 0.08)
            Triple(video, score, index)
        }.sortedWith(compareByDescending<Triple<VideoMetadataResult, Double, Int>> { it.second }.thenBy { it.third })
        val counts = mutableMapOf<String, Int>()
        val preferred = mutableListOf<VideoMetadataResult>()
        val deferred = mutableListOf<VideoMetadataResult>()
        ranked.forEach { (video, _, _) ->
            val channel = video.channelName?.trim()?.lowercase(Locale.ROOT).orEmpty().ifBlank { video.videoId }
            if ((counts[channel] ?: 0) >= maxPerChannel.coerceIn(1, 10)) deferred += video
            else { counts[channel] = (counts[channel] ?: 0) + 1; preferred += video }
        }
        return (preferred + deferred).take(limit)
    }

    fun excludeDismissed(
        candidates: List<VideoMetadataResult>,
        dismissedIds: Set<String>
    ): List<VideoMetadataResult> = candidates.filterNot { it.videoId in dismissedIds }

    fun appendUniqueVideos(
        existing: List<VideoMetadataResult>,
        incoming: List<VideoMetadataResult>
    ): List<VideoMetadataResult> =
        (existing + incoming).asSequence()
            .filter { it.videoId.isNotBlank() }
            .distinctBy { it.videoId }
            .toList()

    fun interleave(batches: List<List<VideoMetadataResult>>, limit: Int = 36): List<VideoMetadataResult> {
        if (limit <= 0) return emptyList()
        val result = ArrayList<VideoMetadataResult>(limit)
        val seen = HashSet<String>()
        val maxSize = batches.maxOfOrNull { it.size } ?: 0
        for (index in 0 until maxSize) for (batch in batches) {
            val candidate = batch.getOrNull(index) ?: continue
            if (seen.add(candidate.videoId)) result += candidate
            if (result.size == limit) return result
        }
        return result
    }

    private fun sharesWord(a: String, b: String): Boolean = a.split(' ').any { it in b.split(' ') }

    private fun decay(index: Int): Double = 0.86.pow(index)
    private fun tokenize(text: String): List<String> = text.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() && (it.length > 2 || it in shortTerms) && it !in ignoredWords && !numeric.matches(it) }
}
