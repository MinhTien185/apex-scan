package com.apexscan.pdf

import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.data.local.ExternalFileBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExternalFileBridgeAndRestoreTest {

    @Test
    fun sanitizeFilenameBlocksTraversalAndPreservesUnicode() {
        val cleaned = ExternalFileBridge.sanitizeFilename("../Hợp đồng 2026: bản ký.pdf")
        assertFalse(cleaned.contains(".."))
        assertFalse(cleaned.contains("/"))
        assertTrue(cleaned.contains("Hợp đồng 2026"))
    }

    @Test
    fun ensurePdfExtensionAddsSuffixOnlyWhenMissing() {
        assertEquals("bao_cao.pdf", ExternalFileBridge.ensurePdfExtension("bao_cao"))
        assertEquals("bao_cao.PDF", ExternalFileBridge.ensurePdfExtension("bao_cao.PDF"))
    }

    @Test
    fun filterExistingDocumentsDropsMissingAndEmptyFiles() {
        val tempValid = File.createTempFile("apex_valid_", ".pdf").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            deleteOnExit()
        }
        val tempEmpty = File.createTempFile("apex_empty_", ".pdf").apply {
            deleteOnExit()
        }
        val docs = listOf(
            ScanDocument(title = "Valid", pdfPath = tempValid.absolutePath, sha256 = "abc", pageCount = 1),
            ScanDocument(title = "Empty", pdfPath = tempEmpty.absolutePath, sha256 = "def", pageCount = 1),
            ScanDocument(title = "Missing", pdfPath = "/nonexistent/path/missing.pdf", sha256 = "ghi", pageCount = 1)
        )
        val filtered = ExternalFileBridge.filterExistingDocuments(docs)
        assertEquals(1, filtered.size)
        assertEquals("Valid", filtered.first().title)
    }
}
