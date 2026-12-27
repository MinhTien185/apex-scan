package com.apexscan.pdf.ui.screens.viewer

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Render trang khi cần (không nạp hết vào RAM như bản cũ), nên mở được PDF hơn 30 trang.
 * PdfRenderer không an toàn đa luồng nên mọi thao tác đều qua mutex.
 */
class PdfPageSource(val file: File) {
    private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = try {
        PdfRenderer(pfd)
    } catch (e: Throwable) {
        pfd.close()
        throw e
    }
    private val mutex = Mutex()
    private var closed = false

    val pageCount: Int = renderer.pageCount

    /** Tỉ lệ rộng / cao của từng trang. */
    val ratios: List<Float> = (0 until pageCount).map { i ->
        renderer.openPage(i).use { (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(0.2f, 5f) }
    }

    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 5).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    fun cached(index: Int, width: Int): Bitmap? = cache.get("$index@$width")

    suspend fun render(index: Int, width: Int): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed || index !in 0 until pageCount) return@withLock null
            cache.get("$index@$width") ?: renderer.openPage(index).use { page ->
                val height = (width / ratios[index]).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                cache.put("$index@$width", bmp)
                bmp
            }
        }
    }

    suspend fun close() {
        mutex.withLock {
            if (!closed) {
                closed = true
                cache.evictAll()
                renderer.close()
                pfd.close()
            }
        }
    }
}
