package com.apexscan.pdf

import com.apexscan.pdf.data.DocumentFilterMode
import com.apexscan.pdf.data.DocumentQueryEngine
import com.apexscan.pdf.data.DocumentSortOption
import com.apexscan.pdf.data.ScanDocument
import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentQueryEngineTest {

    private val docs = listOf(
        ScanDocument(id = "1", title = "Contract B", pdfPath = "/1.pdf", sha256 = "a", pageCount = 5, fileSizeBytes = 2000L, createdAtMillis = 100L, folder = "Work", isFavorite = true),
        ScanDocument(id = "2", title = "Invoice A", pdfPath = "/2.pdf", sha256 = "b", pageCount = 2, fileSizeBytes = 5000L, createdAtMillis = 300L, folder = "Finance", isFavorite = false),
        ScanDocument(id = "3", title = "Receipt C", pdfPath = "/3.pdf", sha256 = "c", pageCount = 1, fileSizeBytes = 500L, createdAtMillis = 200L, folder = "Finance", isFavorite = true),
        ScanDocument(id = "4", title = "Old Scan", pdfPath = "/4.pdf", sha256 = "d", pageCount = 10, fileSizeBytes = 9000L, createdAtMillis = 50L, folder = "Archive", isFavorite = true, isTrashed = true, trashedAtMillis = 999L)
    )

    @Test
    fun availableFolders_excludesTrashedAndSortsDistinct() {
        assertEquals(listOf("Finance", "Work"), DocumentQueryEngine.availableFolders(docs))
    }

    @Test
    fun filterAndSort_allExcludesTrashAndSortsByNewest() {
        val result = DocumentQueryEngine.filterAndSort(docs, "", DocumentFilterMode.ALL, null, DocumentSortOption.NEWEST)
        assertEquals(listOf("2", "3", "1"), result.map { it.id })
    }

    @Test
    fun filterAndSort_favoritesAndFolderFilter() {
        val favs = DocumentQueryEngine.filterAndSort(docs, "", DocumentFilterMode.FAVORITES, null, DocumentSortOption.NAME_ASC)
        assertEquals(listOf("1", "3"), favs.map { it.id })

        val finance = DocumentQueryEngine.filterAndSort(docs, "", DocumentFilterMode.ALL, "Finance", DocumentSortOption.SIZE_DESC)
        assertEquals(listOf("2", "3"), finance.map { it.id })
    }

    @Test
    fun filterAndSort_trashOnlyAndPagesSort() {
        val trashed = DocumentQueryEngine.filterAndSort(docs, "", DocumentFilterMode.TRASH, null, DocumentSortOption.NEWEST)
        assertEquals(listOf("4"), trashed.map { it.id })

        val byPages = DocumentQueryEngine.filterAndSort(docs, "", DocumentFilterMode.ALL, null, DocumentSortOption.PAGES_DESC)
        assertEquals(listOf("1", "2", "3"), byPages.map { it.id })
    }

    @Test
    fun filterAndSort_searchMatchesTitleOrFolderCaseInsensitive() {
        val byTitle = DocumentQueryEngine.filterAndSort(docs, "invoice", DocumentFilterMode.ALL, null, DocumentSortOption.NEWEST)
        assertEquals(listOf("2"), byTitle.map { it.id })

        val byFolder = DocumentQueryEngine.filterAndSort(docs, "WORK", DocumentFilterMode.ALL, null, DocumentSortOption.NEWEST)
        assertEquals(listOf("1"), byFolder.map { it.id })
    }
}
