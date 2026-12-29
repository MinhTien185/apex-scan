package com.apexscan.pdf

import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.image.ScanCoachingHint
import com.apexscan.pdf.image.ScanQualityAdvisor
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanQualityAdvisorTest {

    private val goodQuad = QuadPoints(
        topLeftX = 0.10f, topLeftY = 0.10f,
        topRightX = 0.90f, topRightY = 0.10f,
        bottomRightX = 0.90f, bottomRightY = 0.90f,
        bottomLeftX = 0.10f, bottomLeftY = 0.90f
    )

    @Test
    fun shoelaceAreaMatchesUnitRectangle() {
        assertEquals(0.64f, ScanQualityAdvisor.quadAreaFraction(goodQuad), 0.001f)
        assertEquals(1.0f, ScanQualityAdvisor.quadAreaFraction(QuadPoints.FULL), 0.001f)
    }

    @Test
    fun lowConfidenceReturnsSearching() {
        val res = ScanQualityAdvisor.assess(goodQuad, confidence = 0.10f, sharpness = 0.8f, stabilityProgress = 0.5f)
        assertEquals(ScanCoachingHint.SEARCHING, res.hint)
    }

    @Test
    fun smallQuadPromptsMoveCloser() {
        val tiny = QuadPoints(0.35f, 0.35f, 0.65f, 0.35f, 0.65f, 0.65f, 0.35f, 0.65f)
        val res = ScanQualityAdvisor.assess(tiny, confidence = 0.85f, sharpness = 0.8f, stabilityProgress = 0.5f)
        assertEquals(ScanCoachingHint.MOVE_CLOSER, res.hint)
    }

    @Test
    fun skewedQuadPromptsAdjustAngle() {
        val tilted = QuadPoints(0.10f, 0.05f, 0.90f, 0.25f, 0.88f, 0.90f, 0.10f, 0.88f)
        val res = ScanQualityAdvisor.assess(tilted, confidence = 0.85f, sharpness = 0.8f, stabilityProgress = 0.5f)
        assertEquals(ScanCoachingHint.ADJUST_ANGLE, res.hint)
    }

    @Test
    fun blurryAndReadyHintsWorkCorrectly() {
        val blurry = ScanQualityAdvisor.assess(goodQuad, confidence = 0.9f, sharpness = 0.1f, stabilityProgress = 0.9f)
        assertEquals(ScanCoachingHint.BLURRY, blurry.hint)

        val ready = ScanQualityAdvisor.assess(goodQuad, confidence = 0.9f, sharpness = 0.7f, stabilityProgress = 0.9f)
        assertEquals(ScanCoachingHint.READY, ready.hint)
    }
}
