package com.apexscan.pdf.data.repository

import android.content.Context
import com.apexscan.pdf.data.DocumentRepository
import com.apexscan.pdf.data.ScanDocument

/**
 * Clean-architecture repository wrapper delegating to the atomic JSON DocumentRepository.
 */
class DefaultDocumentRepository(context: Context) {
    private val delegate = DocumentRepository(context)

    fun loadAll(): List<ScanDocument> = delegate.loadDocuments()
    fun save(document: ScanDocument): List<ScanDocument> = delegate.saveDocument(document)
    fun toggleFavorite(docId: String): List<ScanDocument> = delegate.toggleFavorite(docId)
    fun toggleFavoriteBatch(docIds: Set<String>): List<ScanDocument> = delegate.toggleFavoriteBatch(docIds)
    fun rename(docId: String, title: String): List<ScanDocument> = delegate.renameDocument(docId, title)
    fun moveToFolder(docIds: Set<String>, folder: String): List<ScanDocument> = delegate.moveToFolder(docIds, folder)
    fun moveToTrash(docIds: Set<String>): List<ScanDocument> = delegate.moveToTrash(docIds)
    fun restoreFromTrash(docIds: Set<String>): List<ScanDocument> = delegate.restoreFromTrash(docIds)
    fun deleteForever(docIds: Set<String>): List<ScanDocument> = delegate.permanentlyDelete(docIds)
}
