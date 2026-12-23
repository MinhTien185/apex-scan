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
    // Theme colors dynamically follow the selected app icon!
    val (bgTop, bgBot, themeAccent, themeSecondary, particleColor) = when (logoStyle) {
        LogoStyle.LUNAR_NEW_YEAR -> listOf(Color(0xFF7F1D1D), Color(0xFF450A0A), Color(0xFFFBBF24), Color(0xFFFDE68A), Color(0xFFFDE047))
        LogoStyle.NEW_YEAR -> listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFFEF08A))
        LogoStyle.NOEL -> listOf(Color(0xFF064E3B), Color(0xFF052E16), Color(0xFFEF4444), Color(0xFFFFFFFF), Color(0xFFFFFFFF))
        LogoStyle.HALLOWEEN -> listOf(Color(0xFF2E1065), Color(0xFF0F0520), Color(0xFFF97316), Color(0xFFFBBF24), Color(0xFFFDBA74))
        LogoStyle.LIQUID_LIGHT -> listOf(Color(0xFFEFF6FF), Color(0xFFDBEAFE), Color(0xFF0EA5E9), Color(0xFF10B981), Color(0xFF38BDF8))
        LogoStyle.LIQUID_DARK -> listOf(Color(0xFF090F1E), Color(0xFF1E1B4B), Color(0xFF22D3EE), Color(0xFFA78BFA), Color(0xFFC084FC))
        LogoStyle.DEFAULT_LIGHT -> listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0), accentPalette.primaryColor, accentPalette.secondaryColor, accentPalette.primaryColor)
        LogoStyle.DEFAULT_DARK -> listOf(Color(0xFF060C18), Color(0xFF0A1426), Color(0xFF10F0A4), Color(0xFF22D3EE), Color(0xFF10F0A4))
    }
    val isLightBg = logoStyle == LogoStyle.LIQUID_LIGHT || logoStyle == LogoStyle.DEFAULT_LIGHT
    val textColor = if (isLightBg) Color(0xFF0F172A) else Color.White

    val phoneAlpha = remember { Animatable(0f) }
    val phoneScale = remember { Animatable(0.80f) }
    val scanY = remember { Animatable(0f) }
    val particleDrift = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleY = remember { Animatable(14f) }
    val exitZoom = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { particleDrift.animateTo(1f, tween(2400)) }
        launch { phoneAlpha.animateTo(1f, tween(260)) }
        launch { phoneScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
        delay(180)
        scanY.animateTo(1f, tween(560, easing = FastOutSlowInEasing))

        // Camera flash burst
        flashAlpha.animateTo(0.36f, tween(90))
        launch { phoneAlpha.animateTo(0f, tween(220)) }
        launch { phoneScale.animateTo(1.18f, tween(260, easing = FastOutSlowInEasing)) }
        flashAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))

        // Classic logo reveal
        launch { logoAlpha.animateTo(1f, tween(280)) }
        launch { logoScale.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow)) }
        delay(120)
        launch { titleAlpha.animateTo(1f, tween(300)) }
        launch { titleY.animateTo(0f, tween(300, easing = FastOutSlowInEasing)) }
        delay(440)

        // Zoom straight into app
        launch { exitZoom.animateTo(1.24f, tween(280, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .scale(exitZoom.value)
            .background(Brush.verticalGradient(listOf(bgTop, bgBot))),
        contentAlignment = Alignment.Center
    ) {
        // Ambient glow + seasonal falling particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.46f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(themeAccent.copy(alpha = if (isLightBg) 0.16f else 0.22f), Color.Transparent),
                    center = c,
                    radius = size.width * 0.60f
                ),
                radius = size.width * 0.60f,
                center = c
            )
            // Seasonal floating dots (petals / snowflakes / sparks / embers)
            val seeds = listOf(0.12f, 0.28f, 0.44f, 0.62f, 0.78f, 0.90f, 0.19f, 0.53f, 0.71f, 0.85f)
            seeds.forEachIndexed { idx, sx ->
                val py = ((idx * 0.13f + particleDrift.value * (0.28f + (idx % 3) * 0.10f)) % 1f) * size.height
                val px = sx * size.width
                val r = (4f + (idx % 4) * 2f).dp.toPx()
                drawCircle(color = particleColor.copy(alpha = 0.42f), radius = r, center = Offset(px, py))
            }
        }

        // Stage 1: Phone scanning a document displaying "ApexScan PDF"
        if (phoneAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .size(width = 148.dp, height = 252.dp)
                    .scale(phoneScale.value)
                    .alpha(phoneAlpha.value)
                    .clip(RoundedCornerShape(30.dp))
                    .background(if (isLightBg) Color(0xFFFFFFFF) else Color(0xFF0F172A))
                    .border(2.5.dp, themeAccent.copy(alpha = 0.65f), RoundedCornerShape(30.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 18.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.5.dp, themeAccent, RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // APP NAME printed right on the scanned document!
                        Text(
                            text = "ApexScan PDF",
                            color = Color(0xFF0F172A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(modifier = Modifier.size(width = 48.dp, height = 4.dp).clip(CircleShape).background(themeAccent))
                        repeat(6) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (idx == 5) 56.dp else 98.dp, height = 5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCBD5E1))
                            )
                        }
                    }
                    // Sweeping laser scan beam
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val beamY = size.height * scanY.value
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, themeAccent.copy(alpha = 0.45f), themeAccent, Color.Transparent),
                                startY = beamY - 22.dp.toPx(),
                                endY = beamY + 6.dp.toPx()
                            ),
                            topLeft = Offset(0f, beamY - 22.dp.toPx()),
                            size = Size(size.width, 28.dp.toPx())
                        )
                    }
                }
            }
        }

        // Stage 3: Classic logo reveal
        if (logoAlpha.value > 0.01f) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.5.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), themeAccent.copy(alpha = 0.55f))), RoundedCornerShape(28.dp)),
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
                        color = textColor,
                        letterSpacing = 0.4.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 3.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(themeAccent, themeSecondary)))
                    )
                }
            }
        }

        if (flashAlpha.value > 0.01f) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = flashAlpha.value)))
        }
    }
}
