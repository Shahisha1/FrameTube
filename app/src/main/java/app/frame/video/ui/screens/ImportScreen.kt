package app.frame.video.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.data.importer.TakeoutImportResult
import app.frame.video.ui.viewmodel.ImportUiState
import app.frame.video.ui.viewmodel.ImportViewModel

@Composable
fun ImportScreen(vm: ImportViewModel, onOpenLibrary: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.onPicked(uri, uri.lastPathSegment ?: "Takeout.zip")
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("YOUR DATA", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Import Google Takeout", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        when (val s = state) {
            ImportUiState.Idle -> {
                Text(
                    "Choose the Takeout ZIP. Frame reads it on this device, shows what it found, and only saves after you confirm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Importing the same archive again", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "No duplicates. Playlists are replaced by the new export. Subscriptions, history and videos are only added to; items you removed in YouTube stay until you delete library data in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = CircleShape
                ) { Text("Choose Takeout ZIP") }
            }
            is ImportUiState.Reading -> {
                Text("Reading ${s.sourceName}…", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                OutlinedButton(onClick = vm::cancel, shape = CircleShape) { Text("Cancel") }
            }
            is ImportUiState.Preview -> {
                Text("Found in ${s.sourceName}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                ResultCounts(s.parsed.result)
                if (s.parsed.result.filesFound.isNotEmpty()) {
                    Text("Files used", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    s.parsed.result.filesFound.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Issues(s.parsed.result)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = vm::confirm, shape = CircleShape) { Text("Import") }
                    OutlinedButton(onClick = vm::cancel, shape = CircleShape) { Text("Cancel") }
                }
            }
            ImportUiState.Saving -> {
                Text("Saving to your library…", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                Text("This step is all or nothing, so it can't be half done.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is ImportUiState.Done -> {
                Text("Import finished", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                ResultCounts(s.result)
                Issues(s.result)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { vm.reset(); onOpenLibrary() }, shape = CircleShape) { Text("Open library") }
                    OutlinedButton(onClick = vm::reset, shape = CircleShape) { Text("Import another") }
                }
            }
            is ImportUiState.Failed -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Import problem", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(s.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        OutlinedButton(onClick = vm::reset, shape = CircleShape) { Text("Try again") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCounts(r: TakeoutImportResult) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CountRow("Subscriptions", r.subscriptions)
            CountRow("Playlists", r.playlists)
            CountRow("Playlist entries", r.playlistEntries)
            CountRow("Watched records", r.watchedVideos)
            CountRow("Searches", r.searches)
            Text(
                "Liked videos: not imported (no verified source file)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CountRow(label: String, value: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Issues(r: TakeoutImportResult) {
    if (r.issues.isEmpty()) return
    Text("Warnings (${r.issues.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    r.issues.take(10).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}
