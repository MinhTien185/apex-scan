package com.apexscan.pdf.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.apexscan.pdf.data.LauncherIconSwitcher

/**
 * Runs immediately after any APK update to guarantee the active launcher
 * activity-alias stays enabled and the app icon never disappears.
 */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            LauncherIconSwitcher.ensureLauncherVisible(context)
        }
    }
}
