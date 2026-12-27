package com.apexscan.pdf.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import com.apexscan.pdf.data.ScanDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.apexscan.pdf.image.ImageDecodeHelper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Extended offline Android PDF & image utility engine:
 * - PDF -> Multiple Gallery Images
 * - PDF -> Single Stitched Long Image
 * - Add Translucent Logo Watermark onto PDF pages
 * - Remove Faint Watermarks & Colored Stamps from PDF pages
 * - Restore / Enhance Old or Blurry Photos
 * - ID Card 2-Sided A4 Layout Generator
 * - Timestamp Watermark Overlay
 * - Stamp Hand-Drawn Signature onto PDF
 * - Native Android PrintManager PDF Printing
 */
object PdfExtendedToolkit {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    /**
     * Renders every page of a PDF to individual JPEG images inside Pictures/ApexScan.
     */
    fun pdfToImages(context: Context, pdfUri: Uri): Int {
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        var savedCount = 0
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val stamp = System.currentTimeMillis()
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmpW = (page.width * 2).coerceIn(800, 2200)
                            val bmpH = (page.height * 2).coerceIn(800, 3000)
                            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            if (!saveBitmapToGallery(context, bmp, "ApexScan_${stamp}_p${i + 1}.jpg")) error("Could not save page ${i + 1} to gallery (check storage permission).")
                            bmp.recycle()
                            savedCount++
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        return savedCount
    }

