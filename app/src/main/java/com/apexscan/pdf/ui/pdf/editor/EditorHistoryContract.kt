package com.apexscan.pdf.ui.pdf.editor

import com.apexscan.pdf.pdf.RedactionRect

/**
 * State contract for PDF editor redaction and annotation overlays.
 */
data class EditorOverlayState(
    val redactions: List<RedactionRect> = emptyList(),
    val activePageIndex: Int = 0
)
