package com.apexscan.pdf.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.apexscan.pdf.data.LogoStyle
import kotlin.math.PI
import kotlin.math.sin

/**
 * Logo trong app có chuyển động, chu kỳ 3,2 giây.
 * Mọi logo: một vệt sáng quét qua. Logo mùa lễ có thêm hiệu ứng riêng.
 * Đặt modifier (size, clip, border) như với Image thường.
 */
@Composable
fun AnimatedAppLogo(
    style: LogoStyle,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val context = LocalContext.current
    val enabled = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val time = if (animate && enabled) rememberLogoClock() else null

    Image(
        painter = painterResource(style.drawableRes),
        contentDescription = contentDescription,
        modifier = modifier.drawWithContent {
            drawContent()
            // chỉ đọc giá trị ở pha vẽ nên không recompose mỗi khung hình
            val t = time?.value ?: return@drawWithContent
            drawShine(t)
            when (style) {
                LogoStyle.NOEL -> drawSnow(t)
                LogoStyle.LUNAR_NEW_YEAR -> drawSparks(t, Color(0xFFFFD76A))
                LogoStyle.NEW_YEAR -> drawSparks(t, Color.White)
                LogoStyle.HALLOWEEN -> drawGlow(t)
                else -> Unit
            }
        }
    )
}

@Composable
private fun rememberLogoClock(): State<Float> =
    rememberInfiniteTransition(label = "logo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "logo_clock"
    )

/** Vệt sáng chéo, chạy trong 35% đầu chu kỳ rồi nghỉ. */
private fun DrawScope.drawShine(t: Float) {
    if (t > 0.35f) return
    val x = -size.width + 3f * size.width * (t / 0.35f)
    drawRect(
        Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
            start = Offset(x - size.width * 0.3f, 0f),
            end = Offset(x + size.width * 0.3f, size.height * 0.35f)
        )
    )
}

private fun DrawScope.drawSnow(t: Float) {
    for (i in 0 until 9) {
        val y = (t + i * 0.37f) % 1f
        val x = (i * 0.29f + 0.08f) % 1f + 0.03f * sin((y + i) * 2 * PI).toFloat()
        drawCircle(
            Color.White,
            radius = size.width * (0.014f + 0.007f * (i % 3)),
            center = Offset(x * size.width, y * size.height),
            alpha = sin(y * PI).toFloat()
        )
    }
}

private val sparkSpots = listOf(0.18f to 0.2f, 0.8f to 0.16f, 0.86f to 0.68f, 0.2f to 0.78f)

private fun DrawScope.drawSparks(t: Float, color: Color) {
    sparkSpots.forEachIndexed { i, (sx, sy) ->
        val local = (t * 2f + i * 0.25f) % 1f
        val k = sin(local * PI).toFloat()
        val r = size.width * 0.09f * k
        val c = Offset(sx * size.width, sy * size.height)
        val w = size.width * 0.018f
        drawLine(color, c - Offset(r, 0f), c + Offset(r, 0f), w, alpha = k)
        drawLine(color, c - Offset(0f, r), c + Offset(0f, r), w, alpha = k)
    }
}

private fun DrawScope.drawGlow(t: Float) {
    val k = 0.5f + 0.5f * sin(t * 4 * PI).toFloat()
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFFFF8A00).copy(alpha = 0.34f * k), Color.Transparent),
            center = center,
            radius = size.width * 0.6f
        )
    )
}
