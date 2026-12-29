package com.apexscan.pdf.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.apexscan.pdf.data.PdfToolType

private fun PdfToolType?.toApexIconId(): ApexIconId = when (this) {
    PdfToolType.MERGE -> ApexIconId.MERGE
    PdfToolType.SPLIT -> ApexIconId.SPLIT
    PdfToolType.COMPRESS -> ApexIconId.COMPRESS
    PdfToolType.WATERMARK -> ApexIconId.WATERMARK
    PdfToolType.ID_CARD -> ApexIconId.ID_CARD
    PdfToolType.TIMESTAMP -> ApexIconId.TIMESTAMP
    PdfToolType.PDF_TO_IMAGES -> ApexIconId.PDF_IMAGES
    PdfToolType.PDF_TO_LONG_IMAGE -> ApexIconId.LONG_IMAGE
    PdfToolType.ADD_LOGO_WATERMARK -> ApexIconId.LOGO
    PdfToolType.REMOVE_STAMP -> ApexIconId.REMOVE_STAMP
    PdfToolType.RESTORE_PHOTO -> ApexIconId.RESTORE
    PdfToolType.SIGN_PDF -> ApexIconId.SIGN
    PdfToolType.PRINT_PDF -> ApexIconId.PRINT
    PdfToolType.OCR_EXTRACT -> ApexIconId.OCR
    PdfToolType.SCAN_QR -> ApexIconId.SCAN_QR
    PdfToolType.LOCK_PDF -> ApexIconId.LOCK
    PdfToolType.EXPORT_WORD -> ApexIconId.WORD
    PdfToolType.EXPORT_EXCEL -> ApexIconId.EXCEL
    PdfToolType.QR_GENERATE -> ApexIconId.QR_GENERATE
    PdfToolType.SPLIT_BOOK -> ApexIconId.SPLIT_BOOK
    PdfToolType.ORGANIZE_PAGES -> ApexIconId.ORGANIZE
    null -> ApexIconId.IMPORT
}

/**
 * Glossy animated ApexIcon wrapper preserving the existing AnimatedToolIcon signature.
 */
@Composable
fun AnimatedToolIcon(
    type: PdfToolType?,
    icon: ImageVector,
    tint: Color,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    appearDelayMs: Long = 0L
) {
    ApexIcon(
        id = type.toApexIconId(),
        contentDescription = null,
        modifier = modifier,
        tile = true,
        tint = tint,
        animate = pressed
    )
}
