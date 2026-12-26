package com.apexscan.pdf.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class NavIconKind { FILES, TOOLS, SETTINGS }

/**
 * Icon động cho thanh dưới, vẽ trên lưới 24x24.
 * p = 0: icon viền. p = 1: icon đặc.
 * Thư mục mở nắp và đẩy tờ giấy lên; 1 ô lưới xoay thành hình thoi; bánh răng xoay.
 */
@Composable
fun AnimatedNavIcon(
    kind: NavIconKind,
    selected: Boolean,
    pressed: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    // animate*AsState tự tôn trọng tỉ lệ animation của hệ thống
    val p by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "nav_icon_progress"
    )
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = tween(120),
        label = "nav_icon_press"
    )

    Canvas(modifier.semantics { this.contentDescription = contentDescription }) {
        val unit = size.minDimension / 24f
        scale(unit * press, unit * press, pivot = Offset.Zero) {
            // giữ icon ở giữa khi thu nhỏ lúc nhấn
            val shift = 12f * (1f - press) / press
            drawContext.transform.translate(shift, shift)
            when (kind) {
                NavIconKind.FILES -> drawFolder(p, tint)
                NavIconKind.TOOLS -> drawTools(p, tint)
                NavIconKind.SETTINGS -> drawGear(p, tint)
            }
        }
    }
}

private val line = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.drawFolder(p: Float, tint: Color) {
    val back = Path().apply {
        moveTo(3f, 19f); lineTo(3f, 6f); lineTo(9f, 6f); lineTo(11f, 8f)
        lineTo(20f, 8f); lineTo(20f, 19f); close()
    }
    drawPath(back, tint, alpha = 0.3f * p)
    drawPath(back, tint, style = line)

    if (p > 0.01f) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(8f, 10f - 6.5f * p),
            size = Size(9f, 7f),
            cornerRadius = CornerRadius(1f),
            style = line,
            alpha = p
        )
    }

    val flap = Path().apply {
        moveTo(3f + 3f * p, 10f + 1.5f * p)
        lineTo(20f + 2f * p, 10f + 1.5f * p)
        lineTo(20f, 19f); lineTo(3f, 19f); close()
    }
    drawPath(flap, tint, alpha = p)
    drawPath(flap, tint, style = line)
}

private fun DrawScope.drawTools(p: Float, tint: Color) {
    fun square(x: Float, y: Float) {
        drawRoundRect(tint, Offset(x, y), Size(7f, 7f), CornerRadius(1.6f), alpha = p)
        drawRoundRect(tint, Offset(x, y), Size(7f, 7f), CornerRadius(1.6f), style = line)
    }
    square(3.5f, 3.5f)
    square(3.5f, 13.5f)
    square(13.5f, 13.5f)
    val x = 13.5f + 0.3f * p
    val y = 3.5f - 0.3f * p
    rotate(45f * p, pivot = Offset(x + 3.5f, y + 3.5f)) { square(x, y) }
}

private fun DrawScope.drawGear(p: Float, tint: Color) {
    val gear = Path().apply {
        fillType = PathFillType.EvenOdd
        val step = 2.0 * PI / 8
        for (i in 0 until 8) {
            val a = i * step
            listOf(-0.36 to 7.4f, -0.20 to 9.8f, 0.20 to 9.8f, 0.36 to 7.4f)
                .forEachIndexed { j, (offset, r) ->
                    val x = 12f + r * cos(a + offset).toFloat()
                    val y = 12f + r * sin(a + offset).toFloat()
                    if (i == 0 && j == 0) moveTo(x, y) else lineTo(x, y)
                }
        }
        close()
        addOval(androidx.compose.ui.geometry.Rect(Offset(12f, 12f), 3.2f))
    }
    rotate(135f * p, pivot = Offset(12f, 12f)) {
        drawPath(gear, tint, alpha = p)
        drawPath(gear, tint, style = line)
    }
}
