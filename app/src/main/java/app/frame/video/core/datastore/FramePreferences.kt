package app.frame.video.core.datastore

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.frame.video.domain.PlaybackSpeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.frameDataStore by preferencesDataStore(name = "frame_preferences")

data class PipedConfig(val enabled: Boolean, val instanceUrl: String)

class FramePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val profileNameKey = stringPreferencesKey("profile_name")
    private val profilePhotoKey = stringPreferencesKey("profile_photo_path")
    private val profilePhotoHueKey = intPreferencesKey("profile_photo_hue")
    private val contentCountryKey = stringPreferencesKey("content_country")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val pipedEnabledKey = booleanPreferencesKey("piped_enabled")
    private val pipedUrlKey = stringPreferencesKey("piped_instance_url")
    private val sponsorBlockEnabledKey = booleanPreferencesKey("sponsorblock_enabled")
    private val sponsorBlockCategoriesKey = stringSetPreferencesKey("sponsorblock_categories")
    private val hideShortsKey = booleanPreferencesKey("feed_hide_shorts")
    private val mutedKeywordsKey = stringPreferencesKey("feed_muted_keywords")
    private val maxPerChannelKey = intPreferencesKey("feed_max_per_channel")
    private val accentPaletteKey = stringPreferencesKey("accent_palette")
    private val playbackSpeedKey = floatPreferencesKey("playback_speed")
    private val autoplayEnabledKey = booleanPreferencesKey("autoplay_enabled")
    private val subscriptionNotificationsKey = booleanPreferencesKey("subscription_notifications_enabled")
    private val deArrowEnabledKey = booleanPreferencesKey("dearrow_enabled")
    private val returnDislikeEnabledKey = booleanPreferencesKey("return_dislike_enabled")
    private val personalizationEnabledKey = booleanPreferencesKey("personalization_enabled")
    private val dismissedRecommendationsKey = stringSetPreferencesKey("dismissed_recommendation_ids")

    val darkMode: Flow<Boolean?> = context.frameDataStore.data.map { it[darkModeKey] }
    val themeMode: Flow<String> = context.frameDataStore.data.map {
        it[themeModeKey]?.takeIf { mode -> mode in THEME_MODES }
            ?: when (it[darkModeKey]) {
                true -> "dark"
                false -> "light"
                null -> "auto"
            }
    }
    val profileName: Flow<String> = context.frameDataStore.data.map { it[profileNameKey].orEmpty() }
    val profilePhotoPath: Flow<String> = context.frameDataStore.data.map { it[profilePhotoKey].orEmpty() }
    val profilePhotoHue: Flow<Int?> = context.frameDataStore.data.map { it[profilePhotoHueKey]?.takeIf { hue -> hue in 0..359 } }
    val contentCountry: Flow<String> = context.frameDataStore.data.map { it[contentCountryKey] ?: "NP" }
    val dynamicColor: Flow<Boolean> = context.frameDataStore.data.map { it[dynamicColorKey] ?: false }
    val pipedConfig: Flow<PipedConfig> = context.frameDataStore.data.map {
        PipedConfig(it[pipedEnabledKey] ?: false, it[pipedUrlKey].orEmpty())
    }
    val sponsorBlockEnabled: Flow<Boolean> = context.frameDataStore.data.map { it[sponsorBlockEnabledKey] ?: true }
    val sponsorBlockCategories: Flow<Set<String>> = context.frameDataStore.data.map {
        it[sponsorBlockCategoriesKey] ?: DEFAULT_SPONSORBLOCK_CATEGORIES
    }
    val hideShorts: Flow<Boolean> = context.frameDataStore.data.map { it[hideShortsKey] ?: false }
    val mutedKeywords: Flow<String> = context.frameDataStore.data.map { it[mutedKeywordsKey].orEmpty() }
    val maxPerChannel: Flow<Int> = context.frameDataStore.data.map { (it[maxPerChannelKey] ?: 3).coerceIn(1, 10) }
    val accentPalette: Flow<String> = context.frameDataStore.data.map { it[accentPaletteKey]?.takeIf { value -> value in ACCENT_PALETTES } ?: "red" }
    val playbackSpeed: Flow<Float> = context.frameDataStore.data.map {
        PlaybackSpeed.normalize(it[playbackSpeedKey] ?: 1f)
    }
    val autoplayEnabled: Flow<Boolean> = context.frameDataStore.data.map { it[autoplayEnabledKey] ?: true }
    val subscriptionNotificationsEnabled: Flow<Boolean> = context.frameDataStore.data.map { it[subscriptionNotificationsKey] ?: false }
    val deArrowEnabled: Flow<Boolean> = context.frameDataStore.data.map { it[deArrowEnabledKey] ?: false }
    val returnDislikeEnabled: Flow<Boolean> = context.frameDataStore.data.map { it[returnDislikeEnabledKey] ?: false }
    val personalizationEnabled: Flow<Boolean> = context.frameDataStore.data.map { it[personalizationEnabledKey] ?: false }
    val dismissedRecommendationIds: Flow<Set<String>> = context.frameDataStore.data.map { it[dismissedRecommendationsKey] ?: emptySet() }

    suspend fun setContentCountry(countryCode: String) {
        val normalized = countryCode.uppercase().takeIf { it in CONTENT_COUNTRIES } ?: "NP"
        context.frameDataStore.edit { it[contentCountryKey] = normalized }
    }

    suspend fun setDarkMode(enabled: Boolean?) {
        context.frameDataStore.edit {
            if (enabled == null) {
                it.remove(darkModeKey)
                it[themeModeKey] = "auto"
            } else {
                it[darkModeKey] = enabled
                it[themeModeKey] = if (enabled) "dark" else "light"
            }
        }
    }

    suspend fun setThemeMode(mode: String) {
        val normalized = mode.takeIf { it in THEME_MODES } ?: "auto"
        context.frameDataStore.edit {
            it[themeModeKey] = normalized
            when (normalized) {
                "dark" -> it[darkModeKey] = true
                "light" -> it[darkModeKey] = false
                else -> it.remove(darkModeKey)
            }
        }
    }

    suspend fun setProfile(name: String, photoPath: String, photoHue: Int?) {
        context.frameDataStore.edit {
            it[profileNameKey] = name.trim().take(60)
            if (photoPath.isBlank()) {
                it.remove(profilePhotoKey)
                it.remove(profilePhotoHueKey)
            } else {
                it[profilePhotoKey] = photoPath
                if (photoHue != null) it[profilePhotoHueKey] = photoHue.coerceIn(0, 359)
                else it.remove(profilePhotoHueKey)
            }
        }
    }

    suspend fun removeProfile() {
        context.frameDataStore.edit {
            it.remove(profileNameKey)
            it.remove(profilePhotoKey)
            it.remove(profilePhotoHueKey)
            if (it[accentPaletteKey] == "photo") it[accentPaletteKey] = "red"
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.frameDataStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setPiped(enabled: Boolean, instanceUrl: String) {
        context.frameDataStore.edit {
            it[pipedEnabledKey] = enabled
            it[pipedUrlKey] = instanceUrl
        }
    }

    suspend fun setSponsorBlock(enabled: Boolean, categories: Set<String>) {
        context.frameDataStore.edit {
            it[sponsorBlockEnabledKey] = enabled
            it[sponsorBlockCategoriesKey] = categories.intersect(SPONSORBLOCK_CATEGORIES)
        }
    }

    suspend fun setFeedQuality(hideShorts: Boolean, mutedKeywords: String, maxPerChannel: Int) {
        context.frameDataStore.edit {
            it[hideShortsKey] = hideShorts
            it[mutedKeywordsKey] = mutedKeywords.take(500)
            it[maxPerChannelKey] = maxPerChannel.coerceIn(1, 10)
        }
    }

    suspend fun setAccentPalette(palette: String) {
        context.frameDataStore.edit { it[accentPaletteKey] = palette.takeIf { it in ACCENT_PALETTES } ?: "red" }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.frameDataStore.edit { it[playbackSpeedKey] = PlaybackSpeed.normalize(speed) }
    }

    suspend fun setAutoplayEnabled(enabled: Boolean) {
        context.frameDataStore.edit { it[autoplayEnabledKey] = enabled }
    }

    suspend fun setSubscriptionNotificationsEnabled(enabled: Boolean) {
        context.frameDataStore.edit { it[subscriptionNotificationsKey] = enabled }
    }

    suspend fun setDeArrow(enabled: Boolean) {
        context.frameDataStore.edit { it[deArrowEnabledKey] = enabled }
    }

    suspend fun setReturnDislike(enabled: Boolean) {
        context.frameDataStore.edit { it[returnDislikeEnabledKey] = enabled }
    }

    suspend fun setPersonalizationEnabled(enabled: Boolean) {
        context.frameDataStore.edit { it[personalizationEnabledKey] = enabled }
    }

    suspend fun dismissRecommendation(videoId: String) {
        if (videoId.isBlank()) return
        context.frameDataStore.edit { prefs ->
            val recent = (prefs[dismissedRecommendationsKey] ?: emptySet())
                .filterNot { it == videoId } + videoId
            prefs[dismissedRecommendationsKey] = recent.takeLast(500).toSet()
        }
    }

    suspend fun clearDismissedRecommendations() {
        context.frameDataStore.edit { it.remove(dismissedRecommendationsKey) }
    }

    companion object {
        val CONTENT_COUNTRIES = setOf("NP", "IN", "BD", "US", "GB", "AU", "CA", "JP", "KR", "DE", "FR", "BR", "ID", "PH", "LK", "PK")
        val ACCENT_PALETTES = setOf("red", "blue", "violet", "green", "photo")
        val THEME_MODES = setOf("auto", "light", "dark")
        val SPONSORBLOCK_CATEGORIES = setOf(
            "sponsor", "selfpromo", "interaction", "intro", "outro",
            "preview", "music_offtopic", "filler"
        )
        val DEFAULT_SPONSORBLOCK_CATEGORIES = setOf("sponsor", "selfpromo", "interaction", "intro", "outro")
    }
}
