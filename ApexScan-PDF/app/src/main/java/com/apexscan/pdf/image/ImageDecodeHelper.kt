package com.apexscan.pdf.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Decodes images safely with EXIF orientation correction and bounded max dimension
 * to prevent sideways ID cards/photos and OutOfMemoryError on high-megapixel cameras.
 */
object ImageDecodeHelper {

    fun decodeOrientedBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 2048
    ): Bitmap {
        val resolver = context.contentResolver

        // 1. Read bounds only (zero pixel allocation)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("Cannot read image bounds.")
        }

        // 2. Compute power-of-two inSampleSize
        var sampleSize = 1
        while (
            max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimensionPx * 2
        ) {
            sampleSize *= 2
        }

        // 3. Decode downsampled bitmap
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampled = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Cannot decode image.")

        // 4. Read EXIF orientation safely (API 24+ supports InputStream on ExifInterface)
        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        // Scale further if still larger than maxDimensionPx
        val longest = max(sampled.width, sampled.height)
        if (longest > maxDimensionPx) {
            val scale = maxDimensionPx.toFloat() / longest.toFloat()
            matrix.postScale(scale, scale)
        }

        return if (matrix.isIdentity) {
            sampled
        } else {
            val transformed = Bitmap.createBitmap(
                sampled, 0, 0, sampled.width, sampled.height, matrix, true
            )
            if (transformed != sampled) sampled.recycle()
            transformed
        }
    }
}
