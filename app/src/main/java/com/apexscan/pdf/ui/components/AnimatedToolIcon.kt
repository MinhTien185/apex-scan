package com.apexscan.pdf.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.data.PdfToolType
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Icon công cụ có chuyển động theo chức năng.
 * Chạy một lần khi hiện ra (lệch nhau theo appearDelayMs) và chạy lại mỗi lần nhấn.
 */
@Composable
fun AnimatedToolIcon(
    type: PdfToolType?,
    icon: ImageVector,
    tint: Color,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    appearDelayMs: Long = 0L
) {
    val context = LocalContext.current
    val enabled = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    var presses by remember { mutableIntStateOf(0) }
    // đếm lần nhấn để thả tay không làm đứt animation
    LaunchedEffect(pressed) { if (pressed) presses++ }

    val progress = remember { Animatable(1f) }
    LaunchedEffect(presses) {
        if (!enabled) return@LaunchedEffect
        if (presses == 0) delay(appearDelayMs)
        progress.snapTo(0f)
        progress.animateTo(1f, tween(700, easing = LinearEasing))
    }

    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier
            .graphicsLayer {
                val t = progress.value
                val pi = PI.toFloat()
                val wave = sin(pi * t)                  // đi rồi về
                val shake = sin(6f * pi * t) * (1f - t) // rung tắt dần
                when (type) {
                    PdfToolType.ID_CARD, PdfToolType.EXPORT_WORD,
                    PdfToolType.EXPORT_EXCEL, PdfToolType.SPLIT_BOOK ->
                        scaleX = abs(cos(pi * t))       // lật
                    PdfToolType.TIMESTAMP -> rotationZ = 360f * t
                    PdfToolType.PDF_TO_IMAGES -> translationY = -5.dp.toPx() * wave
                    PdfToolType.PDF_TO_LONG_IMAGE -> scaleY = 1f + 0.35f * wave
                    PdfToolType.MERGE -> scaleX = 1f - 0.4f * wave
                    PdfToolType.SPLIT -> scaleX = 1f + 0.35f * wave
                    PdfToolType.COMPRESS -> scaleY = 1f - 0.4f * wave
                    PdfToolType.SIGN_PDF -> {
                        rotationZ = -18f * shake
                        translationX = 3.dp.toPx() * shake
                    }
                    PdfToolType.REMOVE_STAMP -> rotationZ = 24f * shake
                    PdfToolType.LOCK_PDF -> translationX = 4.dp.toPx() * shake
                    PdfToolType.PRINT_PDF -> translationY = 4.dp.toPx() * shake
                    PdfToolType.ADD_LOGO_WATERMARK, PdfToolType.WATERMARK -> {
                        translationY = -6.dp.toPx() * wave   // đóng dấu
                        scaleX = 1f + 0.2f * wave
                        scaleY = 1f + 0.2f * wave
                    }
                    PdfToolType.OCR_EXTRACT, PdfToolType.SCAN_QR -> Unit // có tia quét
                    else -> {
                        scaleX = 1f + 0.25f * wave
                        scaleY = 1f + 0.25f * wave
                        rotationZ = 10f * shake
                    }
                }
            }
            .drawWithContent {
                drawContent()
                val t = progress.value
                if ((type == PdfToolType.OCR_EXTRACT || type == PdfToolType.SCAN_QR) && t < 1f) {
                    val y = size.height * (0.5f - 0.5f * cos(2f * PI.toFloat() * t))
                    drawLine(tint, Offset(-3.dp.toPx(), y), Offset(size.width + 3.dp.toPx(), y), 2.dp.toPx(), StrokeCap.Round)
                }
            }
    )
}
