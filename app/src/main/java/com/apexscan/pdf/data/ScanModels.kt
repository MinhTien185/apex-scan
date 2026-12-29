package com.apexscan.pdf.data

import androidx.annotation.StringRes
import com.apexscan.pdf.R
import java.util.UUID

enum class CaptureMode {
    AUTO,
    MANUAL
}

enum class PdfToolType {
    // Existing core tools
    MERGE,
    SPLIT,
    COMPRESS,
    WATERMARK,
    // New v1.4.0 tools from feature request
    ID_CARD,
    TIMESTAMP,
    PDF_TO_IMAGES,
    PDF_TO_LONG_IMAGE,
    ADD_LOGO_WATERMARK,
    REMOVE_STAMP,
    RESTORE_PHOTO,
    SIGN_PDF,
    PRINT_PDF,
    OCR_EXTRACT,
    SCAN_QR,
    LOCK_PDF,
    EXPORT_WORD,
    EXPORT_EXCEL,
    QR_GENERATE,
    SPLIT_BOOK,
    ORGANIZE_PAGES
}

enum class CompressPreset(val jpegQuality: Int, val scaleFactor: Float) {
    HIGH(85, 1.8f),
    BALANCED(65, 1.4f),
    COMPACT(45, 1.0f)
}

enum class PaperFilter(@StringRes val labelRes: Int) {
    ORIGINAL(R.string.filter_original),
    MAGIC_COLOR(R.string.filter_magic_color),
    COLORED_PAPER(R.string.filter_colored_paper),
    CRISP_BW(R.string.filter_crisp_bw),
    GRAYSCALE(R.string.filter_grayscale),
    WARM_PAPER(R.string.filter_warm_paper)
}

enum class FoldAxis(@StringRes val labelRes: Int) {
    NONE(R.string.warp_axis_none),
    VERTICAL(R.string.warp_axis_vertical),
    HORIZONTAL(R.string.warp_axis_horizontal)
}

data class WarpAxisItem(
    val id: String = UUID.randomUUID().toString(),
    val axis: FoldAxis = FoldAxis.VERTICAL,
    val position: Float = 0.5f,
    val curvature: Float = 0.0f,
    val influence: Float = 0.26f
)

data class WarpParams(
    val axes: List<WarpAxisItem> = emptyList()
) {
    val hasActiveWarp: Boolean
        get() = axes.any { it.axis != FoldAxis.NONE && kotlin.math.abs(it.curvature) > 0.005f }
}

enum class FillMode(@StringRes val labelRes: Int) {
    NONE(R.string.fill_mode_none),
    PAPER_COLOR(R.string.fill_mode_paper),
    WHITE(R.string.fill_mode_white)
}

enum class CanvasAspect(@StringRes val labelRes: Int) {
    FIT(R.string.aspect_fit),
    A4_PORTRAIT(R.string.aspect_a4_portrait),
    A4_LANDSCAPE(R.string.aspect_a4_landscape)
}

data class QuadPoints(
    val topLeftX: Float = 0.08f,
    val topLeftY: Float = 0.12f,
    val topRightX: Float = 0.92f,
    val topRightY: Float = 0.12f,
    val bottomRightX: Float = 0.92f,
    val bottomRightY: Float = 0.88f,
    val bottomLeftX: Float = 0.08f,
    val bottomLeftY: Float = 0.88f
) {
    companion object {
        val FULL = QuadPoints(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
    }
}

data class ScannedPage(
    val id: String = UUID.randomUUID().toString(),
    val originalPath: String,
    val processedPath: String? = null,
    val filter: PaperFilter = PaperFilter.MAGIC_COLOR,
    val rotationDegrees: Int = 0,
    val cropQuad: QuadPoints = QuadPoints.FULL,
    val warpParams: WarpParams = WarpParams(),
    val fillMode: FillMode = FillMode.PAPER_COLOR,
    val fillPadding: Float = 0.0f,
    val fillAspect: CanvasAspect = CanvasAspect.FIT
)

data class ScanDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val pdfPath: String,
    val sha256: String,
    val pageCount: Int,
    val fileSizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val folder: String = "",
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMillis: Long = 0L
)

sealed interface AppScreen {
    data object Home : AppScreen
    data object Camera : AppScreen
    data object Review : AppScreen
    data class Transform(val pageIndex: Int) : AppScreen
    data object SignaturePad : AppScreen
    data class PdfPreview(val document: ScanDocument) : AppScreen
    data class PdfPlacement(
        val pdfUriString: String,
        val initialMode: String = "SIGN"
    ) : AppScreen
    data class PdfOrganizer(val pdfUriString: String) : AppScreen
}
