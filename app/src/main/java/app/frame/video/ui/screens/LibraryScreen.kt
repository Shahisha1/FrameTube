package app.frame.video.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.frame.video.data.download.DownloadStore
import app.frame.video.domain.LibraryRepository
import app.frame.video.domain.provider.VideoProvider
import app.frame.video.ui.components.FrameFilterChip
import app.frame.video.ui.viewmodel.LibraryViewModel

private enum class LibrarySection(val label: String) {
    HISTORY("History"), PLAYLISTS("Playlists"), LIKED("Liked"), DOWNLOADS("Downloads"), CHANNELS("Channels")
}

@Composable
fun LibraryScreen(
    vm: LibraryViewModel,
    repository: LibraryRepository,
    metadataProvider: VideoProvider,
    downloads: DownloadStore,
    onOpenVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onPlayDownload: (String) -> Unit,
    onSearch: () -> Unit
) {
    var section by remember { mutableStateOf(LibrarySection.HISTORY) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(9.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("You", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "History, playlists and saved videos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibrarySection.values().forEach { item ->
                FrameFilterChip(
                    label = item.label,
                    selected = section == item,
                    onClick = { section = item }
                )
            }
        }
        Box(Modifier.weight(1f)) {
            when (section) {
                LibrarySection.HISTORY -> HistoryScreen(
                    vm = vm,
                    repository = repository,
                    metadataProvider = metadataProvider,
                    onOpenVideo = onOpenVideo,
                    onSearch = onSearch
                )
                LibrarySection.PLAYLISTS -> PlaylistsScreen(vm, onOpenPlaylist, onSearch)
                LibrarySection.LIKED -> LikedScreen(vm, onOpenVideo, onSearch)
                LibrarySection.DOWNLOADS -> DownloadsScreen(downloads, onPlayDownload)
                LibrarySection.CHANNELS -> ChannelsScreen(vm, onSearch, onOpenChannel)
            }
        }
    }
}
