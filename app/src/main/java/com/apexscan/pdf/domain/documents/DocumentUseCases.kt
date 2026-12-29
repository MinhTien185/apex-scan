package com.apexscan.pdf.domain.documents

import com.apexscan.pdf.data.DocumentFilterMode
import com.apexscan.pdf.data.DocumentQueryEngine
import com.apexscan.pdf.data.DocumentSortOption
import com.apexscan.pdf.data.ScanDocument

/**
 * Domain-layer use cases for querying, grouping, and summarizing documents.
 */
object DocumentUseCases {

    fun filterAndSort(
        documents: List<ScanDocument>,
        query: String,
        filterMode: DocumentFilterMode,
        selectedFolder: String?,
        sortOption: DocumentSortOption
    ): List<ScanDocument> = DocumentQueryEngine.filterAndSort(
        documents = documents,
        query = query,
        filterMode = filterMode,
        selectedFolder = selectedFolder,
        sortOption = sortOption
    )

    fun availableFolders(documents: List<ScanDocument>): List<String> =
        DocumentQueryEngine.availableFolders(documents)

    fun totalActivePages(documents: List<ScanDocument>): Int =
        documents.asSequence().filterNot { it.isTrashed }.sumOf { it.pageCount }

    fun activeCount(documents: List<ScanDocument>): Int =
        documents.count { !it.isTrashed }

    fun trashCount(documents: List<ScanDocument>): Int =
        documents.count { it.isTrashed }
}
