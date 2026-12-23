package com.apexscan.pdf.image

import android.graphics.Bitmap
import com.apexscan.pdf.data.QuadPoints
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class DetectionResult(
    val quad: QuadPoints,
    val confidence: Float,
    val sharpness: Float,
    val isStable: Boolean,
    val stabilityProgress: Float
)

/**
 * Adaptive v3.0.0 document edge & stability detector:
 * - Percentile-based noise-rejected bounding box (ignores stray cables / dust specks)
 * - Adaptive edge threshold tuned for white, pastel, colored & aged paper
 * - Exponential quad smoothing for buttery viewfinder lock-on
 * - Configurable auto-capture hold duration (ms)
 */
class DocumentEdgeDetector(
    private var requiredStableFrames: Int = 8
) {
    private var stableCount = 0
    private var lastQuad: QuadPoints? = null
    private var smoothedQuad: QuadPoints? = null
    private var lastCaptureTimeMs = 0L

    fun setAutoCaptureDelayMs(delayMs: Long) {
        // Analyzer runs ~5 frames/sec (180-220ms spacing)
        requiredStableFrames = (delayMs / 210L).toInt().coerceIn(4, 22)
    }

    fun reset() {
        stableCount = 0
        lastQuad = null
        smoothedQuad = null
    }

    fun markCaptured(nowMs: Long = System.currentTimeMillis()) {
        lastCaptureTimeMs = nowMs
        stableCount = 0
        lastQuad = null
        smoothedQuad = null
    }

    fun analyzeFrame(
        bitmap: Bitmap,
        nowMs: Long = System.currentTimeMillis()
    ): DetectionResult {
        val sample = Bitmap.createScaledBitmap(bitmap, 160, 120, true)
        val w = sample.width
        val h = sample.height
        val pixels = IntArray(w * h)
        sample.getPixels(pixels, 0, w, 0, 0, w, h)
        if (sample != bitmap) sample.recycle()

        // First pass: estimate frame edge energy for adaptive thresholding
        val magnitudes = IntArray(w * h)
        var magSum = 0L
        var laplacianSum = 0L
        for (y in 2 until h - 2) {
            val row = y * w
            for (x in 2 until w - 2) {
                val idx = row + x
                val c = pixels[idx]
                val r = pixels[idx + 1]
                val l = pixels[idx - 1]
                val d = pixels[idx + w]
                val u = pixels[idx - w]

                val mag = colorDiff(r, l) + colorDiff(d, u)
                magnitudes[idx] = mag
                magSum += mag

                val lumC = luminance(c)
                laplacianSum += abs(4 * lumC - luminance(r) - luminance(l) - luminance(d) - luminance(u))
            }
        }

        val totalPixels = max(1, (w - 4) * (h - 4))
        val avgMag = magSum.toFloat() / totalPixels
        val edgeThreshold = max(28, (avgMag * 2.15f).toInt().coerceAtMost(64))

        val colHits = IntArray(w)
        val rowHits = IntArray(h)
        var strongEdges = 0
        for (y in 2 until h - 2) {
            val row = y * w
            for (x in 2 until w - 2) {
                if (magnitudes[row + x] > edgeThreshold) {
                    strongEdges++
                    colHits[x]++
                    rowHits[y]++
                }
            }
        }

        val edgeDensity = strongEdges.toFloat() / totalPixels
        val sharpness = (laplacianSum.toFloat() / totalPixels).coerceIn(0f, 100f)

        val rawQuad = if (strongEdges > 190) {
            val minX = percentileIndex(colHits, 0.03f, w)
            val maxX = percentileIndex(colHits, 0.97f, w)
            val minY = percentileIndex(rowHits, 0.03f, h)
            val maxY = percentileIndex(rowHits, 0.97f, h)

            if (maxX > minX + w / 4 && maxY > minY + h / 4) {
                val pad = 0.016f
                val lx = (minX.toFloat() / w - pad).coerceIn(0.03f, 0.34f)
                val rx = (maxX.toFloat() / w + pad).coerceIn(0.66f, 0.97f)
                val ty = (minY.toFloat() / h - pad).coerceIn(0.03f, 0.34f)
                val by = (maxY.toFloat() / h + pad).coerceIn(0.66f, 0.97f)
                QuadPoints(lx, ty, rx, ty, rx, by, lx, by)
            } else {
                QuadPoints()
            }
        } else {
            QuadPoints()
        }

        // Exponential smoothing for silky viewfinder tracking
        val prevSmooth = smoothedQuad
        val quad = if (prevSmooth == null) {
            rawQuad
        } else {
            val a = 0.35f
            QuadPoints(
                prevSmooth.topLeftX + (rawQuad.topLeftX - prevSmooth.topLeftX) * a,
                prevSmooth.topLeftY + (rawQuad.topLeftY - prevSmooth.topLeftY) * a,
                prevSmooth.topRightX + (rawQuad.topRightX - prevSmooth.topRightX) * a,
                prevSmooth.topRightY + (rawQuad.topRightY - prevSmooth.topRightY) * a,
                prevSmooth.bottomRightX + (rawQuad.bottomRightX - prevSmooth.bottomRightX) * a,
                prevSmooth.bottomRightY + (rawQuad.bottomRightY - prevSmooth.bottomRightY) * a,
                prevSmooth.bottomLeftX + (rawQuad.bottomLeftX - prevSmooth.bottomLeftX) * a,
                prevSmooth.bottomLeftY + (rawQuad.bottomLeftY - prevSmooth.bottomLeftY) * a
            )
        }
        smoothedQuad = quad

        val areaFraction = (quad.topRightX - quad.topLeftX) * (quad.bottomLeftY - quad.topLeftY)
        val confidence = ((edgeDensity * 9.5f).coerceAtMost(1f) * 0.58f +
            areaFraction.coerceIn(0f, 1f) * 0.42f).coerceIn(0f, 1f)

        val cooldownElapsed = (nowMs - lastCaptureTimeMs) > 2000L
        val isSimilarToPrev = lastQuad?.let { prev -> quadDelta(prev, quad) < 0.048f } ?: false

        if (cooldownElapsed && confidence >= 0.40f && sharpness >= 8.5f && isSimilarToPrev) {
            stableCount = min(requiredStableFrames, stableCount + 1)
        } else {
            stableCount = max(0, stableCount - 1)
        }
        lastQuad = quad

        val progress = (stableCount.toFloat() / max(1, requiredStableFrames)).coerceIn(0f, 1f)
        return DetectionResult(
            quad = quad,
            confidence = confidence,
            sharpness = sharpness,
            isStable = stableCount >= requiredStableFrames,
            stabilityProgress = progress
        )
    }

    fun detectStaticQuad(bitmap: Bitmap): QuadPoints {
        reset()
        val result = analyzeFrame(bitmap)
        return if (result.confidence >= 0.28f) result.quad else QuadPoints.FULL
    }

    private fun percentileIndex(hist: IntArray, percentile: Float, size: Int): Int {
        val total = hist.sum()
        if (total <= 0) return if (percentile < 0.5f) 0 else size - 1
        val target = (total * percentile).toInt()
        var acc = 0
        for (i in 0 until hist.size) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return size - 1
    }

    private fun quadDelta(a: QuadPoints, b: QuadPoints): Float {
        return max(
            max(abs(a.topLeftX - b.topLeftX), abs(a.topLeftY - b.topLeftY)),
            max(abs(a.bottomRightX - b.bottomRightX), abs(a.bottomRightY - b.bottomRightY))
        )
    }

    private fun colorDiff(c1: Int, c2: Int): Int {
        val dr = abs(((c1 shr 16) and 0xFF) - ((c2 shr 16) and 0xFF))
        val dg = abs(((c1 shr 8) and 0xFF) - ((c2 shr 8) and 0xFF))
        val db = abs((c1 and 0xFF) - (c2 and 0xFF))
        return max(dr, max(dg, db))
    }

    private fun luminance(c: Int): Int {
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }
}
