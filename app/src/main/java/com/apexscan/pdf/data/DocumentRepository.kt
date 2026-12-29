package com.apexscan.pdf.data

import android.content.Context
import com.apexscan.pdf.data.local.ExternalFileBridge
import androidx.core.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class DocumentRepository(private val context: Context) {

    private val indexFile: File by lazy {
        File(context.filesDir, "documents_index.json")
    }

    private val indexBackupFile: File by lazy {
        File(context.filesDir, "documents_index.json.bak")
    }

    private val atomicIndex: AtomicFile by lazy {
        AtomicFile(indexFile)
    }

    val pagesDir: File by lazy {
        File(context.filesDir, "pages").apply { mkdirs() }
    }

    val exportsDir: File by lazy {
        File(context.filesDir, "exports").apply { mkdirs() }
    }

    fun loadDocuments(): List<ScanDocument> {
        if (!indexFile.exists() && !indexBackupFile.exists()) return emptyList()
        val primary = parseIndex(atomicIndex)
        if (primary != null) return primary

        // Fallback to backup copy if main index was corrupted — never silently wipe history
        if (indexBackupFile.exists()) {
            val backup = parseIndex(AtomicFile(indexBackupFile))
            if (backup != null) {
                persist(backup)
                return backup
            }
        }
        return emptyList()
    }

    private fun parseIndex(target: AtomicFile): List<ScanDocument>? {
        return runCatching {
            val raw = String(target.readFully(), Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val path = obj.getString("pdfPath")
                    val f = File(path)
                    if (f.exists()) {
                        add(
                            ScanDocument(
                                id = obj.getString("id"),
                                title = obj.getString("title"),
                                pdfPath = path,
                                sha256 = obj.optString("sha256", ""),
                                pageCount = obj.getInt("pageCount"),
                                fileSizeBytes = obj.optLong("fileSizeBytes", f.length()),
                                createdAtMillis = obj.getLong("createdAtMillis"),
                                folder = obj.optString("folder", ""),
                                isFavorite = obj.optBoolean("isFavorite", false),
                                isTrashed = obj.optBoolean("isTrashed", false),
                                trashedAtMillis = obj.optLong("trashedAtMillis", 0L)
                            )
                        )
                    }
                }
            }.sortedByDescending { it.createdAtMillis }
        }.getOrNull()
    }

    /**
     * Filters out stale index entries pointing to missing or empty PDF files after restore.
     */
    fun pruneMissingDocuments(): List<ScanDocument> {
        val current = loadDocuments()
        val valid = ExternalFileBridge.filterExistingDocuments(current)
        if (valid.size != current.size) {
            persist(valid)
        }
        return valid
    }

    fun saveDocument(doc: ScanDocument): List<ScanDocument> {
        val current = loadDocuments().filterNot { it.id == doc.id }
        val updated = listOf(doc) + current
        persist(updated)
        return updated
    }

    /**
     * Soft-delete entry from index only (file stays on disk until commitDeleteFile is called
     * so Snackbar "Undo" can restore it safely without losing data).
     */
    fun removeDocumentFromIndex(docId: String): Pair<ScanDocument?, List<ScanDocument>> {
        val current = loadDocuments()
        val target = current.find { it.id == docId }
        val updated = current.filterNot { it.id == docId }
        persist(updated)
        return target to updated
    }

    fun commitDeleteFile(doc: ScanDocument) {
        runCatching { File(doc.pdfPath).delete() }
    }

    fun deleteDocument(docId: String): List<ScanDocument> {
        val (target, updated) = removeDocumentFromIndex(docId)
        target?.let { commitDeleteFile(it) }
        return updated
    }

    fun toggleFavorite(docId: String): List<ScanDocument> {
        val updated = loadDocuments().map { doc ->
            if (doc.id == docId) doc.copy(isFavorite = !doc.isFavorite) else doc
        }
        persist(updated)
        return updated
    }

    fun toggleFavoriteBatch(docIds: Set<String>): List<ScanDocument> {
        val current = loadDocuments()
        val anyUnstarred = current.any { it.id in docIds && !it.isFavorite }
        val updated = current.map { doc ->
            if (doc.id in docIds) doc.copy(isFavorite = anyUnstarred) else doc
        }
        persist(updated)
        return updated
    }

    fun renameDocument(docId: String, newTitle: String): List<ScanDocument> {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return loadDocuments()
        val updated = loadDocuments().map { doc ->
            if (doc.id == docId) doc.copy(title = clean) else doc
        }
        persist(updated)
        return updated
    }

    fun moveToFolder(docIds: Set<String>, folder: String): List<ScanDocument> {
        val clean = folder.trim()
        val updated = loadDocuments().map { doc ->
            if (doc.id in docIds) doc.copy(folder = clean) else doc
        }
        persist(updated)
        return updated
    }

    fun moveToTrash(docIds: Set<String>): List<ScanDocument> {
        val now = System.currentTimeMillis()
        val updated = loadDocuments().map { doc ->
            if (doc.id in docIds) doc.copy(isTrashed = true, trashedAtMillis = now) else doc
        }
        persist(updated)
        return updated
    }

    fun restoreFromTrash(docIds: Set<String>): List<ScanDocument> {
        val updated = loadDocuments().map { doc ->
            if (doc.id in docIds) doc.copy(isTrashed = false, trashedAtMillis = 0L) else doc
        }
        persist(updated)
        return updated
    }

    fun permanentlyDelete(docIds: Set<String>): List<ScanDocument> {
        val current = loadDocuments()
        val toRemove = current.filter { it.id in docIds }
        val remaining = current.filterNot { it.id in docIds }
        persist(remaining)
        toRemove.forEach { commitDeleteFile(it) }
        return remaining
    }

    private fun persist(docs: List<ScanDocument>) {
        val array = JSONArray()
        docs.forEach { doc ->
            array.put(
                JSONObject().apply {
                    put("id", doc.id)
                    put("title", doc.title)
                    put("pdfPath", doc.pdfPath)
                    put("sha256", doc.sha256)
                    put("pageCount", doc.pageCount)
                    put("fileSizeBytes", doc.fileSizeBytes)
                    put("createdAtMillis", doc.createdAtMillis)
                    put("folder", doc.folder)
                    put("isFavorite", doc.isFavorite)
                    put("isTrashed", doc.isTrashed)
                    put("trashedAtMillis", doc.trashedAtMillis)
                }
            )
        }
        val bytes = array.toString(2).toByteArray(Charsets.UTF_8)

        // Keep a verified backup of the previous valid index before overwriting
        if (indexFile.exists() && indexFile.length() > 0L) {
            runCatching {
                val backupAtomic = AtomicFile(indexBackupFile)
                var backupStream: FileOutputStream? = null
                try {
                    backupStream = backupAtomic.startWrite()
                    backupStream.write(indexFile.readBytes())
                    backupAtomic.finishWrite(backupStream)
                } catch (_: Exception) {
                    backupAtomic.failWrite(backupStream)
                }
            }
        }

        // Write atomically to prevent partial/truncated JSON wiping all documents
        var stream: FileOutputStream? = null
        try {
            stream = atomicIndex.startWrite()
            stream.write(bytes)
            atomicIndex.finishWrite(stream)
        } catch (e: Exception) {
            atomicIndex.failWrite(stream)
            throw e
        }
    }
}
