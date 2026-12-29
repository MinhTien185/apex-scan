package com.apexscan.pdf.ui.pdf.export

import com.apexscan.pdf.data.CompressPreset

/**
 * Contract for PDF export configuration options.
 */
data class ExportOptions(
    val title: String,
    val compression: CompressPreset = CompressPreset.BALANCED,
    val includeSearchableOcrLayer: Boolean = false
)
