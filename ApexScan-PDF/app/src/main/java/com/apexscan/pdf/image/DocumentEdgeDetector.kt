package com.apexscan.pdf.image

import android.graphics.Bitmap
import com.apexscan.pdf.data.QuadPoints
import java.util.ArrayDeque
import java.util.Arrays
import kotlin.math.abs
import kotlin.math.hypot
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
 * Pure-Kotlin v3.6.0 Document Edge, Quality & Stability Pipeline
 * Adapted from QuadConsensus, QuadStabilizer, FrameQualityEstimator & AutoCaptureGate:
 * - Adaptive edge thresholding + 3%..97% percentile bounding box
 * - 5-frame median QuadConsensus (eliminates outlier corner jumps)
 * - 4-corner Euclidean QuadStabilizer with exponential smoothing & 3-frame miss tolerance
 * - Luminance (42..224) + Laplacian variance quality gate before auto-capture
 * - Smart cooldown & configurable hold duration
 */
class DocumentEdgeDetector(
    private var requiredStableFrames: Int = 7
) {
    private val consensus = QuadConsensus(window = 5, missesToClear = 2)
    private val stabilizer = QuadStabilizer(
        alpha = 0.35f,
        maxStablePointDelta = 0.022f,
        missedFramesToHide = 3
    )

    private var stableCount = 0
    private var lastCaptureTimeMs = 0L
    private val cooldownMs = 1800L

    fun setAutoCaptureDelayMs(delayMs: Long) {
        // Analyzer runs ~5 frames/sec (180-220ms spacing)
        requiredStableFrames = (delayMs / 210L).toInt().coerceIn(4, 22)
    }

    fun reset() {
        consensus.reset()
        stabilizer.reset()
        stableCount = 0
    }

    fun markCaptured(nowMs: Long = System.currentTimeMillis()) {
        lastCaptureTimeMs = nowMs
        reset()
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

        // Pass 1: Edge energy, mean luminance & true Laplacian variance (blur metric)
        val magnitudes = IntArray(w * h)
        var magSum = 0L
        var lumSum = 0L
        var lapSum = 0.0
        var lapSqSum = 0.0
        var count = 0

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
                lumSum += lumC
                val lap = (4 * lumC - luminance(r) - luminance(l) - luminance(d) - luminance(u)).toDouble()
                lapSum += lap
                lapSqSum += lap * lap
                count++
            }
        }

        val totalPixels = max(1, count)
        val avgMag = magSum.toFloat() / totalPixels
        val avgLuma = lumSum.toFloat() / totalPixels
        val lapMean = lapSum / totalPixels
        val lapVariance = max(0.0, (lapSqSum / totalPixels) - (lapMean * lapMean))
        val sharpness = (kotlin.math.sqrt(lapVariance).toFloat()).coerceIn(0f, 100f)
        val exposureOk = avgLuma in 42f..224f

        // Adaptive threshold for white, pastel, colored & aged paper
        val edgeThreshold = max(26, (avgMag * 2.1f).toInt().coerceAtMost(64))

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
        val rawQuad: QuadPoints? = if (strongEdges > 180) {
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
            } else null
        } else null

        // Stage 1: 5-frame median consensus (rejects outlier jumps)
        val consensusQuad = consensus.update(rawQuad)
        // Stage 2: 4-corner Euclidean stabilizer (exponential smoothing + miss tolerance)
        val stabilized = stabilizer.update(consensusQuad)
        val displayQuad = stabilized.quad ?: QuadPoints()

        val areaFraction = (displayQuad.topRightX - displayQuad.topLeftX) *
            (displayQuad.bottomLeftY - displayQuad.topLeftY)
        val confidence = if (rawQuad != null || stabilized.quad != null) {
            ((edgeDensity * 9.5f).coerceAtMost(1f) * 0.58f +
                areaFraction.coerceIn(0f, 1f) * 0.42f).coerceIn(0f, 1f)
        } else {
            0f
        }

        // Stage 3: AutoCaptureGate (exposure + Laplacian sharpness + geometric stability + cooldown)
        val cooldownElapsed = (nowMs - lastCaptureTimeMs) >= cooldownMs
        val qualityOk = exposureOk && sharpness >= 8.0f
        val frameReady = rawQuad != null && stabilized.geomStable && confidence >= 0.42f && qualityOk

        if (cooldownElapsed && frameReady) {
            stableCount = min(requiredStableFrames, stableCount + 1)
        } else if (rawQuad == null) {
            stableCount = max(0, stableCount - 2)
        } else {
            stableCount = max(0, stableCount - 1)
        }

        val progress = (stableCount.toFloat() / max(1, requiredStableFrames)).coerceIn(0f, 1f)
        return DetectionResult(
            quad = displayQuad,
            confidence = confidence,
            sharpness = sharpness,
            isStable = stableCount >= requiredStableFrames && cooldownElapsed,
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

    private class QuadConsensus(
        private val window: Int,
        private val missesToClear: Int
    ) {
        private val history = ArrayDeque<FloatArray>(window)
        private var misses = 0

        fun update(quad: QuadPoints?): QuadPoints? {
            if (quad == null) {
                misses++
                if (misses >= missesToClear) history.clear()
                return if (history.isEmpty()) null else median()
            }
            misses = 0
            if (history.size == window) history.removeFirst()
            history.addLast(quad.toArray())
            return median()
        }

        fun reset() {
            history.clear()
            misses = 0
        }

        private fun median(): QuadPoints {
            val size = history.size
            val out = FloatArray(8)
            val tmp = FloatArray(size)
            for (c in 0 until 8) {
                var idx = 0
                for (sample in history) tmp[idx++] = sample[c]
                Arrays.sort(tmp, 0, size)
                val mid = size / 2
                out[c] = if (size % 2 == 1) tmp[mid] else (tmp[mid - 1] + tmp[mid]) * 0.5f
            }
            return arrayToQuad(out)
        }
    }

    private class QuadStabilizer(
        private val alpha: Float,
        private val maxStablePointDelta: Float,
        private val missedFramesToHide: Int
    ) {
        data class State(val quad: QuadPoints?, val geomStable: Boolean)

        private val smoothed = FloatArray(8)
        private var initialized = false
        private var missedFrames = 0

        fun update(input: QuadPoints?): State {
            if (input == null) {
                missedFrames++
                if (!initialized || missedFrames >= missedFramesToHide) {
                    return State(null, false)
                }
                return State(arrayToQuad(smoothed), false)
            }
            missedFrames = 0
            val next = input.toArray()
            if (!initialized) {
                System.arraycopy(next, 0, smoothed, 0, 8)
                initialized = true
                return State(arrayToQuad(smoothed), false)
            }
            var maxDelta = 0f
            for (i in 0 until 8 step 2) {
                val d = hypot(next[i] - smoothed[i], next[i + 1] - smoothed[i + 1])
                if (d > maxDelta) maxDelta = d
            }
            for (i in 0 until 8) {
                smoothed[i] += alpha * (next[i] - smoothed[i])
            }
            return State(arrayToQuad(smoothed), maxDelta <= maxStablePointDelta)
        }

        fun reset() {
            initialized = false
            missedFrames = 0
        }
    }

    private companion object {
        fun QuadPoints.toArray(): FloatArray = floatArrayOf(
            topLeftX, topLeftY, topRightX, topRightY,
            bottomRightX, bottomRightY, bottomLeftX, bottomLeftY
        )

        fun arrayToQuad(a: FloatArray): QuadPoints = QuadPoints(
            a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7]
        )
    }
}
