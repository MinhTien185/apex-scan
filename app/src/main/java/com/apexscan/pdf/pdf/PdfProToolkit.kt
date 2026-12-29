package com.apexscan.pdf.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.apexscan.pdf.data.ScanDocument
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import java.io.File
import java.io.FileOutputStream

/**
 * ApexScan 4.2 (P1) Pro PDF Toolkit:
 * - Lossless Page Organizer (reorder, duplicate, delete, rotate)
 * - True Pixel-Level Redaction (burns opaque boxes into rasterized target pages so text cannot be extracted)
 * - Searchable PDF Invisible OCR Text Layer (RenderingMode.NEITHER)
 */
object PdfProToolkit {

    private fun copyUriToTemp(context: Context, uri: Uri): File {
        val temp = File.createTempFile("pro_src_", ".pdf", context.cacheDir)
        if (uri.scheme == "file" && uri.path != null) {
            File(uri.path!!).inputStream().use { input ->
                FileOutputStream(temp).use { output -> input.copyTo(output) }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { output -> input.copyTo(output) }
            } ?: error("Cannot open PDF URI.")
        }
        return temp
    }

    private fun sanitizeTitle(title: String): String {
        return title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "ApexPro" }
    }

    private fun buildScanDocument(file: File, title: String, pageCount: Int): ScanDocument {
        return ScanDocument(
            title = title,
            pdfPath = file.absolutePath,
            sha256 = PdfExporter.computeSha256(file),
            pageCount = pageCount,
            fileSizeBytes = file.length()
        )
    }

    /**
     * Reorders, duplicates, deletes, and rotates pages losslessly via PDFBox.
     */
    fun applyPagePlan(
        context: Context,
        sourceUri: Uri,
        plan: List<PagePlanItem>,
        outputTitle: String,
        outputDir: File
    ): ScanDocument {
        require(plan.isNotEmpty()) { "Page plan must contain at least one page." }
        PDFBoxResourceLoader.init(context.applicationContext)
        val tempSrc = copyUriToTemp(context, sourceUri)
        outputDir.mkdirs()
        val outFile = File(outputDir, "${sanitizeTitle(outputTitle)}.pdf")

        try {
            PDDocument.load(tempSrc).use { srcDoc ->
                PDDocument().use { dstDoc ->
                    for (item in plan) {
                        if (item.sourceIndex !in 0 until srcDoc.numberOfPages) continue
                        val srcPage = srcDoc.getPage(item.sourceIndex)
                        val imported = dstDoc.importPage(srcPage)
                        val baseRotation = srcPage.rotation
                        imported.rotation = PagePlanEngine.normalizeRotation(baseRotation + item.rotationDegrees)
                    }
                    require(dstDoc.numberOfPages > 0) { "No valid pages selected." }
                    dstDoc.save(outFile)
                    return buildScanDocument(outFile, outputTitle, dstDoc.numberOfPages)
                }
            }
        } finally {
            tempSrc.delete()
        }
    }

    /**
     * Performs true redaction: pages with redaction rects are rasterized and painted over
     * permanently so underlying text/vectors are destroyed; unaffected pages stay untouched.
     */
    fun applyTrueRedactions(
        context: Context,
        sourceUri: Uri,
        redactions: List<RedactionRect>,
        outputTitle: String,
        outputDir: File
    ): ScanDocument {
        require(redactions.isNotEmpty()) { "No redaction areas provided." }
        PDFBoxResourceLoader.init(context.applicationContext)
        val tempSrc = copyUriToTemp(context, sourceUri)
        outputDir.mkdirs()
        val outFile = File(outputDir, "${sanitizeTitle(outputTitle)}.pdf")
        val validRedactions = redactions.filter { it.pageIndex >= 0 && it.widthNorm > 0.005f && it.heightNorm > 0.005f }
        require(validRedactions.isNotEmpty()) { "No valid redaction areas provided." }
        val byPage = validRedactions.groupBy { it.pageIndex }

        try {
            ParcelFileDescriptor.open(tempSrc, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    PDDocument.load(tempSrc).use { srcDoc ->
                        PDDocument().use { dstDoc ->
                            val pageCount = srcDoc.numberOfPages
                            for (pageIdx in 0 until pageCount) {
                                val pageRects = byPage[pageIdx]
                                if (pageRects.isNullOrEmpty()) {
                                    dstDoc.importPage(srcDoc.getPage(pageIdx))
                                } else {
                                    val srcBox = srcDoc.getPage(pageIdx).mediaBox ?: PDRectangle.A4
                                    renderer.openPage(pageIdx).use { rPage ->
                                        val bmpW = (rPage.width * 2).coerceIn(800, 2200)
                                        val bmpH = (rPage.height * 2).coerceIn(800, 3000)
                                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                        val canvas = Canvas(bmp)
                                        canvas.drawColor(Color.WHITE)
                                        rPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                                        for (rr in pageRects) {
                                            paint.color = rr.fillColorArgb
                                            val left = (rr.xNorm.coerceIn(0f, 1f) * bmpW)
                                            val top = (rr.yNorm.coerceIn(0f, 1f) * bmpH)
                                            val right = ((rr.xNorm + rr.widthNorm).coerceIn(0f, 1f) * bmpW)
                                            val bottom = ((rr.yNorm + rr.heightNorm).coerceIn(0f, 1f) * bmpH)
                                            if (right > left && bottom > top) {
                                                canvas.drawRect(left, top, right, bottom, paint)
                                            }
                                        }
                                        val newPage = PDPage(PDRectangle(srcBox.width, srcBox.height))
                                        dstDoc.addPage(newPage)
                                        val pdImg = LosslessFactory.createFromImage(dstDoc, bmp)
                                        PDPageContentStream(dstDoc, newPage).use { cs ->
                                            cs.drawImage(pdImg, 0f, 0f, srcBox.width, srcBox.height)
                                        }
                                        bmp.recycle()
                                    }
                                }
                            }
                            dstDoc.save(outFile)
                            return buildScanDocument(outFile, outputTitle, dstDoc.numberOfPages)
                        }
                    }
                }
            }
        } finally {
            tempSrc.delete()
        }
    }

    /**
     * Embeds an invisible OCR text layer (RenderingMode.NEITHER) per page for searchable PDF export.
     * Characters outside WinAnsiEncoding are skipped gracefully to prevent PDFBox encoding crashes.
     */
    fun addInvisibleSearchableTextLayer(
        context: Context,
        sourceUri: Uri,
        pageTexts: Map<Int, String>,
        outputTitle: String,
        outputDir: File
    ): ScanDocument {
        PDFBoxResourceLoader.init(context.applicationContext)
        val tempSrc = copyUriToTemp(context, sourceUri)
        outputDir.mkdirs()
        val outFile = File(outputDir, "${sanitizeTitle(outputTitle)}.pdf")

        try {
            PDDocument.load(tempSrc).use { doc ->
                val font = PDType1Font.HELVETICA
                for ((pageIdx, rawText) in pageTexts) {
                    if (pageIdx !in 0 until doc.numberOfPages || rawText.isBlank()) continue
                    val safeLines = rawText
                        .replace(Regex("[^\\x20-\\x7E\\n]"), " ")
                        .lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    if (safeLines.isEmpty()) continue

                    val page = doc.getPage(pageIdx)
                    val box = page.mediaBox ?: PDRectangle.A4
                    val lineHeight = (box.height / safeLines.size.coerceAtLeast(1)).coerceIn(8f, 18f)
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        cs.setRenderingMode(RenderingMode.NEITHER)
                        cs.beginText()
                        cs.setFont(font, (lineHeight * 0.8f).coerceIn(6f, 12f))
                        var y = box.height - 24f
                        for (line in safeLines) {
                            if (y < 16f) break
                            cs.newLineAtOffset(if (y == box.height - 24f) 18f else 0f, if (y == box.height - 24f) y else -lineHeight)
                            runCatching { cs.showText(line.take(180)) }
                            y -= lineHeight
                        }
                        cs.endText()
                    }
                }
                doc.save(outFile)
                return buildScanDocument(outFile, outputTitle, doc.numberOfPages)
            }
        } finally {
            tempSrc.delete()
        }
    }
}
