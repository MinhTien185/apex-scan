package com.apexscan.pdf.image

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin document enhancement algorithms grounded in public computer-vision literature:
 * 1. Sauvola Adaptive Binarization via Dual Integral Images — O(1) per pixel.
 * 2. Local Background Illumination Division with Per-Pixel Anti-Clip Gain Field & paper desaturation.
 * 3. Two-stage Horizontal Projection-Profile Deskew Angle Estimation with guard rails.
 * 4. Otsu Global Thresholding (between-class variance maximization).
 * 5. HSV Wrap-Around Red/Blue Stamp Removal with CMYK Black-channel preservation.
 * 6. Percentile Contrast Stretch (1%-99% histogram clip + midtone gamma lift).
 * 7. Signature Extraction (Otsu alpha mask + 3x3 morphological closing).
 * 8. Book Spread Spine Gutter Detection (vertical projection profile: shadow band or white gap).
 * 9. Luminance-Channel Bilinear CLAHE (tile histogram clipping + redistribution + interpolation).
 * 10. Post-Warp Dark Border Cleanup (edge-inward luminance scan).
 */
object DocumentEnhancementMath {

    fun luminance(argb: Int): Int =
        (((argb shr 16) and 0xFF) * 299 + ((argb shr 8) and 0xFF) * 587 + (argb and 0xFF) * 114) / 1000

    /**
     * Sauvola formula: T(x, y) = m(x, y) * (1 + k * ((s(x, y) / R) - 1))
     */
    fun computeSauvolaThreshold(mean: Float, stdDev: Float, k: Float = 0.22f, r: Float = 128f): Float =
        mean * (1f + k * ((stdDev / r) - 1f))

    /**
     * Binarizes ARGB pixels in place using Sauvola adaptive thresholding backed by
     * sum + sum-of-squares integral images (window-size independent O(1) per pixel).
     */
    fun applySauvolaBinarization(
        pixels: IntArray,
        w: Int,
        h: Int,
        k: Float = 0.22f,
        r: Float = 128f,
        inkLevel: Int = 20,
        paperLevel: Int = 252
    ) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val size = w * h
        val lum = IntArray(size)
        for (i in 0 until size) lum[i] = luminance(pixels[i])

        val stride = w + 1
        val integral = LongArray(stride * (h + 1))
        val integralSq = DoubleArray(stride * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            var rowSumSq = 0.0
            val rowOff = y * w
            val cur = (y + 1) * stride
            val prev = y * stride
            for (x in 0 until w) {
                val v = lum[rowOff + x]
                rowSum += v
                rowSumSq += (v.toDouble() * v.toDouble())
                integral[cur + x + 1] = integral[prev + x + 1] + rowSum
                integralSq[cur + x + 1] = integralSq[prev + x + 1] + rowSumSq
            }
        }

