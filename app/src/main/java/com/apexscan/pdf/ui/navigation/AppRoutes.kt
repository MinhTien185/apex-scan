package com.apexscan.pdf.ui.navigation

import com.apexscan.pdf.data.AppScreen

/**
 * Unified route helpers for ApexScan navigation state.
 */
object AppRoutes {
    fun isHome(screen: AppScreen): Boolean = screen == AppScreen.Home
    fun backTarget(screen: AppScreen): AppScreen = when (screen) {
        is AppScreen.Transform -> AppScreen.Review
        else -> AppScreen.Home
    }
}
