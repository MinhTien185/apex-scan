package com.apexscan.pdf.ui.screens.viewer

import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.Normalizer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** box tính theo tỉ lệ 0..1 của trang. */
data class TextLine(val text: String, val box: RectF)
data class SearchHit(val page: Int, val box: RectF)

/** Nhận dạng chữ trên máy (ML Kit) để tìm kiếm và trích xuất văn bản. */
class PdfTextIndex(private val source: PdfPageSource) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val pages = HashMap<Int, List<TextLine>>()

    suspend fun lines(page: Int): List<TextLine> {
        pages[page]?.let { return it }
        val bmp = source.render(page, 1440) ?: return emptyList()
        val result = suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener { text ->
                    val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                        val r = line.boundingBox ?: return@mapNotNull null
                        TextLine(
                            line.text,
                            RectF(r.left.toFloat() / bmp.width, r.top.toFloat() / bmp.height, r.right.toFloat() / bmp.width, r.bottom.toFloat() / bmp.height)
                        )
                    }
                    cont.resume(lines)
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        pages[page] = result
        return result
    }

    suspend fun search(query: String, onProgress: (Int) -> Unit): List<SearchHit> {
        val needle = fold(query.trim())
        if (needle.isEmpty()) return emptyList()
        val hits = mutableListOf<SearchHit>()
        for (page in 0 until source.pageCount) {
            onProgress(page + 1)
            for (line in lines(page)) {
                val hay = fold(line.text)
                var at = hay.indexOf(needle)
                while (at >= 0) {
                    // Ước lượng vị trí cụm từ theo tỉ lệ ký tự trong dòng.
                    val w = line.box.width()
                    val left = line.box.left + w * at / hay.length
                    val right = line.box.left + w * (at + needle.length) / hay.length
                    hits += SearchHit(page, RectF(left, line.box.top, right, line.box.bottom))
                    at = hay.indexOf(needle, at + needle.length)
                }
            }
        }
        return hits
    }

    suspend fun fullText(): String = buildString {
        for (page in 0 until source.pageCount) {
            lines(page).forEach { appendLine(it.text) }
            appendLine()
        }
    }.trim()

    fun close() = recognizer.close()

    /** Bỏ dấu tiếng Việt và hoa/thường vì OCR hay nhận sai dấu. */
    private fun fold(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd')
}
