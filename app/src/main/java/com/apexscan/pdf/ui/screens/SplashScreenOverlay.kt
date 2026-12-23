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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    val logoScale = remember { Animatable(0.70f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }
    val scanProgress = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    val accent = accentPalette.primaryColor
    val secondary = accentPalette.secondaryColor

    LaunchedEffect(Unit) {
        // Phase 1: Logo & aurora glow pop in
        launch {
            logoAlpha.animateTo(1f, tween(280))
        }
        launch {
            glowAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        // Phase 2: Signature laser scan sweep across the logo
        delay(180)
        launch {
            scanProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
        // Phase 3: Title & subtitle glide up
        delay(110)
        launch {
            textAlpha.animateTo(1f, tween(340))
        }
        launch {
            textOffsetY.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
        }
        // Brief hold so brand reads crisply
        delay(580)
        // Phase 4: Smooth exit fade + gentle zoom into Home
        launch {
            exitScale.animateTo(1.06f, tween(300, easing = FastOutSlowInEasing))
        }
        exitAlpha.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .scale(exitScale.value)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070D19), Color(0xFF0B1426), Color(0xFF0A111F))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Expanding aurora glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val a = 0.30f * glowAlpha.value
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = a), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.5f, size.height * 0.44f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = a * 0.65f), Color.Transparent),
                    center = Offset(size.width * 0.52f, size.height * 0.58f),
                    radius = size.width * 0.50f
                ),
                radius = size.width * 0.50f,
                center = Offset(size.width * 0.52f, size.height * 0.58f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo card with vertical laser scan sweep
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .clip(RoundedCornerShape(30.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.55f), accent.copy(alpha = 0.65f))
                        ),
                        shape = RoundedCornerShape(30.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(logoStyle.drawableRes),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize()
                )
                // Laser scan beam moving top -> bottom
                val beamAlpha = if (scanProgress.value in 0.02f..0.98f) 0.92f else 0f
                if (beamAlpha > 0f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val y = size.height * scanProgress.value
                        val bandHeight = size.height * 0.22f
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    accent.copy(alpha = 0.32f * beamAlpha),
                                    accent.copy(alpha = 0.95f * beamAlpha),
                                    Color.Transparent
                                ),
                                startY = (y - bandHeight).coerceAtLeast(0f),
                                endY = (y + 10f).coerceAtMost(size.height)
                            ),
                            topLeft = Offset(0f, (y - bandHeight).coerceAtLeast(0f)),
                            size = androidx.compose.ui.geometry.Size(size.width, bandHeight + 10f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset(y = textOffsetY.value.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.4.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}
