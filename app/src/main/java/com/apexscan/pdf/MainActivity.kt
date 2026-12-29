package com.apexscan.pdf

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.geometry.Rect
import com.apexscan.pdf.data.AppSettingsStore
import com.apexscan.pdf.data.LauncherIconSwitcher
import com.apexscan.pdf.ui.ApexScanApp
import com.apexscan.pdf.ui.screens.SplashScreenOverlay
import com.apexscan.pdf.ui.theme.ApexScanTheme

class MainActivity : AppCompatActivity() {

    companion object {
        // Process-scoped flag: full splash plays ONLY on cold launch, never when resuming from background
        private var hasPlayedColdSplash: Boolean = false
    }

    private var pendingExternalPdfUri by mutableStateOf<Uri?>(null)

    private fun extractPdfUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val mime = intent.type ?: runCatching { contentResolver.getType(uri) }.getOrNull()
        val isPdf = mime.equals("application/pdf", ignoreCase = true) ||
            uri.lastPathSegment?.endsWith(".pdf", ignoreCase = true) == true
        return if (isPdf) uri else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = AppSettingsStore(applicationContext)
        LauncherIconSwitcher.ensureLauncherVisible(applicationContext)
        pendingExternalPdfUri = extractPdfUri(intent)

        val shouldPlayColdSplash = !hasPlayedColdSplash && savedInstanceState == null && pendingExternalPdfUri == null
        if (shouldPlayColdSplash) {
            hasPlayedColdSplash = true
        } else if (!hasPlayedColdSplash) {
            hasPlayedColdSplash = true
        }

        setContent {
            var appSettings by remember { mutableStateOf(settingsStore.load()) }
            var showSplash by remember { mutableStateOf(shouldPlayColdSplash) }
            var homeEntranceStarted by remember { mutableStateOf(!shouldPlayColdSplash) }
            var heroLogoBounds by remember { mutableStateOf<Rect?>(null) }

            ApexScanTheme(
                themeMode = appSettings.themeMode,
                accentPalette = appSettings.accentPalette
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Data loads immediately in parallel underneath the splash overlay
                    ApexScanApp(
                        settings = appSettings,
                        homeEntranceActive = shouldPlayColdSplash,
                        homeEntranceStarted = homeEntranceStarted,
                        onHeroLogoBoundsChanged = { bounds -> heroLogoBounds = bounds },
                        externalPdfUri = pendingExternalPdfUri,
                        onConsumeExternalPdf = { pendingExternalPdfUri = null },
                        onUpdateSettings = { updated ->
                            appSettings = updated
                            settingsStore.save(updated)
                        }
                    )
                    if (showSplash) {
                        SplashScreenOverlay(
                            logoStyle = appSettings.logoStyle,
                            accentPalette = appSettings.accentPalette,
                            targetLogoBounds = heroLogoBounds,
                            onExitStarted = { homeEntranceStarted = true },
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPdfUri(intent)?.let { uri ->
            pendingExternalPdfUri = uri
        }
    }
}
