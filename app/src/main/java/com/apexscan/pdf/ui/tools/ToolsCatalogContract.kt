package com.apexscan.pdf.ui.tools

import com.apexscan.pdf.data.PdfToolType

/**
 * Logical grouping for the Tools Hub.
 */
enum class ToolGroup {
    SCAN,
    CONVERT,
    EDIT
}

data class ToolDescriptor(
    val type: PdfToolType,
    val group: ToolGroup
)
