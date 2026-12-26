package com.apexscan.pdf.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.apexscan.pdf.data.AccentPalette
import com.apexscan.pdf.data.ThemeMode

val ObsidianNavy = Color(0xFF070C17)
val SlateInk = Color(0xFF0F172A)
val SlateSurface = Color(0xFF152036)
val EmeraldAccent = Color(0xFF10F0A4)
val CyanGlow = Color(0xFF22D3EE)
val SapphireAura = Color(0xFF3B82F6)
val VioletAura = Color(0xFF8B5CF6)
val EmeraldDark = Color(0xFF059669)

val GlassLightBg = Color(0xFFEBF2FA)
val GlassCardLight = Color(0xCCFFFFFF)
val GlassBorderLight = Color(0xF5FFFFFF)
val GlassCardDark = Color(0x78142038)
val GlassBorderDark = Color(0x52FFFFFF)
val MutedText = Color(0xFF64748B)
val DangerRed = Color(0xFFFF453A)

val LocalAccentPrimary = compositionLocalOf { EmeraldAccent }
val LocalAccentSecondary = compositionLocalOf { CyanGlow }
val LocalIsDarkTheme = compositionLocalOf { false }

/**
 * Mau nhan toi hon de dat do tuong phan cao tren nen trang (light mode),
 * dac biet voi xanh ngoc, cyan va ho phach.
 */
fun accentForLightSurface(raw: Color): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(
        android.graphics.Color.argb(
            (raw.alpha * 255).toInt(),
            (raw.red * 255).toInt(),
            (raw.green * 255).toInt(),
            (raw.blue * 255).toInt()
        ),
        hsl
    )
    if (hsl[2] > 0.36f) {
        hsl[2] = 0.32f
        hsl[1] = (hsl[1] * 1.05f).coerceAtMost(0.95f)
    }
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

val LocalAccentContent = compositionLocalOf { EmeraldDark }

fun liquidRimBrush(isDark: Boolean, accentTint: Color = EmeraldAccent): Brush {
    return if (isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f),
                accentTint.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.08f),
                CyanGlow.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                accentTint.copy(alpha = 0.22f),
                Color(0xFFCBD5E1).copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.92f)
            )
        )
    }
}

fun liquidGlassFill(isDark: Boolean): Color {
    return if (isDark) Color(0x90132038) else Color(0xD8FFFFFF)
}

@Composable
fun ApexScanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.EMERALD,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val accent = accentPalette.primaryColor
    val secondary = accentPalette.secondaryColor

    val lightScheme = lightColorScheme(
        primary = Color(0xFF0A1224),
        onPrimary = Color.White,
        secondary = accent,
        onSecondary = Color(0xFF042F2E),
        background = GlassLightBg,
        onBackground = SlateInk,
        surface = GlassCardLight,
        onSurface = SlateInk,
        surfaceVariant = Color(0xFFDCE7F5),
        onSurfaceVariant = MutedText,
        outline = Color(0xFFBBD0E6),
        error = DangerRed
    )

    val darkScheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF03281C),
        secondary = secondary,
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

    val accentContent = if (useDark) accent else accentForLightSurface(accent)
    CompositionLocalProvider(
        LocalAccentPrimary provides accent,
        LocalAccentSecondary provides secondary,
        LocalAccentContent provides accentContent,
        LocalIsDarkTheme provides useDark
    ) {
        MaterialTheme(
            colorScheme = if (useDark) darkScheme else lightScheme,
            content = content
        )
    }
}
