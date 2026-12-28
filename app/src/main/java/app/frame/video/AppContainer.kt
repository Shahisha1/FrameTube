package app.frame.video

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import app.frame.video.core.datastore.FramePreferences
import app.frame.video.core.provider.FallbackPlaybackProvider
import app.frame.video.core.provider.ProviderManager
import app.frame.video.core.player.PlaybackSession
import androidx.media3.common.util.UnstableApi
import app.frame.video.core.provider.newpipe.NewPipePlaybackProvider
import app.frame.video.core.provider.piped.PipedApi
import app.frame.video.core.provider.piped.PipedPlaybackProvider
import app.frame.video.data.dearrow.DeArrowClient
import app.frame.video.data.dislike.ReturnYouTubeDislikeClient
import app.frame.video.data.download.DownloadStore
import app.frame.video.data.importer.TakeoutImporter
import app.frame.video.data.local.FrameDatabaseProvider
import app.frame.video.data.remote.newpipe.NewPipeChannelProvider
import app.frame.video.data.remote.newpipe.NewPipeCommentProvider
import app.frame.video.data.remote.newpipe.NewPipeVideoProvider
import app.frame.video.domain.provider.CommentProvider
import app.frame.video.data.repository.RemoteCommunityMetadataRepository
import app.frame.video.data.repository.RoomLibraryRepository
import app.frame.video.data.worker.MetadataEnrichmentScheduler
import app.frame.video.domain.CommunityMetadataRepository
import app.frame.video.domain.LibraryRepository
import kotlinx.coroutines.flow.first

/** Manual dependency container. Everything is lazy so cold start stays fast. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val contentResolver: ContentResolver get() = appContext.contentResolver
    val database by lazy { FrameDatabaseProvider.get(appContext) }
    val preferences by lazy { FramePreferences(appContext) }
    val downloads by lazy { DownloadStore(appContext) }
    private val deArrow: DeArrowClient by lazy { DeArrowClient() }
    private val returnDislike: ReturnYouTubeDislikeClient by lazy { ReturnYouTubeDislikeClient() }
    val communityMetadata: CommunityMetadataRepository by lazy {
        RemoteCommunityMetadataRepository(deArrow, returnDislike)
    }
    val library: LibraryRepository by lazy { RoomLibraryRepository(database.libraryDao()) }
    val importer by lazy { TakeoutImporter(database) }
    val channelProvider by lazy { NewPipeChannelProvider() }
    val commentProvider: CommentProvider by lazy { NewPipeCommentProvider() }
    val metadataEnrichmentScheduler by lazy { MetadataEnrichmentScheduler(appContext) }
    val providerManager by lazy {
        ProviderManager(
            metadataProviders = listOf(NewPipeVideoProvider()),
            playbackProviders = listOf(
                FallbackPlaybackProvider(
                    listOf(
                        NewPipePlaybackProvider(),
                        PipedPlaybackProvider(PipedApi()) { preferences.pipedConfig.first() }
                    )
                )
            )
        )
    }
    @OptIn(UnstableApi::class)
    val playbackSession by lazy { PlaybackSession(appContext, providerManager) }
}

class FrameApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
