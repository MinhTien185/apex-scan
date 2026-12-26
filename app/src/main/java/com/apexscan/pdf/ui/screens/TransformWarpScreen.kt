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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
import com.apexscan.pdf.data.WarpAxisItem
import com.apexscan.pdf.data.WarpParams
import com.apexscan.pdf.image.PaperFilterProcessor
import com.apexscan.pdf.image.SurfaceWarpEngine
import com.apexscan.pdf.ui.theme.CyanGlow
import com.apexscan.pdf.ui.theme.EmeraldAccent
import com.apexscan.pdf.ui.theme.ObsidianNavy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class StudioTab { FREE_TRANSFORM, FOLD_WARP, PAPER_FILL }
private enum class DragHandle {
    NONE, TL, TR, BR, BL, EDGE_TOP, EDGE_RIGHT, EDGE_BOTTOM, EDGE_LEFT
}

private val AxisPalette = listOf(
    Color(0xFF06B6D4), // Cyan
    Color(0xFFF59E0B), // Amber
    Color(0xFFEC4899), // Pink
    Color(0xFF8B5CF6), // Violet
    Color(0xFF10B981), // Emerald
    Color(0xFFFB7185)  // Rose
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransformWarpScreen(
    page: ScannedPage,
    onCancel: () -> Unit,
    onApply: (ScannedPage) -> Unit
) {
    var activeTab by remember { mutableStateOf(StudioTab.FREE_TRANSFORM) }
    var quad by remember { mutableStateOf(page.cropQuad) }
    var axes by remember { mutableStateOf(page.warpParams.axes) }
    var selectedAxisId by remember { mutableStateOf(page.warpParams.axes.firstOrNull()?.id) }
    var fillMode by remember { mutableStateOf(page.fillMode) }
    var fillPadding by remember { mutableStateOf(page.fillPadding) }
    var fillAspect by remember { mutableStateOf(page.fillAspect) }

    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sampledBgColor by remember { mutableIntStateOf(android.graphics.Color.WHITE) }
    var livePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var activeHandle by remember { mutableStateOf(DragHandle.NONE) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val selectedAxis = axes.find { it.id == selectedAxisId } ?: axes.firstOrNull()

    fun addAxis(orientation: FoldAxis) {
        val defaultPos = when (axes.size % 3) {
            0 -> 0.50f
            1 -> 0.33f
            else -> 0.67f
        }
        val newItem = WarpAxisItem(
            axis = orientation,
            position = defaultPos,
            curvature = 0.0f,
            influence = 0.25f
        )
        axes = axes + newItem
        selectedAxisId = newItem.id
    }

    fun updateSelectedAxis(transform: (WarpAxisItem) -> WarpAxisItem) {
        val id = selectedAxis?.id ?: return
        axes = axes.map { if (it.id == id) transform(it) else it }
    }

    fun removeAxis(id: String) {
        val next = axes.filterNot { it.id == id }
        axes = next
        if (selectedAxisId == id) {
            selectedAxisId = next.firstOrNull()?.id
        }
    }

    LaunchedEffect(page.originalPath) {
        withContext(Dispatchers.Default) {
            val bmp = PaperFilterProcessor.loadNormalizedBitmap(page.originalPath, 960)
            if (bmp != null) {
                sampledBgColor = SurfaceWarpEngine.samplePaperBackgroundColor(bmp)
                baseBitmap = bmp
            }
        }
    }

    LaunchedEffect(baseBitmap, activeTab, quad, axes, fillMode, fillPadding, fillAspect) {
        val src = baseBitmap ?: return@LaunchedEffect
        if (activeTab == StudioTab.FREE_TRANSFORM) {
            livePreviewBitmap = src
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.Default) {
            SurfaceWarpEngine.processGeometry(
                source = src,
                cropQuad = quad,
                warpParams = WarpParams(axes = axes),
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
                        axes = emptyList()
                        selectedAxisId = null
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
                                    warpParams = WarpParams(axes = axes),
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
                    .padding(14.dp)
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
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(canvasSize) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                            activeHandle = pickClosestHandle(start.x / w, start.y / h, quad)
                                        },
                                        onDragEnd = { activeHandle = DragHandle.NONE },
                                        onDragCancel = { activeHandle = DragHandle.NONE },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                            quad = applyHandleDrag(quad, activeHandle, dragAmount.x / w, dragAmount.y / h)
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

                            for (i in 1..2) {
                                val t = i / 3f
                                drawLine(Color.White.copy(alpha = 0.45f), lerpOffset(tl, tr, t), lerpOffset(bl, br, t), strokeWidth = 1.5f)
                                drawLine(Color.White.copy(alpha = 0.45f), lerpOffset(tl, bl, t), lerpOffset(tr, br, t), strokeWidth = 1.5f)
                            }

                            listOf(
                                lerpOffset(tl, tr, 0.5f),
                                lerpOffset(tr, br, 0.5f),
                                lerpOffset(bl, br, 0.5f),
                                lerpOffset(tl, bl, 0.5f)
                            ).forEach { mid ->
                                drawCircle(Color(0xFF070E1B), radius = 14f, center = mid)
                                drawCircle(CyanGlow, radius = 10f, center = mid)
                            }

                            listOf(tl, tr, br, bl).forEach { corner ->
                                drawCircle(Color(0xFF070E1B), radius = 18f, center = corner)
                                drawCircle(EmeraldAccent, radius = 13f, center = corner)
                            }
                        }
                    } else if (activeTab == StudioTab.FOLD_WARP && axes.isNotEmpty()) {
                        // Interactive Multi-Axis Crease Lines with shaded Gaussian influence band
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(canvasSize, axes.size) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                            val nx = start.x / w
                                            val ny = start.y / h
                                            val closest = axes.minByOrNull { item ->
                                                if (item.axis == FoldAxis.VERTICAL) abs(nx - item.position)
                                                else abs(ny - item.position)
                                            }
                                            if (closest != null) selectedAxisId = closest.id
                                        },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            val cur = axes.find { it.id == selectedAxisId } ?: return@detectDragGestures
                                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                            val delta = if (cur.axis == FoldAxis.VERTICAL) drag.x / w else drag.y / h
                                            axes = axes.map {
                                                if (it.id == cur.id) it.copy(position = (it.position + delta).coerceIn(0.08f, 0.92f))
                                                else it
                                            }
                                        }
                                    )
                                }
                        ) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            axes.forEachIndexed { i, item ->
                                val color = AxisPalette[i % AxisPalette.size]
                                val isSelected = item.id == selectedAxis?.id
                                val alpha = if (isSelected) 0.95f else 0.55f
                                val stroke = if (isSelected) 5f else 3f
                                val effect = if (isSelected) null else dash

                                if (item.axis == FoldAxis.VERTICAL) {
                                    val x = item.position * size.width
                                    if (isSelected) {
                                        val bandW = item.influence * size.width * 2f
                                        drawRect(
                                            color = color.copy(alpha = 0.14f),
                                            topLeft = Offset((x - bandW / 2f).coerceAtLeast(0f), 0f),
                                            size = Size(bandW, size.height)
                                        )
                                    }
                                    drawLine(color.copy(alpha = alpha), Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke, pathEffect = effect)
                                } else if (item.axis == FoldAxis.HORIZONTAL) {
                                    val y = item.position * size.height
                                    if (isSelected) {
                                        val bandH = item.influence * size.height * 2f
                                        drawRect(
                                            color = color.copy(alpha = 0.14f),
                                            topLeft = Offset(0f, (y - bandH / 2f).coerceAtLeast(0f)),
                                            size = Size(size.width, bandH)
                                        )
                                    }
                                    drawLine(color.copy(alpha = alpha), Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, pathEffect = effect)
                                }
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
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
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

                    Spacer(Modifier.height(10.dp))

                    when (activeTab) {
                        StudioTab.FREE_TRANSFORM -> {
                            Text(
                                text = stringResource(R.string.hint_free_transform),
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        StudioTab.FOLD_WARP -> {
                            // Add Vertical / Horizontal axis buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = { addAxis(FoldAxis.VERTICAL) },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanGlow) },
                                    label = { Text(stringResource(R.string.add_vertical_axis), color = Color.White) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { addAxis(FoldAxis.HORIZONTAL) },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldAccent) },
                                    label = { Text(stringResource(R.string.add_horizontal_axis), color = Color.White) }
                                )
                            }

                            if (axes.isEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.hint_multi_axis_empty),
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                // Axis chip selector
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    itemsIndexed(axes, key = { _, it -> it.id }) { index, item ->
                                        val color = AxisPalette[index % AxisPalette.size]
                                        val isSel = item.id == selectedAxis?.id
                                        val orientTag = if (item.axis == FoldAxis.VERTICAL) "V" else "H"
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { selectedAxisId = item.id },
                                            label = {
                                                Text(
                                                    text = stringResource(R.string.axis_chip_label, index + 1, orientTag),
                                                    color = if (isSel) color else Color.White.copy(alpha = 0.85f),
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            trailingIcon = {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = stringResource(R.string.delete_axis),
                                                    tint = color,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { removeAxis(item.id) }
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = color.copy(alpha = 0.18f)
                                            )
                                        )
                                    }
                                }

                                // Controls for the currently selected axis
                                selectedAxis?.let { cur ->
                                    Text(
                                        text = stringResource(R.string.warp_curvature_label, (cur.curvature * 100).roundToInt()),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Slider(
                                        value = cur.curvature,
                                        onValueChange = { v -> updateSelectedAxis { it.copy(curvature = v) } },
                                        valueRange = -1f..1f,
                                        colors = SliderDefaults.colors(thumbColor = EmeraldAccent, activeTrackColor = EmeraldAccent)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.warp_crease_label, (cur.position * 100).roundToInt()),
                                                color = Color.White.copy(alpha = 0.9f),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Slider(
                                                value = cur.position,
                                                onValueChange = { v -> updateSelectedAxis { it.copy(position = v) } },
                                                valueRange = 0.08f..0.92f,
                                                colors = SliderDefaults.colors(thumbColor = CyanGlow, activeTrackColor = CyanGlow)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.warp_influence_label, (cur.influence * 100).roundToInt()),
                                                color = Color.White.copy(alpha = 0.9f),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Slider(
                                                value = cur.influence,
                                                onValueChange = { v -> updateSelectedAxis { it.copy(influence = v) } },
                                                valueRange = 0.10f..0.60f,
                                                colors = SliderDefaults.colors(thumbColor = Color(0xFFF59E0B), activeTrackColor = Color(0xFFF59E0B))
                                            )
                                        }
                                    }
                                }
                            }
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
                                colors = SliderDefaults.colors(thumbColor = EmeraldAccent, activeTrackColor = EmeraldAccent)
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
                    Spacer(Modifier.height(4.dp))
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
