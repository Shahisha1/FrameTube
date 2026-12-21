package app.frame.video.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Warm paper, ink and ember make Frame feel distinct without fighting the video.
private val LightColors = lightColorScheme(
    primary = Color(0xFFEA5B3F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE2D9),
    onPrimaryContainer = Color(0xFF4A160D),
    secondary = Color(0xFF65734A),
    onSecondary = Color.White,
    background = Color(0xFFF7F5EF),
    surface = Color(0xFFF7F5EF),
    surfaceVariant = Color(0xFFECE9E1),
    onSurface = Color(0xFF11151A),
    onSurfaceVariant = Color(0xFF606060),
    outline = Color(0xFF909090),
    outlineVariant = Color(0xFFE9E6E0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF795E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4B241E),
    onPrimaryContainer = Color(0xFFFFDAD1),
    secondary = Color(0xFFB7C58B),
    onSecondary = Color(0xFF202020),
    background = Color(0xFF11151A),
    surface = Color(0xFF0F0F0F),
    surfaceVariant = Color(0xFF252C33),
    onSurface = Color(0xFFF2F0EA),
    onSurfaceVariant = Color(0xFFAAAAAA),
    outline = Color(0xFF717171),
    outlineVariant = Color(0xFF303030)
)

@Composable
fun FrameTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean = false,
    accentPalette: String = "ember",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val base = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) DarkColors else LightColors

    val colors = when (accentPalette) {
        "ember" -> base.copy(primary = if (darkTheme) Color(0xFFFF795E) else Color(0xFFEA5B3F), secondary = if (darkTheme) Color(0xFFB7C58B) else Color(0xFF65734A))
        "blue" -> base.copy(primary = if (darkTheme) Color(0xFF8AB4F8) else Color(0xFF065FD4))
        "violet" -> base.copy(primary = if (darkTheme) Color(0xFFD0BCFF) else Color(0xFF6750A4))
        "green" -> base.copy(primary = if (darkTheme) Color(0xFF9CD67D) else Color(0xFF386A20))
        else -> base
    }
    MaterialTheme(colorScheme = colors, content = content)
}
