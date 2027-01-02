package app.frame.video

import android.Manifest
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.frame.video.ui.FrameApp
import app.frame.video.update.FrameUpdater
import app.frame.video.ui.theme.FrameTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pipActive by mutableStateOf(false)
    private var pipEligible = false
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun enterPip() {
        if (pipActive) return
        try {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        } catch (_: IllegalStateException) {
            // PiP can be unavailable for some window modes; normal playback continues.
        } catch (_: UnsupportedOperationException) {
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipActive = isInPictureInPictureMode
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipEligible) enterPip()
    }

    private fun requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences("frame_ui_state", MODE_PRIVATE)
        if (prefs.getBoolean("asked_notifications", false)) return
        prefs.edit().putBoolean("asked_notifications", true).apply()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        requestNotificationPermissionOnce()
        val container = (application as FrameApplication).container
        lifecycleScope.launch { FrameUpdater.checkForUpdates() }
        setContent {
            val themeMode by container.preferences.themeMode.collectAsStateWithLifecycle(initialValue = "auto")
            val dynamicColor by container.preferences.dynamicColor.collectAsStateWithLifecycle(initialValue = false)
            val accentPalette by container.preferences.accentPalette.collectAsStateWithLifecycle(initialValue = "red")
            val photoHue by container.preferences.profilePhotoHue.collectAsStateWithLifecycle(initialValue = null)
            val systemDark = isSystemInDarkTheme()
            val dark = themeMode == "dark" || (themeMode == "auto" && systemDark)
            val updateState by FrameUpdater.state.collectAsStateWithLifecycle()
            var showUpdateDialog by remember { mutableStateOf(false) }
            LaunchedEffect(updateState.latestVersion, updateState.updateAvailable) {
                if (updateState.updateAvailable) showUpdateDialog = true
            }
            FrameTheme(
                darkTheme = dark,
                dynamicColor = dynamicColor,
                accentPalette = accentPalette,
                photoHue = photoHue
            ) {
                FrameApp(
                    container = container,
                    darkTheme = dark,
                    themeMode = themeMode,
                    dynamicColor = dynamicColor,
                    onSetThemeMode = { mode -> lifecycleScope.launch { container.preferences.setThemeMode(mode) } },
                    onToggleDynamicColor = { enabled -> lifecycleScope.launch { container.preferences.setDynamicColor(enabled) } },
                    isInPip = pipActive,
                    onEnterPip = { enterPip() },
                    onPipEligibleChanged = { pipEligible = it }
                )
                if (showUpdateDialog && updateState.updateAvailable) {
                    AlertDialog(
                        onDismissRequest = { showUpdateDialog = false },
                        title = { Text("FrameTube update available") },
                        text = {
                            Text(
                                "Version ${updateState.latestVersion} is ready. FrameTube will download and verify the APK, then ask Android to install it. Your app data stays in place."
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showUpdateDialog = false
                                    lifecycleScope.launch {
                                        runCatching { FrameUpdater.downloadAndInstall(this@MainActivity) }
                                    }
                                }
                            ) { Text("Download update") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showUpdateDialog = false }) { Text("Later") }
                        }
                    )
                }
            }
        }
    }
}
