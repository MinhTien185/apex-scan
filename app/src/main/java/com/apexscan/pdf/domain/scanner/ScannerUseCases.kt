package com.apexscan.pdf.domain.scanner

import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.image.ScanQualityAdvisor
import com.apexscan.pdf.image.ScanQualityAssessment

/**
 * Domain-layer entry point for live document frame quality assessment.
 */
object ScannerUseCases {

    fun assessFrame(
        quad: QuadPoints,
        confidence: Float,
        sharpness: Float,
        stabilityProgress: Float
    ): ScanQualityAssessment = ScanQualityAdvisor.assess(
        quad = quad,
        confidence = confidence,
        sharpness = sharpness,
        stabilityProgress = stabilityProgress
    )
}
