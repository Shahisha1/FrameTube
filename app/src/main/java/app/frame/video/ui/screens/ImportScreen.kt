package app.frame.video.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.frame.video.data.importer.TakeoutImportResult
import app.frame.video.ui.components.AccentHeader
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.components.FrameCard
import app.frame.video.ui.theme.frameColors
import app.frame.video.ui.viewmodel.ImportUiState
import app.frame.video.ui.viewmodel.ImportViewModel

@Composable
fun ImportScreen(vm: ImportViewModel, onOpenLibrary: () -> Unit, onBack: () -> Unit) {
    val colors = frameColors
    val state by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.onPicked(uri, uri.lastPathSegment ?: "Takeout.zip")
    }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        AccentHeader("Import Takeout", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (val s = state) {
                ImportUiState.Idle -> {
                    Text(
                        "Choose the Takeout ZIP. Frame reads it on this device, shows what it found, and only saves after you confirm.",
                        color = colors.dim,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    FrameCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Importing the same archive again", color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "No duplicates. Playlists are replaced by the new export. Subscriptions, history and videos are only added to; items you removed in YouTube stay until you delete library data in Settings.",
                                color = colors.dim,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    FrameButton(
                        text = "Choose Takeout ZIP",
                        onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is ImportUiState.Reading -> {
                    Text("Reading ${s.sourceName}…", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = colors.accent)
                    FrameButton(text = "Cancel", onClick = vm::cancel, container = colors.card, contentColor = colors.fg)
                }
                is ImportUiState.Preview -> {
                    Text("Found in ${s.sourceName}", color = colors.fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    ResultCounts(s.parsed.result)
                    if (s.parsed.result.filesFound.isNotEmpty()) {
                        Text("Files used", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        s.parsed.result.filesFound.forEach { Text(it, color = colors.dim, fontSize = 12.sp) }
                    }
                    Issues(s.parsed.result)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FrameButton(text = "Import", onClick = vm::confirm)
                        FrameButton(text = "Cancel", onClick = vm::cancel, container = colors.card, contentColor = colors.fg)
                    }
                }
                ImportUiState.Saving -> {
                    Text("Saving to your library…", color = colors.fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = colors.accent)
                    Text("This step is all or nothing, so it can't be half done.", color = colors.dim, fontSize = 12.sp)
                }
                is ImportUiState.Done -> {
                    Text("Import finished", color = colors.fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    ResultCounts(s.result)
                    Issues(s.result)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FrameButton(text = "Open library", onClick = { vm.reset(); onOpenLibrary() })
                        FrameButton(text = "Import another", onClick = vm::reset, container = colors.card, contentColor = colors.fg)
                    }
                }
                is ImportUiState.Failed -> {
                    FrameCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Import problem", color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(s.message, color = colors.dim, fontSize = 13.sp, lineHeight = 18.sp)
                            FrameButton(text = "Try again", onClick = vm::reset)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCounts(r: TakeoutImportResult) {
    val colors = frameColors
    FrameCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CountRow("Subscriptions", r.subscriptions)
            CountRow("Playlists", r.playlists)
            CountRow("Playlist entries", r.playlistEntries)
            CountRow("Watched records", r.watchedVideos)
            CountRow("Searches", r.searches)
            Text(
                "Liked videos: not imported (no verified source file)",
                color = colors.dim,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CountRow(label: String, value: Int) {
    val colors = frameColors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = colors.fg, fontSize = 14.sp)
        Text(value.toString(), color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Issues(r: TakeoutImportResult) {
    if (r.issues.isEmpty()) return
    val colors = frameColors
    Text("Warnings (${r.issues.size})", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    r.issues.take(10).forEach { Text("• $it", color = colors.dim, fontSize = 12.sp, lineHeight = 17.sp) }
}
