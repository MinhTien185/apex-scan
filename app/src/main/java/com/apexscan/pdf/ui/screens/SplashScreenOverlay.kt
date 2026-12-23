package com.apexscan.pdf.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.AccentPalette
import com.apexscan.pdf.data.LogoStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreenOverlay(
    logoStyle: LogoStyle,
    accentPalette: AccentPalette,
    onFinished: () -> Unit
) {
    val accent = accentPalette.primaryColor
    val secondary = accentPalette.secondaryColor

    val phoneAlpha = remember { Animatable(0f) }
    val phoneScale = remember { Animatable(0.80f) }
    val scanY = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleY = remember { Animatable(14f) }
    val exitZoom = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Stage 1: Phone scanner enters & sweeps laser beam
        launch { phoneAlpha.animateTo(1f, tween(280)) }
        launch { phoneScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
        delay(180)
        scanY.animateTo(1f, tween(700, easing = FastOutSlowInEasing))

        // Stage 2: Camera shutter flash burst!
        flashAlpha.animateTo(0.95f, tween(85))
        launch { phoneAlpha.animateTo(0f, tween(220)) }
        launch { phoneScale.animateTo(1.18f, tween(260, easing = FastOutSlowInEasing)) }
        flashAlpha.animateTo(0f, tween(360, easing = FastOutSlowInEasing))

        // Stage 3: Classic logo reveal with brand title
        launch { logoAlpha.animateTo(1f, tween(280)) }
        launch { logoScale.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow)) }
        delay(120)
        launch { titleAlpha.animateTo(1f, tween(300)) }
        launch { titleY.animateTo(0f, tween(300, easing = FastOutSlowInEasing)) }
        delay(620)

        // Stage 4: Zoom smoothly straight into the app
        launch { exitZoom.animateTo(1.38f, tween(380, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(360, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .scale(exitZoom.value)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF060C18), Color(0xFF0B1426), Color(0xFF070E1B)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.46f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                    center = c,
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = c
            )
        }

        if (phoneAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .size(width = 128.dp, height = 228.dp)
                    .scale(phoneScale.value)
                    .alpha(phoneAlpha.value)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF0F172A))
                    .border(2.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = 4.dp.toPx(),
                        center = Offset(size.width / 2f, 8.dp.toPx())
                    )
                    val padX = 12.dp.toPx()
                    val topY = 28.dp.toPx()
                    val docW = size.width - padX * 2
                    val docH = size.height - 52.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.14f),
                        topLeft = Offset(padX, topY),
                        size = Size(docW, docH),
                        cornerRadius = CornerRadius(10.dp.toPx())
                    )
                    for (i in 0..4) {
                        val ly = topY + 18.dp.toPx() + i * 20.dp.toPx()
                        val lw = if (i == 4) docW * 0.45f else docW * 0.72f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(padX + 10.dp.toPx(), ly),
                            size = Size(lw, 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                    }
                    val beamY = topY + docH * scanY.value
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, accent.copy(alpha = 0.45f), accent, Color.Transparent),
                            startY = beamY - 22.dp.toPx(),
                            endY = beamY + 6.dp.toPx()
                        ),
                        topLeft = Offset(padX - 4.dp.toPx(), beamY - 22.dp.toPx()),
                        size = Size(docW + 8.dp.toPx(), 28.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(padX - 3.dp.toPx(), topY - 3.dp.toPx()),
                        size = Size(docW + 6.dp.toPx(), docH + 6.dp.toPx()),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        if (logoAlpha.value > 0.01f) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .size(108.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), accent.copy(alpha = 0.55f))),
                            RoundedCornerShape(28.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(logoStyle.drawableRes),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(20.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.alpha(titleAlpha.value).offset(y = titleY.value.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.4.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 42.dp, height = 3.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(accent, secondary)))
                    )
                }
            }
        }

        if (flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha.value))
            )
        }
    }
}
