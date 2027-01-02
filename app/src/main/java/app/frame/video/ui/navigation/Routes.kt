package app.frame.video.ui.navigation

import android.net.Uri

object Routes {
    const val HOME = "home"
    const val SHORTS = "shorts"
    const val LIBRARY = "library"
    const val SUBSCRIPTIONS = "subscriptions"
    const val PLAYLISTS = "playlists"
    const val CHANNELS = "channels"
    const val HISTORY = "history"
    const val LIKED = "liked"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val IMPORT = "import"
    const val DOWNLOADS = "downloads"
    const val DETAILS = "details/{videoId}"
    const val PLAYER = "player/{videoId}"
    const val LOCAL_PLAYER = "local-player/{downloadId}"
    const val PLAYLIST = "playlist/{playlistId}"
    const val CHANNEL = "channel/{channelId}"
    const val PROFILE = "profile"
    fun details(videoId: String) = "details/${Uri.encode(videoId)}"
    fun player(videoId: String) = "player/${Uri.encode(videoId)}"
    fun localPlayer(videoId: String) = "local-player/${Uri.encode(videoId)}"
    fun playlist(id: String) = "playlist/${Uri.encode(id)}"
    fun channel(id: String) = "channel/${Uri.encode(id)}"
}
