package com.apexscan.pdf.ui.screens.viewer

import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.ui.components.ApexIconId

/**
 * Shared mapping so every PDF viewer uses the exact same ApexIcons glyphs
 * as the Home, Files, and Tools screens.
 */
fun viewerLabelToApexIcon(labelRes: Int): ApexIconId? = when (labelRes) {
    R.string.tool_to_word -> ApexIconId.WORD
    R.string.tool_to_excel -> ApexIconId.EXCEL
    R.string.tool_pdf_to_img -> ApexIconId.PDF_IMAGES
    R.string.tool_compress -> ApexIconId.COMPRESS
    R.string.tool_lock_pdf -> ApexIconId.LOCK
    R.string.tool_split -> ApexIconId.SPLIT
    R.string.tool_stamp_short, R.string.tool_remove_stamp -> ApexIconId.REMOVE_STAMP
    R.string.tool_sign_pdf, R.string.tool_sign_short, R.string.viewer_fill_sign -> ApexIconId.SIGN
    R.string.tool_logo_short -> ApexIconId.LOGO
    R.string.viewer_watermark -> ApexIconId.WATERMARK
    R.string.tool_print -> ApexIconId.PRINT
    R.string.viewer_download -> ApexIconId.DOWNLOAD
    R.string.viewer_search_hint -> ApexIconId.SEARCH
    R.string.action_share -> ApexIconId.SHARE
    R.string.viewer_pages, R.string.viewer_tools -> ApexIconId.GRID
    R.string.viewer_edit_pdf -> ApexIconId.EDIT
    R.string.viewer_extract_text -> ApexIconId.OCR
    R.string.viewer_section_convert -> ApexIconId.CONVERT
    else -> null
}

fun viewerToolToApexIcon(tool: PdfToolType): ApexIconId = when (tool) {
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
}
