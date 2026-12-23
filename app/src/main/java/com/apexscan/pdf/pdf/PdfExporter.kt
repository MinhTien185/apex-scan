package com.apexscan.pdf.pdf

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import com.apexscan.pdf.data.PdfMarginMode
import com.apexscan.pdf.data.PdfPageSize
import com.apexscan.pdf.data.PdfQuality
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.image.PaperFilterProcessor
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.min

/**
 * Generates customizable multi-page PDF documents (A4 / Letter / Fit Image,
 * custom margins, resolution quality, optional subtle page numbering) + SHA-256 hash.
 */
object PdfExporter {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val LETTER_WIDTH_PT = 612
    private const val LETTER_HEIGHT_PT = 792

    fun exportToPdf(
        pages: List<ScannedPage>,
        title: String,
        exportsDir: File,
        tempDir: File,
        pageSize: PdfPageSize = PdfPageSize.A4,
        marginMode: PdfMarginMode = PdfMarginMode.MEDIUM,
        quality: PdfQuality = PdfQuality.BALANCED,
        showPageNumbers: Boolean = true
    ): ScanDocument {
        require(pages.isNotEmpty()) { "At least one page is required." }

        val safeTitle = title
            .trim()
            .ifBlank { "ApexScan_${System.currentTimeMillis()}" }
            .replace(Regex("""[\/:*?"<>|]"""), "_")

        val outFile = File(exportsDir.apply { mkdirs() }, "${safeTitle}_${System.currentTimeMillis()}.pdf")
        val pdfDocument = PdfDocument()
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 100, 116, 139)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }

        try {
            pages.forEachIndexed { index, page ->
                val target = File(tempDir, "pdf_page_${index}.jpg").absolutePath
                PaperFilterProcessor.processToFile(
                    sourcePath = page.originalPath,
                    outputPath = target,
                    filter = page.filter,
                    rotationDegrees = page.rotationDegrees,
                    cropQuad = page.cropQuad,
                    warpParams = page.warpParams,
                    fillMode = page.fillMode,
                    fillPadding = page.fillPadding,
                    fillAspect = page.fillAspect
                )

                val bitmap = PaperFilterProcessor.loadNormalizedBitmap(target, quality.maxDimPx)
                    ?: return@forEachIndexed

                val isLandscape = bitmap.width > bitmap.height
                val (pageWidth, pageHeight) = when (pageSize) {
                    PdfPageSize.A4 -> if (isLandscape) A4_HEIGHT_PT to A4_WIDTH_PT else A4_WIDTH_PT to A4_HEIGHT_PT
                    PdfPageSize.LETTER -> if (isLandscape) LETTER_HEIGHT_PT to LETTER_WIDTH_PT else LETTER_WIDTH_PT to LETTER_HEIGHT_PT
                    PdfPageSize.FIT_IMAGE -> {
                        val maxSide = 842f
                        val scaleFit = min(maxSide / bitmap.width.toFloat(), maxSide / bitmap.height.toFloat())
                        (bitmap.width * scaleFit).toInt().coerceAtLeast(240) to
                            (bitmap.height * scaleFit).toInt().coerceAtLeast(240)
                    }
                }

                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                val pdfPage = pdfDocument.startPage(pageInfo)
                val canvas = pdfPage.canvas
                canvas.drawColor(Color.WHITE)

                val margin = if (pageSize == PdfPageSize.FIT_IMAGE) 0f else marginMode.marginPt
                val bottomReserve = if (showPageNumbers && pageSize != PdfPageSize.FIT_IMAGE) 18f else 0f
                val availW = (pageWidth - margin * 2).coerceAtLeast(100f)
                val availH = (pageHeight - margin * 2 - bottomReserve).coerceAtLeast(100f)
                val scale = min(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                val drawW = (bitmap.width * scale).toInt()
                val drawH = (bitmap.height * scale).toInt()
                val left = (pageWidth - drawW) / 2
                val top = ((pageHeight - bottomReserve - drawH) / 2f).toInt()

                canvas.drawBitmap(bitmap, null, Rect(left, top, left + drawW, top + drawH), null)

                if (showPageNumbers && pageSize != PdfPageSize.FIT_IMAGE) {
                    canvas.drawText(
                        "${index + 1} / ${pages.size}",
                        pageWidth / 2f,
                        pageHeight - 10f,
                        footerPaint
                    )
                }

                pdfDocument.finishPage(pdfPage)
                bitmap.recycle()
            }

            FileOutputStream(outFile).use { stream ->
                pdfDocument.writeTo(stream)
            }
        } finally {
            pdfDocument.close()
        }

        val sha256 = computeSha256(outFile)
        return ScanDocument(
            title = safeTitle,
            pdfPath = outFile.absolutePath,
            sha256 = sha256,
            pageCount = pages.size,
            fileSizeBytes = outFile.length()
        )
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
