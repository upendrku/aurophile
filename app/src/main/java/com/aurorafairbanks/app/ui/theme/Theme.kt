package com.aurorafairbanks.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class AuroraPalette(
    val bg: Color,
    val bgTop: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val textDim: Color,
    val green: Color,
    val teal: Color,
    val violet: Color,
    val pink: Color,
    val outline: Color,
    val isRed: Boolean,
)

/** Deep navy night sky with aurora greens and violets. Pure black base keeps the OLED panel off. */
val NightPalette = AuroraPalette(
    bg = Color(0xFF02050D),
    bgTop = Color(0xFF0B1834),
    surface = Color(0xFF0E1A33),
    surfaceHigh = Color(0xFF172750),
    text = Color(0xFFEAF2FF),
    textDim = Color(0xFF93A7CC),
    green = Color(0xFF3DFFA8),
    teal = Color(0xFF2DE2E6),
    violet = Color(0xFFA27BFF),
    pink = Color(0xFFFF6BD6),
    outline = Color(0x26FFFFFF),
    isRed = false,
)

/** Red-on-black night-vision palette: keeps your eyes adjusted to the dark outdoors. */
val RedPalette = AuroraPalette(
    bg = Color(0xFF000000),
    bgTop = Color(0xFF0D0000),
    surface = Color(0xFF110202),
    surfaceHigh = Color(0xFF1C0505),
    text = Color(0xFFFF5A4E),
    textDim = Color(0xFFA8342C),
    green = Color(0xFFFF3B30),
    teal = Color(0xFFE0322A),
    violet = Color(0xFFB3261E),
    pink = Color(0xFFFF6E5E),
    outline = Color(0x33FF3B30),
    isRed = true,
)

val LocalPalette = staticCompositionLocalOf { NightPalette }

val AuroraTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 64.sp, letterSpacing = (-2).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.4.sp),
)

@Composable
fun AuroraTheme(red: Boolean, content: @Composable () -> Unit) {
    val p = if (red) RedPalette else NightPalette
    val scheme = darkColorScheme(
        primary = p.green,
        onPrimary = Color.Black,
        primaryContainer = p.surfaceHigh,
        onPrimaryContainer = p.text,
        secondary = p.violet,
        onSecondary = Color.Black,
        secondaryContainer = p.surfaceHigh,
        onSecondaryContainer = p.text,
        tertiary = p.teal,
        background = p.bg,
        onBackground = p.text,
        surface = p.surface,
        onSurface = p.text,
        surfaceVariant = p.surfaceHigh,
        onSurfaceVariant = p.textDim,
        surfaceContainerLowest = p.bg,
        surfaceContainerLow = p.surface,
        surfaceContainer = p.surface,
        surfaceContainerHigh = p.surfaceHigh,
        surfaceContainerHighest = p.surfaceHigh,
        outline = p.outline,
        outlineVariant = p.outline,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = AuroraTypography, content = content)
    }
}