        val radius = max(8, min(w, h) / 28)
        for (y in 0 until h) {
            val y1 = max(0, y - radius)
            val y2 = min(h - 1, y + radius)
            val rowOff = y * w
            val top = y1 * stride
            val bot = (y2 + 1) * stride
            for (x in 0 until w) {
                val x1 = max(0, x - radius)
                val x2 = min(w - 1, x + radius)
                val area = ((x2 - x1 + 1) * (y2 - y1 + 1)).toDouble()
                val sum = (integral[bot + x2 + 1] - integral[top + x2 + 1] - integral[bot + x1] + integral[top + x1]).toDouble()
                val sumSq = integralSq[bot + x2 + 1] - integralSq[top + x2 + 1] - integralSq[bot + x1] + integralSq[top + x1]
                val mean = sum / area
                val variance = max(0.0, (sumSq / area) - (mean * mean))
                val stdDev = sqrt(variance).toFloat()
                val threshold = computeSauvolaThreshold(mean.toFloat(), stdDev, k, r)
                val out = if (lum[rowOff + x] < threshold) inkLevel else paperLevel
                pixels[rowOff + x] = (0xFF shl 24) or (out shl 16) or (out shl 8) or out
            }
        }
    }

    /**
     * Removes uneven shadows using a local background illumination field (integral image)
     * with per-pixel anti-clip gain clamping so red stamps & colored ink keep their true hue,
     * plus gentle desaturation on bright low-chroma white paper.
     */
    fun applyAntiClipShadowRemoval(
        pixels: IntArray,
        w: Int,
        h: Int,
        targetPaper: Float = 246f,
        maxGain: Float = 2.0f
    ) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val size = w * h
        val stride = w + 1
        val integral = LongArray(stride * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            val rowOff = y * w
            val cur = (y + 1) * stride
            val prev = y * stride
            for (x in 0 until w) {
                rowSum += luminance(pixels[rowOff + x])
                integral[cur + x + 1] = integral[prev + x + 1] + rowSum
            }
        }

        val radius = max(16, min(w, h) / 14)
        for (y in 0 until h) {
            val y1 = max(0, y - radius)
            val y2 = min(h - 1, y + radius)
            val rowOff = y * w
            val top = y1 * stride
            val bot = (y2 + 1) * stride
            for (x in 0 until w) {
                val x1 = max(0, x - radius)
                val x2 = min(w - 1, x + radius)
                val area = (x2 - x1 + 1) * (y2 - y1 + 1)
                val localBg = (integral[bot + x2 + 1] - integral[top + x2 + 1] - integral[bot + x1] + integral[top + x1]).toFloat() / area

                val c = pixels[rowOff + x]
                val r0 = (c shr 16) and 0xFF
                val g0 = (c shr 8) and 0xFF
                val b0 = c and 0xFF
                val maxCh = max(r0, max(g0, b0))
                val minCh = min(r0, min(g0, b0))

                // Anti-clip gain: cap so no single RGB channel clips early and shifts hue
                val fieldGain = (targetPaper / max(95f, localBg)).coerceIn(1.0f, maxGain)
                val safeGain = min(fieldGain, 255f / max(1, maxCh))

                var r = (r0 * safeGain).roundToInt().coerceIn(0, 255)
                var g = (g0 * safeGain).roundToInt().coerceIn(0, 255)
                var b = (b0 * safeGain).roundToInt().coerceIn(0, 255)

                // Mild contrast around mid-point to keep strokes crisp without halos
                r = (((r - 128) * 1.12f) + 128f).roundToInt().coerceIn(0, 255)
                g = (((g - 128) * 1.12f) + 128f).roundToInt().coerceIn(0, 255)
                b = (((b - 128) * 1.12f) + 128f).roundToInt().coerceIn(0, 255)

                // Paper-only desaturation: neutralizes gray/blue cast on bright near-white paper
                val outMax = max(r, max(g, b))
                val outMin = min(r, min(g, b))
                val chroma = outMax - outMin
                if (outMax >= 205 && chroma <= 42) {
                    val gray = (r * 299 + g * 587 + b * 114) / 1000
                    r = (gray + ((r - gray) * 0.35f).roundToInt()).coerceIn(0, 255)
                    g = (gray + ((g - gray) * 0.35f).roundToInt()).coerceIn(0, 255)
                    b = (gray + ((b - gray) * 0.35f).roundToInt()).coerceIn(0, 255)
                }

                pixels[rowOff + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }

    /**
     * Estimates document text skew angle in degrees using two-stage horizontal projection-profile
     * variance maximization (coarse ±12° step 0.6°, fine ±0.6° step 0.15°).
     * Returns 0f if |angle| < 0.3° or score gain < 1.5% to avoid unnecessary resampling blur.
     */
    fun estimateDeskewAngleDegrees(
        lum: IntArray,
        w: Int,
        h: Int,
        darkThreshold: Int = 160
    ): Float {
        if (w < 16 || h < 16 || lum.size < w * h) return 0f
        val baseScore = projectionVariance(lum, w, h, 0f, darkThreshold)
        if (baseScore <= 0.0) return 0f

        var bestAngle = 0f
        var bestScore = baseScore

        // Coarse search: [-12°, +12°] step 0.6°
        var a = -12.0f
        while (a <= 12.01f) {
            val s = projectionVariance(lum, w, h, a, darkThreshold)
            if (s > bestScore) {
                bestScore = s
                bestAngle = a
            }
            a += 0.6f
        }

        // Fine search around coarse peak: ±0.6° step 0.15°
        val fineStart = (bestAngle - 0.6f).coerceAtLeast(-12f)
        val fineEnd = (bestAngle + 0.6f).coerceAtMost(12f)
        var f = fineStart
        while (f <= fineEnd + 0.01f) {
            val s = projectionVariance(lum, w, h, f, darkThreshold)
            if (s > bestScore) {
                bestScore = s
                bestAngle = f
            }
            f += 0.15f
        }

        val gainRatio = (bestScore - baseScore) / baseScore
        return if (abs(bestAngle) < 0.3f || gainRatio < 0.015) 0f else bestAngle
    }

    private fun projectionVariance(
        lum: IntArray,
        w: Int,
        h: Int,
        angleDeg: Float,
        darkThreshold: Int
    ): Double {
        val rad = Math.toRadians(angleDeg.toDouble())
        val sinA = sin(rad)
        val cosA = cos(rad)
        val cx = w / 2.0
        val cy = h / 2.0
        val bins = IntArray(h)
        var inkCount = 0

        for (y in 0 until h step 2) {
            val dy = y - cy
            val rowOff = y * w
            for (x in 0 until w step 2) {
                if (lum[rowOff + x] < darkThreshold) {
                    val ry = ((x - cx) * sinA + dy * cosA + cy).roundToInt()
                    if (ry in 0 until h) {
                        bins[ry]++
                        inkCount++
                    }
                }
            }
        }
        if (inkCount < 10) return 0.0
        val mean = inkCount.toDouble() / h
        var variance = 0.0
        for (b in bins) {
            val d = b - mean
            variance += d * d
        }
        return variance / h
    }

    /**
     * Computes Otsu's optimal global threshold (0..255) maximizing between-class variance.
     */
    fun computeOtsuThreshold(histogram: IntArray, totalCount: Int): Int {
        if (totalCount <= 0 || histogram.size < 256) return 128
        var sumTotal = 0.0
        for (i in 0 until 256) sumTotal += i.toDouble() * histogram[i]

        var sumBackground = 0.0
        var weightBackground = 0
        var maxVariance = -1.0
        var bestFirst = 128
        var bestLast = 128

        for (t in 0 until 256) {
            weightBackground += histogram[t]
            if (weightBackground == 0) continue
            val weightForeground = totalCount - weightBackground
            if (weightForeground == 0) break

            sumBackground += t.toDouble() * histogram[t]
            val meanBackground = sumBackground / weightBackground
            val meanForeground = (sumTotal - sumBackground) / weightForeground
            val diff = meanBackground - meanForeground
            val betweenClassVar = weightBackground.toDouble() * weightForeground.toDouble() * diff * diff
            if (betweenClassVar > maxVariance + 1e-6) {
                maxVariance = betweenClassVar
                bestFirst = t
                bestLast = t
            } else if (kotlin.math.abs(betweenClassVar - maxVariance) <= 1e-6) {
                bestLast = t
            }
        }
        return (bestFirst + bestLast) / 2
    }

    /**
     * Pure-Kotlin RGB -> HSV conversion (H in [0, 360), S in [0, 1], V in [0, 1]).
     */
    fun rgbToHsvDegrees(r: Int, g: Int, b: Int, out: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin

        val h = when {
            delta < 1e-5f -> 0f
            cMax == rf -> 60f * (((gf - bf) / delta) % 6f)
            cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }
        out[0] = if (h < 0f) h + 360f else h
        out[1] = if (cMax < 1e-5f) 0f else delta / cMax
        out[2] = cMax
    }

    /**
     * Returns true when a pixel belongs to a red (wrap-around 0/360) or blue/cyan ink stamp.
     */
    fun isRedOrBlueStampPixel(r: Int, g: Int, b: Int, hsvScratch: FloatArray): Boolean {
        rgbToHsvDegrees(r, g, b, hsvScratch)
        val h = hsvScratch[0]
        val s = hsvScratch[1]
        val v = hsvScratch[2]
        if (s < 0.22f || v < 0.26f) return false
        val isRed = h <= 24f || h >= 328f
        val isBlue = h in 182f..262f
        return isRed || isBlue
    }

    /**
     * Removes red/blue ink stamps & faint grey watermarks using:
     * - HSV wrap-around red/blue seal masking + 1px halo cleanup
     * - CMYK Black-channel preservation (K = 1 - max(R,G,B)/255) so dark text overlapped
     *   by a stamp stays sharp and legible
     * - Adaptive Otsu luminance cutoff (clamped to 168..228) for faint grey watermarks
     */
    fun removeStampsAndWatermarksAdvanced(pixels: IntArray, w: Int, h: Int) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val size = w * h
        val lum = IntArray(size)
        val hist = IntArray(256)
        val stampMask = BooleanArray(size)
        val hsv = FloatArray(3)

        for (i in 0 until size) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val l = (r * 299 + g * 587 + b * 114) / 1000
            lum[i] = l
            hist[l]++
            if (isRedOrBlueStampPixel(r, g, b, hsv)) {
                stampMask[i] = true
            }
        }

        // Otsu threshold biased high to target faint watermarks without erasing mid-grey text
        val otsu = computeOtsuThreshold(hist, size)
        val watermarkCutoff = (otsu + 24).coerceIn(168, 228)

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val idx = rowOff + x
                val c = pixels[idx]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val l = lum[idx]

                // CMYK black channel: dark printed text has high K even beneath a red/blue seal
                val blackKey = 1f - (max(r, max(g, b)) / 255f)
                val isOverlappedDarkText = blackKey >= 0.56f

                val isHalo = if (!stampMask[idx] && l > 135) {
                    val left = x > 0 && stampMask[idx - 1]
                    val right = x + 1 < w && stampMask[idx + 1]
                    val up = y > 0 && stampMask[idx - w]
                    val down = y + 1 < h && stampMask[idx + w]
                    (left || right || up || down) && (abs(r - g) > 14 || abs(b - r) > 14)
                } else false

                val removeStamp = (stampMask[idx] || isHalo) && !isOverlappedDarkText
                val removeWatermark = !isOverlappedDarkText && l >= watermarkCutoff

                if (removeStamp || removeWatermark) {
                    pixels[idx] = (0xFF shl 24) or 0x00FFFFFF
                } else {
                    val enhanced = if (isOverlappedDarkText && stampMask[idx]) {
                        ((1f - blackKey) * 255f * 0.72f).roundToInt().coerceIn(0, 140)
                    } else {
                        (l * 0.85f).roundToInt().coerceIn(0, 255)
                    }
                    pixels[idx] = (0xFF shl 24) or (enhanced shl 16) or (enhanced shl 8) or enhanced
                }
            }
        }
    }

    /**
     * Outlier-resistant percentile contrast stretch (default 1%..99% histogram clip)
     * with optional gentle midtone gamma lift.
     */
    fun applyPercentileContrastStretch(
        pixels: IntArray,
        w: Int,
        h: Int,
        lowPct: Float = 0.01f,
        highPct: Float = 0.99f,
        gamma: Float = 0.95f
    ) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val size = w * h
        val hist = IntArray(256)
        for (i in 0 until size) {
            hist[luminance(pixels[i])]++
        }

        val lowTarget = (size * lowPct.coerceIn(0f, 0.25f)).roundToInt()
        val highTarget = (size * highPct.coerceIn(0.75f, 1f)).roundToInt()

        var acc = 0
        var lowVal = 0
        for (i in 0 until 256) {
            acc += hist[i]
            if (acc >= lowTarget) {
                lowVal = i
                break
            }
        }

        acc = 0
        var highVal = 255
        for (i in 0 until 256) {
            acc += hist[i]
            if (acc >= highTarget) {
                highVal = i
                break
            }
        }

        val range = (highVal - lowVal).coerceAtLeast(32).toFloat()
        val invGamma = gamma.coerceIn(0.5f, 2.0f)

        val lut = IntArray(256)
        for (v in 0 until 256) {
            val norm = ((v - lowVal) / range).coerceIn(0f, 1f)
            val lifted = if (invGamma == 1f) norm else norm.toDouble().pow(invGamma.toDouble()).toFloat()
            lut[v] = (lifted * 255f).roundToInt().coerceIn(0, 255)
        }

        for (i in 0 until size) {
            val c = pixels[i]
            val r = lut[(c shr 16) and 0xFF]
            val g = lut[(c shr 8) and 0xFF]
            val b = lut[c and 0xFF]
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    /**
     * Extracts a clean handwritten signature on a transparent background using:
     * 1. Grayscale 256-bin histogram + Otsu threshold
     * 2. Binary alpha mask
     * 3. 3x3 morphological closing (dilate then erode) to reconnect broken pen strokes
     */
    fun extractSignatureAlphaMask(
        pixels: IntArray,
        w: Int,
        h: Int,
        inkRgb: Int = 0x0B1A33
    ): IntArray {
        val size = w * h
        val out = IntArray(size)
        if (w <= 0 || h <= 0 || pixels.size < size) return out

        val lum = IntArray(size)
        val hist = IntArray(256)
        for (i in 0 until size) {
            val l = luminance(pixels[i])
            lum[i] = l
            hist[l]++
        }

        val threshold = computeOtsuThreshold(hist, size)
        val binary = BooleanArray(size)
        for (i in 0 until size) {
            binary[i] = lum[i] < threshold
        }

        // 3x3 dilation
        val dilated = BooleanArray(size)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var hit = false
                outer@ for (ny in y0..y1) {
                    val off = ny * w
                    for (nx in x0..x1) {
                        if (binary[off + nx]) {
                            hit = true
                            break@outer
                        }
                    }
                }
                dilated[y * w + x] = hit
            }
        }

        // 3x3 erosion -> morphological closing result
        val inkColor = (0xFF shl 24) or (inkRgb and 0x00FFFFFF)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var keep = true
                outer@ for (ny in y0..y1) {
                    val off = ny * w
                    for (nx in x0..x1) {
                        if (!dilated[off + nx]) {
                            keep = false
                            break@outer
                        }
                    }
                }
                out[y * w + x] = if (keep) inkColor else 0x00000000
            }
        }
        return out
    }

    /**
     * Finds the optimal vertical spine gutter X coordinate inside the central [0.38..0.62] band
     * of a two-page book spread using two cues:
     * - Dark binding shadow valley (minimum smoothed column luminance), if distinct enough
     * - Widest bright ink-free gap between the left and right text blocks (fallback)
     */
    fun detectBookGutterX(pixels: IntArray, w: Int, h: Int): Int {
        if (w <= 4 || h <= 4 || pixels.size < w * h) return w / 2
        val startX = (w * 0.38f).roundToInt().coerceIn(1, w - 2)
        val endX = (w * 0.62f).roundToInt().coerceIn(startX + 1, w - 1)
        val yStart = (h * 0.08f).roundToInt()
        val yEnd = (h * 0.92f).roundToInt().coerceAtLeast(yStart + 1)
        val stepY = max(1, (yEnd - yStart) / 180)

        val colLum = FloatArray(w)
        val colInk = IntArray(w)
        var samples = 0
        for (y in yStart until yEnd step stepY) samples++
        if (samples == 0) return w / 2

        for (x in startX..endX) {
            var sumL = 0L
            var ink = 0
            for (y in yStart until yEnd step stepY) {
                val l = luminance(pixels[y * w + x])
                sumL += l
                if (l < 170) ink++
            }
            colLum[x] = sumL.toFloat() / samples
            colInk[x] = ink
        }

        // Light 5-column box smoothing to suppress single-pixel noise
        val smoothLum = FloatArray(w)
        val smoothInk = FloatArray(w)
        var minLum = Float.MAX_VALUE
        var minLumX = w / 2
        var maxLum = 0f
        var minInk = Float.MAX_VALUE
        var minInkX = w / 2

        for (x in startX..endX) {
            val l0 = max(startX, x - 2)
            val l1 = min(endX, x + 2)
            val cnt = (l1 - l0 + 1).toFloat()
            var sl = 0f
            var si = 0f
            for (k in l0..l1) {
                sl += colLum[k]
                si += colInk[k]
            }
            val avgL = sl / cnt
            val avgI = si / cnt
            smoothLum[x] = avgL
            smoothInk[x] = avgI
            if (avgL < minLum) {
                minLum = avgL
                minLumX = x
            }
            if (avgL > maxLum) maxLum = avgL
            if (avgI < minInk) {
                minInk = avgI
                minInkX = x
            }
        }

        // Prefer clear dark binding shadow valley (>= 18 lum levels darker than bright band)
        return if (maxLum - minLum >= 18f) minLumX else minInkX
    }

    /**
     * Tile-based Contrast Limited Adaptive Histogram Equalization (CLAHE) applied strictly
     * to the luminance channel with bilinear interpolation across neighboring tile LUTs,
     * preserving original RGB hue/saturation ratios.
     */
    fun applyClaheLuminance(
        pixels: IntArray,
        w: Int,
        h: Int,
        tilesX: Int = 8,
        tilesY: Int = 8,
        clipFactor: Float = 2.0f
    ) {
        if (w < tilesX * 2 || h < tilesY * 2 || pixels.size < w * h) return
        val gx = tilesX.coerceIn(2, 16)
        val gy = tilesY.coerceIn(2, 16)
        val size = w * h
        val lum = IntArray(size)
        for (i in 0 until size) lum[i] = luminance(pixels[i])

        // Build clipped + redistributed CDF LUT (256 bins) for each tile
        val luts = Array(gy * gx) { IntArray(256) }
        for (ty in 0 until gy) {
            val y0 = ty * h / gy
            val y1 = if (ty == gy - 1) h else (ty + 1) * h / gy
            for (tx in 0 until gx) {
                val x0 = tx * w / gx
                val x1 = if (tx == gx - 1) w else (tx + 1) * w / gx
                val hist = IntArray(256)
                var count = 0
                for (y in y0 until y1) {
                    val off = y * w
                    for (x in x0 until x1) {
                        hist[lum[off + x]]++
                        count++
                    }
                }
                if (count == 0) continue

                val clipLimit = max(2, ((clipFactor * count) / 256f).roundToInt())
                var excess = 0
                for (b in 0 until 256) {
                    if (hist[b] > clipLimit) {
                        excess += hist[b] - clipLimit
                        hist[b] = clipLimit
                    }
                }
                // Distribute clipped excess evenly across all 256 bins via Double accumulator
                // to avoid dark-bin bias on small tiles where excess < 256.
                val addPerBin = excess.toDouble() / 256.0
                var cdf = 0.0
                val lut = luts[ty * gx + tx]
                val scale = 255.0 / count
                for (b in 0 until 256) {
                    cdf += hist[b] + addPerBin
                    lut[b] = (cdf * scale).roundToInt().coerceIn(0, 255)
                }
            }
        }

        // Bilinear interpolation of the 4 nearest tile centers
        for (y in 0 until h) {
            val fy = ((y + 0.5f) * gy / h) - 0.5f
            val ty0 = fy.toInt().coerceIn(0, gy - 1)
            val ty1 = min(gy - 1, ty0 + 1)
            val wy = (fy - ty0).coerceIn(0f, 1f)
            val rowOff = y * w

            for (x in 0 until w) {
                val fx = ((x + 0.5f) * gx / w) - 0.5f
                val tx0 = fx.toInt().coerceIn(0, gx - 1)
                val tx1 = min(gx - 1, tx0 + 1)
                val wx = (fx - tx0).coerceIn(0f, 1f)

                val idx = rowOff + x
                val lIn = lum[idx]
                val v00 = luts[ty0 * gx + tx0][lIn]
                val v10 = luts[ty0 * gx + tx1][lIn]
                val v01 = luts[ty1 * gx + tx0][lIn]
                val v11 = luts[ty1 * gx + tx1][lIn]
                val top = v00 + (v10 - v00) * wx
                val bot = v01 + (v11 - v01) * wx
                val lOut = (top + (bot - top) * wy).roundToInt().coerceIn(0, 255)

                val c = pixels[idx]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (lIn <= 2) {
                    pixels[idx] = (0xFF shl 24) or (lOut shl 16) or (lOut shl 8) or lOut
                } else {
                    val ratio = lOut.toFloat() / lIn
                    val nr = (r * ratio).roundToInt().coerceIn(0, 255)
                    val ng = (g * ratio).roundToInt().coerceIn(0, 255)
                    val nb = (b * ratio).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
    }

    /**
     * Cleans residual dark scanner/perspective-warp border strips along all four edges
     * (up to maxBorderFraction of page size) without erasing interior text.
     */
    fun cleanDarkWarpBorders(
        pixels: IntArray,
        w: Int,
        h: Int,
        maxBorderFraction: Float = 0.055f,
        darkThreshold: Int = 92
    ): Int {
        if (w <= 8 || h <= 8 || pixels.size < w * h) return 0
        val maxX = max(2, (w * maxBorderFraction).roundToInt())
        val maxY = max(2, (h * maxBorderFraction).roundToInt())
        val white = (0xFF shl 24) or 0x00FFFFFF
        var cleaned = 0

        // Top & bottom border bands
        for (y in 0 until maxY) {
            var darkCount = 0
            val off = y * w
            for (x in 0 until w) if (luminance(pixels[off + x]) < darkThreshold) darkCount++
            if (darkCount > w * 0.52f) {
                for (x in 0 until w) pixels[off + x] = white
                cleaned += w
            } else break
        }
        for (y in h - 1 downTo h - maxY) {
            var darkCount = 0
            val off = y * w
            for (x in 0 until w) if (luminance(pixels[off + x]) < darkThreshold) darkCount++
            if (darkCount > w * 0.52f) {
                for (x in 0 until w) pixels[off + x] = white
                cleaned += w
            } else break
        }
        // Left & right border bands
        for (x in 0 until maxX) {
            var darkCount = 0
            for (y in 0 until h) if (luminance(pixels[y * w + x]) < darkThreshold) darkCount++
            if (darkCount > h * 0.52f) {
                for (y in 0 until h) pixels[y * w + x] = white
                cleaned += h
            } else break
        }
        for (x in w - 1 downTo w - maxX) {
            var darkCount = 0
            for (y in 0 until h) if (luminance(pixels[y * w + x]) < darkThreshold) darkCount++
            if (darkCount > h * 0.52f) {
                for (y in 0 until h) pixels[y * w + x] = white
                cleaned += h
            } else break
        }
        return cleaned
    }
}
