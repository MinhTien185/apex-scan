package com.apexscan.pdf.data

enum class OverlayKind { SIGNATURE, TEXT, STAMP }

/**
 * Interactive multi-overlay item (inspired by sticker.zip StickerView)
 * for drag/scale/rotate/flip placement of multiple signatures, text labels & stamps on a PDF page.
 */
data class DocumentOverlayItem(
    val id: String,
    val pageIndex: Int,
    val kind: OverlayKind,
    val payload: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.72f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val flippedHorizontal: Boolean = false,
    val tintColorArgb: Long = 0xFF0F172A
)
