package com.apexscan.pdf.data

import androidx.annotation.StringRes
import com.apexscan.pdf.R
import java.util.UUID

enum class CaptureMode {
    AUTO,
    MANUAL
}

enum class PdfToolType {
    MERGE,
    SPLIT,
    COMPRESS,
    WATERMARK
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

data class WarpParams(
    val axis: FoldAxis = FoldAxis.NONE,
    val curvature: Float = 0f,       // -1f..1f (negative = concave crease, positive = convex bulge)
    val creasePosition: Float = 0.5f // 0.2f..0.8f along the perpendicular axis
)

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
    val createdAtMillis: Long = System.currentTimeMillis()
)

sealed interface AppScreen {
    data object Home : AppScreen
    data object Camera : AppScreen
    data object Review : AppScreen
    data class Transform(val pageIndex: Int) : AppScreen
}
