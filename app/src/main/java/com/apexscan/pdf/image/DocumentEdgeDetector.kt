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
 * Lightweight, dependency-free edge & stability analyzer optimized for
 * diverse paper colors (white, pastel, yellow, pink, blue, aged paper).
 * Uses multi-channel color gradients instead of assuming a white background.
 */
class DocumentEdgeDetector(
    private val requiredStableFrames: Int = 8
) {
    private var stableCount = 0
    private var lastQuad: QuadPoints? = null
    private var lastCaptureTimeMs = 0L

    fun reset() {
        stableCount = 0
        lastQuad = null
    }

    fun markCaptured(nowMs: Long = System.currentTimeMillis()) {
        lastCaptureTimeMs = nowMs
        stableCount = 0
        lastQuad = null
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

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        var strongEdges = 0
        var laplacianSum = 0L

        val edgeThreshold = 34
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val c = pixels[y * w + x]
                val r = pixels[y * w + x + 1]
                val l = pixels[y * w + x - 1]
                val d = pixels[(y + 1) * w + x]
                val u = pixels[(y - 1) * w + x]

                val gx = colorDiff(r, l)
                val gy = colorDiff(d, u)
                val mag = gx + gy

                if (mag > edgeThreshold) {
                    strongEdges++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }

                val lumC = luminance(c)
                val lap = abs(4 * lumC - luminance(r) - luminance(l) - luminance(d) - luminance(u))
                laplacianSum += lap
            }
        }

        val totalPixels = (w - 4) * (h - 4)
        val edgeDensity = strongEdges.toFloat() / max(1, totalPixels)
        val sharpness = (laplacianSum.toFloat() / max(1, totalPixels)).coerceIn(0f, 100f)

        val quad = if (strongEdges > 220 && maxX > minX + w / 4 && maxY > minY + h / 4) {
            val pad = 0.02f
            val lx = (minX.toFloat() / w - pad).coerceIn(0.03f, 0.35f)
            val rx = (maxX.toFloat() / w + pad).coerceIn(0.65f, 0.97f)
            val ty = (minY.toFloat() / h - pad).coerceIn(0.03f, 0.35f)
            val by = (maxY.toFloat() / h + pad).coerceIn(0.65f, 0.97f)
            QuadPoints(lx, ty, rx, ty, rx, by, lx, by)
        } else {
            QuadPoints()
        }

        val areaFraction = ((quad.topRightX - quad.topLeftX) * (quad.bottomLeftY - quad.topLeftY))
        val confidence = ((edgeDensity * 9f).coerceAtMost(1f) * 0.6f +
            (areaFraction.coerceIn(0f, 1f)) * 0.4f).coerceIn(0f, 1f)

        val cooldownElapsed = (nowMs - lastCaptureTimeMs) > 2200L
        val isSimilarToPrev = lastQuad?.let { prev -> quadDelta(prev, quad) < 0.055f } ?: false

        if (cooldownElapsed && confidence >= 0.42f && sharpness >= 9f && isSimilarToPrev) {
            stableCount = min(requiredStableFrames, stableCount + 1)
        } else {
            stableCount = max(0, stableCount - 1)
        }
        lastQuad = quad

        val progress = stableCount.toFloat() / requiredStableFrames
        return DetectionResult(
            quad = quad,
            confidence = confidence,
            sharpness = sharpness,
            isStable = stableCount >= requiredStableFrames,
            stabilityProgress = progress
        )
    }

    /**
     * Static detection helper for gallery photos / captured frames.
     */
    fun detectStaticQuad(bitmap: Bitmap): QuadPoints {
        val result = analyzeFrame(bitmap)
        return if (result.confidence >= 0.30f) result.quad else QuadPoints.FULL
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
