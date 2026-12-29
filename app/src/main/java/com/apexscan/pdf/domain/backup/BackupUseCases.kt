package com.apexscan.pdf.domain.backup

import com.apexscan.pdf.data.LibraryBackupManager
import com.apexscan.pdf.data.ScanDocument

/**
 * Domain-layer use cases for portable CSV/Markdown backup export and deduplicating merge.
 */
object BackupUseCases {

    fun exportCsv(documents: List<ScanDocument>): String =
        LibraryBackupManager.exportCsv(documents)

    fun exportMarkdown(documents: List<ScanDocument>): String =
        LibraryBackupManager.buildSummaryMarkdown(documents)

    fun mergeLibraries(
        existing: List<ScanDocument>,
        incoming: List<ScanDocument>
    ): List<ScanDocument> = LibraryBackupManager.mergeByIdentity(existing, incoming)
}
