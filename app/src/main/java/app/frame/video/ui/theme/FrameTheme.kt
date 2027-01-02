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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** Design tokens shared by every screen, matching the FrameTube UI refresh. */
data class FramePalette(
    val isDark: Boolean,
    val bg: Color,
    val fg: Color,
    val dim: Color,
    val card: Color,
    val line: Color,
    val accent: Color,
    val accentText: Color,
    val soft: Color,
    val skeleton: Color,
    val skeletonStrong: Color
)

val LocalFramePalette = staticCompositionLocalOf { framePalette(dark = false, hue = 347) }

val frameColors: FramePalette
    @Composable get() = LocalFramePalette.current

fun accentHue(palette: String, photoHue: Int?): Int = when (palette) {
    "blue" -> 215
    "violet" -> 262
    "green" -> 135
    "photo" -> photoHue?.takeIf { it in 0..359 } ?: 347
    else -> 347
}

fun accentSwatch(hue: Int): Color {
    val h = hue.coerceIn(0, 359).toFloat()
    val lightness = if (hue > 40 && hue < 200) 0.28f else 0.42f
    return Color.hsl(h, 0.68f, lightness)
}

fun framePalette(dark: Boolean, hue: Int): FramePalette {
    val h = hue.coerceIn(0, 359).toFloat()
    val bg = if (dark) Color(0xFF0E1117) else Color(0xFFF3F5FA)
    val fg = if (dark) Color(0xFFE7E9F0) else Color(0xFF14161C)
    val dim = if (dark) Color(0xFFB5BCC8) else Color(0xFF545B69)
    val card = if (dark) Color(0xFF191F29) else Color(0xFFFFFFFF)
    val line = if (dark) Color.White.copy(alpha = 0.1f) else Color(20f / 255f, 30f / 255f, 60f / 255f, 0.1f)
    val lightness = if (hue > 40 && hue < 200) 0.28f else 0.42f
    val accent = Color.hsl(h, 0.68f, lightness)
    val accentText = if (dark) Color.hsl(h, 0.85f, 0.76f) else accent
    val soft = Color.hsl(h, 0.70f, 0.50f).copy(alpha = 0.15f)
    return FramePalette(
        isDark = dark,
        bg = bg,
        fg = fg,
        dim = dim,
        card = card,
        line = line,
        accent = accent,
        accentText = accentText,
        soft = soft,
        skeleton = lerp(card, fg, 0.05f),
        skeletonStrong = lerp(card, fg, 0.09f)
    )
}

private fun materialScheme(p: FramePalette) = if (p.isDark) darkColorScheme(
    primary = p.accent,
    onPrimary = Color.White,
    primaryContainer = p.soft,
    onPrimaryContainer = p.accentText,
    inversePrimary = p.accent,
    secondary = p.accent,
    onSecondary = Color.White,
    secondaryContainer = p.soft,
    onSecondaryContainer = p.accentText,
    tertiary = p.accent,
    onTertiary = Color.White,
    tertiaryContainer = p.soft,
    onTertiaryContainer = p.accentText,
    background = p.bg,
    onBackground = p.fg,
    surface = p.bg,
    onSurface = p.fg,
    surfaceVariant = p.card,
    onSurfaceVariant = p.dim,
    surfaceTint = p.accent,
    inverseSurface = p.fg,
    inverseOnSurface = p.bg,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = p.dim,
    outlineVariant = p.line,
    scrim = Color.Black,
    surfaceBright = p.card,
    surfaceDim = p.bg,
    surfaceContainerLowest = p.card,
    surfaceContainerLow = p.card,
    surfaceContainer = p.card,
    surfaceContainerHigh = p.skeleton,
    surfaceContainerHighest = p.skeletonStrong
) else lightColorScheme(
    primary = p.accent,
    onPrimary = Color.White,
    primaryContainer = p.soft,
    onPrimaryContainer = p.accentText,
    inversePrimary = p.accent,
    secondary = p.accent,
    onSecondary = Color.White,
    secondaryContainer = p.soft,
    onSecondaryContainer = p.accentText,
    tertiary = p.accent,
    onTertiary = Color.White,
    tertiaryContainer = p.soft,
    onTertiaryContainer = p.accentText,
    background = p.bg,
    onBackground = p.fg,
    surface = p.bg,
    onSurface = p.fg,
    surfaceVariant = p.card,
    onSurfaceVariant = p.dim,
    surfaceTint = p.accent,
    inverseSurface = p.fg,
    inverseOnSurface = p.bg,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = p.dim,
    outlineVariant = p.line,
    scrim = Color.Black,
    surfaceBright = p.card,
    surfaceDim = p.bg,
    surfaceContainerLowest = p.card,
    surfaceContainerLow = p.card,
    surfaceContainer = p.card,
    surfaceContainerHigh = p.skeleton,
    surfaceContainerHighest = p.skeletonStrong
)

private val FrameShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val FrameTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 54.sp, lineHeight = 60.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-0.4).sp),
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.3).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.1).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 19.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun FrameTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean = false,
    accentPalette: String = "red",
    photoHue: Int? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val usesDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val palette = remember(darkTheme, accentPalette, photoHue, usesDynamic, context) {
        if (usesDynamic) {
            val scheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            FramePalette(
                isDark = darkTheme,
                bg = scheme.background,
                fg = scheme.onBackground,
                dim = scheme.onSurfaceVariant,
                card = scheme.surfaceContainerLow,
                line = scheme.outlineVariant.copy(alpha = 0.6f),
                accent = scheme.primary,
                accentText = scheme.primary,
                soft = scheme.primaryContainer.copy(alpha = 0.75f),
                skeleton = scheme.surfaceContainerHigh,
                skeletonStrong = scheme.surfaceContainerHighest
            )
        } else {
            framePalette(darkTheme, accentHue(accentPalette, photoHue))
        }
    }
    val scheme = remember(palette, usesDynamic, darkTheme, context) {
        if (usesDynamic) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            materialScheme(palette)
        }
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

    CompositionLocalProvider(LocalFramePalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = FrameShapes,
            typography = FrameTypography,
            content = content
        )
    }
}
