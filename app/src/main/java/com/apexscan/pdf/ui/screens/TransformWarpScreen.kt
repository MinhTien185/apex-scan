package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.CanvasAspect
import com.apexscan.pdf.data.FillMode
import com.apexscan.pdf.data.FoldAxis
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.data.WarpParams
import com.apexscan.pdf.image.PaperFilterProcessor
import com.apexscan.pdf.image.SurfaceWarpEngine
import com.apexscan.pdf.ui.theme.CyanGlow
import com.apexscan.pdf.ui.theme.EmeraldAccent
import com.apexscan.pdf.ui.theme.ObsidianNavy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class StudioTab { FREE_TRANSFORM, FOLD_WARP, PAPER_FILL }
private enum class DragHandle {
    NONE, TL, TR, BR, BL, EDGE_TOP, EDGE_RIGHT, EDGE_BOTTOM, EDGE_LEFT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransformWarpScreen(
    page: ScannedPage,
    onCancel: () -> Unit,
    onApply: (ScannedPage) -> Unit
) {
    var activeTab by remember { mutableStateOf(StudioTab.FREE_TRANSFORM) }
    var quad by remember { mutableStateOf(page.cropQuad) }
    var warp by remember { mutableStateOf(page.warpParams) }
    var fillMode by remember { mutableStateOf(page.fillMode) }
    var fillPadding by remember { mutableStateOf(page.fillPadding) }
    var fillAspect by remember { mutableStateOf(page.fillAspect) }

    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sampledBgColor by remember { mutableIntStateOf(android.graphics.Color.WHITE) }
    var livePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var activeHandle by remember { mutableStateOf(DragHandle.NONE) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(page.originalPath) {
        withContext(Dispatchers.Default) {
            val bmp = PaperFilterProcessor.loadNormalizedBitmap(page.originalPath, 960)
            if (bmp != null) {
                sampledBgColor = SurfaceWarpEngine.samplePaperBackgroundColor(bmp)
                baseBitmap = bmp
            }
        }
    }

    // Recompute live processed preview when in Fold Warp or Paper Fill tab
    LaunchedEffect(baseBitmap, activeTab, quad, warp, fillMode, fillPadding, fillAspect) {
        val src = baseBitmap ?: return@LaunchedEffect
        if (activeTab == StudioTab.FREE_TRANSFORM) {
            livePreviewBitmap = src
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.Default) {
            SurfaceWarpEngine.processGeometry(
                source = src,
                cropQuad = quad,
                warpParams = warp,
                fillMode = fillMode,
                fillPadding = fillPadding,
                fillAspect = fillAspect
            )
        }
        livePreviewBitmap = rendered
    }

    Scaffold(
        containerColor = Color(0xFF070E1B),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianNavy,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        quad = QuadPoints.FULL
                        warp = WarpParams()
                        fillMode = FillMode.PAPER_COLOR
                        fillPadding = 0f
                        fillAspect = CanvasAspect.FIT
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.reset_transform))
                    }
                    Button(
                        onClick = {
                            onApply(
                                page.copy(
                                    cropQuad = quad,
                                    warpParams = warp,
                                    fillMode = fillMode,
                                    fillPadding = fillPadding,
                                    fillAspect = fillAspect
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldAccent,
                            contentColor = Color(0xFF042F2E)
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.apply), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Live Canvas Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F172A))
                    .onSizeChanged { canvasSize = it },
                contentAlignment = Alignment.Center
            ) {
                if (livePreviewBitmap == null) {
                    CircularProgressIndicator(color = EmeraldAccent)
                } else {
                    Image(
                        bitmap = livePreviewBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = if (activeTab == StudioTab.FREE_TRANSFORM) ContentScale.FillBounds else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (activeTab == StudioTab.FREE_TRANSFORM) {
                        // Photoshop-style 8-handle Multi-Axis Free Transform Overlay
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(canvasSize) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                            val nx = start.x / w
                                            val ny = start.y / h
                                            activeHandle = pickClosestHandle(nx, ny, quad)
                                        },
                                        onDragEnd = { activeHandle = DragHandle.NONE },
                                        onDragCancel = { activeHandle = DragHandle.NONE },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                            val dx = dragAmount.x / w
                                            val dy = dragAmount.y / h
                                            quad = applyHandleDrag(quad, activeHandle, dx, dy)
                                        }
                                    )
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val tl = Offset(quad.topLeftX * w, quad.topLeftY * h)
                            val tr = Offset(quad.topRightX * w, quad.topRightY * h)
                            val br = Offset(quad.bottomRightX * w, quad.bottomRightY * h)
                            val bl = Offset(quad.bottomLeftX * w, quad.bottomLeftY * h)

                            val borderPath = Path().apply {
                                moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
                            }
                            drawPath(borderPath, color = EmeraldAccent.copy(alpha = 0.08f))
                            drawPath(borderPath, color = EmeraldAccent, style = Stroke(width = 4f))

                            // Internal perspective 3x3 guide grid
                            for (i in 1..2) {
                                val t = i / 3f
                                val topP = lerpOffset(tl, tr, t)
                                val botP = lerpOffset(bl, br, t)
                                val leftP = lerpOffset(tl, bl, t)
                                val rightP = lerpOffset(tr, br, t)
                                drawLine(Color.White.copy(alpha = 0.45f), topP, botP, strokeWidth = 1.5f)
                                drawLine(Color.White.copy(alpha = 0.45f), leftP, rightP, strokeWidth = 1.5f)
                            }

                            // 4 Edge Midpoint Skew Handles (Cyan)
                            listOf(
                                lerpOffset(tl, tr, 0.5f),
                                lerpOffset(tr, br, 0.5f),
                                lerpOffset(bl, br, 0.5f),
                                lerpOffset(tl, bl, 0.5f)
                            ).forEach { mid ->
                                drawCircle(Color(0xFF070E1B), radius = 14f, center = mid)
                                drawCircle(CyanGlow, radius = 10f, center = mid)
                            }

                            // 4 Corner Perspective Handles (Emerald)
                            listOf(tl, tr, br, bl).forEach { corner ->
                                drawCircle(Color(0xFF070E1B), radius = 18f, center = corner)
                                drawCircle(EmeraldAccent, radius = 13f, center = corner)
                            }
                        }
                    } else if (activeTab == StudioTab.FOLD_WARP && warp.axis != FoldAxis.NONE) {
                        // Visual Crease Axis Line Overlay
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val crease = warp.creasePosition.coerceIn(0.2f, 0.8f)
                            if (warp.axis == FoldAxis.VERTICAL) {
                                val x = crease * size.width
                                drawLine(CyanGlow.copy(alpha = 0.85f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 4f)
                            } else {
                                val y = crease * size.height
                                drawLine(CyanGlow.copy(alpha = 0.85f), Offset(0f, y), Offset(size.width, y), strokeWidth = 4f)
                            }
                        }
                    }
                }
            }

            // Bottom Control Panel
            Surface(
                color = ObsidianNavy,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    // 3 Studio Mode Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioTabButton(
                            selected = activeTab == StudioTab.FREE_TRANSFORM,
                            label = stringResource(R.string.tab_free_transform),
                            icon = Icons.Rounded.GridOn,
                            modifier = Modifier.weight(1f),
                            onClick = { activeTab = StudioTab.FREE_TRANSFORM }
                        )
                        StudioTabButton(
                            selected = activeTab == StudioTab.FOLD_WARP,
                            label = stringResource(R.string.tab_fold_warp),
                            icon = Icons.Rounded.Waves,
                            modifier = Modifier.weight(1f),
                            onClick = { activeTab = StudioTab.FOLD_WARP }
                        )
                        StudioTabButton(
                            selected = activeTab == StudioTab.PAPER_FILL,
                            label = stringResource(R.string.tab_paper_fill),
                            icon = Icons.Rounded.FormatColorFill,
                            modifier = Modifier.weight(1f),
                            onClick = { activeTab = StudioTab.PAPER_FILL }
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    when (activeTab) {
                        StudioTab.FREE_TRANSFORM -> {
                            Text(
                                text = stringResource(R.string.hint_free_transform),
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        StudioTab.FOLD_WARP -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FoldAxis.entries.forEach { axis ->
                                    FilterChip(
                                        selected = warp.axis == axis,
                                        onClick = { warp = warp.copy(axis = axis) },
                                        label = { Text(stringResource(axis.labelRes)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.25f),
                                            selectedLabelColor = EmeraldAccent,
                                            labelColor = Color.White.copy(alpha = 0.8f)
                                        )
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.warp_curvature_label, (warp.curvature * 100).roundToInt()),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Slider(
                                value = warp.curvature,
                                onValueChange = { warp = warp.copy(curvature = it) },
                                valueRange = -1f..1f,
                                enabled = warp.axis != FoldAxis.NONE,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldAccent,
                                    activeTrackColor = EmeraldAccent
                                )
                            )
                            Text(
                                text = stringResource(R.string.warp_crease_label, (warp.creasePosition * 100).roundToInt()),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Slider(
                                value = warp.creasePosition,
                                onValueChange = { warp = warp.copy(creasePosition = it) },
                                valueRange = 0.2f..0.8f,
                                enabled = warp.axis != FoldAxis.NONE,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanGlow,
                                    activeTrackColor = CyanGlow
                                )
                            )
                        }

                        StudioTab.PAPER_FILL -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FillMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = fillMode == mode,
                                        onClick = { fillMode = mode },
                                        label = { Text(stringResource(mode.labelRes)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.25f),
                                            selectedLabelColor = EmeraldAccent,
                                            labelColor = Color.White.copy(alpha = 0.8f)
                                        )
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                // Live sampled paper color swatch
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(sampledBgColor))
                                        .border(1.5.dp, EmeraldAccent, CircleShape)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.fill_padding_label, (fillPadding * 100).roundToInt()),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Slider(
                                value = fillPadding,
                                onValueChange = { fillPadding = it },
                                valueRange = 0f..0.18f,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldAccent,
                                    activeTrackColor = EmeraldAccent
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CanvasAspect.entries.forEach { aspect ->
                                    FilterChip(
                                        selected = fillAspect == aspect,
                                        onClick = { fillAspect = aspect },
                                        label = { Text(stringResource(aspect.labelRes)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CyanGlow.copy(alpha = 0.22f),
                                            selectedLabelColor = CyanGlow,
                                            labelColor = Color.White.copy(alpha = 0.8f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun StudioTabButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldAccent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, if (selected) EmeraldAccent else Color.White.copy(alpha = 0.12f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) EmeraldAccent else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) EmeraldAccent else Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset {
    return Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}

private fun pickClosestHandle(nx: Float, ny: Float, q: QuadPoints): DragHandle {
    val candidates = listOf(
        DragHandle.TL to (q.topLeftX to q.topLeftY),
        DragHandle.TR to (q.topRightX to q.topRightY),
        DragHandle.BR to (q.bottomRightX to q.bottomRightY),
        DragHandle.BL to (q.bottomLeftX to q.bottomLeftY),
        DragHandle.EDGE_TOP to ((q.topLeftX + q.topRightX) / 2f to (q.topLeftY + q.topRightY) / 2f),
        DragHandle.EDGE_RIGHT to ((q.topRightX + q.bottomRightX) / 2f to (q.topRightY + q.bottomRightY) / 2f),
        DragHandle.EDGE_BOTTOM to ((q.bottomLeftX + q.bottomRightX) / 2f to (q.bottomLeftY + q.bottomRightY) / 2f),
        DragHandle.EDGE_LEFT to ((q.topLeftX + q.bottomLeftX) / 2f to (q.topLeftY + q.bottomLeftY) / 2f)
    )
    val best = candidates.minByOrNull { hypot(nx - it.second.first, ny - it.second.second) }
    val dist = best?.let { hypot(nx - it.second.first, ny - it.second.second) } ?: 1f
    return if (dist < 0.14f) best!!.first else DragHandle.NONE
}

private fun clampCoord(v: Float): Float = v.coerceIn(0f, 1f)

private fun applyHandleDrag(q: QuadPoints, handle: DragHandle, dx: Float, dy: Float): QuadPoints {
    return when (handle) {
        DragHandle.TL -> q.copy(topLeftX = clampCoord(q.topLeftX + dx), topLeftY = clampCoord(q.topLeftY + dy))
        DragHandle.TR -> q.copy(topRightX = clampCoord(q.topRightX + dx), topRightY = clampCoord(q.topRightY + dy))
        DragHandle.BR -> q.copy(bottomRightX = clampCoord(q.bottomRightX + dx), bottomRightY = clampCoord(q.bottomRightY + dy))
        DragHandle.BL -> q.copy(bottomLeftX = clampCoord(q.bottomLeftX + dx), bottomLeftY = clampCoord(q.bottomLeftY + dy))
        DragHandle.EDGE_TOP -> q.copy(
            topLeftX = clampCoord(q.topLeftX + dx),
            topRightX = clampCoord(q.topRightX + dx),
            topLeftY = clampCoord(q.topLeftY + dy),
            topRightY = clampCoord(q.topRightY + dy)
        )
        DragHandle.EDGE_BOTTOM -> q.copy(
            bottomLeftX = clampCoord(q.bottomLeftX + dx),
            bottomRightX = clampCoord(q.bottomRightX + dx),
            bottomLeftY = clampCoord(q.bottomLeftY + dy),
            bottomRightY = clampCoord(q.bottomRightY + dy)
        )
        DragHandle.EDGE_LEFT -> q.copy(
            topLeftX = clampCoord(q.topLeftX + dx),
            bottomLeftX = clampCoord(q.bottomLeftX + dx),
            topLeftY = clampCoord(q.topLeftY + dy),
            bottomLeftY = clampCoord(q.bottomLeftY + dy)
        )
        DragHandle.EDGE_RIGHT -> q.copy(
            topRightX = clampCoord(q.topRightX + dx),
            bottomRightX = clampCoord(q.bottomRightX + dx),
            topRightY = clampCoord(q.topRightY + dy),
            bottomRightY = clampCoord(q.bottomRightY + dy)
        )
        DragHandle.NONE -> q
    }
}