    /**
     * Stitches all pages of a PDF vertically into one seamless long JPEG image.
     */
    fun pdfToLongImage(context: Context, pdfUri: Uri): String {
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val bitmaps = mutableListOf<Bitmap>()
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val maxPages = renderer.pageCount.coerceAtMost(12)
                    val targetW = 1080
                    for (i in 0 until maxPages) {
                        renderer.openPage(i).use { page ->
                            val ratio = targetW.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                            val h = (page.height * ratio).roundToInt().coerceIn(200, 2400)
                            val bmp = Bitmap.createBitmap(targetW, h, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }

        require(bitmaps.isNotEmpty()) { "PDF has no readable pages." }
        val gap = 16
        val width = bitmaps.maxOf { it.width }
        val totalHeight = bitmaps.sumOf { it.height } + gap * (bitmaps.size - 1)
        val longBmp = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(longBmp)
        canvas.drawColor(Color.rgb(241, 245, 249))

        var y = 0
        bitmaps.forEach { b ->
            canvas.drawBitmap(b, ((width - b.width) / 2f), y.toFloat(), null)
            y += b.height + gap
            b.recycle()
        }

        val name = "ApexScan_Long_${System.currentTimeMillis()}.jpg"
        val saved = saveBitmapToGallery(context, longBmp, name)
        longBmp.recycle()
        if (!saved) error("Could not save long image to gallery (check storage permission).")
        return name
    }

    /**
     * Stamps a translucent image logo onto every page of a PDF (centered watermark).
     */
    fun addLogoWatermark(
        context: Context,
        pdfUri: Uri,
        logoUri: Uri,
        exportsDir: File,
        alpha: Int = 85,
        scaleFraction: Float = 0.36f,
        placement: com.apexscan.pdf.data.LogoPlacement = com.apexscan.pdf.data.LogoPlacement.CENTER
    ): ScanDocument {
        val logoBytes = context.contentResolver.openInputStream(logoUri)?.use { it.readBytes() }
            ?: error("Cannot read logo image.")
        val rawLogo = BitmapFactory.decodeByteArray(logoBytes, 0, logoBytes.size)
            ?: error("Invalid logo image.")

        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val outFile = buildOutFile(exportsDir, "LogoMark")
        val outDoc = PdfDocument()
        var totalPages = 0

        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    for (i in 0 until totalPages) {
                        renderer.openPage(i).use { page ->
                            val pdfW = page.width
                            val pdfH = page.height
                            val bmp = Bitmap.createBitmap((pdfW * 1.5f).toInt(), (pdfH * 1.5f).toInt(), Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val pi = PdfDocument.PageInfo.Builder(pdfW, pdfH, i + 1).create()
                            val newPage = outDoc.startPage(pi)
                            val c = newPage.canvas
                            c.drawBitmap(bmp, null, Rect(0, 0, pdfW, pdfH), null)
                            bmp.recycle()

                            val clampedScale = scaleFraction.coerceIn(0.14f, 0.72f)
                            val logoW = pdfW * clampedScale
                            val logoH = rawLogo.height * (logoW / rawLogo.width.toFloat().coerceAtLeast(1f))
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                                this.alpha = alpha.coerceIn(20, 235)
                            }
                            when (placement) {
                                com.apexscan.pdf.data.LogoPlacement.CENTER -> {
                                    val dst = RectF((pdfW - logoW) / 2f, (pdfH - logoH) / 2f, (pdfW + logoW) / 2f, (pdfH + logoH) / 2f)
                                    c.drawBitmap(rawLogo, null, dst, paint)
                                }
                                com.apexscan.pdf.data.LogoPlacement.CORNER_BR -> {
                                    val pad = 28f
                                    val cw = logoW * 0.65f
                                    val ch = logoH * 0.65f
                                    val dst = RectF(pdfW - cw - pad, pdfH - ch - pad, pdfW - pad, pdfH - pad)
                                    c.drawBitmap(rawLogo, null, dst, paint)
                                }
                                com.apexscan.pdf.data.LogoPlacement.HEADER -> {
                                    val cw = logoW * 0.72f
                                    val ch = logoH * 0.72f
                                    val dst = RectF((pdfW - cw) / 2f, 24f, (pdfW + cw) / 2f, 24f + ch)
                                    c.drawBitmap(rawLogo, null, dst, paint)
                                }
                                com.apexscan.pdf.data.LogoPlacement.TILED -> {
                                    val tw = logoW * 0.55f
                                    val th = logoH * 0.55f
                                    val stepX = (pdfW / 2.2f).coerceAtLeast(tw + 24f)
                                    val stepY = (pdfH / 3.2f).coerceAtLeast(th + 30f)
                                    c.save()
                                    c.rotate(-22f, pdfW / 2f, pdfH / 2f)
                                    var yy = -pdfH * 0.1f
                                    while (yy < pdfH * 1.15f) {
                                        var xx = -pdfW * 0.1f
                                        while (xx < pdfW * 1.15f) {
                                            c.drawBitmap(rawLogo, null, RectF(xx, yy, xx + tw, yy + th), paint)
                                            xx += stepX
                                        }
                                        yy += stepY
                                    }
                                    c.restore()
                                }
                            }
                            outDoc.finishPage(newPage)
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            rawLogo.recycle()
            temp.delete()
        }

        return ScanDocument(
            title = "LogoMark_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }

    /**
     * Removes faint grey watermarks & colored red/blue ink stamps from every page
     * while preserving dark printed text cleanly.
     */
    fun removeStampsAndWatermarks(
        context: Context,
        pdfUri: Uri,
        exportsDir: File
    ): ScanDocument {
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val outFile = buildOutFile(exportsDir, "CleanNoStamp")
        val outDoc = PdfDocument()
        var totalPages = 0

        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    for (i in 0 until totalPages) {
                        renderer.openPage(i).use { page ->
                            val pdfW = page.width
                            val pdfH = page.height
                            val bmpW = (pdfW * 1.5f).toInt().coerceIn(600, 1800)
                            val bmpH = (pdfH * 1.5f).toInt().coerceIn(600, 2400)
                            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val pixels = IntArray(bmpW * bmpH)
                            bmp.getPixels(pixels, 0, bmpW, 0, 0, bmpW, bmpH)
                            val hsv = FloatArray(3)
                            for (p in pixels.indices) {
                                val c = pixels[p]
                                val r = (c shr 16) and 0xFF
                                val g = (c shr 8) and 0xFF
                                val b = c and 0xFF
                                val lum = (r * 299 + g * 587 + b * 114) / 1000
                                Color.colorToHSV(c, hsv)
                                val isColoredStamp = hsv[1] > 0.24f && hsv[2] > 0.30f
                                val isFaintWatermark = lum > 178
                                if (isColoredStamp || isFaintWatermark) {
                                    pixels[p] = Color.WHITE
                                } else {
                                    // Deepen dark printed text slightly
                                    val dark = (lum * 0.85f).roundToInt().coerceIn(0, 255)
                                    pixels[p] = Color.rgb(dark, dark, dark)
                                }
                            }
                            bmp.setPixels(pixels, 0, bmpW, 0, 0, bmpW, bmpH)

                            val pi = PdfDocument.PageInfo.Builder(pdfW, pdfH, i + 1).create()
                            val newPage = outDoc.startPage(pi)
                            newPage.canvas.drawBitmap(bmp, null, Rect(0, 0, pdfW, pdfH), null)
                            outDoc.finishPage(newPage)
                            bmp.recycle()
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            temp.delete()
        }

        return ScanDocument(
            title = "Clean_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }

    /**
     * Restores faded / dim / low-contrast photos (contrast stretch + shadow lift + sharpen).
     */
    fun restorePhotoToGallery(context: Context, imageUri: Uri): String {
        val raw = ImageDecodeHelper.decodeOrientedBitmap(context, imageUri, maxDimensionPx = 1800)

        val w = raw.width
        val h = raw.height
        val mutable = raw.copy(Bitmap.Config.ARGB_8888, true)
        if (mutable != raw) raw.recycle()
        val pixels = IntArray(w * h)
        mutable.getPixels(pixels, 0, w, 0, 0, w, h)

        var minLum = 255
        var maxLum = 0
        for (i in pixels.indices step max(1, pixels.size / 15000)) {
            val c = pixels[i]
            val l = (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
            if (l < minLum) minLum = l
            if (l > maxLum) maxLum = l
        }
        val range = (maxLum - minLum).coerceAtLeast(32)
        val scale = 255f / range

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (((((c shr 16) and 0xFF) - minLum) * scale)).roundToInt().coerceIn(0, 255)
            val g = (((((c shr 8) and 0xFF) - minLum) * scale)).roundToInt().coerceIn(0, 255)
            val b = ((((c and 0xFF) - minLum) * scale)).roundToInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        // Crisp 4-neighbor sharpening pass
        val copy = pixels.copyOf()
        for (y in 1 until h - 1) {
            val off = y * w
            for (x in 1 until w - 1) {
                val idx = off + x
                val c = copy[idx]
                val l = copy[idx - 1]; val r = copy[idx + 1]; val u = copy[idx - w]; val d = copy[idx + w]
                val cr = (c shr 16) and 0xFF; val cg = (c shr 8) and 0xFF; val cb = c and 0xFF
                val ar = (((l shr 16) and 0xFF) + ((r shr 16) and 0xFF) + ((u shr 16) and 0xFF) + ((d shr 16) and 0xFF)) shr 2
                val ag = (((l shr 8) and 0xFF) + ((r shr 8) and 0xFF) + ((u shr 8) and 0xFF) + ((d shr 8) and 0xFF)) shr 2
                val ab = ((l and 0xFF) + (r and 0xFF) + (u and 0xFF) + (d and 0xFF)) shr 2
                val or = (cr + (cr - ar) * 0.45f).roundToInt().coerceIn(0, 255)
                val og = (cg + (cg - ag) * 0.45f).roundToInt().coerceIn(0, 255)
                val ob = (cb + (cb - ab) * 0.45f).roundToInt().coerceIn(0, 255)
                pixels[idx] = (0xFF shl 24) or (or shl 16) or (og shl 8) or ob
            }
        }

        mutable.setPixels(pixels, 0, w, 0, 0, w, h)
        val name = "ApexScan_Restored_${System.currentTimeMillis()}.jpg"
        val saved = saveBitmapToGallery(context, mutable, name)
        mutable.recycle()
        if (!saved) error("Could not save image to gallery (check storage permission).")
        return name
    }

    /**
     * Combines 2 ID card photos (front & back) neatly centered on a single A4 PDF page.
     */
    fun createIdCardPdf(
        context: Context,
        frontUri: Uri,
        backUri: Uri?,
        exportsDir: File
    ): ScanDocument {
        val frontBmp = ImageDecodeHelper.decodeOrientedBitmap(context, frontUri, maxDimensionPx = 1800)
        val backBmp = backUri?.let { u ->
            ImageDecodeHelper.decodeOrientedBitmap(context, u, maxDimensionPx = 1800)
        }

        val outFile = buildOutFile(exportsDir, "IDCard")
        val doc = PdfDocument()
        try {
            val pi = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create()
            val page = doc.startPage(pi)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val slotW = A4_WIDTH_PT * 0.72f
            val slotH = A4_HEIGHT_PT * 0.30f
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1.5f
            }

            fun drawSlot(bmp: Bitmap, centerY: Float) {
                val scale = min(slotW / bmp.width.toFloat(), slotH / bmp.height.toFloat())
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                val left = (A4_WIDTH_PT - dw) / 2f
                val top = centerY - dh / 2f
                val rect = RectF(left, top, left + dw, top + dh)
                canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                canvas.drawRect(rect, borderPaint)
            }

            drawSlot(frontBmp, A4_HEIGHT_PT * 0.31f)
            backBmp?.let { drawSlot(it, A4_HEIGHT_PT * 0.69f) }

            doc.finishPage(page)
            FileOutputStream(outFile).use { doc.writeTo(it) }
        } finally {
            doc.close()
            frontBmp.recycle()
            backBmp?.recycle()
        }

        return ScanDocument(
            title = "IDCard_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = 1,
            fileSizeBytes = outFile.length()
        )
    }

    /**
     * Stamps current date/time verification watermark onto every page of a PDF.
     */
    fun addTimestampToPdf(
        context: Context,
        pdfUri: Uri,
        exportsDir: File
    ): ScanDocument {
        val label = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        return PdfToolkit.watermarkPdf(context, pdfUri, label, "Timestamp_${System.currentTimeMillis() % 100000}", exportsDir)
    }

    /**
     * Stamps a hand-drawn signature PNG bitmap onto the bottom-right corner of the last page.
     */
    /**
     * Stamps a hand-drawn signature PNG bitmap as a PDFBox overlay layer
     * so original PDF text stays selectable and searchable.
     */
    fun stampSignatureOnPdf(
        context: Context,
        pdfUri: Uri,
        signatureBitmap: Bitmap,
        exportsDir: File,
        placement: com.apexscan.pdf.data.SignaturePlacement = com.apexscan.pdf.data.SignaturePlacement.BOTTOM_RIGHT,
        widthFraction: Float = 0.28f
    ): ScanDocument {
        PDFBoxResourceLoader.init(context.applicationContext)
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val outFile = buildOutFile(exportsDir, "Signed")
        var totalPages = 0

        try {
            PDDocument.load(temp).use { doc ->
                totalPages = doc.numberOfPages
                require(totalPages > 0) { "PDF has no readable pages." }
                val targetPage = doc.getPage(totalPages - 1)
                val mediaBox = targetPage.mediaBox
                val pdfW = mediaBox.width
                val pdfH = mediaBox.height

                val sigW = pdfW * widthFraction.coerceIn(0.14f, 0.50f)
                val sigH = sigW * (signatureBitmap.height.toFloat() / signatureBitmap.width.toFloat().coerceAtLeast(1f))
                val x = (pdfW * placement.xFrac).coerceIn(16f, (pdfW - sigW - 16f).coerceAtLeast(16f))
                // PDFBox origin is bottom-left, invert Y from top-down fraction
                val topY = (pdfH * placement.yFrac).coerceIn(16f, (pdfH - sigH - 16f).coerceAtLeast(16f))
                val y = (pdfH - topY - sigH).coerceIn(16f, (pdfH - sigH - 16f).coerceAtLeast(16f))

                val pdImage = LosslessFactory.createFromImage(doc, signatureBitmap)
                PDPageContentStream(
                    doc,
                    targetPage,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true
                ).use { cs ->
                    cs.drawImage(pdImage, x, y, sigW, sigH)
                }
                doc.save(outFile)
            }
        } finally {
            temp.delete()
        }

        return ScanDocument(
            title = "Signed_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }

    /**
     * Launches Android native system Print dialog for any PDF.
     */
    fun printPdf(context: Context, pdfUri: Uri, jobName: String = "ApexScan PDF") {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    context.contentResolver.openInputStream(pdfUri)?.use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ApexScan")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = runCatching { resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) }.getOrNull()
            ?: return false
        return try {
            val stream = resolver.openOutputStream(uri) ?: run {
                runCatching { resolver.delete(uri, null, null) }
                return false
            }
            val compressed = stream.use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out) }
            if (!compressed) {
                runCatching { resolver.delete(uri, null, null) }
                return false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    private fun copyUriToTemp(context: Context, uri: Uri, suffix: String): File? = runCatching {
        val temp = File.createTempFile("apex_ext_", suffix, context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return null
        temp
    }.getOrNull()

    private fun buildOutFile(exportsDir: File, prefix: String): File {
        return File(exportsDir.apply { mkdirs() }, "${prefix}_${System.currentTimeMillis()}.pdf")
    }

    data class PlacedSignatureSpec(
        val bitmap: Bitmap,
        val pageIndex: Int,
        val xFraction: Float,
        val yFraction: Float,
        val widthFraction: Float
    )

    fun stampMultipleSignaturesOnPdf(
        context: Context,
        pdfUri: Uri,
        placements: List<PlacedSignatureSpec>,
        exportsDir: File
    ): ScanDocument {
        require(placements.isNotEmpty()) { "At least one signature placement is required." }
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val outFile = buildOutFile(exportsDir, "Signed")
        val outDoc = PdfDocument()
        var totalPages = 0
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    for (i in 0 until totalPages) {
                        renderer.openPage(i).use { page ->
                            val pdfW = page.width
                            val pdfH = page.height
                            val bmp = Bitmap.createBitmap((pdfW * 1.5f).toInt(), (pdfH * 1.5f).toInt(), Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val pi = PdfDocument.PageInfo.Builder(pdfW, pdfH, i + 1).create()
                            val newPage = outDoc.startPage(pi)
                            newPage.canvas.drawBitmap(bmp, null, Rect(0, 0, pdfW, pdfH), null)
                            bmp.recycle()

                            placements.filter { it.pageIndex == i }.forEach { spec ->
                                val sigW = pdfW * spec.widthFraction.coerceIn(0.12f, 0.55f)
                                val sigH = sigW * (spec.bitmap.height.toFloat() / spec.bitmap.width.toFloat().coerceAtLeast(1f))
                                val left = (pdfW * spec.xFraction).coerceIn(8f, (pdfW - sigW - 8f).coerceAtLeast(8f))
                                val top = (pdfH * spec.yFraction).coerceIn(8f, (pdfH - sigH - 8f).coerceAtLeast(8f))
                                newPage.canvas.drawBitmap(
                                    spec.bitmap,
                                    null,
                                    RectF(left, top, left + sigW, top + sigH),
                                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                )
                            }
                            outDoc.finishPage(newPage)
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            temp.delete()
        }
        return ScanDocument(
            title = "Signed_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }

    data class PdfOverlaySpec(
        val pageIndex: Int,
        val bitmap: Bitmap,
        val xFraction: Float,
        val yFraction: Float,
        val widthFraction: Float,
        val opacity: Float = 1f,
        val cropLeftFrac: Float = 0f,
        val cropRightFrac: Float = 1f
    )

    /**
     * Vector-preserving PDFBox engine for applying multiple signatures, full stamps,
     * and split/seal stamps (dấu giáp lai) with custom horizontal crop ratios in one pass.
     */
    fun applyOverlaysToPdf(
        context: Context,
        pdfUri: Uri,
        overlays: List<PdfOverlaySpec>,
        exportsDir: File,
        titlePrefix: String = "Signed"
    ): ScanDocument {
        require(overlays.isNotEmpty()) { "At least one signature or stamp is required." }
        PDFBoxResourceLoader.init(context.applicationContext)
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val outFile = buildOutFile(exportsDir, titlePrefix)
        var totalPages = 0
        val tempBitmaps = mutableListOf<Bitmap>()

        try {
            PDDocument.load(temp).use { doc ->
                totalPages = doc.numberOfPages
                require(totalPages > 0) { "PDF has no readable pages." }

                overlays.groupBy { it.pageIndex }.forEach { (pageIdx, items) ->
                    if (pageIdx !in 0 until totalPages) return@forEach
                    val page = doc.getPage(pageIdx)
                    val mediaBox = page.mediaBox
                    val pdfW = mediaBox.width
                    val pdfH = mediaBox.height

                    PDPageContentStream(
                        doc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { cs ->
                        items.forEach { spec ->
                            val leftF = spec.cropLeftFrac.coerceIn(0f, 0.98f)
                            val rightF = spec.cropRightFrac.coerceIn(leftF + 0.02f, 1f)
                            val srcBmp = spec.bitmap
                            val drawBmp = if (leftF > 0.001f || rightF < 0.999f) {
                                val cropX = (srcBmp.width * leftF).toInt().coerceIn(0, srcBmp.width - 1)
                                val cropW = (srcBmp.width * (rightF - leftF)).toInt().coerceIn(1, srcBmp.width - cropX)
                                Bitmap.createBitmap(srcBmp, cropX, 0, cropW, srcBmp.height).also {
                                    tempBitmaps.add(it)
                                }
                            } else {
                                srcBmp
                            }

                            val fullW = pdfW * spec.widthFraction.coerceIn(0.08f, 0.80f)
                            val drawW = fullW * (rightF - leftF)
                            val drawH = fullW * (srcBmp.height.toFloat() / srcBmp.width.toFloat().coerceAtLeast(1f))

                            val clampedX = (pdfW * spec.xFraction).coerceIn(0f, (pdfW - drawW).coerceAtLeast(0f))
                            val topY = (pdfH * spec.yFraction).coerceIn(0f, (pdfH - drawH).coerceAtLeast(0f))
                            val pdfY = (pdfH - topY - drawH).coerceIn(0f, (pdfH - drawH).coerceAtLeast(0f))

                            val pdImage = LosslessFactory.createFromImage(doc, drawBmp)
                            val alpha = spec.opacity.coerceIn(0.1f, 1f)
                            if (alpha < 0.99f) {
                                cs.saveGraphicsState()
                                val gs = PDExtendedGraphicsState()
                                gs.nonStrokingAlphaConstant = alpha
                                cs.setGraphicsStateParameters(gs)
                                cs.drawImage(pdImage, clampedX, pdfY, drawW, drawH)
                                cs.restoreGraphicsState()
                            } else {
                                cs.drawImage(pdImage, clampedX, pdfY, drawW, drawH)
                            }
                        }
                    }
                }
                doc.save(outFile)
            }
        } finally {
            tempBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            temp.delete()
        }

        return ScanDocument(
            title = "${titlePrefix}_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = totalPages,
            fileSizeBytes = outFile.length()
        )
    }
}
