package com.apexscan.pdf.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

enum class DocumentAspectPreset(val labelEn: String, val labelVi: String, val ratio: Float) {
    A4("A4 (210x297mm)", "A4 (210x297mm)", 210f / 297f),
    LETTER("US Letter", "US Letter", 8.5f / 11f),
    ID_CARD("ID Card (85x54mm)", "Thẻ CCCD / ID", 85.6f / 54f),
    PASSPORT_3X4("Photo 3x4", "Ảnh thẻ 3x4", 3f / 4f),
    PASSPORT_4X6("Photo 4x6", "Ảnh thẻ 4x6", 4f / 6f),
    SQUARE("Square 1:1", "Vuông 1:1", 1f)
}

object PhotoAdjustEngine {
    /**
     * Pure-Android ColorMatrix fine tuner inspired by Scanny's AdjustUtil & ColorFilter.
     * brightness: -100..100, contrast: 0.5..2.0, saturation: 0.0..2.0
     */
    fun adjust(
        src: Bitmap,
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f
    ): Bitmap {
        val b = brightness.coerceIn(-100f, 100f)
        val c = contrast.coerceIn(0.5f, 2.0f)
        val s = saturation.coerceIn(0f, 2.0f)

        val satMatrix = ColorMatrix().apply { setSaturation(s) }
        val t = (-.5f * c + .5f) * 255f + b
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(bcMatrix)

        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(satMatrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun cropToPreset(src: Bitmap, preset: DocumentAspectPreset): Bitmap {
        val targetRatio = preset.ratio
        val srcRatio = src.width.toFloat() / src.height.coerceAtLeast(1)
        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = src.height
            cropW = (cropH * targetRatio).toInt().coerceIn(1, src.width)
        } else {
            cropW = src.width
            cropH = (cropW / targetRatio).toInt().coerceIn(1, src.height)
        }
        val x = (src.width - cropW) / 2
        val y = (src.height - cropH) / 2
        return Bitmap.createBitmap(src, x, y, cropW, cropH)
    }
}
