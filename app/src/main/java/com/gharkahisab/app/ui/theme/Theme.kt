package com.gharkahisab.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gharkahisab.app.domain.model.ThemeMode

data class MattePalette(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val elev: Color,
    val border: Color,
    val ink: Color,
    val muted: Color,
    val soft: Color,
    val accent: Color,
    val onAccent: Color,
    val brand: Color,
    val brandBg: Color,
    val ok: Color,
    val okBg: Color,
    val warn: Color,
    val warnBg: Color,
    val err: Color,
    val errBg: Color,
    val info: Color,
    val infoBg: Color,
    val dock: Color,
    val dockInk: Color,
    val dockMuted: Color,
    val dockActive: Color,
    val dockActiveInk: Color
)

val LightMattePalette = MattePalette(
    isDark = false,
    bg = Color(0xFFF3F0EA),
    card = Color(0xFFFFFFFF),
    elev = Color(0xFFF8F6F2),
    border = Color(0xFFE2DDD3),
    ink = Color(0xFF151412),
    muted = Color(0xFF6C665D),
    soft = Color(0xFFABA59A),
    accent = Color(0xFF151412),
    onAccent = Color(0xFFF8F6F2),
    brand = Color(0xFFC45C3E),
    brandBg = Color(0xFFF9EBE6),
    ok = Color(0xFF1E784B),
    okBg = Color(0xFFE6F3EC),
    warn = Color(0xFFB2660D),
    warnBg = Color(0xFFFBF0DF),
    err = Color(0xFFC03A2A),
    errBg = Color(0xFFF9E8E5),
    info = Color(0xFF285C8B),
    infoBg = Color(0xFFE7F0F7),
    dock = Color(0xFF171614),
    dockInk = Color(0xFFF5F2EC),
    dockMuted = Color(0xFF989288),
    dockActive = Color(0xFFF5F2EC),
    dockActiveInk = Color(0xFF151412)
)

val DarkMattePalette = MattePalette(
    isDark = true,
    bg = Color(0xFF0F0F0E),
    card = Color(0xFF191917),
    elev = Color(0xFF22221F),
    border = Color(0xFF2E2D29),
    ink = Color(0xFFF3F0EA),
    muted = Color(0xFF9B958C),
    soft = Color(0xFF635E56),
    accent = Color(0xFFF3F0EA),
    onAccent = Color(0xFF121210),
    brand = Color(0xFFDF7A5B),
    brandBg = Color(0xFF311F1A),
    ok = Color(0xFF46B97E),
    okBg = Color(0xFF152B20),
    warn = Color(0xFFE8A142),
    warnBg = Color(0xFF2D2214),
    err = Color(0xFFEC6E5E),
    errBg = Color(0xFF311B19),
    info = Color(0xFF72A9DA),
    infoBg = Color(0xFF182532),
    dock = Color(0xFFF3F0EA),
    dockInk = Color(0xFF151412),
    dockMuted = Color(0xFF6C665D),
    dockActive = Color(0xFF151412),
    dockActiveInk = Color(0xFFF3F0EA)
)

val LocalMattePalette = staticCompositionLocalOf { LightMattePalette }

fun TextStyle.tnum(): TextStyle = copy(fontFeatureSettings = "tnum")

private val BaseTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.6).sp, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.4).sp, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 19.sp, letterSpacing = (-0.2).sp, fontFeatureSettings = "tnum"),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, fontFeatureSettings = "tnum"),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, fontFeatureSettings = "tnum")
)

@Composable
fun GharKaHisabTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val palette = if (useDark) DarkMattePalette else LightMattePalette
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.brand,
            onPrimary = Color.White,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.elev,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.err
        )
    } else {
        lightColorScheme(
            primary = palette.brand,
            onPrimary = Color.White,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.elev,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.err
        )
    }

    CompositionLocalProvider(LocalMattePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BaseTypography,
            content = content
        )
    }
}
