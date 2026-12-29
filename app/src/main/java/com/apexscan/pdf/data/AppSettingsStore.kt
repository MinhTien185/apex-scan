package com.apexscan.pdf.data

import com.apexscan.pdf.data.preferences.PreferencesContract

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
    DEFAULT_LIGHT(R.string.logo_default_light, R.drawable.apexscan_logo, "com.apexscan.pdf.MainActivityDefault"),
    DEFAULT_DARK(R.string.logo_default_dark, R.drawable.apexscan_logo_dark, "com.apexscan.pdf.MainActivityDefaultDark"),
    LIQUID_LIGHT(R.string.logo_liquid_light, R.drawable.apexscan_logo_liquid_lt, "com.apexscan.pdf.MainActivityLiquidLight"),
    LIQUID_DARK(R.string.logo_liquid_dark, R.drawable.apexscan_logo_liquid_dk, "com.apexscan.pdf.MainActivityLiquidDark"),
    LUNAR_NEW_YEAR(R.string.logo_lunar, R.drawable.apexscan_logo_lunar, "com.apexscan.pdf.MainActivityLunar"),
    NEW_YEAR(R.string.logo_newyear, R.drawable.apexscan_logo_newyear, "com.apexscan.pdf.MainActivityNewYear"),
    NOEL(R.string.logo_noel, R.drawable.apexscan_logo_noel, "com.apexscan.pdf.MainActivityNoel"),
    HALLOWEEN(R.string.logo_halloween, R.drawable.apexscan_logo_halloween, "com.apexscan.pdf.MainActivityHalloween"),
    CYAN(R.string.logo_cyan, R.drawable.apexscan_logo_cyan, "com.apexscan.pdf.MainActivityCyan"),
    VIOLET(R.string.logo_violet, R.drawable.apexscan_logo_violet, "com.apexscan.pdf.MainActivityViolet"),
    GOLD(R.string.logo_gold, R.drawable.apexscan_logo_gold, "com.apexscan.pdf.MainActivityGold"),
    GREEN(R.string.logo_green, R.drawable.apexscan_logo_green, "com.apexscan.pdf.MainActivityGreen"),
    PINK(R.string.logo_pink, R.drawable.apexscan_logo_pink, "com.apexscan.pdf.MainActivityPink")
}

object LauncherIconSwitcher {
    private val legacyAliases = emptyList<String>()

