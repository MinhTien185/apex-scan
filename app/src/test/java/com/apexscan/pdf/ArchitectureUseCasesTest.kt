package com.apexscan.pdf

import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.domain.backup.BackupUseCases
import com.apexscan.pdf.domain.documents.DocumentUseCases
import com.apexscan.pdf.domain.ocr.OcrUseCases
import com.apexscan.pdf.domain.pdf.PdfUseCases
import com.apexscan.pdf.pdf.DocumentCategory
import com.apexscan.pdf.pdf.RedactionRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchitectureUseCasesTest {

    @Test
    fun documentUseCasesCountsOnlyActiveDocuments() {
        val docs = listOf(
            ScanDocument(id = "1", title = "A", pdfPath = "/a.pdf", sha256 = "h1", pageCount = 4),
            ScanDocument(id = "2", title = "B", pdfPath = "/b.pdf", sha256 = "h2", pageCount = 6, isTrashed = true)
        )
        assertEquals(1, DocumentUseCases.activeCount(docs))
        assertEquals(1, DocumentUseCases.trashCount(docs))
        assertEquals(4, DocumentUseCases.totalActivePages(docs))
    }

    @Test
    fun pdfUseCasesFiltersOutInvalidRedactions() {
        val rects = listOf(
            RedactionRect(pageIndex = 0, xNorm = 0.1f, yNorm = 0.1f, widthNorm = 0.3f, heightNorm = 0.1f),
            RedactionRect(pageIndex = 5, xNorm = 0.1f, yNorm = 0.1f, widthNorm = 0.3f, heightNorm = 0.1f),
            RedactionRect(pageIndex = 0, xNorm = 0.2f, yNorm = 0.2f, widthNorm = 0.001f, heightNorm = 0.1f)
        )
        val valid = PdfUseCases.filterValidRedactions(rects, pageCount = 2)
        assertEquals(1, valid.size)
        assertEquals(0, valid[0].pageIndex)
    }

    @Test
    fun ocrAndBackupUseCasesDelegateProperly() {
        val insight = OcrUseCases.analyzeText("HÓA ĐƠN GTGT ngày 29/12/2026 tổng tiền 500.000 đ")
        assertEquals(DocumentCategory.INVOICE, insight.category)
        val csv = BackupUseCases.exportCsv(emptyList())
        assertTrue(csv.startsWith("id,title,folder"))
    }
}
