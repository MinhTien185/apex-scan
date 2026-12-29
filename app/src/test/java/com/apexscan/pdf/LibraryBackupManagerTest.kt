package com.apexscan.pdf

import com.apexscan.pdf.data.LibraryBackupManager
import com.apexscan.pdf.data.ScanDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryBackupManagerTest {

    private fun doc(
        id: String,
        title: String,
        sha: String = "",
        folder: String = "",
        pages: Int = 1,
        fav: Boolean = false,
        trashed: Boolean = false
    ) = ScanDocument(
        id = id,
        title = title,
        pdfPath = "/tmp/$id.pdf",
        sha256 = sha,
        pageCount = pages,
        fileSizeBytes = 1024L * pages,
        createdAtMillis = 1000L,
        folder = folder,
        isFavorite = fav,
        isTrashed = trashed
    )

    @Test
    fun exportCsvEscapesCommasAndQuotes() {
        val csv = LibraryBackupManager.exportCsv(
            listOf(doc("1", "Invoice, \"Q4\"", sha = "abc123", folder = "Work", pages = 2, fav = true))
        )
        assertTrue(csv.startsWith("id,title,folder,isFavorite,isTrashed,pageCount,fileSizeBytes,sha256,createdAtMillis"))
        assertTrue(csv.contains("\"Invoice, \"\"Q4\"\"\""))
        assertTrue(csv.contains(",Work,true,false,2,2048,abc123,"))
    }

    @Test
    fun summaryMarkdownExcludesTrashedDocuments() {
        val md = LibraryBackupManager.buildSummaryMarkdown(
            listOf(
                doc("1", "Active Doc", folder = "Personal", pages = 3, fav = true),
                doc("2", "Deleted Doc", pages = 5, trashed = true)
            )
        )
        assertTrue(md.contains("Documents: 1"))
        assertTrue(md.contains("Total pages: 3"))
        assertTrue(md.contains("Active Doc"))
        assertTrue(!md.contains("Deleted Doc"))
    }

    @Test
    fun mergeByIdentityDeduplicatesByIdAndSha256() {
        val existing = listOf(
            doc("a", "Doc A", sha = "hash-1"),
            doc("b", "Doc B", sha = "hash-2")
        )
        val incoming = listOf(
            doc("a", "Duplicate ID", sha = "hash-new"),
            doc("c", "Duplicate Hash", sha = "hash-2"),
            doc("d", "Unique Doc", sha = "hash-3")
        )
        val merged = LibraryBackupManager.mergeByIdentity(existing, incoming)
        assertEquals(listOf("a", "b", "d"), merged.map { it.id })
    }

    @Test
    fun emptyLibraryExportsHeaderAndZeroCounts() {
        val md = LibraryBackupManager.buildSummaryMarkdown(emptyList())
        assertTrue(md.contains("Documents: 0"))
        assertTrue(md.contains("Total pages: 0"))
        val csv = LibraryBackupManager.exportCsv(emptyList())
        assertEquals(1, csv.trim().lines().size)
    }
}
