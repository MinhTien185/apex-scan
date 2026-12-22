package com.apexscan.pdf.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.apexscan.pdf.data.ScanDocument
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Advanced v1.5.0 tools running 100% on-device:
 * - ML Kit Text Recognition (OCR) for images & multi-page PDFs
 * - ML Kit QR & Barcode Scanner
 * - Real Password Encryption (PDFBox StandardProtectionPolicy)
 * - Valid OpenXML Word (.docx) generator
 * - UTF-8 BOM CSV spreadsheet generator
 */
object AdvancedToolsEngine {

    private fun ensurePdfBox(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    cont.resume(result.text)
                }
                .addOnFailureListener { err ->
                    recognizer.close()
                    cont.resumeWithException(err)
                }
        }

    suspend fun extractTextFromImageUri(context: Context, imageUri: Uri): String {
        val bmp = context.contentResolver.openInputStream(imageUri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: error("Cannot decode image.")
        return try {
            recognizeTextFromBitmap(bmp)
        } finally {
            bmp.recycle()
        }
    }

    suspend fun extractTextFromPdfUri(context: Context, pdfUri: Uri): String {
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val builder = StringBuilder()
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val maxPages = renderer.pageCount.coerceAtMost(20)
                    for (i in 0 until maxPages) {
                        renderer.openPage(i).use { page ->
                            val bmpW = (page.width * 1.8f).toInt().coerceIn(800, 1800)
                            val bmpH = (page.height * 1.8f).toInt().coerceIn(800, 2400)
                            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val text = recognizeTextFromBitmap(bmp)
                            bmp.recycle()
                            if (maxPages > 1) {
                                builder.append("--- Page ").append(i + 1).append(" ---\n")
                            }
                            builder.append(text.trim()).append("\n\n")
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        return builder.toString().trim()
    }

    suspend fun scanBarcodesFromImageUri(context: Context, imageUri: Uri): List<String> =
        suspendCancellableCoroutine { cont ->
            val bmp = context.contentResolver.openInputStream(imageUri)?.use {
                BitmapFactory.decodeStream(it)
            }
            if (bmp == null) {
                cont.resumeWithException(IllegalStateException("Cannot decode image."))
                return@suspendCancellableCoroutine
            }
            val scanner = BarcodeScanning.getClient()
            val image = InputImage.fromBitmap(bmp, 0)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    scanner.close()
                    bmp.recycle()
                    val values = barcodes.mapNotNull { it.rawValue ?: it.displayValue }.distinct()
                    cont.resume(values)
                }
                .addOnFailureListener { err ->
                    scanner.close()
                    bmp.recycle()
                    cont.resumeWithException(err)
                }
        }

    /**
     * Encrypts a PDF with a real user & owner password using PDFBox-Android (AES-128).
     */
    fun lockPdfWithPassword(
        context: Context,
        pdfUri: Uri,
        password: String,
        exportsDir: File
    ): ScanDocument {
        require(password.isNotBlank()) { "Password cannot be empty." }
        ensurePdfBox(context)
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val outFile = File(exportsDir.apply { mkdirs() }, "Locked_${System.currentTimeMillis()}.pdf")
        var pageCount = 0

        try {
            PDDocument.load(temp).use { doc ->
                pageCount = doc.numberOfPages
                val ap = AccessPermission()
                val spp = StandardProtectionPolicy(password, password, ap).apply {
                    encryptionKeyLength = 128
                    permissions = ap
                }
                doc.protect(spp)
                doc.save(outFile)
            }
        } finally {
            temp.delete()
        }

        return ScanDocument(
            title = "Locked_${System.currentTimeMillis() % 100000}",
            pdfPath = outFile.absolutePath,
            sha256 = PdfExporter.computeSha256(outFile),
            pageCount = pageCount,
            fileSizeBytes = outFile.length()
        )
    }

    /**
     * Builds a valid minimal OpenXML Word document (.docx) from extracted OCR text.
     */
    fun exportTextToDocx(text: String, exportsDir: File, baseName: String = "ApexScan_Word"): File {
        val outFile = File(exportsDir.apply { mkdirs() }, "${baseName}_${System.currentTimeMillis()}.docx")
        val paragraphsXml = text.split("\n").joinToString("") { line ->
            val escaped = line
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            "<w:p><w:r><w:t xml:space=\"preserve\">$escaped</w:t></w:r></w:p>"
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>$paragraphsXml<w:sectPr/></w:body>
</w:document>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            zos.putNextEntry(ZipEntry("[Content_Types].xml"))
            zos.write(contentTypes.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("_rels/.rels"))
            zos.write(rels.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("word/document.xml"))
            zos.write(documentXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return outFile
    }

    /**
     * Builds a UTF-8 BOM CSV file from extracted text lines (Excel & Google Sheets friendly).
     */
    fun exportTextToCsv(text: String, exportsDir: File, baseName: String = "ApexScan_Table"): File {
        val outFile = File(exportsDir.apply { mkdirs() }, "${baseName}_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.append("\uFEFF") // UTF-8 BOM for proper Vietnamese rendering in Excel
        text.split("\n").forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty()) {
                val cells = trimmed.split(Regex("\\s{2,}|\\t|\\|"))
                sb.append(cells.joinToString(",") { cell ->
                    "\"${cell.replace("\"", "\"\"")}\""
                }).append("\n")
            }
        }
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        return outFile
    }

    private fun copyUriToTemp(context: Context, uri: Uri, suffix: String): File? = runCatching {
        val temp = File.createTempFile("apex_adv_", suffix, context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return null
        temp
    }.getOrNull()
}
