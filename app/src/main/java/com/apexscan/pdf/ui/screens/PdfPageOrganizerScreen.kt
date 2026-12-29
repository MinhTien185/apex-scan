package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.pdf.PagePlanEngine
import com.apexscan.pdf.pdf.PagePlanItem
import com.apexscan.pdf.pdf.UndoRedoStack
import com.apexscan.pdf.ui.theme.LocalAccentPrimary
import com.apexscan.pdf.ui.theme.LocalIsDarkTheme
import com.apexscan.pdf.ui.theme.liquidGlassFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPageOrganizerScreen(
    pdfUriString: String,
    isBusy: Boolean,
    onCancel: () -> Unit,
    onExport: (List<PagePlanItem>) -> Unit
) {
    val context = LocalContext.current
    val accent = LocalAccentPrimary.current
    val isDark = LocalIsDarkTheme.current
    val glassBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.9f)

    var thumbnails by remember { mutableStateOf<Map<Int, Bitmap>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var historyVersion by remember { mutableIntStateOf(0) }
    val history = remember { UndoRedoStack<List<PagePlanItem>>(emptyList()) }

    val plan = remember(historyVersion) { history.current }
    val canUndo = remember(historyVersion) { history.canUndo }
    val canRedo = remember(historyVersion) { history.canRedo }

    fun commitPlan(updated: List<PagePlanItem>) {
        history.push(updated)
        historyVersion++
    }

    LaunchedEffect(pdfUriString) {
        loading = true
        loadError = null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(pdfUriString)
                val temp = File.createTempFile("org_thumb_", ".pdf", context.cacheDir)
                try {
                    if (uri.scheme == "file" && uri.path != null) {
                        File(uri.path!!).inputStream().use { input ->
                            FileOutputStream(temp).use { out -> input.copyTo(out) }
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(temp).use { out -> input.copyTo(out) }
                        } ?: error("Cannot open PDF.")
                    }
                    val map = mutableMapOf<Int, Bitmap>()
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val count = renderer.pageCount
                            for (i in 0 until count) {
                                renderer.openPage(i).use { page ->
                                    val w = 360
                                    val h = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * w).toInt().coerceIn(220, 620)
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    Canvas(bmp).drawColor(AndroidColor.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    map[i] = bmp
                                }
                            }
                        }
                    }
                    map
                } finally {
                    temp.delete()
                }
            }
        }
        loaded.onSuccess { map ->
            thumbnails = map
            history.clear(PagePlanEngine.initialPlan(map.size))
            historyVersion++
        }.onFailure { err ->
            loadError = err.localizedMessage ?: "Error"
        }
        loading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            thumbnails.values.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.pro_organizer_title), fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.pro_organizer_subtitle, plan.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_cancel))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { if (history.undo() != null) historyVersion++ },
                        enabled = canUndo && !isBusy
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.pro_undo))
                    }
                    IconButton(
                        onClick = { if (history.redo() != null) historyVersion++ },
                        enabled = canRedo && !isBusy
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = stringResource(R.string.pro_redo))
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                color = liquidGlassFill(isDark),
                border = BorderStroke(1.dp, glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.pages_count, plan.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { onExport(plan) },
                        enabled = plan.isNotEmpty() && !loading && !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF042F2E))
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF042F2E))
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.pro_export_pdf), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = accent)
                loadError != null -> Text(
                    text = loadError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(plan, key = { _, item -> item.id }) { index, item ->
                        val bmp = thumbnails[item.sourceIndex]
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = liquidGlassFill(isDark),
                            border = BorderStroke(1.dp, glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.74f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { rotationZ = item.rotationDegrees.toFloat() }
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.Black.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { commitPlan(PagePlanEngine.move(plan, index, index - 1)) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { commitPlan(PagePlanEngine.rotate(plan, index, 90)) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = stringResource(R.string.pro_rotate), modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = { commitPlan(PagePlanEngine.duplicate(plan, index)) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.pro_duplicate), modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { commitPlan(PagePlanEngine.remove(plan, index)) },
                                        enabled = plan.size > 1,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_document), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = { commitPlan(PagePlanEngine.move(plan, index, index + 1)) },
                                        enabled = index < plan.lastIndex,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
