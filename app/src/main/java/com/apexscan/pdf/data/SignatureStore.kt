package com.apexscan.pdf.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

data class SavedSignature(
    val id: String,
    val file: File,
    val bitmap: Bitmap
)

object SignatureStore {
    private fun dir(context: Context): File =
        File(context.filesDir, "signatures").apply { mkdirs() }

    fun listSaved(context: Context): List<SavedSignature> {
        return dir(context)
            .listFiles { f -> f.isFile && f.extension.equals("png", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { file ->
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@mapNotNull null
                SavedSignature(id = file.nameWithoutExtension, file = file, bitmap = bmp)
            }
            ?: emptyList()
    }

    fun save(context: Context, bitmap: Bitmap): File {
        val out = File(dir(context), "sig_${System.currentTimeMillis()}.png")
        FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        return out
    }

    fun delete(signature: SavedSignature) {
        runCatching { signature.file.delete() }
    }

    /**
     * Converts light paper/shadow pixels into transparent alpha while preserving
     * crisp ink strokes (black, blue, red, green) with smooth anti-aliased edges.
     */
    fun removeBackground(source: Bitmap, threshold: Int = 185): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        val safeThresh = threshold.coerceIn(120, 248)

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            out[i] = if (lum >= safeThresh) {
                0x00000000
            } else {
                val strength = ((safeThresh - lum).toFloat() / 68f).coerceIn(0.28f, 1f)
                val alpha = (strength * 255).toInt()
                (alpha shl 24) or (c and 0x00FFFFFF)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Recolors any transparent ink signature (including saved signatures)
     * while preserving exact stroke alpha edges.
     */
    fun recolor(source: Bitmap, newColorArgb: Int): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val rgb = newColorArgb and 0x00FFFFFF
        for (i in pixels.indices) {
            val alpha = (pixels[i] ushr 24) and 0xFF
            if (alpha > 8) {
                pixels[i] = (alpha shl 24) or rgb
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
