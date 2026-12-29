package com.apexscan.pdf.data

/**
 * Pure JVM filtering, folder discovery, and sorting engine for Document Manager (ApexScan 4.1 P1).
 */
enum class DocumentSortOption {
    NEWEST,
    NAME_ASC,
    SIZE_DESC,
    PAGES_DESC
}

enum class DocumentFilterMode {
    ALL,
    FAVORITES,
    TRASH
}

object DocumentQueryEngine {

    fun availableFolders(documents: List<ScanDocument>): List<String> {
        return documents
            .asSequence()
            .filter { !it.isTrashed }
            .map { it.folder.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .toList()
    }

    fun filterAndSort(
        documents: List<ScanDocument>,
        query: String,
        filterMode: DocumentFilterMode,
        selectedFolder: String?,
        sortOption: DocumentSortOption
    ): List<ScanDocument> {
        val trimmedQuery = query.trim()
        val folderKey = selectedFolder?.trim().orEmpty()

        val filtered = documents.filter { doc ->
            val modeMatch = when (filterMode) {
                DocumentFilterMode.ALL -> !doc.isTrashed
                DocumentFilterMode.FAVORITES -> !doc.isTrashed && doc.isFavorite
                DocumentFilterMode.TRASH -> doc.isTrashed
            }
            if (!modeMatch) return@filter false

            val folderMatch = if (filterMode == DocumentFilterMode.TRASH || folderKey.isEmpty()) {
                true
            } else {
                doc.folder.trim().equals(folderKey, ignoreCase = true)
            }
            if (!folderMatch) return@filter false

            if (trimmedQuery.isEmpty()) {
                true
            } else {
                doc.title.contains(trimmedQuery, ignoreCase = true) ||
                    doc.folder.contains(trimmedQuery, ignoreCase = true)
            }
        }

        return when (sortOption) {
            DocumentSortOption.NEWEST -> filtered.sortedByDescending {
                if (filterMode == DocumentFilterMode.TRASH) it.trashedAtMillis else it.createdAtMillis
            }
            DocumentSortOption.NAME_ASC -> filtered.sortedBy { it.title.lowercase() }
            DocumentSortOption.SIZE_DESC -> filtered.sortedByDescending { it.fileSizeBytes }
            DocumentSortOption.PAGES_DESC -> filtered.sortedByDescending { it.pageCount }
        }
    }
}
