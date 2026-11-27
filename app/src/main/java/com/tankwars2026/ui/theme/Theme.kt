package com.tankwars2026.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object TacticalColors {
    val BgDeep = Color(0xFF0A0F1A)
    val SurfaceDark = Color(0xFF111827)
    val GlassPanel = Color(0xCC0F172A)
    val GlassBorder = Color(0x4494A3B8)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentCrimson = Color(0xFFEF4444)
    val AccentEmerald = Color(0xFF22C55E)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextMuted = Color(0xFF94A3B8)
}

private val TacticalDarkScheme = darkColorScheme(
    primary = TacticalColors.AccentCyan,
    secondary = TacticalColors.AccentAmber,
    tertiary = TacticalColors.AccentEmerald,
    background = TacticalColors.BgDeep,
    surface = TacticalColors.SurfaceDark,
    onPrimary = Color(0xFF04111F),
    onSecondary = Color(0xFF1F1202),
    onBackground = TacticalColors.TextPrimary,
    onSurface = TacticalColors.TextPrimary,
    error = TacticalColors.AccentCrimson
)

private val TacticalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 42.sp,
        letterSpacing = 3.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = 1.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.8.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp
    )
)

@Composable
fun TankWars2026Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TacticalDarkScheme,
        typography = TacticalTypography,
        content = content
    )
}
