package com.apexscan.pdf.data.local

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.pdf.PdfExporter
import java.io.File
import java.io.FileOutputStream

/**
 * Isolates FileProvider URI resolution, safe external sharing/viewing intents,
 * incoming PDF import logic, and restore-index integrity filtering outside Composable UI.
 */
object ExternalFileBridge {

    fun sanitizeFilename(rawName: String, fallbackPrefix: String = "imported"): String {
        val cleaned = rawName
            .replace(Regex("[^a-zA-Z0-9._\\-\\p{L} ]"), "_")
            .replace("..", "_")
            .trim()
        return cleaned.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }
    }

    fun ensurePdfExtension(name: String): String =
        if (name.endsWith(".pdf", ignoreCase = true)) name else "$name.pdf"

    /**
     * Prevents restored or stale document indices from referencing missing/empty PDF files on disk.
     */
    fun filterExistingDocuments(docs: List<ScanDocument>): List<ScanDocument> =
        docs.filter { doc ->
            val f = File(doc.pdfPath)
            f.exists() && f.isFile && f.length() > 0L
        }

    fun resolveShareableUri(
        context: Context,
        file: File,
        allowedDirs: List<File>
    ): Uri {
        val canonical = runCatching { file.canonicalFile }.getOrDefault(file)
        val allowedRoots = allowedDirs.map { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }
        val shareFile = if (allowedRoots.any { root -> canonical.path.startsWith(root) }) {
            canonical
        } else {
            val safeName = sanitizeFilename(file.name, fallbackPrefix = "share")
            val copied = File(LocalStoragePaths.cacheExportsDir(context), "share_${System.currentTimeMillis()}_$safeName")
            file.inputStream().use { input -> FileOutputStream(copied).use { output -> input.copyTo(output) } }
            copied
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
    }

    fun launchShareIntent(
        context: Context,
        file: File,
        allowedDirs: List<File>,
        mimeType: String,
        chooserTitle: String,
        subject: String? = null
    ) {
        val uri = resolveShareableUri(context, file, allowedDirs)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = ClipData.newRawUri(chooserTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun launchOpenPdfIntent(
        context: Context,
        file: File,
        allowedDirs: List<File>,
        title: String
    ) {
        val uri = resolveShareableUri(context, file, allowedDirs)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun importExternalPdf(
        context: Context,
        uri: Uri,
        exportsDir: File
    ): ScanDocument {
        var displayName = "PDF_${System.currentTimeMillis()}.pdf"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
            }
        }
        val finalName = ensurePdfExtension(sanitizeFilename(displayName, fallbackPrefix = "imported"))
        val target = File(exportsDir, "open_${System.currentTimeMillis()}_$finalName")
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
            true
        } ?: false
        check(copied && target.exists() && target.length() > 0L) { "Empty PDF stream" }
        val pageCount = runCatching {
            ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount.coerceAtLeast(1) }
            }
        }.getOrDefault(1)
        val title = finalName.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "PDF" }
        return ScanDocument(
            title = title,
            pdfPath = target.absolutePath,
            sha256 = PdfExporter.computeSha256(target),
            pageCount = pageCount,
            fileSizeBytes = target.length()
        )
    }
}