    fun apply(context: Context, style: LogoStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Always disable legacy aliases first
        legacyAliases.forEach { alias ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        // Enable the selected alias FIRST so the app is never without an icon
        runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(pkg, style.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        // Disable all other active aliases
        LogoStyle.entries.filter { it != style }.forEach { entry ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, entry.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    fun ensureLauncherVisible(context: Context) {
        val settings = AppSettingsStore(context).load()
        apply(context, settings.logoStyle)
    }
}

enum class LogoPlacement(@StringRes val labelRes: Int) {
    CENTER(R.string.logo_pos_center),
    TILED(R.string.logo_pos_tiled),
    CORNER_BR(R.string.logo_pos_corner),
    HEADER(R.string.logo_pos_header)
}

enum class SignaturePlacement(@StringRes val labelRes: Int, val xFrac: Float, val yFrac: Float) {
    BOTTOM_RIGHT(R.string.sig_pos_br, 0.66f, 0.80f),
    BOTTOM_CENTER(R.string.sig_pos_bc, 0.36f, 0.80f),
    BOTTOM_LEFT(R.string.sig_pos_bl, 0.06f, 0.80f),
    CENTER(R.string.sig_pos_center, 0.36f, 0.44f),
    TOP_RIGHT(R.string.sig_pos_tr, 0.66f, 0.08f)
}

enum class PdfViewerStyle(@StringRes val labelRes: Int) {
    IOS_QUICK_LOOK(R.string.viewer_ios),
    GOOGLE_DRIVE(R.string.viewer_drive),
    CAMSCANNER(R.string.viewer_camscanner),
    MICROSOFT_WORD(R.string.viewer_word),
    ADOBE_ACROBAT(R.string.viewer_adobe),
    WPS_OFFICE(R.string.viewer_wps),
    ONEDRIVE(R.string.viewer_onedrive)
}

enum class PdfPageSize(@StringRes val labelRes: Int) {
    A4(R.string.pdf_size_a4),
    LETTER(R.string.pdf_size_letter),
    FIT_IMAGE(R.string.pdf_size_fit)
}

enum class PdfMarginMode(@StringRes val labelRes: Int, val marginPt: Float) {
    NONE(R.string.pdf_margin_none, 0f),
    MEDIUM(R.string.pdf_margin_medium, 18f),
    WIDE(R.string.pdf_margin_wide, 36f)
}

enum class PdfQuality(@StringRes val labelRes: Int, val maxDimPx: Int) {
    HIGH(R.string.pdf_quality_high, 2400),
    BALANCED(R.string.pdf_quality_balanced, 1800),
    COMPACT(R.string.pdf_quality_compact, 1280)
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val logoStyle: LogoStyle = LogoStyle.DEFAULT_LIGHT,
    val autoCaptureDelayMs: Long = 2000L,
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val pdfMarginMode: PdfMarginMode = PdfMarginMode.MEDIUM,
    val pdfQuality: PdfQuality = PdfQuality.BALANCED,
    val pdfShowPageNumbers: Boolean = true,
    val pdfViewerStyle: PdfViewerStyle = PdfViewerStyle.IOS_QUICK_LOOK,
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
    private val prefs = context.getSharedPreferences(PreferencesContract.SETTINGS_PREF_FILE, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val theme = runCatching { ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.SYSTEM.name)!!) }.getOrDefault(ThemeMode.SYSTEM)
        val accent = runCatching { AccentPalette.valueOf(prefs.getString("accent", AccentPalette.EMERALD.name)!!) }.getOrDefault(AccentPalette.EMERALD)
        val logo = runCatching { LogoStyle.valueOf(prefs.getString("logo_style", LogoStyle.DEFAULT_LIGHT.name)!!) }.getOrDefault(LogoStyle.DEFAULT_LIGHT)
        val autoDelay = prefs.getLong("auto_capture_delay_ms", 2000L).coerceIn(1000L, 5000L)
        val pageSize = runCatching { PdfPageSize.valueOf(prefs.getString("pdf_page_size", PdfPageSize.A4.name)!!) }.getOrDefault(PdfPageSize.A4)
        val margin = runCatching { PdfMarginMode.valueOf(prefs.getString("pdf_margin", PdfMarginMode.MEDIUM.name)!!) }.getOrDefault(PdfMarginMode.MEDIUM)
        val quality = runCatching { PdfQuality.valueOf(prefs.getString("pdf_quality", PdfQuality.BALANCED.name)!!) }.getOrDefault(PdfQuality.BALANCED)
        val showNums = prefs.getBoolean("pdf_show_page_nums", true)
        val viewerStyle = runCatching { PdfViewerStyle.valueOf(prefs.getString("pdf_viewer_style", PdfViewerStyle.IOS_QUICK_LOOK.name)!!) }.getOrDefault(PdfViewerStyle.IOS_QUICK_LOOK)
        val savedQuick = prefs.getString("quick_tools", null)
        val quickList = if (savedQuick.isNullOrBlank()) {
            AppSettings().quickTools
        } else {
            savedQuick.split(",").mapNotNull { name ->
                runCatching { PdfToolType.valueOf(name) }.getOrNull()
            }.ifEmpty { AppSettings().quickTools }
        }
        return AppSettings(theme, accent, logo, autoDelay, pageSize, margin, quality, showNums, viewerStyle, quickList)
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putString("accent", settings.accentPalette.name)
            .putString("logo_style", settings.logoStyle.name)
            .putLong("auto_capture_delay_ms", settings.autoCaptureDelayMs)
            .putString("pdf_page_size", settings.pdfPageSize.name)
            .putString("pdf_margin", settings.pdfMarginMode.name)
            .putString("pdf_quality", settings.pdfQuality.name)
            .putBoolean("pdf_show_page_nums", settings.pdfShowPageNumbers)
            .putString("pdf_viewer_style", settings.pdfViewerStyle.name)
            .putString("quick_tools", settings.quickTools.joinToString(",") { it.name })
            .apply()
    }
}
