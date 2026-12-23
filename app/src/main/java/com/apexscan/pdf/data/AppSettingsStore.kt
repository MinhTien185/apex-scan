package com.apexscan.pdf.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.apexscan.pdf.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

enum class AccentPalette(
    @StringRes val labelRes: Int,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    EMERALD(R.string.accent_emerald, 0xFF10F0A4, 0xFF22D3EE),
    CYAN(R.string.accent_cyan, 0xFF22D3EE, 0xFF3B82F6),
    VIOLET(R.string.accent_violet, 0xFFA78BFA, 0xFFEC4899),
    AMBER(R.string.accent_amber, 0xFFFBBF24, 0xFFF97316),
    ROSE(R.string.accent_rose, 0xFFFB7185, 0xFFA855F7);

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
}

enum class LogoStyle(
    @StringRes val labelRes: Int,
    @DrawableRes val drawableRes: Int,
    val aliasClassName: String
) {
    EMERALD_GLASS(R.string.logo_emerald, R.drawable.apexscan_logo, "com.apexscan.pdf.MainActivityDefault"),
    OCEAN_CYAN(R.string.logo_cyan, R.drawable.apexscan_logo_cyan, "com.apexscan.pdf.MainActivityCyan"),
    ROYAL_VIOLET(R.string.logo_violet, R.drawable.apexscan_logo_violet, "com.apexscan.pdf.MainActivityViolet"),
    SOLAR_GOLD(R.string.logo_gold, R.drawable.apexscan_logo_gold, "com.apexscan.pdf.MainActivityGold")
}

object LauncherIconSwitcher {
    fun apply(context: Context, style: LogoStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        LogoStyle.entries.forEach { entry ->
            val targetState = if (entry == style) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val component = ComponentName(pkg, entry.aliasClassName)
            runCatching {
                pm.setComponentEnabledSetting(
                    component,
                    targetState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}

enum class LogoPlacement(@StringRes val labelRes: Int) {
    CENTER(R.string.logo_pos_center),
    TILED(R.string.logo_pos_tiled),
    CORNER_BR(R.string.logo_pos_corner),
    HEADER(R.string.logo_pos_header)
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val logoStyle: LogoStyle = LogoStyle.EMERALD_GLASS,
    val quickTools: List<PdfToolType> = listOf(
        PdfToolType.OCR_EXTRACT,
        PdfToolType.MERGE,
        PdfToolType.SIGN_PDF,
        PdfToolType.COMPRESS,
        PdfToolType.LOCK_PDF,
        PdfToolType.SCAN_QR
    )
)

class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("apexscan_settings_v2", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val theme = runCatching { ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.SYSTEM.name)!!) }.getOrDefault(ThemeMode.SYSTEM)
        val accent = runCatching { AccentPalette.valueOf(prefs.getString("accent", AccentPalette.EMERALD.name)!!) }.getOrDefault(AccentPalette.EMERALD)
        val logo = runCatching { LogoStyle.valueOf(prefs.getString("logo_style", LogoStyle.EMERALD_GLASS.name)!!) }.getOrDefault(LogoStyle.EMERALD_GLASS)
        val savedQuick = prefs.getString("quick_tools", null)
        val quickList = if (savedQuick.isNullOrBlank()) {
            AppSettings().quickTools
        } else {
            savedQuick.split(",").mapNotNull { name ->
                runCatching { PdfToolType.valueOf(name) }.getOrNull()
            }.ifEmpty { AppSettings().quickTools }
        }
        return AppSettings(theme, accent, logo, quickList)
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putString("accent", settings.accentPalette.name)
            .putString("logo_style", settings.logoStyle.name)
            .putString("quick_tools", settings.quickTools.joinToString(",") { it.name })
            .apply()
    }
}
