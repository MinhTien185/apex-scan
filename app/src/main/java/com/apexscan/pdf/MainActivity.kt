package com.apexscan.pdf

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.apexscan.pdf.data.AppSettingsStore
import com.apexscan.pdf.ui.ApexScanApp
import com.apexscan.pdf.ui.theme.ApexScanTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = AppSettingsStore(applicationContext)
        setContent {
            var appSettings by remember { mutableStateOf(settingsStore.load()) }
            ApexScanTheme(
                themeMode = appSettings.themeMode,
                accentPalette = appSettings.accentPalette
            ) {
                ApexScanApp(
                    settings = appSettings,
                    onUpdateSettings = { updated ->
                        appSettings = updated
                        settingsStore.save(updated)
                    }
                )
            }
        }
    }
}
