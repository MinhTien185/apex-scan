package com.apexscan.pdf

import com.apexscan.pdf.pdf.DocumentCategory
import com.apexscan.pdf.pdf.DocumentIntelligenceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentIntelligenceEngineTest {

    @Test
    fun classifiesVietnameseInvoiceAndExtractsFields() {
        val sample = """
            HÓA ĐƠN GIÁ TRỊ GIA TĂNG (GTGT)
            Số hóa đơn: 001245
            Ngày: 29/12/2026
            Email: billing@congty.vn
            SĐT: 0912345678
            Tổng tiền thanh toán: 1.500.000 đ
        """.trimIndent()

        val insight = DocumentIntelligenceEngine.analyze(sample, dateStamp = "20261229", useVietnamese = true)
        assertEquals(DocumentCategory.INVOICE, insight.category)
        assertTrue(insight.keyFields.dates.contains("29/12/2026"))
        assertTrue(insight.keyFields.emails.contains("billing@congty.vn"))
        assertTrue(insight.keyFields.amounts.isNotEmpty())
        assertTrue(insight.keyFields.phones.contains("0912345678"))
        assertTrue(insight.suggestedTitle.startsWith("Hóa đơn"))
    }

    @Test
    fun classifiesEnglishContract() {
        val sample = """
            SERVICE AGREEMENT
            This contract sets out the terms and conditions between parties.
            Total fee: $2,500.00
        """.trimIndent()

        val cat = DocumentIntelligenceEngine.classify(sample)
        assertEquals(DocumentCategory.CONTRACT, cat)
        val fields = DocumentIntelligenceEngine.extractKeyFields(sample)
        assertTrue(fields.amounts.any { it.contains("2,500.00") })
    }

    @Test
    fun classifiesGeneralTextWhenNoKeywordsMatch() {
        val cat = DocumentIntelligenceEngine.classify("Hello world, just a random note.")
        assertEquals(DocumentCategory.GENERAL, cat)
    }

    @Test
    fun quickSummaryRespectsMaxLinesAndSkipsShortNoise() {
        val sample = """
            A
            OK
            First meaningful sentence about the scan.
            Second meaningful sentence with details.
            Third meaningful sentence for verification.
            Fourth sentence should not be included.
        """.trimIndent()

        val lines = DocumentIntelligenceEngine.buildQuickSummary(sample, maxLines = 3)
        assertEquals(3, lines.size)
        assertTrue(lines[0].startsWith("First meaningful"))
    }

    @Test
    fun smartTitleSanitizesUnsafeCharacters() {
        val title = DocumentIntelligenceEngine.suggestTitle(
            rawText = "Invoice #2026/12: ACME!",
            category = DocumentCategory.INVOICE,
            dateStamp = "20261229",
            useVietnamese = false
        )
        assertTrue(title.startsWith("Invoices - "))
        assertTrue(title.endsWith("_20261229"))
        assertTrue(!title.contains("/"))
    }
}
