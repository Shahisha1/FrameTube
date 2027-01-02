package app.frame.video.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.frame.video.core.datastore.PipedConfig
import app.frame.video.core.provider.piped.PipedApi
import app.frame.video.ui.components.AccentHeader
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.theme.accentHue
import app.frame.video.ui.theme.frameColors

private val sponsorCategories = listOf(
    "sponsor" to "Sponsor", "selfpromo" to "Self-promotion",
    "interaction" to "Interactions", "intro" to "Intros",
    "outro" to "Outros", "preview" to "Previews",
    "music_offtopic" to "Off-topic music", "filler" to "Filler"
)

private val accentOptions = listOf("red" to "Red", "blue" to "Blue", "violet" to "Violet", "green" to "Green")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    themeMode: String,
    onSetThemeMode: (String) -> Unit,
    dynamicColor: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit,
    accentPalette: String,
    profilePhotoPath: String,
    profilePhotoHue: Int?,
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
    val colors = frameColors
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
    val hasPhotoColour = profilePhotoPath.isNotBlank() && profilePhotoHue != null
    val paletteEnabled = !(dynamicColor && supportsDynamicColor)

    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader("Settings", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text("Theme", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("auto" to "Auto", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                        val selected = themeMode == mode
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                                .background(if (selected) colors.accent else colors.card)
                                .clickable(role = Role.Button) { onSetThemeMode(mode) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (selected) Color.White else colors.fg,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("Colour", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val options = accentOptions + if (hasPhotoColour) listOf("photo" to "From photo") else emptyList()
                    options.forEach { (key, label) ->
                        val hue = accentHue(key, profilePhotoHue)
                        val selected = accentPalette == key
                        Row(
                            Modifier.height(44.dp).clip(RoundedCornerShape(22.dp))
                                .background(colors.card)
                                .border(2.dp, if (selected) colors.accentText else Color.Transparent, RoundedCornerShape(22.dp))
                                .clickable(enabled = paletteEnabled, role = Role.Button) { onSetAccentPalette(key) }
                                .padding(start = 10.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape)
                                    .background(Color.hsl(hue.toFloat(), 0.68f, 0.42f))
                            )
                            Text(label, color = colors.fg, fontSize = 14.sp)
                        }
                    }
                }
                if (!paletteEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Turn off dynamic colour below to use a Frame palette.",
                        color = colors.dim,
                        fontSize = 12.sp
                    )
                }
                if (profilePhotoPath.isBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Add a profile photo to get a colour from it.", color = colors.dim, fontSize = 13.sp)
                } else if (profilePhotoHue == null) {
                    Spacer(Modifier.height(12.dp))
                    Text("This photo has no clear colour to use.", color = colors.dim, fontSize = 13.sp)
                }
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp))
                        .background(colors.card).clickable(role = Role.Button) { onSetAutoplayEnabled(!autoplayEnabled) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Autoplay next video", color = colors.fg, fontSize = 14.sp)
                    Text(
                        if (autoplayEnabled) "On" else "Off",
                        color = colors.accentText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            SettingsCard("Appearance") {
                SettingSwitch(
                    "Dynamic colour",
                    if (supportsDynamicColor) "Use colours from your device wallpaper." else "Available on Android 12 and newer.",
                    dynamicColor,
                    enabled = supportsDynamicColor,
                    onCheckedChange = onToggleDynamicColor
                )
            }

            SettingsCard("Content") {
                val countries = listOf("NP" to "Nepal", "IN" to "India", "BD" to "Bangladesh", "US" to "United States", "GB" to "United Kingdom", "AU" to "Australia", "CA" to "Canada", "JP" to "Japan", "KR" to "South Korea", "DE" to "Germany", "FR" to "France", "BR" to "Brazil", "ID" to "Indonesia", "PH" to "Philippines", "LK" to "Sri Lanka", "PK" to "Pakistan")
                val selectedName = countries.firstOrNull { it.first == contentCountry }?.second ?: contentCountry
                SettingRow(
                    "Discovery region", "Shapes trending and search results.",
                    selectedName, colors.accentText
                ) { showCountryPicker = true }
            }

            SettingsCard("Playback") {
                SettingSwitch(
                    "Automatic skipping",
                    "Frame checks the public SponsorBlock database for selected categories.",
                    sponsorBlockEnabled,
                    onCheckedChange = { onSetSponsorBlock(it, sponsorBlockCategories) }
                )
                HorizontalDivider(color = colors.line)
                Text("Skip these categories", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Changes apply to the next video lookup.", color = colors.dim, fontSize = 12.sp)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Text("When enabled, the SponsorBlock service receives the current video ID and your network IP address. No FrameTube account or library data is sent.", color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
                Text("Segment timing is community-submitted and may be inaccurate.", color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
            }

            SettingsCard("Community data") {
                SettingSwitch(
                    "DeArrow titles",
                    "Replace clickbait titles with community-submitted ones when available.",
                    deArrowEnabled,
                    onCheckedChange = onSetDeArrow
                )
                Text("When enabled, FrameTube sends the current video ID to sponsor.ajay.app. No account or library data is sent.", color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
                HorizontalDivider(color = colors.line)
                SettingSwitch(
                    "Return YouTube Dislike",
                    "Show community dislike counts alongside the like button.",
                    returnDislikeEnabled,
                    onCheckedChange = onSetReturnDislike
                )
                Text("When enabled, FrameTube sends the current video ID to returnyoutubedislikeapi.com. No account or library data is sent.", color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
                Text("Community data may be missing or inaccurate; playback is never blocked when these services are unavailable.", color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
            }

            SettingsCard("Notifications") {
                SettingSwitch(
                    "New upload notifications",
                    "Check subscribed channels about every 12 hours. The first check quietly saves a baseline; only later uploads trigger alerts.",
                    subscriptionNotificationsEnabled,
                    onCheckedChange = ::updateSubscriptionNotifications
                )
                Text(
                    "Uses public channel feeds through NewPipe. No account login or push service is involved. Android may delay checks to save battery.",
                    color = colors.dim,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            SettingsCard("Feed") {
                SettingSwitch(
                    "Hide Shorts",
                    "Hide channel uploads that are one minute or shorter when duration is available.",
                    hideShorts,
                    onCheckedChange = { onSetFeedQuality(it, keywordText, maxPerChannel) }
                )
                HorizontalDivider(color = colors.line)
                Text("Muted words", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = keywordText,
                    onValueChange = { keywordText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Words or phrases, comma-separated") },
                    supportingText = { Text("Titles containing these terms are hidden from the channel feed.") },
                    minLines = 2,
                    maxLines = 3
                )
                FrameFilterChip(label = "Save feed filters", selected = false, onClick = { onSetFeedQuality(hideShorts, keywordText, maxPerChannel) })
                HorizontalDivider(color = colors.line)
                Text("Videos per channel", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Limit repeated uploads from one channel in the home feed.", color = colors.dim, fontSize = 12.sp)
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

            SettingsCard("Playback source") {
                Text("Piped", color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Use a Piped server you choose as an alternate playback source. Off by default.", color = colors.dim, fontSize = 13.sp)
                OutlinedTextField(
                    value = urlText, onValueChange = { urlText = it }, singleLine = true,
                    label = { Text("Piped API address, https://…") },
                    isError = urlText.isNotBlank() && !urlValid,
                    supportingText = { if (urlText.isNotBlank() && !urlValid) Text("Enter a valid HTTPS address.") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (piped.enabled) "Enabled" else "Disabled", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = piped.enabled, enabled = piped.enabled || urlValid,
                        onCheckedChange = { want -> if (want) showConsent = true else onSetPiped(false, urlText) }
                    )
                }
                if (piped.enabled && urlText != piped.instanceUrl && urlValid) {
                    FrameFilterChip(label = "Save address", selected = false, onClick = { onSetPiped(true, urlText) })
                }
            }

            SettingsCard("Your data") {
                SettingRow(
                    "Import Google Takeout", "Review an archive before anything is saved.",
                    "Open", colors.accentText, onImport
                )
                HorizontalDivider(color = colors.line)
                SettingRow(
                    "Delete library data", "Subscriptions, playlists, history and import reports.",
                    "Delete", MaterialTheme.colorScheme.error
                ) { showDelete = true }
            }
            Text(
                "FrameTube · Independent video client",
                color = colors.dim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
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
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val colors = frameColors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            color = colors.fg,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp)
        )
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.card).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) { content() }
    }
}

@Composable
private fun SettingRow(title: String, detail: String, action: String, actionColor: Color, onClick: () -> Unit) {
    val colors = frameColors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = colors.fg, fontSize = 14.sp)
            Text(detail, color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Text(action, color = actionColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
    val colors = frameColors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = colors.fg, fontSize = 14.sp)
            Text(detail, color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
