package com.apexscan.pdf.domain.ocr

import com.apexscan.pdf.pdf.DocumentInsight
import com.apexscan.pdf.pdf.DocumentIntelligenceEngine

/**
 * Domain-layer entry point for offline OCR classification, field extraction, and quick summary.
 */
object OcrUseCases {

    fun analyzeText(
        rawText: String,
        dateStamp: String = "",
        useVietnamese: Boolean = true
    ): DocumentInsight = DocumentIntelligenceEngine.analyze(
        rawText = rawText,
        dateStamp = dateStamp,
        useVietnamese = useVietnamese
    )
}
