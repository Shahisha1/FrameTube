package app.frame.video.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import app.frame.video.BuildConfig
import app.frame.video.update.FrameUpdater
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.frame.video.core.datastore.PipedConfig
import app.frame.video.core.provider.piped.PipedApi
import app.frame.video.ui.components.FrameFilterChip

private val sponsorCategories = listOf(
    "sponsor" to "Sponsor", "selfpromo" to "Self-promotion",
    "interaction" to "Interactions", "intro" to "Intros",
    "outro" to "Outros", "preview" to "Previews",
    "music_offtopic" to "Off-topic music", "filler" to "Filler"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeMode: String,
    onSetThemeMode: (String) -> Unit,
    dynamicColor: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit,
    accentPalette: String,
    contentCountry: String,
    onSetContentCountry: (String) -> Unit,
    onSetAccentPalette: (String) -> Unit,
    piped: PipedConfig,
    onSetPiped: (enabled: Boolean, url: String) -> Unit,
    sponsorBlockEnabled: Boolean,
    sponsorBlockCategories: Set<String>,
    onSetSponsorBlock: (Boolean, Set<String>) -> Unit,
    deArrowEnabled: Boolean,
    returnDislikeEnabled: Boolean,
    onSetDeArrow: (Boolean) -> Unit,
    onSetReturnDislike: (Boolean) -> Unit,
    hideShorts: Boolean,
    mutedKeywords: String,
    maxPerChannel: Int,
    onSetFeedQuality: (Boolean, String, Int) -> Unit,
    autoplayEnabled: Boolean,
    onSetAutoplayEnabled: (Boolean) -> Unit,
    subscriptionNotificationsEnabled: Boolean,
    onSetSubscriptionNotificationsEnabled: (Boolean) -> Unit,
    personalizationEnabled: Boolean,
    personalizationTopics: List<String>,
    onSetPersonalizationEnabled: (Boolean) -> Unit,
    onExportPersonalizationData: () -> Unit,
    onClearPersonalizationData: () -> Unit,
    onImport: () -> Unit,
    onDeleteData: () -> Unit
) {
    var urlText by remember(piped.instanceUrl) { mutableStateOf(piped.instanceUrl) }
    var keywordText by remember(mutedKeywords) { mutableStateOf(mutedKeywords) }
    var showConsent by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showPersonalizationDetails by remember { mutableStateOf(false) }
    var showClearPersonalization by remember { mutableStateOf(false) }
    val urlValid = PipedApi.normalizeInstanceUrl(urlText) != null
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSetSubscriptionNotificationsEnabled(true)
    }
    fun updateSubscriptionNotifications(enabled: Boolean) {
        if (!enabled) onSetSubscriptionNotificationsEnabled(false)
        else if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else onSetSubscriptionNotificationsEnabled(true)
    }
    var searchQuery by remember { mutableStateOf("") }
    val updateState by FrameUpdater.state.collectAsState()
    val updateScope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = CircleShape,
            placeholder = { Text("Search settings") },
            leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null) }
        )
        SettingsSection("Appearance", searchQuery) {
            Text("Theme", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FrameFilterChip("System", selected = themeMode == "system", onClick = { onSetThemeMode("system") })
                FrameFilterChip("Light", selected = themeMode == "light", onClick = { onSetThemeMode("light") })
                FrameFilterChip("Dark", selected = themeMode == "dark", onClick = { onSetThemeMode("dark") })
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingSwitch(
                "Dynamic color",
                if (supportsDynamicColor) "Use colors from your device wallpaper." else "Available on Android 12 and newer.",
                dynamicColor, enabled = supportsDynamicColor, onCheckedChange = onToggleDynamicColor
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Accent palette", style = MaterialTheme.typography.titleSmall)
            Text(
                if (dynamicColor && supportsDynamicColor) "Turn off dynamic color to use a Frame palette."
                else "Choose a subtle accent while keeping Frame's layout and identity.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("red" to "Red", "blue" to "Blue", "violet" to "Violet", "green" to "Green").forEach { (key, label) ->
                    FrameFilterChip(
                        label = label,
                        selected = accentPalette == key,
                        onClick = { onSetAccentPalette(key) },
                        enabled = !(dynamicColor && supportsDynamicColor)
                    )
                }
            }
        }

        SettingsSection("Content", searchQuery) {
            val countries = listOf("NP" to "Nepal", "IN" to "India", "BD" to "Bangladesh", "US" to "United States", "GB" to "United Kingdom", "AU" to "Australia", "CA" to "Canada", "JP" to "Japan", "KR" to "South Korea", "DE" to "Germany", "FR" to "France", "BR" to "Brazil", "ID" to "Indonesia", "PH" to "Philippines", "LK" to "Sri Lanka", "PK" to "Pakistan")
            val selectedName = countries.firstOrNull { it.first == contentCountry }?.second ?: contentCountry
            SettingRow(
                "Discovery region", "Shapes trending and search results.",
                selectedName, MaterialTheme.colorScheme.primary
            ) { showCountryPicker = true }
        }

        SettingsSection("Playback", searchQuery) {
            SettingSwitch(
                "Autoplay next video",
                "Continue to the next recommended video when the current one ends.",
                autoplayEnabled,
                onCheckedChange = onSetAutoplayEnabled
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingSwitch(
                "Enable automatic skipping",
                "Frame checks the public SponsorBlock database for selected categories.",
                sponsorBlockEnabled,
                onCheckedChange = { onSetSponsorBlock(it, sponsorBlockCategories) }
            )
            Text("Skip these categories", style = MaterialTheme.typography.titleSmall)
            Text("Changes apply to the next video lookup.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sponsorCategories.forEach { (key, label) ->
                    FrameFilterChip(
                        label = label,
                        selected = key in sponsorBlockCategories,
                        onClick = {
                            val next = sponsorBlockCategories.toMutableSet().apply {
                                if (contains(key)) remove(key) else add(key)
                            }
                            onSetSponsorBlock(sponsorBlockEnabled, next)
                        },
                        enabled = sponsorBlockEnabled
                    )
                }
            }
            Text("When enabled, the SponsorBlock service receives the current video ID and your network IP address. No FrameTube account or library data is sent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Segment timing is community-submitted and may be inaccurate.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SettingsSection("Community data", searchQuery) {
            SettingSwitch(
                "DeArrow titles",
                "Replace clickbait titles with community-submitted ones when available.",
                deArrowEnabled,
                onCheckedChange = onSetDeArrow
            )
            Text("When enabled, FrameTube sends the current video ID to sponsor.ajay.app. No account or library data is sent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingSwitch(
                "Return YouTube Dislike",
                "Show community dislike counts alongside the like button.",
                returnDislikeEnabled,
                onCheckedChange = onSetReturnDislike
            )
            Text("When enabled, FrameTube sends the current video ID to returnyoutubedislikeapi.com. No account or library data is sent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Community data may be missing or inaccurate; playback is never blocked when these services are unavailable.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SettingsSection("Notifications", searchQuery) {
            SettingSwitch(
                "New upload notifications",
                "Check subscribed channels about every 12 hours. The first check quietly saves a baseline; only later uploads trigger alerts.",
                subscriptionNotificationsEnabled,
                onCheckedChange = ::updateSubscriptionNotifications
            )
            Text(
                "Uses public channel feeds through NewPipe. No account login or push service is involved. Android may delay checks to save battery.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsSection("Feed", searchQuery) {
            SettingSwitch(
                "Hide Shorts",
                "Hide channel uploads that are one minute or shorter when duration is available.",
                hideShorts,
                onCheckedChange = { onSetFeedQuality(it, keywordText, maxPerChannel) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Muted words", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = keywordText,
                onValueChange = { keywordText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Words or phrases, comma-separated") },
                supportingText = { Text("Titles containing these terms are hidden from the channel feed.") },
                minLines = 2,
                maxLines = 3
            )
            OutlinedButton(
                onClick = { onSetFeedQuality(hideShorts, keywordText, maxPerChannel) },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = CircleShape
            ) {
                Text("Save feed filters")
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Videos per channel", style = MaterialTheme.typography.titleSmall)
            Text("Limit repeated uploads from one channel in the home feed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 5).forEach { limit ->
                    FrameFilterChip(
                        label = limit.toString(),
                        selected = maxPerChannel == limit,
                        onClick = { onSetFeedQuality(hideShorts, keywordText, limit) }
                    )
                }
            }
        }

        SettingsSection("Personalisation", searchQuery) {
            SettingSwitch(
                "Personalised Home feed",
                "Use your watch history, searches and liked videos to rank a generic video pool. Interests stay on this device.",
                personalizationEnabled,
                onCheckedChange = onSetPersonalizationEnabled
            )
            SettingRow(
                "Inspect local interests",
                "See the topics FrameTube inferred on this device.",
                if (personalizationTopics.isEmpty()) "Empty" else "${personalizationTopics.size} topics",
                MaterialTheme.colorScheme.primary
            ) { showPersonalizationDetails = true }
            OutlinedButton(
                onClick = onExportPersonalizationData,
                enabled = personalizationTopics.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = CircleShape
            ) { Text("Export topics as JSON") }
            OutlinedButton(
                onClick = { showClearPersonalization = true },
                enabled = true,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = CircleShape
            ) { Text("Clear local interests and feedback") }
            Text(
                "Only generic discovery searches are sent to the provider. FrameTube does not upload your watch history, search terms or inferred interests.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsSection("Playback source", searchQuery) {
            Text("Piped", style = MaterialTheme.typography.titleMedium)
            Text("Use a Piped server you choose as an alternate playback source. Off by default.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = urlText, onValueChange = { urlText = it }, singleLine = true,
                label = { Text("Piped API address, https://…") },
                isError = urlText.isNotBlank() && !urlValid,
                supportingText = { if (urlText.isNotBlank() && !urlValid) Text("Enter a valid HTTPS address.") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (piped.enabled) "Enabled" else "Disabled", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = piped.enabled, enabled = piped.enabled || urlValid,
                    onCheckedChange = { want -> if (want) showConsent = true else onSetPiped(false, urlText) }
                )
            }
            if (piped.enabled && urlText != piped.instanceUrl && urlValid) {
                OutlinedButton(onClick = { onSetPiped(true, urlText) }, shape = CircleShape) { Text("Save address") }
            }
        }

        SettingsSection("Your data", searchQuery) {
            SettingRow(
                "Import Google Takeout", "Review an archive before anything is saved.",
                "Open", MaterialTheme.colorScheme.primary, onImport
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingRow(
                "Delete library data", "Subscriptions, playlists, history and import reports.",
                "Delete", MaterialTheme.colorScheme.error
            ) { showDelete = true }
        }

        SettingsSection("About & updates", searchQuery) {
            Text("FrameTube", style = MaterialTheme.typography.titleLarge)
            Text("Installed version · ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
            Text(
                updateState.error ?: updateState.message ?: "Check GitHub for the latest stable release.",
                style = MaterialTheme.typography.bodySmall,
                color = if (updateState.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (updateState.updateAvailable) {
                Text("Version ${updateState.latestVersion} is ready.", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (updateState.downloading) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { updateState.progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Downloading update · ${updateState.progress}%", style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { updateScope.launch { FrameUpdater.checkForUpdates(force = true) } },
                    enabled = !updateState.checking && !updateState.downloading,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) { Text(if (updateState.checking) "Checking…" else "Check for updates") }
                if (updateState.updateAvailable) {
                    Button(
                        onClick = { updateScope.launch { runCatching { FrameUpdater.downloadAndInstall(context) } } },
                        enabled = !updateState.downloading,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape
                    ) { Text(if (updateState.downloading) "Downloading…" else "Download & install") }
                }
            }
            Text(
                "Updates come from GitHub Releases. FrameTube checks the APK package and signing key before opening Android's installer. Android still asks you to confirm installation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("FrameTube · Independent video client", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp))
    }

    if (showCountryPicker) AlertDialog(
        onDismissRequest = { showCountryPicker = false },
        title = { Text("Discovery region") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(
                    "NP" to "Nepal", "IN" to "India", "BD" to "Bangladesh",
                    "US" to "United States", "GB" to "United Kingdom",
                    "AU" to "Australia", "CA" to "Canada", "JP" to "Japan",
                    "KR" to "South Korea", "DE" to "Germany", "FR" to "France",
                    "BR" to "Brazil", "ID" to "Indonesia", "PH" to "Philippines",
                    "LK" to "Sri Lanka", "PK" to "Pakistan"
                ).forEach { (code, name) ->
                    TextButton(
                        onClick = { onSetContentCountry(code); showCountryPicker = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (contentCountry == code) "✓  $name" else name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { showCountryPicker = false }) { Text("Close") }
        }
    )
    if (showConsent) AlertDialog(
        onDismissRequest = { showConsent = false },
        title = { Text("Use Piped playback?") },
        text = { Text("This is an unofficial third-party service and may stop working. The server you choose can see video IDs and your IP address. Frame does not send your account or Takeout files.") },
        confirmButton = { Button(onClick = { showConsent = false; onSetPiped(true, urlText) }) { Text("I understand") } },
        dismissButton = { TextButton(onClick = { showConsent = false }) { Text("Cancel") } }
    )
    if (showPersonalizationDetails) AlertDialog(
        onDismissRequest = { showPersonalizationDetails = false },
        title = { Text("Your local interests") },
        text = {
            Column(
                Modifier.fillMaxWidth().height(280.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "These topic phrases are derived locally from your recent watch history, searches and liked videos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (personalizationTopics.isEmpty()) {
                    Text("No topics have been inferred yet.")
                } else {
                    personalizationTopics.forEach { topic ->
                        Text(topic, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showPersonalizationDetails = false }) { Text("Close") } },
        dismissButton = {
            TextButton(
                onClick = { showPersonalizationDetails = false; onExportPersonalizationData() },
                enabled = personalizationTopics.isNotEmpty()
            ) { Text("Export") }
        }
    )
    if (showClearPersonalization) AlertDialog(
        onDismissRequest = { showClearPersonalization = false },
        title = { Text("Clear local interests?") },
        text = {
            Text("This clears inferred topics and your Not interested feedback, then turns personalisation off. Your watch history, liked videos and search history remain in your library.")
        },
        confirmButton = {
            Button(
                onClick = { showClearPersonalization = false; onClearPersonalizationData() },
                shape = CircleShape
            ) { Text("Clear interests") }
        },
        dismissButton = { TextButton(onClick = { showClearPersonalization = false }) { Text("Cancel") } }
    )
    if (showDelete) AlertDialog(
        onDismissRequest = { showDelete = false },
        title = { Text("Delete all library data?") },
        text = { Text("Subscriptions, playlists, watch history, searches and import reports will be removed from this device. This can't be undone.") },
        confirmButton = { Button(onClick = { showDelete = false; onDeleteData() }, shape = CircleShape, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
    )
}

@Composable
private fun SettingsSection(title: String, searchQuery: String = "", content: @Composable () -> Unit) {
    if (searchQuery.isNotBlank() && !title.contains(searchQuery.trim(), ignoreCase = true)) return
    var manuallyExpanded by remember(title) { mutableStateOf(false) }
    val expanded = manuallyExpanded || searchQuery.isNotBlank()
    val description = when (title) {
        "Appearance" -> "Theme, colors, layout and region"
        "Content" -> "Discovery region and content preferences"
        "Playback" -> "Autoplay and automatic skipping"
        "Community data" -> "Dislikes and community title data"
        "Notifications" -> "New upload alerts"
        "Feed" -> "Shorts, muted words and channel limits"
        "Personalisation" -> "Local recommendations and interests"
        "Playback source" -> "Provider and network settings"
        "Your data" -> "Import, export and library controls"
        "About & updates" -> "App version and GitHub updates"
        else -> "FrameTube preferences"
    }
    val icon = when (title) {
        "Appearance" -> androidx.compose.material.icons.Icons.Default.Palette
        "Content" -> androidx.compose.material.icons.Icons.Default.Public
        "Playback" -> androidx.compose.material.icons.Icons.Default.PlayCircle
        "Community data" -> androidx.compose.material.icons.Icons.Default.Forum
        "Notifications" -> androidx.compose.material.icons.Icons.Default.Notifications
        "Feed" -> androidx.compose.material.icons.Icons.Default.Tune
        "Personalisation" -> androidx.compose.material.icons.Icons.Default.Psychology
        "Playback source" -> androidx.compose.material.icons.Icons.Default.Cloud
        "Your data" -> androidx.compose.material.icons.Icons.Default.Storage
        else -> androidx.compose.material.icons.Icons.Default.Info
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .clickable { manuallyExpanded = !manuallyExpanded }
                .padding(vertical = 5.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                androidx.compose.material3.Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.padding(12.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Icon(
                if (expanded) androidx.compose.material.icons.Icons.Default.ExpandLess else androidx.compose.material.icons.Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 62.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) { content() }
        }
    }
}

/** A tappable row with a value or action on the right. */
@Composable
private fun SettingRow(title: String, detail: String, action: String, actionColor: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(action, style = MaterialTheme.typography.labelLarge, color = actionColor)
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
