package com.apexscan.pdf.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.apexscan.pdf.image.DocumentEnhancementMath
import java.io.File
import java.io.FileOutputStream

/**
 * Splits wide two-page book spreads into separate left & right portrait pages
 * with optional spine gutter trimming (inspired by camscan).
 */
object BookSpreadSplitter {
    fun splitDoublePagePdf(
        context: Context,
        sourceUri: Uri,
        spineTrimFraction: Float = 0.015f,
        outputName: String = "BookSplit_${System.currentTimeMillis() % 100000}.pdf"
    ): File {
        val tempIn = File.createTempFile("book_in_", ".pdf", context.cacheDir)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(tempIn).use { output -> input.copyTo(output) }
        } ?: error("Cannot open source PDF.")

        val outFile = File(context.getExternalFilesDir(null) ?: context.filesDir, outputName)
        val outDoc = PdfDocument()
        try {
            ParcelFileDescriptor.open(tempIn, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    var outPageNum = 1
                    val trim = spineTrimFraction.coerceIn(0f, 0.08f)
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val w = (page.width * 2).coerceIn(720, 2200)
                            val h = (page.height * 2).coerceIn(720, 2200)
                            val fullBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(fullBmp).drawColor(Color.WHITE)
                            page.render(fullBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            if (w > h * 1.15f) {
                                // Wide spread -> split into Left & Right pages with gutter trim
                                val spreadPixels = IntArray(w * h)
                                fullBmp.getPixels(spreadPixels, 0, w, 0, 0, w, h)
                                val half = DocumentEnhancementMath.detectBookGutterX(spreadPixels, w, h)
                                val trimPx = (w * trim).toInt()
                                val leftW = (half - trimPx).coerceAtLeast(1)
                                val rightX = (half + trimPx).coerceAtMost(w - 1)
                                val rightW = (w - rightX).coerceAtLeast(1)

                                val leftBmp = Bitmap.createBitmap(fullBmp, 0, 0, leftW, h)
                                writeBitmapPage(outDoc, leftBmp, outPageNum++)
                                leftBmp.recycle()

                                val rightBmp = Bitmap.createBitmap(fullBmp, rightX, 0, rightW, h)
                                writeBitmapPage(outDoc, rightBmp, outPageNum++)
                                rightBmp.recycle()
                            } else {
                                writeBitmapPage(outDoc, fullBmp, outPageNum++)
                            }
                            fullBmp.recycle()
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outDoc.writeTo(it) }
        } finally {
            outDoc.close()
            tempIn.delete()
        }
        return outFile
    }

    private fun writeBitmapPage(doc: PdfDocument, bmp: Bitmap, pageNum: Int) {
        val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pageNum).create()
        val page = doc.startPage(info)
        page.canvas.drawColor(Color.WHITE)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        doc.finishPage(page)
    }
}
