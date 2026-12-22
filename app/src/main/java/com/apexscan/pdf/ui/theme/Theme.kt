package com.apexscan.pdf.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianNavy = Color(0xFF070C17)
val SlateInk = Color(0xFF0F172A)
val SlateSurface = Color(0xFF152036)
val EmeraldAccent = Color(0xFF10F0A4) // Luminous iOS 27 emerald glass
val CyanGlow = Color(0xFF22D3EE)      // Electric cyan specular
val SapphireAura = Color(0xFF3B82F6)
val VioletAura = Color(0xFF8B5CF6)
val EmeraldDark = Color(0xFF059669)

val GlassLightBg = Color(0xFFEBF2FA)
val GlassCardLight = Color(0xC2FFFFFF)
val GlassBorderLight = Color(0xF5FFFFFF)
val GlassCardDark = Color(0x73142038)
val GlassBorderDark = Color(0x52FFFFFF)
val MutedText = Color(0xFF64748B)
val DangerRed = Color(0xFFFF453A)

/**
 * Diagonal specular rim-light brush mimicking iOS 27 Liquid Glass refraction.
 */
fun liquidRimBrush(isDark: Boolean, accentTint: Color = EmeraldAccent): Brush {
    return if (isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f),
                accentTint.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.08f),
                CyanGlow.copy(alpha = 0.26f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                accentTint.copy(alpha = 0.20f),
                Color(0xFFCBD5E1).copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.92f)
            )
        )
    }
}

fun liquidGlassFill(isDark: Boolean): Color {
    return if (isDark) Color(0x8A132038) else Color(0xC8FFFFFF)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0A1224),
    onPrimary = Color.White,
    secondary = EmeraldDark,
    onSecondary = Color.White,
    background = GlassLightBg,
    onBackground = SlateInk,
    surface = GlassCardLight,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFDCE7F5),
    onSurfaceVariant = MutedText,
    outline = Color(0xFFBBD0E6),
    error = DangerRed
)

private val DarkColors = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color(0xFF03281C),
    secondary = CyanGlow,
    onSecondary = Color(0xFF052430),
    background = ObsidianNavy,
    onBackground = Color(0xFFF8FAFC),
    surface = GlassCardDark,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = SlateSurface,
    onSurfaceVariant = Color(0xFF9FB0C7),
    outline = Color(0xFF283A56),
    error = Color(0xFFFF6961)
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
