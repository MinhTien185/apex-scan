package com.apexscan.pdf.data

/**
 * Portable Ecosystem & Backup utilities (ApexScan 4.5 P2).
 * Pure JVM (no org.json dependency) so unit tests run directly on CI.
 */
object LibraryBackupManager {

    private fun csvEscape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    /**
     * Exports document metadata as RFC-4180 CSV (safe to open in Excel / Google Sheets).
     */
    fun exportCsv(documents: List<ScanDocument>): String {
        val sb = StringBuilder()
        sb.appendLine("id,title,folder,isFavorite,isTrashed,pageCount,fileSizeBytes,sha256,createdAtMillis")
        for (doc in documents) {
            sb.append(csvEscape(doc.id)).append(',')
                .append(csvEscape(doc.title)).append(',')
                .append(csvEscape(doc.folder)).append(',')
                .append(doc.isFavorite).append(',')
                .append(doc.isTrashed).append(',')
                .append(doc.pageCount).append(',')
                .append(doc.fileSizeBytes).append(',')
                .append(csvEscape(doc.sha256)).append(',')
                .append(doc.createdAtMillis)
                .append('\n')
        }
        return sb.toString()
    }

    /**
     * Generates a clean Markdown catalog of active (non-trashed) documents for sharing or archiving.
     */
    fun buildSummaryMarkdown(documents: List<ScanDocument>): String {
        val active = documents.filterNot { it.isTrashed }
        val sb = StringBuilder()
        sb.appendLine("# ApexScan PDF Library")
        sb.appendLine()
        sb.appendLine("- Documents: ${active.size}")
        sb.appendLine("- Total pages: ${active.sumOf { it.pageCount }}")
        sb.appendLine("- Favorites: ${active.count { it.isFavorite }}")
        if (active.isEmpty()) return sb.toString()

        sb.appendLine()
        sb.appendLine("| Title | Folder | Pages | Size (bytes) | Favorite |")
        sb.appendLine("|---|---|---:|---:|:---:|")
        for (doc in active) {
            val title = doc.title.replace("|", "\\|")
            val folder = doc.folder.ifBlank { "-" }.replace("|", "\\|")
            val fav = if (doc.isFavorite) "Yes" else "No"
            sb.appendLine("| $title | $folder | ${doc.pageCount} | ${doc.fileSizeBytes} | $fav |")
        }
        return sb.toString()
    }

    /**
     * Merges an incoming list of document entries into an existing list without duplicating
     * matching IDs or non-empty SHA-256 hashes. Preserves existing entries on collision.
     */
    fun mergeByIdentity(
        existing: List<ScanDocument>,
        incoming: List<ScanDocument>
    ): List<ScanDocument> {
        val seenIds = existing.map { it.id }.toMutableSet()
        val seenHashes = existing.mapNotNull { it.sha256.takeIf(String::isNotBlank) }.toMutableSet()
        val added = mutableListOf<ScanDocument>()

        for (doc in incoming) {
            val hasDupHash = doc.sha256.isNotBlank() && doc.sha256 in seenHashes
            if (doc.id in seenIds || hasDupHash) continue
            seenIds.add(doc.id)
            if (doc.sha256.isNotBlank()) seenHashes.add(doc.sha256)
            added.add(doc)
        }
        return existing + added
    }
}
