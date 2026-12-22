package com.apexscan.pdf.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleManager {
    const val LANG_EN = "en"
    const val LANG_VI = "vi"

    fun currentLanguageCode(): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val lang = if (!appLocales.isEmpty) {
            appLocales[0]?.language
        } else {
            Locale.getDefault().language
        }
        return if (lang == LANG_VI) LANG_VI else LANG_EN
    }

    fun toggleLanguage() {
        val target = if (currentLanguageCode() == LANG_VI) LANG_EN else LANG_VI
        setLanguage(target)
    }

    fun setLanguage(languageCode: String) {
        val localeList = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}
