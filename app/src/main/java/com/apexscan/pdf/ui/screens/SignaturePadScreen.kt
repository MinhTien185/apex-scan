package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.SavedSignature
import com.apexscan.pdf.data.SignaturePlacement
import com.apexscan.pdf.data.SignatureStore
import kotlin.math.max
import kotlin.math.min

private data class SigStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

@Composable
fun SignaturePadScreen(
    onCancel: () -> Unit,
    onDone: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<SigStroke>() }
    val redoStack = remember { mutableStateListOf<SigStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(800, 420)) }

    var savedList by remember { mutableStateOf<List<SavedSignature>>(SignatureStore.listSaved(context)) }
    var importedRawBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bgThreshold by remember { mutableFloatStateOf(185f) }
    var selectedPlacement by remember { mutableStateOf(SignaturePlacement.BOTTOM_RIGHT) }

    val inkColors = remember {
        listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFFDC2626), Color(0xFF047857))
    }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var strokeWidthDp by remember { mutableFloatStateOf(4.2f) }

    val importedPreview = remember(importedRawBitmap, bgThreshold, selectedColorIdx) {
        importedRawBitmap?.let { raw ->
            val clean = SignatureStore.removeBackground(raw, bgThreshold.toInt())
            if (selectedColorIdx == 0) clean else SignatureStore.recolor(clean, inkColors[selectedColorIdx].toArgb())
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bmp ->
                importedRawBitmap = bmp
            }
        }
    }


    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), shadowElevation = 2.dp) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.tool_sign_pdf), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.sign_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.sign_upload_btn), style = MaterialTheme.typography.labelMedium)
            }
        }

        // Saved signatures strip
        if (savedList.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedList, key = { it.id }) { item ->
                    Box(
                        modifier = Modifier
                            .size(width = 88.dp, height = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { onDone(item.bitmap) }
                    ) {
                        Image(
                            bitmap = item.bitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .clickable {
                                    SignatureStore.delete(item)
                                    savedList = SignatureStore.listSaved(context)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }

        // Ink & Tools bar (or BG removal threshold bar if image imported)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (importedPreview != null) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.sign_bg_threshold), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        TextButtonLike(stringResource(R.string.action_clear)) { importedRawBitmap = null }
                    }
                    Slider(
                        value = bgThreshold,
                        onValueChange = { bgThreshold = it },
                        valueRange = 125f..245f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )
                }
            } else {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            inkColors.forEachIndexed { idx, col ->
                                val selected = idx == selectedColorIdx
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 32.dp else 26.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.5f), CircleShape)
                                        .clickable { selectedColorIdx = idx }
                                )
                            }
                        }
                        Row {
                            IconButton(enabled = strokes.isNotEmpty(), onClick = { if (strokes.isNotEmpty()) redoStack.add(strokes.removeAt(strokes.lastIndex)) }) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                            }
                            IconButton(enabled = redoStack.isNotEmpty(), onClick = { if (redoStack.isNotEmpty()) strokes.add(redoStack.removeAt(redoStack.lastIndex)) }) {
                                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                            }
                            IconButton(enabled = strokes.isNotEmpty(), onClick = { strokes.clear(); redoStack.clear(); activePoints = emptyList() }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = Color(0xFFEF4444))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.sign_stroke_width), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Slider(
                            value = strokeWidthDp,
                            onValueChange = { strokeWidthDp = it },
                            valueRange = 2f..10f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                        )
                        Text("${strokeWidthDp.toInt()}px", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Signature Canvas OR Transparent Background-Removed Image Preview
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
        ) {
            if (importedPreview != null) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Image(bitmap = importedPreview.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedColorIdx, strokeWidthDp) {
                            detectDragGestures(
                                onDragStart = { offset -> redoStack.clear(); activePoints = listOf(offset) },
                                onDrag = { change, _ -> change.consume(); activePoints = activePoints + change.position },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(SigStroke(activePoints, inkColors[selectedColorIdx], strokeWidthDp * 1.35f))
                                    }
                                    activePoints = emptyList()
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseY = size.height * 0.72f
                        drawLine(Color(0xFFE2E8F0), Offset(36f, baseY), Offset(size.width - 36f, baseY), strokeWidth = 2f)
                        fun drawSmooth(pts: List<Offset>, color: Color, width: Float) {
                            if (pts.isEmpty()) return
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]; val cur = pts[i]
                                    quadraticTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
                                }
                                lineTo(pts.last().x, pts.last().y)
                            }
                            drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        strokes.forEach { drawSmooth(it.points, it.color, it.widthPx) }
                        if (activePoints.isNotEmpty()) drawSmooth(activePoints, inkColors[selectedColorIdx], strokeWidthDp * 1.35f)
                    }
                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        Text(stringResource(R.string.sign_canvas_placeholder), color = Color(0xFF94A3B8), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }

        // Placement Selector Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SignaturePlacement.entries) { pos ->
                val selected = pos == selectedPlacement
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { selectedPlacement = pos }
                ) {
                    Text(stringResource(pos.labelRes), modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }

        // Save + Apply Action Row
        val canExport = importedPreview != null || strokes.isNotEmpty()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                enabled = canExport,
                onClick = {
                    val bmp = importedPreview ?: renderTrimmedSignature(strokes, canvasSize)
                    SignatureStore.save(context, bmp)
                    savedList = SignatureStore.listSaved(context)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sign_save_btn))
            }
            Button(
                enabled = canExport,
                onClick = {
                    val bmp = importedPreview ?: renderTrimmedSignature(strokes, canvasSize)
                    onDone(bmp)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF042F2E)),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_apply_signature), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TextButtonLike(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = Color(0xFFEF4444),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

private fun renderTrimmedSignature(strokes: List<SigStroke>, size: IntSize): Bitmap {
    val w = size.width.coerceAtLeast(320)
    val h = size.height.coerceAtLeast(180)
    val full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(full)
    canvas.drawColor(AndroidColor.TRANSPARENT)

    var minX = w.toFloat(); var minY = h.toFloat(); var maxX = 0f; var maxY = 0f
    strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = stroke.color.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = stroke.widthPx
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val path = AndroidPath().apply {
            val first = stroke.points[0]
            moveTo(first.x, first.y)
            minX = min(minX, first.x); maxX = max(maxX, first.x)
            minY = min(minY, first.y); maxY = max(maxY, first.y)
            for (i in 1 until stroke.points.size) {
                val prev = stroke.points[i - 1]; val cur = stroke.points[i]
                quadTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
                minX = min(minX, cur.x); maxX = max(maxX, cur.x)
                minY = min(minY, cur.y); maxY = max(maxY, cur.y)
            }
            lineTo(stroke.points.last().x, stroke.points.last().y)
        }
        canvas.drawPath(path, paint)
    }

    val pad = 20
    val cx = (minX.toInt() - pad).coerceIn(0, w - 1)
    val cy = (minY.toInt() - pad).coerceIn(0, h - 1)
    val cw = (maxX.toInt() + pad - cx).coerceIn(1, w - cx)
    val ch = (maxY.toInt() + pad - cy).coerceIn(1, h - cy)
    val cropped = Bitmap.createBitmap(full, cx, cy, cw, ch)
    if (cropped != full) full.recycle()
    return cropped
}
