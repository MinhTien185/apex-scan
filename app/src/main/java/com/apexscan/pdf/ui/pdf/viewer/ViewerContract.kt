package com.apexscan.pdf.ui.pdf.viewer

/**
 * Contract for shared PDF viewer telemetry/display options.
 */
data class ViewerDisplayOptions(
    val showPageCounter: Boolean = true,
    val nightInvert: Boolean = false
)
