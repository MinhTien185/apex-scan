package com.apexscan.pdf.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.apexscan.pdf.data.CompressPreset
import com.apexscan.pdf.data.ScanDocument
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Native Android Quick PDF Toolkit built on PdfRenderer + PdfDocument.
 * Supports: Merge, Split/Extract Range, Compress (JPEG optimization), and Diagonal Watermark.
 */
object PdfToolkit {

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        return String.format(Locale.US, "%.2f MB", kb / 1024.0)
    }

    fun getUriSizeBytes(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L)
    }

    fun getPdfPageCount(context: Context, uri: Uri): Int {
        val temp = copyUriToTempPdf(context, uri) ?: return 0
        return try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        } catch (_: Exception) {
            0
        } finally {
            temp.delete()
        }
    }

    /**
     * Parses ranges like "1-3, 5, 7-9" into sorted unique 0-based page indices.
     */
    fun parsePageRange(expr: String, maxPages: Int): List<Int> {
        if (maxPages <= 0) return emptyList()
        val result = linkedSetOf<Int>()
        expr.split(",", ";", " ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { token ->
                if (token.contains("-")) {
                    val parts = token.split("-")
                    if (parts.size == 2) {
                        val start = parts[0].trim().toIntOrNull()
                        val end = parts[1].trim().toIntOrNull()
                        if (start != null && end != null && start >= 1 && end >= start) {
                            val clampedEnd = end.coerceAtMost(maxPages)
                            for (p in start..clampedEnd) result.add(p - 1)
                        }
                    }
                } else {
                    val single = token.toIntOrNull()
                    if (single != null && single in 1..maxPages) {
                        result.add(single - 1)
                    }
                }
            }
        return result.toList()
    }

    /**
     * Vector-preserving merge via PDFBox so selectable/searchable text stays intact.
     */
    fun mergePdfs(
        context: Context,
        uris: List<Uri>,
        outputTitle: String,
        exportsDir: File
    ): ScanDocument {
        require(uris.size >= 2) { "At least 2 PDF files are required." }
        PDFBoxResourceLoader.init(context.applicationContext)
        val outFile = buildOutputFile(exportsDir, outputTitle)
        val tempFiles = mutableListOf<File>()
        var totalPages = 0

        try {
            val merger = PDFMergerUtility()
            merger.destinationFileName = outFile.absolutePath
            uris.forEach { uri ->
                val temp = copyUriToTempPdf(context, uri) ?: return@forEach
                tempFiles.add(temp)
                merger.addSource(temp)
            }
            require(tempFiles.isNotEmpty()) { "No readable PDF files found." }
            merger.mergeDocuments(null)

            PDDocument.load(outFile).use { merged ->
                totalPages = merged.numberOfPages
            }
            require(totalPages > 0) { "No readable pages found." }
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }

        return ScanDocument(
            title = outputTitle,
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }

    /**
     * Vector-preserving split/extract via PDFBox so selectable/searchable text stays intact.
     */
    fun splitPdf(
        context: Context,
        uri: Uri,
        pageRangeExpr: String,
        outputTitle: String,
        exportsDir: File
    ): ScanDocument {
        PDFBoxResourceLoader.init(context.applicationContext)
        val temp = copyUriToTempPdf(context, uri) ?: error("Unable to read PDF.")
        val outFile = buildOutputFile(exportsDir, outputTitle)
        var written = 0

        try {
            PDDocument.load(temp).use { src ->
                val indices = parsePageRange(pageRangeExpr, src.numberOfPages)
                require(indices.isNotEmpty()) { "Invalid page range." }
                PDDocument().use { dst ->
                    indices.forEach { pageIdx ->
                        dst.importPage(src.getPage(pageIdx))
                        written++
                    }
                    dst.save(outFile)
                }
            }
        } finally {
            temp.delete()
        }

        return ScanDocument(
            title = outputTitle,
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = written,
            fileSizeBytes = outFile.length()
        )
    }

    fun compressPdf(
        context: Context,
        uri: Uri,
        preset: CompressPreset,
        outputTitle: String,
        exportsDir: File
    ): Pair<ScanDocument, Long> {
        val originalSize = getUriSizeBytes(context, uri)
        val temp = copyUriToTempPdf(context, uri) ?: error("Unable to read PDF.")
        val outFile = buildOutputFile(exportsDir, outputTitle)
        val outDoc = PdfDocument()
        var totalPages = 0

        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    for (i in 0 until totalPages) {
                        renderPageIntoPdf(
                            renderer,
                            i,
                            outDoc,
                            i + 1,
                            scale = preset.scaleFactor,
                            jpegQuality = preset.jpegQuality
                        )
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            temp.delete()
        }

        // Guard against bloating text-only/vector PDFs when rasterizing increases file size
        if (originalSize > 0L && outFile.length() >= originalSize) {
            runCatching {
                copyUriToTempPdf(context, uri)?.let { origTemp ->
                    origTemp.copyTo(outFile, overwrite = true)
                    origTemp.delete()
                }
            }
        }

        val doc = ScanDocument(
            title = outputTitle,
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
        return doc to originalSize
    }

    fun watermarkPdf(
        context: Context,
        uri: Uri,
        watermarkText: String,
        outputTitle: String,
        exportsDir: File
    ): ScanDocument {
        val label = watermarkText.trim().ifBlank { "CONFIDENTIAL" }
        val temp = copyUriToTempPdf(context, uri) ?: error("Unable to read PDF.")
        val outFile = buildOutputFile(exportsDir, outputTitle)
        val outDoc = PdfDocument()
        var totalPages = 0

        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    for (i in 0 until totalPages) {
                        renderPageIntoPdf(
                            renderer = renderer,
                            pageIndex = i,
                            outDoc = outDoc,
                            newPageNumber = i + 1,
                            scale = 1.6f,
                            jpegQuality = 88,
                            watermarkText = label
                        )
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            temp.delete()
        }

        return ScanDocument(
            title = outputTitle,
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }

    private fun renderPageIntoPdf(
        renderer: PdfRenderer,
        pageIndex: Int,
        outDoc: PdfDocument,
        newPageNumber: Int,
        scale: Float,
        jpegQuality: Int,
        watermarkText: String? = null
    ) {
        renderer.openPage(pageIndex).use { srcPage ->
            val pdfW = srcPage.width
            val pdfH = srcPage.height
            val bmpW = (pdfW * scale).toInt().coerceIn(480, 2200)
            val bmpH = (pdfH * scale).toInt().coerceIn(480, 3000)

            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            val whiteCanvas = Canvas(bitmap)
            whiteCanvas.drawColor(Color.WHITE)
            srcPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(30, 95), stream)
            bitmap.recycle()
            val bytes = stream.toByteArray()
            val compressedBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

            val pageInfo = PdfDocument.PageInfo.Builder(pdfW, pdfH, newPageNumber).create()
            val newPage = outDoc.startPage(pageInfo)
            val canvas = newPage.canvas
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(
                compressedBmp,
                null,
                android.graphics.Rect(0, 0, pdfW, pdfH),
                null
            )

            if (!watermarkText.isNullOrBlank()) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(68, 15, 23, 42)
                    textSize = (minOf(pdfW, pdfH) * 0.088f).coerceIn(28f, 76f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.save()
                canvas.rotate(-32f, pdfW / 2f, pdfH / 2f)
                canvas.drawText(watermarkText.uppercase(Locale.getDefault()), pdfW / 2f, pdfH / 2f, paint)
                canvas.drawText(watermarkText.uppercase(Locale.getDefault()), pdfW / 2f, pdfH * 0.22f, paint)
                canvas.drawText(watermarkText.uppercase(Locale.getDefault()), pdfW / 2f, pdfH * 0.78f, paint)
                canvas.restore()
            }

            outDoc.finishPage(newPage)
            compressedBmp.recycle()
        }
    }

    private fun copyUriToTempPdf(context: Context, uri: Uri): File? = runCatching {
        val temp = File.createTempFile("apex_pdf_", ".pdf", context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return null
        temp
    }.getOrNull()

    private fun buildOutputFile(exportsDir: File, title: String): File {
        val safe = title.trim().ifBlank { "ApexScan" }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        return File(exportsDir.apply { mkdirs() }, "${safe}_${System.currentTimeMillis()}.pdf")
    }
}
