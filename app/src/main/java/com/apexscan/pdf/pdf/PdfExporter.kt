package com.apexscan.pdf.pdf

import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.image.PaperFilterProcessor
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.min

/**
 * Generates crisp A4 multi-page PDF documents and computes SHA-256 integrity hashes.
 */
object PdfExporter {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    fun exportToPdf(
        pages: List<ScannedPage>,
        title: String,
        exportsDir: File,
        tempDir: File
    ): ScanDocument {
        require(pages.isNotEmpty()) { "At least one page is required." }

        val safeTitle = title
            .trim()
            .ifBlank { "ApexScan_${System.currentTimeMillis()}" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")

        val outFile = File(exportsDir.apply { mkdirs() }, "${safeTitle}_${System.currentTimeMillis()}.pdf")
        val pdfDocument = PdfDocument()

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

                val bitmap = PaperFilterProcessor.loadNormalizedBitmap(target, 2000)
                    ?: return@forEachIndexed

                val pageWidth = if (bitmap.width > bitmap.height) A4_HEIGHT_PT else A4_WIDTH_PT
                val pageHeight = if (bitmap.width > bitmap.height) A4_WIDTH_PT else A4_HEIGHT_PT

                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                val pdfPage = pdfDocument.startPage(pageInfo)
                val canvas = pdfPage.canvas
                canvas.drawColor(Color.WHITE)

                val margin = 8f
                val availW = pageWidth - margin * 2
                val availH = pageHeight - margin * 2
                val scale = min(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                val drawW = (bitmap.width * scale).toInt()
                val drawH = (bitmap.height * scale).toInt()
                val left = (pageWidth - drawW) / 2
                val top = (pageHeight - drawH) / 2

                canvas.drawBitmap(bitmap, null, Rect(left, top, left + drawW, top + drawH), null)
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
