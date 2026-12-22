package com.apexscan.pdf.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.apexscan.pdf.data.CanvasAspect
import com.apexscan.pdf.data.FillMode
import com.apexscan.pdf.data.FoldAxis
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.WarpParams
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Optimized native Android geometry engine (v1.3.0):
 * 1. Photoshop-style multi-axis free transform (perspective quad + edge skew).
 * 2. High-resolution 24x24 mesh surface warp with additive Gaussian multi-axis
 *    superposition (supports unlimited independent vertical & horizontal fold axes
 *    with per-axis influence width/falloff!).
 * 3. Outlier-rejected paper background color sampling & full-canvas smart fill.
 */
object SurfaceWarpEngine {

    private const val MESH_COLS = 24
    private const val MESH_ROWS = 24

    /**
     * Samples the dominant paper background color with luminance outlier rejection
     * so dark desk borders, fingers, or dense ink near edges never skew the tone.
     */
    fun samplePaperBackgroundColor(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 8 || h < 8) return Color.WHITE

        val samples = ArrayList<Int>(260)
        val stepX = max(1, w / 26)
        val stepY = max(1, h / 26)
        val bandX = max(2, (w * 0.12f).toInt())
        val bandY = max(2, (h * 0.12f).toInt())

        val topY = (h * 0.06f).toInt().coerceIn(0, h - 1)
        val botY = (h * 0.94f).toInt().coerceIn(0, h - 1)
        val leftX = (w * 0.06f).toInt().coerceIn(0, w - 1)
        val rightX = (w * 0.94f).toInt().coerceIn(0, w - 1)

        for (x in bandX until (w - bandX) step stepX) {
            samples.add(bitmap.getPixel(x, topY))
            samples.add(bitmap.getPixel(x, botY))
        }
        for (y in bandY until (h - bandY) step stepY) {
            samples.add(bitmap.getPixel(leftX, y))
            samples.add(bitmap.getPixel(rightX, y))
        }
        if (samples.isEmpty()) return Color.WHITE

        // Sort by perceived luminance and discard darkest 35% (ink/shadows/table)
        // and brightest 5% (specular glare)
        samples.sortBy { c ->
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            r * 299 + g * 587 + b * 114
        }

