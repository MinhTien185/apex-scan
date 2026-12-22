package com.apexscan.pdf.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DocumentRepository(private val context: Context) {

    private val indexFile: File by lazy {
        File(context.filesDir, "documents_index.json")
    }

    val pagesDir: File by lazy {
        File(context.filesDir, "pages").apply { mkdirs() }
    }

    val exportsDir: File by lazy {
        File(context.filesDir, "exports").apply { mkdirs() }
    }

    fun loadDocuments(): List<ScanDocument> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(indexFile.readText(Charsets.UTF_8))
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
                                createdAtMillis = obj.getLong("createdAtMillis")
                            )
                        )
                    }
                }
            }.sortedByDescending { it.createdAtMillis }
        }.getOrDefault(emptyList())
    }

    fun saveDocument(doc: ScanDocument): List<ScanDocument> {
        val current = loadDocuments().filterNot { it.id == doc.id }
        val updated = listOf(doc) + current
        persist(updated)
        return updated
    }

    fun deleteDocument(docId: String): List<ScanDocument> {
        val current = loadDocuments()
        current.find { it.id == docId }?.let { target ->
            runCatching { File(target.pdfPath).delete() }
        }
        val updated = current.filterNot { it.id == docId }
        persist(updated)
        return updated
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
                }
            )
        }
        indexFile.writeText(array.toString(2), Charsets.UTF_8)
    }
}
