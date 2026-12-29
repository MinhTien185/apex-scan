package com.apexscan.pdf.image

import com.apexscan.pdf.data.QuadPoints
import kotlin.math.abs

/**
 * Pure JVM live coaching advisor for Smart Scan (ApexScan 4.3 P1).
 * Evaluates detected quad geometry, focus sharpness, and stability without Android dependencies.
 */
enum class ScanCoachingHint {
    SEARCHING,
    MOVE_CLOSER,
    ADJUST_ANGLE,
    BLURRY,
    HOLD_STEADIER,
    READY
}

data class ScanQualityAssessment(
    val hint: ScanCoachingHint,
    val areaFraction: Float,
    val skewRatio: Float
)

object ScanQualityAdvisor {

    /**
     * Shoelace formula for normalized quad area in [0f..1f].
     */
    fun quadAreaFraction(q: QuadPoints): Float {
        val sum =
            (q.topLeftX * q.topRightY - q.topRightX * q.topLeftY) +
            (q.topRightX * q.bottomRightY - q.bottomRightX * q.topRightY) +
            (q.bottomRightX * q.bottomLeftY - q.bottomLeftX * q.bottomRightY) +
            (q.bottomLeftX * q.topLeftY - q.topLeftX * q.bottomLeftY)
        return (abs(sum) * 0.5f).coerceIn(0f, 1f)
    }

    /**
     * Measures perspective skew by comparing top/bottom edge vertical drift and left/right edge horizontal drift.
     * 0f = perfectly level rectangle, > 0.14f = noticeably tilted.
     */
    fun quadSkewRatio(q: QuadPoints): Float {
        val topTilt = abs(q.topRightY - q.topLeftY)
        val bottomTilt = abs(q.bottomRightY - q.bottomLeftY)
        val leftTilt = abs(q.bottomLeftX - q.topLeftX)
        val rightTilt = abs(q.bottomRightX - q.topRightX)
        return maxOf(topTilt, bottomTilt, leftTilt, rightTilt).coerceIn(0f, 1f)
    }

    fun assess(
        quad: QuadPoints,
        confidence: Float,
        sharpness: Float,
        stabilityProgress: Float
    ): ScanQualityAssessment {
        val area = quadAreaFraction(quad)
        val skew = quadSkewRatio(quad)

        val hint = when {
            confidence < 0.28f -> ScanCoachingHint.SEARCHING
            area < 0.24f -> ScanCoachingHint.MOVE_CLOSER
            skew > 0.15f -> ScanCoachingHint.ADJUST_ANGLE
            sharpness < 0.22f -> ScanCoachingHint.BLURRY
            stabilityProgress >= 0.85f -> ScanCoachingHint.READY
            else -> ScanCoachingHint.HOLD_STEADIER
        }

        return ScanQualityAssessment(
            hint = hint,
            areaFraction = area,
            skewRatio = skew
        )
    }
}
