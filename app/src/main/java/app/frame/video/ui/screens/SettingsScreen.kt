package app.frame.video.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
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
    onImport: () -> Unit,
    onDeleteData: () -> Unit
) {
    var urlText by remember(piped.instanceUrl) { mutableStateOf(piped.instanceUrl) }
    var keywordText by remember(mutedKeywords) { mutableStateOf(mutedKeywords) }
    var showConsent by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSection("Appearance", "Frame's look and color behavior", Icons.Default.Settings) {
            SettingSwitch("Dark theme", "Use Frame's ink surfaces and warm ember accent.", darkTheme, onCheckedChange = onToggleTheme)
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
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        SettingsSection("Discovery region", "Choose which country shapes public trending and search results", Icons.Default.Search) {
            val countries = listOf("NP" to "Nepal", "IN" to "India", "BD" to "Bangladesh", "US" to "United States", "GB" to "United Kingdom", "AU" to "Australia", "CA" to "Canada", "JP" to "Japan", "KR" to "South Korea", "DE" to "Germany", "FR" to "France", "BR" to "Brazil", "ID" to "Indonesia", "PH" to "Philippines", "LK" to "Sri Lanka", "PK" to "Pakistan")
            val selectedName = countries.firstOrNull { it.first == contentCountry }?.second ?: contentCountry
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(selectedName) },
                supportingContent = { Text("Used by NewPipe when requesting public discovery results. This stays on your device.") },
                trailingContent = { TextButton(onClick = { showCountryPicker = true }) { Text("Change") } }
            )
        }

        SettingsSection("Playback", "Playback behaviour and SponsorBlock", Icons.Default.PlayArrow) {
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
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        SettingsSection("Viewing", "Optional community title and rating data", Icons.Default.Info) {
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

        SettingsSection("Subscriptions", "Optional background checks for new channel uploads", Icons.Default.VideoLibrary) {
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

        SettingsSection("Feed preferences", "Control recommendations and repeated uploads", Icons.Default.Search) {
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

        SettingsSection("Playback source", "Optional third-party playback", Icons.Default.OpenInNew) {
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

        SettingsSection("Your library", "Your saved activity stays on this device", Icons.Default.VideoLibrary) {
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Import Google Takeout") },
                supportingContent = { Text("Review an archive before anything is saved.") },
                trailingContent = { TextButton(onClick = onImport) { Text("Open") } }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Delete library data") },
                supportingContent = { Text("Remove subscriptions, playlists, history and import reports.") },
                trailingContent = { TextButton(onClick = { showDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) } }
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
    if (showDelete) AlertDialog(
        onDismissRequest = { showDelete = false },
        title = { Text("Delete all library data?") },
        text = { Text("Subscriptions, playlists, watch history, searches and import reports will be removed from this device. This can't be undone.") },
        confirmButton = { Button(onClick = { showDelete = false; onDeleteData() }, shape = CircleShape, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
    )
}

@Composable
private fun SettingsSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(9.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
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
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
