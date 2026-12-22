package com.apexscan.pdf.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianNavy = Color(0xFF0B1221)
val SlateInk = Color(0xFF0F172A)
val SlateSurface = Color(0xFF172236)
val EmeraldAccent = Color(0xFF10B981)
val CyanGlow = Color(0xFF06B6D4)
val EmeraldDark = Color(0xFF059669)
val GlassLightBg = Color(0xFFF1F5F9)
val GlassCardLight = Color(0xE8FFFFFF)
val GlassBorderLight = Color(0xFFFFFFFF)
val GlassCardDark = Color(0xCC162033)
val GlassBorderDark = Color(0x38FFFFFF)
val MutedText = Color(0xFF64748B)
val DangerRed = Color(0xFFEF4444)

private val LightColors = lightColorScheme(
    primary = ObsidianNavy,
    onPrimary = Color.White,
    secondary = EmeraldAccent,
    onSecondary = Color(0xFF042F2E),
    background = GlassLightBg,
    onBackground = SlateInk,
    surface = GlassCardLight,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = MutedText,
    outline = Color(0xFFD1DBE8),
    error = DangerRed
)

private val DarkColors = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color(0xFF042F2E),
    secondary = CyanGlow,
    onSecondary = Color(0xFF082F49),
    background = ObsidianNavy,
    onBackground = Color(0xFFF8FAFC),
    surface = GlassCardDark,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = SlateSurface,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283548),
    error = Color(0xFFF87171)
)

@Composable
fun ApexScanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