        val startIdx = (samples.size * 0.35f).toInt().coerceIn(0, samples.lastIndex)
        val endIdx = (samples.size * 0.95f).toInt().coerceIn(startIdx + 1, samples.size)

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0
        for (i in startIdx until endIdx) {
            val c = samples[i]
            sumR += (c shr 16) and 0xFF
            sumG += (c shr 8) and 0xFF
            sumB += c and 0xFF
            count++
        }
        if (count == 0) return Color.WHITE
        return Color.rgb((sumR / count).toInt(), (sumG / count).toInt(), (sumB / count).toInt())
    }

    fun processGeometry(
        source: Bitmap,
        cropQuad: QuadPoints,
        warpParams: WarpParams,
        fillMode: FillMode,
        fillPadding: Float,
        fillAspect: CanvasAspect
    ): Bitmap {
        val bgColor = when (fillMode) {
            FillMode.PAPER_COLOR -> samplePaperBackgroundColor(source)
            FillMode.WHITE -> Color.WHITE
            FillMode.NONE -> Color.TRANSPARENT
        }
        val effectiveFill = if (fillMode == FillMode.NONE) Color.WHITE else bgColor

        // Step 1: Multi-axis perspective crop / skew
        val warpedQuad = if (cropQuad != QuadPoints.FULL) {
            applyQuadWithBackground(source, cropQuad, effectiveFill)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        // Step 2: Multi-axis Gaussian surface mesh warp
        val surfaceFixed = if (warpParams.hasActiveWarp) {
            val out = applyMultiAxisMeshWarp(warpedQuad, warpParams, effectiveFill)
            if (out != warpedQuad) warpedQuad.recycle()
            out
        } else {
            warpedQuad
        }

        // Step 3: Fill to target canvas aspect & padding using sampled paper tone
        val needsCanvasFill = fillPadding > 0.005f || fillAspect != CanvasAspect.FIT
        return if (needsCanvasFill) {
            val padded = applySmartCanvasFill(
                src = surfaceFixed,
                paddingFraction = fillPadding.coerceIn(0f, 0.22f),
                aspect = fillAspect,
                fillColor = effectiveFill
            )
            if (padded != surfaceFixed) surfaceFixed.recycle()
            padded
        } else {
            surfaceFixed
        }
    }

    private fun applyQuadWithBackground(src: Bitmap, quad: QuadPoints, bgColor: Int): Bitmap {
        val w = src.width.toFloat()
        val h = src.height.toFloat()

        val srcPts = floatArrayOf(
            quad.topLeftX * w, quad.topLeftY * h,
            quad.topRightX * w, quad.topRightY * h,
            quad.bottomRightX * w, quad.bottomRightY * h,
            quad.bottomLeftX * w, quad.bottomLeftY * h
        )

        val estTopW = abs(quad.topRightX - quad.topLeftX) * w
        val estBotW = abs(quad.bottomRightX - quad.bottomLeftX) * w
        val estLeftH = abs(quad.bottomLeftY - quad.topLeftY) * h
        val estRightH = abs(quad.bottomRightY - quad.topRightY) * h
        val outW = max(200, max(estTopW, estBotW).roundToInt())
        val outH = max(200, max(estLeftH, estRightH).roundToInt())

        val dstPts = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat()
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgColor)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(src, matrix, paint)
        return output
    }

    /**
     * Superposes any number of vertical & horizontal crease axes using a
     * smooth Gaussian falloff kernel exp(-d^2 / (2 * sigma^2)).
     */
    fun applyMultiAxisMeshWarp(src: Bitmap, warp: WarpParams, bgColor: Int): Bitmap {
        val activeAxes = warp.axes.filter { it.axis != FoldAxis.NONE && abs(it.curvature) > 0.005f }
        if (activeAxes.isEmpty()) return src

        val w = src.width.toFloat()
        val h = src.height.toFloat()
        val output = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgColor)

        val verts = FloatArray((MESH_COLS + 1) * (MESH_ROWS + 1) * 2)
        var idx = 0

        for (row in 0..MESH_ROWS) {
            val v = row.toFloat() / MESH_ROWS
            val centeredV = v - 0.5f
            for (col in 0..MESH_COLS) {
                val u = col.toFloat() / MESH_COLS
                val centeredU = u - 0.5f

                var dx = 0f
                var dy = 0f

                for (item in activeAxes) {
                    val pos = item.position.coerceIn(0.08f, 0.92f)
                    val strength = item.curvature.coerceIn(-1f, 1f)
                    val sigma = item.influence.coerceIn(0.10f, 0.60f)
                    val invTwoSigmaSq = 1f / (2f * sigma * sigma)

                    when (item.axis) {
                        FoldAxis.VERTICAL -> {
                            val dist = u - pos
                            val gaussian = exp(-(dist * dist) * invTwoSigmaSq).toFloat()
                            // Flattens vertical bow along crease + smooth lateral pull-in
                            dy += strength * gaussian * centeredV * h * 0.22f
                            dx += strength * gaussian * sin((dist / sigma).coerceIn(-1.5f, 1.5f) * (PI / 2.0)).toFloat() * w * 0.042f * (1f - abs(centeredV))
                        }
                        FoldAxis.HORIZONTAL -> {
                            val dist = v - pos
                            val gaussian = exp(-(dist * dist) * invTwoSigmaSq).toFloat()
                            dx += strength * gaussian * centeredU * w * 0.22f
                            dy += strength * gaussian * sin((dist / sigma).coerceIn(-1.5f, 1.5f) * (PI / 2.0)).toFloat() * h * 0.042f * (1f - abs(centeredU))
                        }
                        FoldAxis.NONE -> Unit
                    }
                }

                // Soft safety clamp to avoid extreme mesh self-folding
                val finalX = (u * w + dx).coerceIn(-w * 0.35f, w * 1.35f)
                val finalY = (v * h + dy).coerceIn(-h * 0.35f, h * 1.35f)
                verts[idx++] = finalX
                verts[idx++] = finalY
            }
        }

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmapMesh(src, MESH_COLS, MESH_ROWS, verts, 0, null, 0, paint)
        return output
    }

    private fun applySmartCanvasFill(
        src: Bitmap,
        paddingFraction: Float,
        aspect: CanvasAspect,
        fillColor: Int
    ): Bitmap {
        val baseW = src.width.toFloat()
        val baseH = src.height.toFloat()

        val targetRatio = when (aspect) {
            CanvasAspect.A4_PORTRAIT -> 210f / 297f
            CanvasAspect.A4_LANDSCAPE -> 297f / 210f
            CanvasAspect.FIT -> baseW / baseH
        }

        val padMultiplier = 1f + paddingFraction * 2f
        val paddedW = baseW * padMultiplier
        val paddedH = baseH * padMultiplier

        val outW: Int
        val outH: Int
        if (paddedW / paddedH > targetRatio) {
            outW = max(200, paddedW.roundToInt())
            outH = max(200, (paddedW / targetRatio).roundToInt())
        } else {
            outH = max(200, paddedH.roundToInt())
            outW = max(200, (paddedH * targetRatio).roundToInt())
        }

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(fillColor)

        val scale = min(
            (outW * (1f - paddingFraction * 2f)) / baseW,
            (outH * (1f - paddingFraction * 2f)) / baseH
        )
        val drawW = baseW * scale
        val drawH = baseH * scale
        val left = (outW - drawW) / 2f
        val top = (outH - drawH) / 2f
        val dst = RectF(left, top, left + drawW, top + drawH)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(src, null, dst, paint)
        return output
    }
}
