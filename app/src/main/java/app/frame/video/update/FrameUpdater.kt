package app.frame.video.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import app.frame.video.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val progress: Int = 0,
    val latestVersion: String? = null,
    val apkUrl: String? = null,
    val message: String? = null,
    val error: String? = null
) {
    val updateAvailable: Boolean
        get() = latestVersion != null && compareVersions(latestVersion, BuildConfig.VERSION_NAME) > 0
}

object FrameUpdater {
    private const val RELEASE_API = "https://api.github.com/repos/Shahisha1/FrameTube/releases/latest"
    private const val CONNECT_TIMEOUT = 15_000
    private const val READ_TIMEOUT = 30_000
    private val mutableState = MutableStateFlow(AppUpdateState())
    val state: StateFlow<AppUpdateState> = mutableState.asStateFlow()

    suspend fun checkForUpdates(force: Boolean = false) = withContext(Dispatchers.IO) {
        val previous = mutableState.value
        if (previous.checking || (!force && previous.latestVersion != null)) return@withContext
        mutableState.value = previous.copy(checking = true, error = null, message = null)
        try {
            val json = requestJson(RELEASE_API)
            if (json.optBoolean("draft") || json.optBoolean("prerelease")) {
                mutableState.value = AppUpdateState(message = "No stable update found.")
                return@withContext
            }
            val tag = json.optString("tag_name").removePrefix("v")
            require(tag.matches(Regex("""\d+\.\d+\.\d+"""))) { "GitHub release has an invalid version tag." }
            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            if (assets != null) for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                when (asset.optString("name")) {
                    "FrameTube-v$tag.apk" -> apkUrl = asset.optString("browser_download_url")
                }
            }
            require(!apkUrl.isNullOrBlank()) { "This release has no compatible FrameTube APK." }
            mutableState.value = AppUpdateState(
                latestVersion = tag,
                apkUrl = apkUrl,
                message = if (compareVersions(tag, BuildConfig.VERSION_NAME) > 0) "Update available" else "You're up to date."
            )
        } catch (error: Exception) {
            mutableState.value = previous.copy(checking = false, error = error.message ?: "Could not check for updates.")
        } finally {
            if (mutableState.value.checking) mutableState.value = mutableState.value.copy(checking = false)
        }
    }

    suspend fun downloadAndInstall(context: Context) = withContext(Dispatchers.IO) {
        val current = mutableState.value
        val url = current.apkUrl ?: throw IllegalStateException("Check for updates first.")
        val releaseUrl = URL(url)
        require(releaseUrl.protocol == "https" && releaseUrl.host == "github.com" && releaseUrl.path.startsWith("/Shahisha1/FrameTube/releases/download/")) {
            "GitHub returned an unexpected APK download address."
        }
        mutableState.value = current.copy(downloading = true, progress = 0, error = null)
        try {
            val destination = File(context.cacheDir, "updates/FrameTube-update.apk")
            destination.parentFile?.mkdirs()
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT
                readTimeout = READ_TIMEOUT
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.android.package-archive")
            }
            try {
                connection.connect()
                check(connection.responseCode in 200..299) { "Download failed (HTTP ${connection.responseCode})." }
                check(connection.url.host in setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")) { "APK download redirected to an unexpected host." }
                val total = connection.contentLengthLong
                check(total <= 250L * 1024L * 1024L || total < 0L) { "APK is larger than the allowed download size." }
                connection.inputStream.use { input ->
                    destination.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            copied += count
                            check(copied <= 250L * 1024L * 1024L) { "APK is larger than the allowed download size." }
                            mutableState.value = mutableState.value.copy(
                                progress = if (total > 0) ((copied * 100) / total).toInt().coerceIn(0, 100) else 0
                            )
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            check(destination.length() > 0L) { "Downloaded APK is empty." }
            verifyPackage(context, destination)
            val installerOpened = withContext(Dispatchers.Main) {
                if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                    val settings = Intent(
                        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(settings)
                    mutableState.value = mutableState.value.copy(
                        downloading = false,
                        message = "Allow installs from FrameTube, then tap Download & install again."
                    )
                    false
                } else {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.updateprovider", destination)
                    val install = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                        data = uri
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(install)
                    true
                }
            }
            if (!installerOpened) return@withContext
            mutableState.value = mutableState.value.copy(downloading = false, progress = 100, message = "APK verified. Confirm installation in Android.")
        } catch (error: Exception) {
            mutableState.value = mutableState.value.copy(downloading = false, error = error.message ?: "Update failed.")
            throw error
        }
    }

    private fun verifyPackage(context: Context, apk: File) {
        val signingFlag = if (Build.VERSION.SDK_INT >= 28) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val installed = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(signingFlag.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, signingFlag)
        }
        @Suppress("DEPRECATION")
        val candidate = context.packageManager.getPackageArchiveInfo(apk.absolutePath, signingFlag)
            ?: error("Downloaded file is not a valid APK.")
        require(candidate.packageName == context.packageName) { "APK belongs to a different app." }

        @Suppress("DEPRECATION")
        val installedSigners = if (Build.VERSION.SDK_INT >= 28) {
            installed.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
        } else {
            installed.signatures?.map { it.toCharsString() }?.toSet().orEmpty()
        }
        @Suppress("DEPRECATION")
        val candidateSigners = if (Build.VERSION.SDK_INT >= 28) {
            candidate.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
        } else {
            candidate.signatures?.map { it.toCharsString() }?.toSet().orEmpty()
        }
        require(installedSigners.isNotEmpty() && installedSigners == candidateSigners) {
            "APK signing key does not match this installation. Update blocked."
        }
        val installedVersion = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        val candidateVersion = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
        require(candidateVersion > installedVersion) { "Downloaded APK is not newer than the installed version." }
    }

    private fun requestJson(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT
            readTimeout = READ_TIMEOUT
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "FrameTube-Updater")
        }
        try {
            check(connection.responseCode in 200..299) { "GitHub check failed (HTTP ${connection.responseCode})." }
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}

private fun compareVersions(left: String, right: String): Int {
    val a = left.split('.').map { it.toIntOrNull() ?: 0 }
    val b = right.split('.').map { it.toIntOrNull() ?: 0 }
    for (index in 0..2) {
        val difference = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
        if (difference != 0) return difference
    }
    return 0
}
