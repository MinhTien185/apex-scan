package com.apexscan.pdf.data.local

import android.content.Context
import java.io.File

/**
 * Centralized local directory paths matching res/xml/file_paths.xml and backup exclusion rules.
 */
object LocalStoragePaths {
    const val EXPORTS_DIR = "exports"
    const val PAGES_DIR = "pages"
    const val SIGNATURES_DIR = "signatures"
    const val INDEX_FILE = "documents_index.json"
    const val INDEX_BACKUP_FILE = "documents_index.json.bak"
    const val NOTES_FILE = "document_notes.json"

    fun exportsDir(context: Context): File = File(context.filesDir, EXPORTS_DIR).apply { mkdirs() }
    fun pagesDir(context: Context): File = File(context.filesDir, PAGES_DIR).apply { mkdirs() }
    fun cacheExportsDir(context: Context): File = File(context.cacheDir, EXPORTS_DIR).apply { mkdirs() }
}
