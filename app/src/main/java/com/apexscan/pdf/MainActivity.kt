package com.apexscan.pdf

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.apexscan.pdf.data.AppSettingsStore
import com.apexscan.pdf.data.LauncherIconSwitcher
import com.apexscan.pdf.ui.ApexScanApp
import com.apexscan.pdf.ui.screens.SplashScreenOverlay
import com.apexscan.pdf.ui.theme.ApexScanTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = AppSettingsStore(applicationContext)
        LauncherIconSwitcher.ensureLauncherVisible(applicationContext)
        setContent {
            var appSettings by remember { mutableStateOf(settingsStore.load()) }
            var showSplash by remember { mutableStateOf(true) }
            ApexScanTheme(
                themeMode = appSettings.themeMode,
                accentPalette = appSettings.accentPalette
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ApexScanApp(
                        settings = appSettings,
                        onUpdateSettings = { updated ->
                            appSettings = updated
                            settingsStore.save(updated)
                        }
                    )
                    if (showSplash) {
                        SplashScreenOverlay(
                            logoStyle = appSettings.logoStyle,
                            accentPalette = appSettings.accentPalette,
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}
