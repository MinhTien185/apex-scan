package com.apexscan.pdf.ui.screens

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.apexscan.pdf.R
import com.apexscan.pdf.data.AccentPalette
import com.apexscan.pdf.data.LogoStyle
import com.apexscan.pdf.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tap trung toan bo hang so thoi gian & thong so chuyen dong cho animation khoi dong
 * (PHAN 2 - mot canh lien tuc, toi da 1,4 giay).
 */
object SplashMotionTokens {
    /** 0-150 ms: Noi tiep Android 12+ system splash, cung logo/vi tri/kich thuoc/mau nen */
    const val HOLD_SYSTEM_SPLASH_MS = 150L

    /** 150-650 ms: 4 goc khung quet mo ra nhe & tia sang quet tu tren xuong qua logo */
    const val SCAN_START_MS = 150L
    const val SCAN_DURATION_MS = 500

    /** 550-900 ms: Chu "ApexScan PDF" mo -> ro, truot len 12 dp */
    const val TITLE_START_MS = 550L
    const val TITLE_DURATION_MS = 350
    const val TITLE_SLIDE_DP = 12

    /** 900-1400 ms: Logo bay/thu nho ve the tieu de Home; nen splash & ten tan di */
    const val EXIT_START_MS = 900L
    const val EXIT_DURATION_MS = 500

    /** Home hien lan luot cach nhau 40 ms khi splash bat dau thoat */
    const val HOME_STAGGER_MS = 40
    const val HOME_ITEM_ENTER_MS = 260
    const val HOME_ITEM_SLIDE_DP = 10
    const val BOTTOM_NAV_SLIDE_DP = 56

    /** Che do giam/tat animation he thong: chi mo chuyen canh */
    const val REDUCED_FADE_MS = 180

    /** Kich thuoc & bo goc shared element (khop logo Android 12+ -> Hero card 50.dp) */
    val INITIAL_LOGO_SIZE = 108.dp
    val INITIAL_CORNER_RADIUS = 26.dp
    val FINAL_CORNER_RADIUS = 14.dp
    val BRACKET_EXPAND_DP = 12.dp
    val BRACKET_LENGTH_DP = 20.dp
    val BRACKET_STROKE_DP = 3.dp
    val TITLE_GAP_DP = 20.dp

    val EASING = FastOutSlowInEasing
}

private fun areAnimationsEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }.getOrDefault(true)
}

