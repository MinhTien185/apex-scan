package com.apexscan.pdf.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.apexscan.pdf.data.CanvasAspect
import com.apexscan.pdf.data.FillMode
import com.apexscan.pdf.data.PaperFilter
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.WarpParams
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Optimized document image processor for white, colored, pastel, and aged papers.
 * Uses fast inline bit-shifting + outlier-rejected paper white-balance + integral thresholding.
 */
object PaperFilterProcessor {

    fun loadNormalizedBitmap(path: String, maxDimension: Int = 2000): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return null
        val exifRotation = readExifRotation(path)
        return if (exifRotation != 0) rotateBitmap(raw, exifRotation) else raw
    }

    fun processToFile(
        sourcePath: String,
        outputPath: String,
        filter: PaperFilter,
        rotationDegrees: Int,
        cropQuad: QuadPoints,
        warpParams: WarpParams = WarpParams(),
        fillMode: FillMode = FillMode.PAPER_COLOR,
        fillPadding: Float = 0f,
        fillAspect: CanvasAspect = CanvasAspect.FIT,
        maxDimension: Int = 1800
    ): File? {
        val source = loadNormalizedBitmap(sourcePath, maxDimension) ?: return null
        val transformed = SurfaceWarpEngine.processGeometry(
            source = source,
            cropQuad = cropQuad,
            warpParams = warpParams,
            fillMode = fillMode,
            fillPadding = fillPadding,
            fillAspect = fillAspect
        )
        if (transformed != source) source.recycle()

        val rotated = if (rotationDegrees % 360 != 0) {
            val r = rotateBitmap(transformed, rotationDegrees)
            if (r != transformed) transformed.recycle()
            r
        } else {
            transformed
        }

        val filtered = applyFilter(rotated, filter)
        if (filtered != rotated) rotated.recycle()

        val outFile = File(outputPath).apply { parentFile?.mkdirs() }
        FileOutputStream(outFile).use { out ->
            filtered.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        filtered.recycle()
        return outFile
    }

    fun applyFilter(src: Bitmap, filter: PaperFilter): Bitmap {
        if (filter == PaperFilter.ORIGINAL) return src.copy(Bitmap.Config.ARGB_8888, false)

        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        when (filter) {
            PaperFilter.ORIGINAL -> Unit
            PaperFilter.MAGIC_COLOR -> {
                applyMagicColor(pixels, src)
                applyFastUnsharpMask(pixels, w, h, 0.35f)
            }
            PaperFilter.COLORED_PAPER -> {
                applyColoredPaperEnhance(pixels)
                applyFastUnsharpMask(pixels, w, h, 0.28f)
            }
            PaperFilter.CRISP_BW -> applyAdaptiveThreshold(pixels, w, h)
            PaperFilter.GRAYSCALE -> applyGrayscale(pixels)
            PaperFilter.WARM_PAPER -> applyWarmPaperRestore(pixels)
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyMagicColor(pixels: IntArray, src: Bitmap) {
        val bg = SurfaceWarpEngine.samplePaperBackgroundColor(src)
        val br = max(125, (bg shr 16) and 0xFF)
        val bgC = max(125, (bg shr 8) and 0xFF)
        val bb = max(125, bg and 0xFF)
        val scaleR = 248f / br
        val scaleG = 248f / bgC
        val scaleB = 248f / bb

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = contrastAdjust((((c shr 16) and 0xFF) * scaleR).roundToInt().coerceIn(0, 255), 1.26f)
            val g = contrastAdjust((((c shr 8) and 0xFF) * scaleG).roundToInt().coerceIn(0, 255), 1.26f)
            val b = contrastAdjust(((c and 0xFF) * scaleB).roundToInt().coerceIn(0, 255), 1.26f)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun applyColoredPaperEnhance(pixels: IntArray) {
        val hsv = FloatArray(3)
        for (i in pixels.indices) {
            Color.colorToHSV(pixels[i], hsv)
            val v = hsv[2]
            hsv[2] = when {
                v < 0.44f -> (v * 0.78f).coerceIn(0f, 1f)
                v > 0.72f -> (v * 1.07f).coerceIn(0f, 1f)
                else -> v
            }
            hsv[1] = (hsv[1] * 1.18f).coerceIn(0f, 1f)
            pixels[i] = Color.HSVToColor(hsv)
        }
    }

    private fun applyAdaptiveThreshold(pixels: IntArray, w: Int, h: Int) {
        val lum = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            lum[i] = (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
        }

        val stride = w + 1
        val integral = LongArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            val rowOff = y * w
            val intCurr = (y + 1) * stride
            val intPrev = y * stride
            for (x in 0 until w) {
                rowSum += lum[rowOff + x]
                integral[intCurr + x + 1] = integral[intPrev + x + 1] + rowSum
            }
        }

        val radius = max(10, min(w, h) / 28)
        val bias = 13

        for (y in 0 until h) {
            val y1 = max(0, y - radius)
            val y2 = min(h - 1, y + radius)
            val rowOff = y * w
            val intTop = y1 * stride
            val intBot = (y2 + 1) * stride
            for (x in 0 until w) {
                val x1 = max(0, x - radius)
                val x2 = min(w - 1, x + radius)
                val area = (x2 - x1 + 1) * (y2 - y1 + 1)
                val sum = integral[intBot + x2 + 1] - integral[intTop + x2 + 1] - integral[intBot + x1] + integral[intTop + x1]
                val out = if (lum[rowOff + x] < (sum / area).toInt() - bias) 22 else 252
                pixels[rowOff + x] = (0xFF shl 24) or (out shl 16) or (out shl 8) or out
            }
        }
    }

    private fun applyGrayscale(pixels: IntArray) {
        for (i in pixels.indices) {
            val c = pixels[i]
            val l = (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
            val boosted = contrastAdjust(l, 1.18f)
            pixels[i] = (0xFF shl 24) or (boosted shl 16) or (boosted shl 8) or boosted
        }
    }

    private fun applyWarmPaperRestore(pixels: IntArray) {
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = contrastAdjust((((c shr 16) and 0xFF) * 1.04f).roundToInt().coerceIn(0, 255), 1.12f)
            val g = contrastAdjust(((c shr 8) and 0xFF), 1.12f)
            val b = contrastAdjust(((c and 0xFF) * 0.90f).roundToInt().coerceIn(0, 255), 1.12f)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    /**
     * Fast 4-neighbor unsharp mask to crisp up small Vietnamese diacritics & fine print.
     */
    private fun applyFastUnsharpMask(pixels: IntArray, w: Int, h: Int, amount: Float) {
        if (w < 4 || h < 4) return
        val copy = pixels.copyOf()
        for (y in 1 until h - 1) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val idx = rowOff + x
                val c = copy[idx]
                val l = copy[idx - 1]
                val r = copy[idx + 1]
                val u = copy[idx - w]
                val d = copy[idx + w]

                val cr = (c shr 16) and 0xFF
                val cg = (c shr 8) and 0xFF
                val cb = c and 0xFF

                val avgR = (((l shr 16) and 0xFF) + ((r shr 16) and 0xFF) + ((u shr 16) and 0xFF) + ((d shr 16) and 0xFF)) shr 2
                val avgG = (((l shr 8) and 0xFF) + ((r shr 8) and 0xFF) + ((u shr 8) and 0xFF) + ((d shr 8) and 0xFF)) shr 2
                val avgB = ((l and 0xFF) + (r and 0xFF) + (u and 0xFF) + (d and 0xFF)) shr 2

                val outR = (cr + (cr - avgR) * amount).roundToInt().coerceIn(0, 255)
                val outG = (cg + (cg - avgG) * amount).roundToInt().coerceIn(0, 255)
                val outB = (cb + (cb - avgB) * amount).roundToInt().coerceIn(0, 255)
                pixels[idx] = (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }
    }

    private fun contrastAdjust(value: Int, factor: Float): Int {
        return (((value - 128) * factor) + 128).roundToInt().coerceIn(0, 255)
    }

    fun applyPerspectiveCrop(src: Bitmap, quad: QuadPoints): Bitmap {
        return SurfaceWarpEngine.processGeometry(
            source = src,
            cropQuad = quad,
            warpParams = WarpParams(),
            fillMode = FillMode.PAPER_COLOR,
            fillPadding = 0f,
            fillAspect = CanvasAspect.FIT
        )
    }


    /**
     * Lightweight 3x3 unsharp mask for crisp printed text & receipts
     * (inspired by camscan postprocessing.sharpen).
     */
    fun sharpenForText(src: Bitmap, amount: Float = 0.65f): Bitmap {
        val w = src.width
        val h = src.height
        val input = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(input, 0, w, 0, 0, w, h)
        System.arraycopy(input, 0, out, 0, input.size)
        val k = amount.coerceIn(0f, 1.5f)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val c = input[i]
                val cr = (c shr 16) and 0xFF
                val cg = (c shr 8) and 0xFF
                val cb = c and 0xFF
                val n1 = input[i - 1]; val n2 = input[i + 1]; val n3 = input[i - w]; val n4 = input[i + w]
                val br = (((n1 shr 16) and 0xFF) + ((n2 shr 16) and 0xFF) + ((n3 shr 16) and 0xFF) + ((n4 shr 16) and 0xFF)) / 4
                val bg = (((n1 shr 8) and 0xFF) + ((n2 shr 8) and 0xFF) + ((n3 shr 8) and 0xFF) + ((n4 shr 8) and 0xFF)) / 4
                val bb = ((n1 and 0xFF) + (n2 and 0xFF) + (n3 and 0xFF) + (n4 and 0xFF)) / 4
                val rr = (cr + (cr - br) * k).toInt().coerceIn(0, 255)
                val rg = (cg + (cg - bg) * k).toInt().coerceIn(0, 255)
                val rb = (cb + (cb - bb) * k).toInt().coerceIn(0, 255)
                out[i] = (0xFF shl 24) or (rr shl 16) or (rg shl 8) or rb
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun readExifRotation(path: String): Int {
        return runCatching {
            val exif = ExifInterface(path)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }
}
