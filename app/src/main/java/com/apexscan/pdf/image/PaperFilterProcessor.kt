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
 * High-quality document image processor tailored for multiple paper types & colors:
 * white office paper, colored/pastel paper, yellow/aged paper, receipts, and forms.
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
            PaperFilter.MAGIC_COLOR -> applyMagicColor(pixels, w, h)
            PaperFilter.COLORED_PAPER -> applyColoredPaperEnhance(pixels)
            PaperFilter.CRISP_BW -> applyAdaptiveThreshold(pixels, w, h)
            PaperFilter.GRAYSCALE -> applyGrayscale(pixels)
            PaperFilter.WARM_PAPER -> applyWarmPaperRestore(pixels)
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyMagicColor(pixels: IntArray, w: Int, h: Int) {
        val bg = estimatePaperColor(pixels, w, h)
        val br = max(120, Color.red(bg))
        val bgC = max(120, Color.green(bg))
        val bb = max(120, Color.blue(bg))

        for (i in pixels.indices) {
            val c = pixels[i]
            var r = ((Color.red(c) * 248f) / br).roundToInt().coerceIn(0, 255)
            var g = ((Color.green(c) * 248f) / bgC).roundToInt().coerceIn(0, 255)
            var b = ((Color.blue(c) * 248f) / bb).roundToInt().coerceIn(0, 255)
            r = contrastAdjust(r, 1.28f)
            g = contrastAdjust(g, 1.28f)
            b = contrastAdjust(b, 1.28f)
            pixels[i] = Color.rgb(r, g, b)
        }
    }

    private fun applyColoredPaperEnhance(pixels: IntArray) {
        val hsv = FloatArray(3)
        for (i in pixels.indices) {
            Color.colorToHSV(pixels[i], hsv)
            val v = hsv[2]
            val newV = when {
                v < 0.45f -> (v * 0.80f).coerceIn(0f, 1f)
                v > 0.72f -> (v * 1.08f).coerceIn(0f, 1f)
                else -> v
            }
            hsv[1] = (hsv[1] * 1.18f).coerceIn(0f, 1f)
            hsv[2] = newV
            pixels[i] = Color.HSVToColor(hsv)
        }
    }

    private fun applyAdaptiveThreshold(pixels: IntArray, w: Int, h: Int) {
        val lum = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            lum[i] = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
        }

        val stride = w + 1
        val integral = LongArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            for (x in 0 until w) {
                rowSum += lum[y * w + x]
                integral[(y + 1) * stride + (x + 1)] = integral[y * stride + (x + 1)] + rowSum
            }
        }

        val radius = max(10, min(w, h) / 28)
        val bias = 13

        for (y in 0 until h) {
            val y1 = max(0, y - radius)
            val y2 = min(h - 1, y + radius)
            for (x in 0 until w) {
                val x1 = max(0, x - radius)
                val x2 = min(w - 1, x + radius)
                val area = (x2 - x1 + 1) * (y2 - y1 + 1)
                val sum = integral[(y2 + 1) * stride + (x2 + 1)] -
                    integral[y1 * stride + (x2 + 1)] -
                    integral[(y2 + 1) * stride + x1] +
                    integral[y1 * stride + x1]
                val mean = (sum / area).toInt()
                val out = if (lum[y * w + x] < mean - bias) 22 else 252
                pixels[y * w + x] = Color.rgb(out, out, out)
            }
        }
    }

    private fun applyGrayscale(pixels: IntArray) {
        for (i in pixels.indices) {
            val c = pixels[i]
            val l = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
            val boosted = contrastAdjust(l, 1.18f)
            pixels[i] = Color.rgb(boosted, boosted, boosted)
        }
    }

    private fun applyWarmPaperRestore(pixels: IntArray) {
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = contrastAdjust((Color.red(c) * 1.04f).roundToInt().coerceIn(0, 255), 1.12f)
            val g = contrastAdjust((Color.green(c) * 1.00f).roundToInt().coerceIn(0, 255), 1.12f)
            val b = contrastAdjust((Color.blue(c) * 0.90f).roundToInt().coerceIn(0, 255), 1.12f)
            pixels[i] = Color.rgb(r, g, b)
        }
    }

    private fun estimatePaperColor(pixels: IntArray, w: Int, h: Int): Int {
        val samplesR = ArrayList<Int>(400)
        val samplesG = ArrayList<Int>(400)
        val samplesB = ArrayList<Int>(400)
        val stepX = max(1, w / 20)
        val stepY = max(1, h / 20)
        for (y in stepY until h - stepY step stepY) {
            for (x in stepX until w - stepX step stepX) {
                val c = pixels[y * w + x]
                samplesR.add(Color.red(c))
                samplesG.add(Color.green(c))
                samplesB.add(Color.blue(c))
            }
        }
        if (samplesR.isEmpty()) return Color.WHITE
        samplesR.sort(); samplesG.sort(); samplesB.sort()
        val idx = (samplesR.size * 0.80f).toInt().coerceIn(0, samplesR.lastIndex)
        return Color.rgb(samplesR[idx], samplesG[idx], samplesB[idx])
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