@Composable
fun SplashScreenOverlay(
    logoStyle: LogoStyle,
    accentPalette: AccentPalette,
    targetLogoBounds: Rect?,
    onExitStarted: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val animationsEnabled = remember(context) { areAnimationsEnabled(context) }

    // Same background color resource used by Android 12+ system splash -> zero flash at frame 0
    // Sync splash bg and title color strictly with app's active theme so text never disappears
    val systemSplashBg = colorResource(id = R.color.splash_bg)
    val splashBg = if (isDark) Color(0xFF0A111F) else if (systemSplashBg == Color(0xFF0A111F)) Color(0xFFEFF6FF) else systemSplashBg
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val accent = accentPalette.primaryColor

    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    // Timeline animatables driven purely inside graphicsLayer / Canvas draw phase
    val scanProgress = remember { Animatable(0f) }       // 0..1 during 150-650 ms
    val bracketExpand = remember { Animatable(0f) }      // 0..1 during 150-650 ms
    val titleProgress = remember { Animatable(0f) }      // 0..1 during 550-900 ms
    val exitProgress = remember { Animatable(0f) }       // 0..1 during 900-1400 ms
    val reducedFade = remember { Animatable(1f) }        // used only when animations disabled

    LaunchedEffect(Unit) {
        if (!animationsEnabled) {
            onExitStarted()
            reducedFade.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = SplashMotionTokens.REDUCED_FADE_MS,
                    easing = LinearEasing
                )
            )
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: 0-150 ms seamless continuation of Android 12+ system splash
        delay(SplashMotionTokens.HOLD_SYSTEM_SPLASH_MS)

        // Phase 2: 150-650 ms corner scan brackets expand & beam sweeps top -> bottom
        launch {
            bracketExpand.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SplashMotionTokens.SCAN_DURATION_MS,
                    easing = SplashMotionTokens.EASING
                )
            )
        }
        launch {
            scanProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SplashMotionTokens.SCAN_DURATION_MS,
                    easing = SplashMotionTokens.EASING
                )
            )
        }

        // Phase 3: 550-900 ms title fades in & slides up 12 dp
        delay(SplashMotionTokens.TITLE_START_MS - SplashMotionTokens.HOLD_SYSTEM_SPLASH_MS)
        launch {
            titleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SplashMotionTokens.TITLE_DURATION_MS,
                    easing = SplashMotionTokens.EASING
                )
            )
        }

        // Phase 4: 900-1400 ms shared-element flight to Home Hero card + fade bg/title
        delay(SplashMotionTokens.EXIT_START_MS - SplashMotionTokens.TITLE_START_MS)
        onExitStarted()
        exitProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SplashMotionTokens.EXIT_DURATION_MS,
                easing = SplashMotionTokens.EASING
            )
        )
        onFinished()
    }

    val logoSizePx = with(density) { SplashMotionTokens.INITIAL_LOGO_SIZE.toPx() }
    val titleSlidePx = with(density) { SplashMotionTokens.TITLE_SLIDE_DP.dp.toPx() }
    val bracketExpandPx = with(density) { SplashMotionTokens.BRACKET_EXPAND_DP.toPx() }
    val bracketLenPx = with(density) { SplashMotionTokens.BRACKET_LENGTH_DP.toPx() }
    val bracketStrokePx = with(density) { SplashMotionTokens.BRACKET_STROKE_DP.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { /* Consume touches so hidden UI underneath cannot be tapped */ } }
            .onSizeChanged { rootSize = it }
            .graphicsLayer {
                alpha = if (!animationsEnabled) reducedFade.value else 1f
            },
        contentAlignment = Alignment.Center
    ) {
        // Splash background layer (fades out independently during phase 4)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (animationsEnabled) (1f - exitProgress.value).coerceIn(0f, 1f) else 1f
                }
                .background(splashBg)
        )

        // Logo + scan brackets + sweeping beam (shared-element flies to Home Hero card logo)
        val cornerDp = lerp(
            SplashMotionTokens.INITIAL_CORNER_RADIUS,
            SplashMotionTokens.FINAL_CORNER_RADIUS,
            exitProgress.value
        )

        Box(
            modifier = Modifier
                .size(SplashMotionTokens.INITIAL_LOGO_SIZE)
                .graphicsLayer {
                    if (!animationsEnabled) return@graphicsLayer
                    val p = exitProgress.value
                    val rootW = rootSize.width.toFloat()
                    val rootH = rootSize.height.toFloat()
                    if (targetLogoBounds != null && rootW > 0f && rootH > 0f) {
                        val centerX = rootW * 0.5f
                        val centerY = rootH * 0.5f
                        val dx = targetLogoBounds.center.x - centerX
                        val dy = targetLogoBounds.center.y - centerY
                        val targetScale = (targetLogoBounds.width / logoSizePx).coerceIn(0.2f, 1f)
                        translationX = dx * p
                        translationY = dy * p
                        val s = 1f + (targetScale - 1f) * p
                        scaleX = s
                        scaleY = s
                    } else {
                        val s = 1f - 0.14f * p
                        scaleX = s
                        scaleY = s
                    }
                    // Fade out at the very end so the flying logo merges cleanly into Home's logo
                    alpha = if (p < 0.80f) 1f else ((1f - p) / 0.20f).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center
        ) {
            // 4 corner scan brackets (expand outward gently, fade out as exit starts)
            if (animationsEnabled) {
                Canvas(
                    modifier = Modifier
                        .size(SplashMotionTokens.INITIAL_LOGO_SIZE + SplashMotionTokens.BRACKET_EXPAND_DP * 2)
                        .graphicsLayer {
                            alpha = (bracketExpand.value * (1f - exitProgress.value * 2.2f)).coerceIn(0f, 1f)
                        }
                ) {
                    val pad = bracketExpandPx * (1f - bracketExpand.value * 0.5f)
                    val left = pad
                    val top = pad
                    val right = size.width - pad
                    val bottom = size.height - pad
                    val len = bracketLenPx
                    val color = accent

                    // Top-left
                    drawLine(color, Offset(left, top + len), Offset(left, top), bracketStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(left, top), Offset(left + len, top), bracketStrokePx, StrokeCap.Round)
                    // Top-right
                    drawLine(color, Offset(right - len, top), Offset(right, top), bracketStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(right, top), Offset(right, top + len), bracketStrokePx, StrokeCap.Round)
                    // Bottom-left
                    drawLine(color, Offset(left, bottom - len), Offset(left, bottom), bracketStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(left, bottom), Offset(left + len, bottom), bracketStrokePx, StrokeCap.Round)
                    // Bottom-right
                    drawLine(color, Offset(right - len, bottom), Offset(right, bottom), bracketStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(right, bottom), Offset(right, bottom - len), bracketStrokePx, StrokeCap.Round)
                }
            }

            // Selected logo drawable clipped cleanly + sweeping scan highlight across logo lines
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerDp))
            ) {
                Image(
                    painter = painterResource(logoStyle.drawableRes),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize()
                )

                // Single light beam sweeping top -> bottom + gentle brightness trail over logo lines
                if (animationsEnabled && scanProgress.value > 0f && scanProgress.value < 1f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sp = scanProgress.value
                        val beamY = size.height * sp
                        val trailHeight = 28.dp.toPx()

                        // Subtle brighten band passing over logo lines
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.28f),
                                    accent.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                startY = beamY - trailHeight,
                                endY = beamY + 6.dp.toPx()
                            ),
                            topLeft = Offset(0f, beamY - trailHeight),
                            size = Size(size.width, trailHeight + 6.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )

                        // Crisp accent scan line
                        drawLine(
                            color = accent.copy(alpha = 0.95f),
                            start = Offset(0f, beamY),
                            end = Offset(size.width, beamY),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Title "ApexScan PDF" positioned cleanly below centered logo (never overlaps Home on exit)
        if (animationsEnabled) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .graphicsLayer {
                        val fadeIn = titleProgress.value
                        val fadeOut = (1f - exitProgress.value * 2.5f).coerceIn(0f, 1f)
                        alpha = fadeIn * fadeOut
                        translationY = (1f - fadeIn) * titleSlidePx +
                            logoSizePx * 0.5f +
                            SplashMotionTokens.TITLE_GAP_DP.dp.toPx() +
                            16.dp.toPx()
                    }
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    letterSpacing = 0.3.sp
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent)
                )
            }
        }
    }
}
