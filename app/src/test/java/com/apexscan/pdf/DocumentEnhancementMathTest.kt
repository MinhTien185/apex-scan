package com.apexscan.pdf

import com.apexscan.pdf.image.DocumentEnhancementMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.tan

class DocumentEnhancementMathTest {

    @Test
    fun sauvolaSeparatesInkFromShadowedPaper() {
        val w = 80
        val h = 80
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            // Left half sunlit (235), right half shadowed (150)
            val bg = if (x < 40) 235 else 150
            val isText = (y in 20..24 && x in 10..70) || (y in 45..49 && x in 10..70)
            val v = if (isText) (bg - 110).coerceAtLeast(10) else bg
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        DocumentEnhancementMath.applySauvolaBinarization(pixels, w, h)
        // Background in shadow remains white paper (252)
        assertEquals(252, pixels[10 * w + 60] and 0xFF)
        // Ink in shadow becomes crisp dark ink (20)
        assertEquals(20, pixels[22 * w + 55] and 0xFF)
    }

    @Test
    fun antiClipShadowRemovalPreservesRedStampWithoutClipping() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h) { (0xFF shl 24) or (145 shl 16) or (145 shl 8) or 145 }
        // Place a vivid red stamp at center
        for (y in 26..38) {
            for (x in 26..38) {
                pixels[y * w + x] = (0xFF shl 24) or (225 shl 16) or (35 shl 8) or 35
            }
        }
        DocumentEnhancementMath.applyAntiClipShadowRemoval(pixels, w, h)
        val paper = pixels[5 * w + 5]
        val stamp = pixels[32 * w + 32]
        val paperR = (paper shr 16) and 0xFF
        val stampR = (stamp shr 16) and 0xFF
        val stampG = (stamp shr 8) and 0xFF
        assertTrue("Expected brightened paper, got $paperR", paperR > 210)
        assertTrue("Expected red stamp to stay vivid red", stampR > stampG + 140)
    }

    @Test
    fun deskewDetectsZeroOnStraightLinesAndPositiveAngleOnTiltedLines() {
        val w = 120
        val h = 120
        val straight = IntArray(w * h) { 245 }
        for (lineY in listOf(24, 48, 72, 96)) {
            for (x in 15 until w - 15) straight[lineY * w + x] = 30
        }
        assertEquals(0f, DocumentEnhancementMath.estimateDeskewAngleDegrees(straight, w, h), 0.35f)

        val tilted = IntArray(w * h) { 245 }
        val slope = tan(Math.toRadians(4.8))
        for (baseY in listOf(26, 52, 78, 102)) {
            for (x in 15 until w - 15) {
                val y = (baseY + (x - w / 2) * slope).toInt()
                if (y in 0 until h) tilted[y * w + x] = 30
            }
        }
        val detected = DocumentEnhancementMath.estimateDeskewAngleDegrees(tilted, w, h)
        assertTrue("Expected skew angle near -4.8°, got $detected", abs(detected + 4.8f) < 1.2f)
    }

    @Test
    fun otsuThreshold_separatesBimodalHistogram() {
        val hist = IntArray(256)
        hist[40] = 500
        hist[220] = 1500
        val t = DocumentEnhancementMath.computeOtsuThreshold(hist, 2000)
        assertTrue("Expected Otsu threshold strictly between 40 and 220, got $t", t in 41..219)
    }

    @Test
    fun removeStampsAdvanced_erasesRedSealAndPreservesBlackText() {
        val w = 20
        val h = 20
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        // Red stamp pixel
        pixels[5 * w + 5] = 0xFFD92B2B.toInt()
        // Blue stamp pixel
        pixels[5 * w + 12] = 0xFF1E5EC9.toInt()
        // Dark black text overlapped by faint red tint
        pixels[10 * w + 10] = 0xFF281212.toInt()

        DocumentEnhancementMath.removeStampsAndWatermarksAdvanced(pixels, w, h)

        assertEquals(0xFFFFFFFF.toInt(), pixels[5 * w + 5])
        assertEquals(0xFFFFFFFF.toInt(), pixels[5 * w + 12])
        val textLum = DocumentEnhancementMath.luminance(pixels[10 * w + 10])
        assertTrue("Expected dark text preserved, got lum=$textLum", textLum < 120)
    }

    @Test
    fun percentileContrastStretch_ignoresSingleOutlierPixel() {
        val w = 20
        val h = 20
        val pixels = IntArray(w * h) { 0xFF606060.toInt() }
        for (i in 0 until w * h / 2) pixels[i] = 0xFFA0A0A0.toInt()
        // Single pure-black and pure-white outlier dust pixels
        pixels[0] = 0xFF000000.toInt()
        pixels[1] = 0xFFFFFFFF.toInt()

        DocumentEnhancementMath.applyPercentileContrastStretch(pixels, w, h)
        val darkLum = DocumentEnhancementMath.luminance(pixels[w * h - 1])
        val lightLum = DocumentEnhancementMath.luminance(pixels[10])
        assertTrue("Expected dark cluster stretched near black, got $darkLum", darkLum < 30)
        assertTrue("Expected light cluster stretched near white, got $lightLum", lightLum > 225)
    }

    @Test
    fun signatureExtraction_createsTransparentBackgroundAndKeepsInk() {
        val w = 24
        val h = 24
        val pixels = IntArray(w * h) { 0xFFF2F2F2.toInt() }
        for (x in 4..18) {
            pixels[10 * w + x] = 0xFF181818.toInt()
            pixels[11 * w + x] = 0xFF181818.toInt()
        }
        val out = DocumentEnhancementMath.extractSignatureAlphaMask(pixels, w, h)
        assertEquals("Background alpha should be 0", 0, (out[0] ushr 24) and 0xFF)
        assertEquals("Ink stroke alpha should be 255", 255, (out[10 * w + 10] ushr 24) and 0xFF)
    }

    @Test
    fun detectBookGutterX_findsOffCenterBindingShadow() {
        val w = 100
        val h = 60
        val pixels = IntArray(w * h) { 0xFFF4F4F4.toInt() }
        // Place a dark spine shadow valley off-center at x = 44..46
        for (y in 0 until h) {
            for (x in 44..46) pixels[y * w + x] = 0xFF3A3A3A.toInt()
        }
        val gutter = DocumentEnhancementMath.detectBookGutterX(pixels, w, h)
        assertTrue("Expected gutter near x=45, got $gutter", gutter in 43..47)
    }

    @Test
    fun claheLuminance_boostsLowContrastWhilePreservingGrayBounds() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h) { i ->
            // 16px-wide alternating stripes so every 4x4 tile contains both 110 and 135 levels
            val v = if (((i % w) % 16) < 8) 110 else 135
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        DocumentEnhancementMath.applyClaheLuminance(pixels, w, h, tilesX = 4, tilesY = 4, clipFactor = 2.5f)
        val dark = DocumentEnhancementMath.luminance(pixels[2])
        val light = DocumentEnhancementMath.luminance(pixels[10])
        assertTrue("Expected dark tone preserved near 110, got $dark", dark in 90..130)
        assertTrue("Expected light tone preserved near 135, got $light", light in 120..160)
        assertTrue("Expected CLAHE contrast separation > 25, got ${light - dark}", light - dark > 25)
    }

    @Test
    fun cleanDarkWarpBorders_trimsOuterBlackFrame() {
        val w = 40
        val h = 40
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        for (x in 0 until w) pixels[0 * w + x] = 0xFF101010.toInt()
        val cleaned = DocumentEnhancementMath.cleanDarkWarpBorders(pixels, w, h)
        assertTrue("Expected border pixels cleaned > 0", cleaned > 0)
        assertEquals(0xFFFFFFFF.toInt(), pixels[0])
    }
}
