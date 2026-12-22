package com.apexscan.pdf.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.apexscan.pdf.data.CanvasAspect
import com.apexscan.pdf.data.FillMode
import com.apexscan.pdf.data.FoldAxis
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.WarpParams
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Android native geometry engine providing:
 * 1. Photoshop-style multi-axis free transform (perspective quad + edge skew).
 * 2. Smooth 16x16 mesh surface warping for folded/creased book & receipt pages.
 * 3. Dominant paper-tone background color sampling & full-canvas smart fill.
 */
object SurfaceWarpEngine {

    private const val MESH_COLS = 16
    private const val MESH_ROWS = 16

    /**
     * Samples the dominant paper background color from the four inner border bands
     * using median R, G, B channels (resistant to dark ink strokes & desk edges).
     */
    fun samplePaperBackgroundColor(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 8 || h < 8) return Color.WHITE

        val rs = ArrayList<Int>(240)
        val gs = ArrayList<Int>(240)
        val bs = ArrayList<Int>(240)

        val stepX = max(1, w / 28)
        val stepY = max(1, h / 28)
        val bandX = max(2, (w * 0.12f).toInt())
        val bandY = max(2, (h * 0.12f).toInt())

        // Sample top & bottom inner bands
        for (x in bandX until (w - bandX) step stepX) {
            val cTop = bitmap.getPixel(x, (h * 0.06f).toInt().coerceIn(0, h - 1))
            val cBot = bitmap.getPixel(x, (h * 0.94f).toInt().coerceIn(0, h - 1))
            rs.add(Color.red(cTop)); gs.add(Color.green(cTop)); bs.add(Color.blue(cTop))
            rs.add(Color.red(cBot)); gs.add(Color.green(cBot)); bs.add(Color.blue(cBot))
        }
        // Sample left & right inner bands
        for (y in bandY until (h - bandY) step stepY) {
            val cLeft = bitmap.getPixel((w * 0.06f).toInt().coerceIn(0, w - 1), y)
            val cRight = bitmap.getPixel((w * 0.94f).toInt().coerceIn(0, w - 1), y)
            rs.add(Color.red(cLeft)); gs.add(Color.green(cLeft)); bs.add(Color.blue(cLeft))
            rs.add(Color.red(cRight)); gs.add(Color.green(cRight)); bs.add(Color.blue(cRight))
        }

        if (rs.isEmpty()) return Color.WHITE
        rs.sort(); gs.sort(); bs.sort()
        // Use 65th percentile to lean gently toward paper surface over shadows/ink
        val idx = (rs.size * 0.65f).toInt().coerceIn(0, rs.lastIndex)
        return Color.rgb(rs[idx], gs[idx], bs[idx])
    }

    /**
     * Full geometry pipeline:
     * 1) Multi-axis perspective crop / skew using background color fill for exposed areas.
     * 2) Surface mesh warp to flatten folded/creased pages along X or Y axis.
     * 3) Smart background paper color padding & target aspect ratio canvas fill.
     */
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

        // Step 1: Multi-axis perspective crop (with matched background fill)
        val warpedQuad = if (cropQuad != QuadPoints.FULL) {
            applyQuadWithBackground(source, cropQuad, if (fillMode == FillMode.NONE) Color.WHITE else bgColor)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        // Step 2: Mesh surface warp along crease axis (folded page flattening)
        val surfaceFixed = if (warpParams.axis != FoldAxis.NONE && abs(warpParams.curvature) > 0.005f) {
            val out = applyFoldMeshWarp(warpedQuad, warpParams, if (fillMode == FillMode.NONE) Color.WHITE else bgColor)
            if (out != warpedQuad) warpedQuad.recycle()
            out
        } else {
            warpedQuad
        }

        // Step 3: Fill to target canvas aspect & padding using sampled paper color
        val needsCanvasFill = fillPadding > 0.005f || fillAspect != CanvasAspect.FIT
        return if (needsCanvasFill) {
            val padded = applySmartCanvasFill(
                src = surfaceFixed,
                paddingFraction = fillPadding.coerceIn(0f, 0.22f),
                aspect = fillAspect,
                fillColor = if (fillMode == FillMode.NONE) Color.WHITE else bgColor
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

        val matrix = android.graphics.Matrix()
        matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgColor)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(src, matrix, paint)
        return output
    }

    /**
     * Smooth mesh warp along either vertical or horizontal fold axis using Android's
     * hardware-accelerated Canvas.drawBitmapMesh.
     */
    fun applyFoldMeshWarp(src: Bitmap, warp: WarpParams, bgColor: Int): Bitmap {
        val w = src.width.toFloat()
        val h = src.height.toFloat()
        val output = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgColor)

        val verts = FloatArray((MESH_COLS + 1) * (MESH_ROWS + 1) * 2)
        val crease = warp.creasePosition.coerceIn(0.2f, 0.8f)
        val strength = warp.curvature.coerceIn(-1f, 1f)

        var idx = 0
        for (row in 0..MESH_ROWS) {
            val v = row.toFloat() / MESH_ROWS
            for (col in 0..MESH_COLS) {
                val u = col.toFloat() / MESH_COLS
                var x = u * w
                var y = v * h

                when (warp.axis) {
                    FoldAxis.VERTICAL -> {
                        // Fold crease runs vertically at x = crease * w
                        val distFromCrease = (u - crease)
                        val span = max(crease, 1f - crease)
                        val normDist = (abs(distFromCrease) / span).coerceIn(0f, 1f)
                        // Smooth bell peaking at crease line, tapering to edges
                        val ridge = cos(normDist * PI / 2.0).toFloat()
                        // Vertical bow + subtle horizontal pull-in near crease to flatten book curve
                        y += strength * ridge * (v - 0.5f) * h * 0.22f
                        x += strength * sin(distFromCrease * PI).toFloat() * w * 0.045f * (1f - abs(v - 0.5f))
                    }
                    FoldAxis.HORIZONTAL -> {
                        // Fold crease runs horizontally at y = crease * h
                        val distFromCrease = (v - crease)
                        val span = max(crease, 1f - crease)
                        val normDist = (abs(distFromCrease) / span).coerceIn(0f, 1f)
                        val ridge = cos(normDist * PI / 2.0).toFloat()
                        x += strength * ridge * (u - 0.5f) * w * 0.22f
                        y += strength * sin(distFromCrease * PI).toFloat() * h * 0.045f * (1f - abs(u - 0.5f))
                    }
                    FoldAxis.NONE -> Unit
                }

                verts[idx++] = x
                verts[idx++] = y
            }
        }

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmapMesh(src, MESH_COLS, MESH_ROWS, verts, 0, null, 0, paint)
        return output
    }

    /**
     * Fills the entire target page canvas with the sampled paper background color
     * and centers the transformed document with clean uniform margins.
     */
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

        val scale = min((outW * (1f - paddingFraction * 2f)) / baseW, (outH * (1f - paddingFraction * 2f)) / baseH)
        val drawW = baseW * scale
        val drawH = baseH * scale
        val left = (outW - drawW) / 2f
        val top = (outH - drawH) / 2f
        val dst = android.graphics.RectF(left, top, left + drawW, top + drawH)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(src, null, dst, paint)
        return output
    }
}
