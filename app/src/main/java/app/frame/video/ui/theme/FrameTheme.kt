package app.frame.video.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// Frame's fallback palette keeps the original red, ink and off-white identity,
// with cool blue-tinted neutrals and full Material 3 surface roles for depth.
private val LightColors = lightColorScheme(
    primary = Color(0xFFB8002E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF40000D),
    inversePrimary = Color(0xFFFFB2BE),
    secondary = Color(0xFF5C5E72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E2F7),
    onSecondaryContainer = Color(0xFF191A2C),
    tertiary = Color(0xFF3D6473),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1E8F9),
    onTertiaryContainer = Color(0xFF001F29),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF191C22),
    surface = Color(0xFFF7F8FC),
    onSurface = Color(0xFF191C22),
    surfaceVariant = Color(0xFFE4E8F0),
    onSurfaceVariant = Color(0xFF586070),
    surfaceTint = Color(0xFFB8002E),
    inverseSurface = Color(0xFF2E3036),
    inverseOnSurface = Color(0xFFEFF0F7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF737B8A),
    outlineVariant = Color(0xFFC8D0DC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7F8FC),
    surfaceDim = Color(0xFFD8DEE9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F2F8),
    surfaceContainer = Color(0xFFEAEEF6),
    surfaceContainerHigh = Color(0xFFE3E8F1),
    surfaceContainerHighest = Color(0xFFDCE2ED)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB3BE),
    onPrimary = Color(0xFF660022),
    primaryContainer = Color(0xFF8F0F35),
    onPrimaryContainer = Color(0xFFFFD9DF),
    inversePrimary = Color(0xFFB8002E),
    secondary = Color(0xFFD9BDC4),
    onSecondary = Color(0xFF3D2A2F),
    secondaryContainer = Color(0xFF554046),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFBFC6DD),
    onTertiary = Color(0xFF293042),
    tertiaryContainer = Color(0xFF3F475A),
    onTertiaryContainer = Color(0xFFDBE1F9),
    background = Color(0xFF0B0E13),
    onBackground = Color(0xFFE7E9F0),
    surface = Color(0xFF0E1117),
    onSurface = Color(0xFFE7E9F0),
    surfaceVariant = Color(0xFF232A35),
    onSurfaceVariant = Color(0xFFB5BCC8),
    surfaceTint = Color(0xFFFFB3BE),
    inverseSurface = Color(0xFFE2E2E9),
    inverseOnSurface = Color(0xFF2F3036),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8A93A1),
    outlineVariant = Color(0xFF303846),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF343B46),
    surfaceDim = Color(0xFF0B0E13),
    surfaceContainerLowest = Color(0xFF080B0F),
    surfaceContainerLow = Color(0xFF12161D),
    surfaceContainer = Color(0xFF161B24),
    surfaceContainerHigh = Color(0xFF1C232E),
    surfaceContainerHighest = Color(0xFF242D39)
)

// Larger, softer corners inspired by Metrolist's expressive shape scale.
private val FrameShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

// System font keeps startup fast and text crisp; tight headline tracking and
// regular body weight give the interface a modern, calm hierarchy.
private val FrameTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 54.sp, lineHeight = 60.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-0.4).sp),
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.3).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.25).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.15).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

private data class AccentColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color
)

private fun accentColors(palette: String, dark: Boolean): AccentColors? = when (palette) {
    "blue" -> if (dark) AccentColors(
        Color(0xFFA8C7FA), Color(0xFF00315F), Color(0xFF0B4A87), Color(0xFFD4E3FF),
        Color(0xFF39485F), Color(0xFFD4E3FF)
    ) else AccentColors(
        Color(0xFF0B57D0), Color(0xFFFFFFFF), Color(0xFFD8E2FF), Color(0xFF001A41),
        Color(0xFFD8E2FF), Color(0xFF001A41)
    )
    "violet" -> if (dark) AccentColors(
        Color(0xFFD0BCFF), Color(0xFF3A0E7A), Color(0xFF54289B), Color(0xFFEADDFF),
        Color(0xFF4B3D63), Color(0xFFEADDFF)
    ) else AccentColors(
        Color(0xFF6750A4), Color(0xFFFFFFFF), Color(0xFFEADDFF), Color(0xFF21005D),
        Color(0xFFEADDFF), Color(0xFF21005D)
    )
    "green" -> if (dark) AccentColors(
        Color(0xFFA6D88C), Color(0xFF113800), Color(0xFF26550D), Color(0xFFC2F5A7),
        Color(0xFF394B30), Color(0xFFC2F5A7)
    ) else AccentColors(
        Color(0xFF386A20), Color(0xFFFFFFFF), Color(0xFFB8F397), Color(0xFF042100),
        Color(0xFFB8F397), Color(0xFF042100)
    )
    else -> null
}

@Composable
fun FrameTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean = false,
    accentPalette: String = "red",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val usesDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val base = if (usesDynamic) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) DarkColors else LightColors

    // Android's wallpaper-derived scheme takes precedence over app accent palettes.
    val colors = if (usesDynamic) base else {
        val accent = accentColors(accentPalette, darkTheme)
        if (accent == null) base else base.copy(
            primary = accent.primary,
            onPrimary = accent.onPrimary,
            primaryContainer = accent.primaryContainer,
            onPrimaryContainer = accent.onPrimaryContainer,
            secondaryContainer = accent.secondaryContainer,
            onSecondaryContainer = accent.onSecondaryContainer,
            inversePrimary = accent.primary,
            surfaceTint = accent.primary
        )
    }

    SideEffect {
        val window = (context as? android.app.Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        shapes = FrameShapes,
        typography = FrameTypography,
        content = content
    )
}
