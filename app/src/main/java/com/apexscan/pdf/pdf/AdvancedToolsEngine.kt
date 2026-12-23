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
import com.google.mlkit.vision.text.Text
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
import kotlin.math.abs

/**
 * Advanced v2.1.0 tools running 100% on-device:
 * - ML Kit Text Recognition (OCR) for images & multi-page PDFs
 * - OCR Layout-aware Table Extraction (bounding-box row/column clustering)
 * - ML Kit QR & Barcode Scanner
 * - Real Password Encryption (PDFBox StandardProtectionPolicy, AES-128)
 * - Real styled OpenXML Word (.docx) generator
 * - Real OpenXML Excel (.xlsx) generator (with sharedStrings, styles, borders, column widths)
 */
object AdvancedToolsEngine {

    private fun ensurePdfBox(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    suspend fun recognizeVisionTextFromBitmap(bitmap: Bitmap): Text =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    cont.resume(result)
                }
                .addOnFailureListener { err ->
                    recognizer.close()
                    cont.resumeWithException(err)
                }
        }

    suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String =
        recognizeVisionTextFromBitmap(bitmap).text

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

    /**
     * Runs ML Kit OCR on every page of a PDF and reconstructs rows & columns
     * using each word/line bounding box so scanned tables land in separate Excel cells.
     */
    suspend fun extractTableRowsFromPdfUri(context: Context, pdfUri: Uri): List<List<String>> {
        val temp = copyUriToTemp(context, pdfUri, ".pdf") ?: error("Cannot read PDF.")
        val allRows = mutableListOf<List<String>>()
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val maxPages = renderer.pageCount.coerceAtMost(20)
                    for (i in 0 until maxPages) {
                        renderer.openPage(i).use { page ->
                            val bmpW = (page.width * 1.9f).toInt().coerceIn(900, 2000)
                            val bmpH = (page.height * 1.9f).toInt().coerceIn(900, 2600)
                            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val visionText = recognizeVisionTextFromBitmap(bmp)
                            bmp.recycle()

                            if (maxPages > 1) {
                                allRows.add(listOf("Trang ${i + 1}"))
                            }
                            val pageRows = clusterVisionTextToRows(visionText)
                            allRows.addAll(pageRows)
                            if (maxPages > 1 && i < maxPages - 1) {
                                allRows.add(listOf(""))
                            }
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        return if (allRows.isEmpty()) listOf(listOf("(Không tìm thấy văn bản OCR)")) else allRows
    }

    private data class OcrBox(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val centerY: Float get() = (top + bottom) / 2f
        val height: Int get() = (bottom - top).coerceAtLeast(1)
    }

    private fun clusterVisionTextToRows(visionText: Text): List<List<String>> {
        val boxes = mutableListOf<OcrBox>()
        visionText.textBlocks.forEach { block ->
            block.lines.forEach { line ->
                val elements = line.elements
                if (elements.isNotEmpty()) {
                    elements.forEach { el ->
                        val rect = el.boundingBox
                        if (rect != null && el.text.isNotBlank()) {
                            boxes.add(OcrBox(el.text.trim(), rect.left, rect.top, rect.right, rect.bottom))
                        }
                    }
                } else {
                    val rect = line.boundingBox
                    if (rect != null && line.text.isNotBlank()) {
                        boxes.add(OcrBox(line.text.trim(), rect.left, rect.top, rect.right, rect.bottom))
                    }
                }
            }
        }
        if (boxes.isEmpty()) return emptyList()

        val sorted = boxes.sortedBy { it.centerY }
        val rowGroups = mutableListOf<MutableList<OcrBox>>()
        for (box in sorted) {
            val matching = rowGroups.lastOrNull { group ->
                val avgY = group.map { it.centerY }.average().toFloat()
                val avgH = group.map { it.height }.average().toFloat()
                abs(box.centerY - avgY) <= avgH * 0.58f
            }
            if (matching != null) {
                matching.add(box)
            } else {
                rowGroups.add(mutableListOf(box))
            }
        }

        return rowGroups.map { row ->
            val byX = row.sortedBy { it.left }
            val avgH = byX.map { it.height }.average().toFloat().coerceAtLeast(8f)
            val gapThreshold = avgH * 1.45f
            val cells = mutableListOf<String>()
            var currentText = StringBuilder(byX.first().text)
            var prevRight = byX.first().right
            for (k in 1 until byX.size) {
                val item = byX[k]
                val gap = item.left - prevRight
                if (gap > gapThreshold) {
                    cells.add(currentText.toString().trim())
                    currentText = StringBuilder(item.text)
                } else {
                    currentText.append(' ').append(item.text)
                }
                if (item.right > prevRight) prevRight = item.right
            }
            cells.add(currentText.toString().trim())
            cells
        }.filter { row -> row.any { it.isNotBlank() } }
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
     * Builds a real, styled OpenXML Word document (.docx) from extracted OCR text.
     * Supports headings for page markers and real page breaks between pages.
     */
    fun exportTextToDocx(text: String, exportsDir: File, baseName: String = "ApexScan_Word"): File {
        val outFile = File(exportsDir.apply { mkdirs() }, "${baseName}_${System.currentTimeMillis()}.docx")
        val lines = text.split("\n")
        val bodyBuilder = StringBuilder()

        var seenPageHeader = false
        for (rawLine in lines) {
            val line = rawLine.trimEnd()
            val pageHeaderMatch = Regex("^---\\s*(Page|Trang)\\s+(\\d+)\\s*---$").matchEntire(line.trim())
            if (pageHeaderMatch != null) {
                if (seenPageHeader) {
                    bodyBuilder.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
                }
                seenPageHeader = true
                val label = xmlEscape("${pageHeaderMatch.groupValues[1]} ${pageHeaderMatch.groupValues[2]}")
                bodyBuilder.append(
                    "<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/></w:pPr>" +
                        "<w:r><w:t xml:space=\"preserve\">$label</w:t></w:r></w:p>"
                )
            } else if (line.isBlank()) {
                bodyBuilder.append("<w:p/>")
            } else {
                val escaped = xmlEscape(line)
                bodyBuilder.append(
                    "<w:p><w:pPr><w:spacing w:after=\"120\" w:line=\"276\" w:lineRule=\"auto\"/></w:pPr>" +
                        "<w:r><w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:cs=\"Arial\"/><w:sz w:val=\"22\"/></w:rPr>" +
                        "<w:t xml:space=\"preserve\">$escaped</w:t></w:r></w:p>"
                )
            }
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:rPr>
      <w:rFonts w:ascii="Arial" w:hAnsi="Arial" w:cs="Arial"/>
      <w:sz w:val="22"/>
      <w:color w:val="1E293B"/>
    </w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/>
    <w:basedOn w:val="Normal"/>
    <w:pPr><w:spacing w:before="160" w:after="120"/></w:pPr>
    <w:rPr>
      <w:b/>
      <w:sz w:val="28"/>
      <w:color w:val="0F766E"/>
    </w:rPr>
  </w:style>
</w:styles>"""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyBuilder
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rels)
            putZipText(zos, "word/_rels/document.xml.rels", docRels)
            putZipText(zos, "word/styles.xml", stylesXml)
            putZipText(zos, "word/document.xml", documentXml)
        }
        return outFile
    }

    /**
     * Builds a real OpenXML Excel workbook (.xlsx) from OCR table rows.
     * Compatible with Microsoft Excel, Google Sheets, WPS Office, LibreOffice.
     */
    fun exportRowsToXlsx(rows: List<List<String>>, exportsDir: File, baseName: String = "ApexScan_Excel"): File {
        val outFile = File(exportsDir.apply { mkdirs() }, "${baseName}_${System.currentTimeMillis()}.xlsx")
        val safeRows = if (rows.isEmpty()) listOf(listOf("ApexScan OCR")) else rows

        // Build deduplicated sharedStrings table
        val stringMap = LinkedHashMap<String, Int>()
        val sharedList = mutableListOf<String>()
        fun internString(value: String): Int {
            return stringMap.getOrPut(value) {
                val idx = sharedList.size
                sharedList.add(value)
                idx
            }
        }

        val maxCols = safeRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val colWidths = IntArray(maxCols) { 14 }
        safeRows.forEach { row ->
            row.forEachIndexed { cIdx, cell ->
                val w = (cell.length + 4).coerceIn(12, 48)
                if (w > colWidths[cIdx]) colWidths[cIdx] = w
            }
        }

        val colsXml = buildString {
            append("<cols>")
            colWidths.forEachIndexed { idx, width ->
                val colNum = idx + 1
                append("<col min=\"$colNum\" max=\"$colNum\" width=\"$width\" customWidth=\"1\"/>")
            }
            append("</cols>")
        }

        val sheetDataXml = buildString {
            append("<sheetData>")
            safeRows.forEachIndexed { rIdx, row ->
                val excelRow = rIdx + 1
                val styleId = if (rIdx == 0) 1 else 2
                append("<row r=\"$excelRow\">")
                row.forEachIndexed { cIdx, value ->
                    val cellRef = "${excelColName(cIdx)}$excelRow"
                    val numVal = value.trim().replace(",", "").toDoubleOrNull()
                    if (rIdx > 0 && numVal != null && value.trim().matches(Regex("^-?\\d+(\\.\\d+)?$"))) {
                        append("<c r=\"$cellRef\" s=\"$styleId\"><v>$numVal</v></c>")
                    } else {
                        val sIdx = internString(value)
                        append("<c r=\"$cellRef\" t=\"s\" s=\"$styleId\"><v>$sIdx</v></c>")
                    }
                }
                append("</row>")
            }
            append("</sheetData>")
        }

        val sharedStringsXml = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            append("<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" count=\"${sharedList.size}\" uniqueCount=\"${sharedList.size}\">")
            sharedList.forEach { s ->
                append("<si><t xml:space=\"preserve\">${xmlEscape(s)}</t></si>")
            }
            append("</sst>")
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="OCR Data" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Arial"/><color rgb="FF1E293B"/></font>
    <font><b/><sz val="11"/><name val="Arial"/><color rgb="FF064E3B"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD1FAE5"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
  </cellXfs>
</styleSheet>"""

        val sheet1Xml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  $colsXml
  $sheetDataXml
</worksheet>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rels)
            putZipText(zos, "xl/workbook.xml", workbookXml)
            putZipText(zos, "xl/_rels/workbook.xml.rels", workbookRels)
            putZipText(zos, "xl/styles.xml", stylesXml)
            putZipText(zos, "xl/sharedStrings.xml", sharedStringsXml)
            putZipText(zos, "xl/worksheets/sheet1.xml", sheet1Xml)
        }
        return outFile
    }

    /**
     * Convenience wrapper to export plain text lines into a real .xlsx workbook.
     */
    fun exportTextToXlsx(text: String, exportsDir: File, baseName: String = "ApexScan_Excel"): File {
        val rows = text.split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line -> line.split(Regex("\\s{2,}|\\t|\\|")).map { it.trim() } }
        return exportRowsToXlsx(rows, exportsDir, baseName)
    }

    private fun excelColName(indexZeroBased: Int): String {
        var n = indexZeroBased
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun xmlEscape(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun putZipText(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun copyUriToTemp(context: Context, uri: Uri, suffix: String): File? = runCatching {
        val temp = File.createTempFile("apex_adv_", suffix, context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return null
        temp
    }.getOrNull()
}
