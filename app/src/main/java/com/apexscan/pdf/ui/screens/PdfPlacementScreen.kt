package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.SavedSignature
import com.apexscan.pdf.data.SignatureStore
import com.apexscan.pdf.pdf.PdfExtendedToolkit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

enum class PlacementItemKind {
    SIGNATURE,
    FULL_STAMP,
    SPLIT_STAMP
}

data class PlacementItem(
    val id: Long,
    val kind: PlacementItemKind,
    val bitmap: Bitmap,
    val pageIndex: Int,
    val xFrac: Float = 0.62f,
    val yFrac: Float = 0.78f,
    val widthFrac: Float = 0.28f,
    val opacity: Float = 1f,
    // For SPLIT_STAMP (dấu giáp lai: nửa dấu trang N, nửa dấu trang N+1)
    val splitRatio: Float = 0.50f,
    val secondPageXFrac: Float = 0.0f,
    val secondPageYFrac: Float = 0.78f
)

@Composable
fun PdfPlacementScreen(
    pdfUri: Uri,
    initialMode: String = "SIGN",
    incomingSignature: Bitmap? = null,
    incomingStampUri: Uri? = null,
    onConsumeIncomingSignature: () -> Unit = {},
    onConsumeIncomingStamp: () -> Unit = {},
    onDrawNewSignature: () -> Unit,
    onCancel: () -> Unit,
    onApply: (List<PdfExtendedToolkit.PdfOverlaySpec>, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val accent = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface

    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var activeMode by remember {
        mutableStateOf(
            when (initialMode) {
                "STAMP" -> PlacementItemKind.FULL_STAMP
                "SPLIT" -> PlacementItemKind.SPLIT_STAMP
                else -> PlacementItemKind.SIGNATURE
            }
        )
    }
    var removeWhiteBg by remember { mutableStateOf(true) }
    var editSecondHalf by remember { mutableStateOf(false) }

    var nextItemId by remember { mutableLongStateOf(1L) }
    val items = remember { mutableStateListOf<PlacementItem>() }
    var selectedItemId by remember { mutableStateOf<Long?>(null) }

    var savedSignatures by remember { mutableStateOf<List<SavedSignature>>(emptyList()) }
    var tempPdfFile by remember { mutableStateOf<File?>(null) }
    var pdfAspectRatio by remember { mutableFloatStateOf(0.707f) }
    val renderedPages = remember { mutableStateMapOf<Int, Bitmap>() }
    var isLoadingPdf by remember { mutableStateOf(true) }
    var isBusyStamp by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }

    // Helper: add a new item cleanly
    fun addItem(kind: PlacementItemKind, bmp: Bitmap, targetPage: Int = currentPage) {
        val safePage = if (kind == PlacementItemKind.SPLIT_STAMP && pageCount >= 2) {
            targetPage.coerceIn(0, pageCount - 2)
        } else {
            targetPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        }
        val defaultWidth = when (kind) {
            PlacementItemKind.SIGNATURE -> 0.28f
            PlacementItemKind.FULL_STAMP -> 0.24f
            PlacementItemKind.SPLIT_STAMP -> 0.28f
        }
        val splitR = 0.50f
        val defaultX = when (kind) {
            PlacementItemKind.SIGNATURE -> 0.62f
            PlacementItemKind.FULL_STAMP -> 0.68f
            PlacementItemKind.SPLIT_STAMP -> (1f - defaultWidth * splitR).coerceIn(0f, 1f)
        }
        val item = PlacementItem(
            id = nextItemId++,
            kind = kind,
            bitmap = bmp,
            pageIndex = safePage,
            xFrac = defaultX,
            yFrac = 0.72f,
            widthFrac = defaultWidth,
            opacity = if (kind == PlacementItemKind.SIGNATURE) 1f else 0.90f,
            splitRatio = splitR,
            secondPageXFrac = 0f,
            secondPageYFrac = 0.72f
        )
        items.add(item)
        selectedItemId = item.id
        currentPage = safePage
        editSecondHalf = false
    }

    fun updateSelected(transform: (PlacementItem) -> PlacementItem) {
        val id = selectedItemId ?: return
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) {
            items[idx] = transform(items[idx])
        }
    }

    fun decodeStampBitmap(uri: Uri, stripBg: Boolean): Bitmap? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val raw = BitmapFactory.decodeStream(stream) ?: return@use null
            val maxDim = 900
            val scaled = if (raw.width > maxDim || raw.height > maxDim) {
                val ratio = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * ratio).toInt().coerceAtLeast(1),
                    (raw.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                raw
            }
            if (stripBg) SignatureStore.removeBackground(scaled, threshold = 210) else scaled
        }
    }.getOrNull()

    val stampPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBusyStamp = true
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeStampBitmap(uri, removeWhiteBg) }
            isBusyStamp = false
            if (bmp != null) {
                val kind = if (activeMode == PlacementItemKind.SPLIT_STAMP) {
                    PlacementItemKind.SPLIT_STAMP
                } else {
                    PlacementItemKind.FULL_STAMP
                }
                addItem(kind, bmp, currentPage)
            }
        }
    }

    // Load saved signatures & copy PDF to temp file for PdfRenderer
    LaunchedEffect(pdfUri) {
        isLoadingPdf = true
        savedSignatures = withContext(Dispatchers.IO) { SignatureStore.listSaved(context) }
        val copied = withContext(Dispatchers.IO) {
            runCatching {
                val tmp = File(context.cacheDir, "placement_preview_${System.currentTimeMillis()}.pdf")
                context.contentResolver.openInputStream(pdfUri)?.use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                } ?: return@runCatching null
                tmp
            }.getOrNull()
        }
        if (copied == null || !copied.exists()) {
            previewError = context.getString(R.string.placement_pdf_load_error)
            isLoadingPdf = false
            return@LaunchedEffect
        }
        tempPdfFile = copied
        val countAndRatio = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(copied, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val c = renderer.pageCount
                        val ratio = if (c > 0) {
                            renderer.openPage(0).use { p ->
                                p.width.toFloat() / p.height.toFloat().coerceAtLeast(1f)
                            }
                        } else 0.707f
                        c to ratio
                    }
                }
            }.getOrNull()
        }
        if (countAndRatio == null || countAndRatio.first <= 0) {
            previewError = context.getString(R.string.placement_pdf_load_error)
        } else {
            pageCount = countAndRatio.first
            pdfAspectRatio = countAndRatio.second
            currentPage = (pageCount - 1).coerceAtLeast(0)
        }
        isLoadingPdf = false
    }

    // Render requested page (and next page in split mode)
    suspend fun ensurePageRendered(file: File, pageIdx: Int) {
        if (pageIdx !in 0 until pageCount || renderedPages.containsKey(pageIdx)) return
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.openPage(pageIdx).use { page ->
                            val targetW = 720
                            val targetH = (targetW * page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f))
                                .toInt().coerceAtLeast(1)
                            val b = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(b).drawColor(AndroidColor.WHITE)
                            page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            b
                        }
                    }
                }
            }.getOrNull()
        }
        if (bmp != null) renderedPages[pageIdx] = bmp
    }

    LaunchedEffect(tempPdfFile, currentPage, activeMode, pageCount) {
        val f = tempPdfFile ?: return@LaunchedEffect
        ensurePageRendered(f, currentPage)
        if (currentPage + 1 < pageCount) {
            ensurePageRendered(f, currentPage + 1)
        }
    }

    // Consume incoming newly drawn signature
    LaunchedEffect(incomingSignature, pageCount) {
        val sig = incomingSignature ?: return@LaunchedEffect
        if (pageCount <= 0) return@LaunchedEffect
        addItem(PlacementItemKind.SIGNATURE, sig, currentPage)
        savedSignatures = withContext(Dispatchers.IO) { SignatureStore.listSaved(context) }
        onConsumeIncomingSignature()
    }

    // Consume incoming stamp image URI
    LaunchedEffect(incomingStampUri, pageCount) {
        val uri = incomingStampUri ?: return@LaunchedEffect
        if (pageCount <= 0) return@LaunchedEffect
        isBusyStamp = true
        val bmp = withContext(Dispatchers.IO) { decodeStampBitmap(uri, removeWhiteBg) }
        isBusyStamp = false
        if (bmp != null) {
            addItem(PlacementItemKind.FULL_STAMP, bmp, currentPage)
        }
        onConsumeIncomingStamp()
    }

    DisposableEffect(Unit) {
        onDispose {
            renderedPages.values.forEach { if (!it.isRecycled) it.recycle() }
            renderedPages.clear()
            tempPdfFile?.delete()
        }
    }

    val selectedItem = items.firstOrNull { it.id == selectedItemId }
    LaunchedEffect(selectedItem?.kind) {
        if (selectedItem != null) {
            activeMode = selectedItem.kind
            currentPage = selectedItem.pageIndex
            if (selectedItem.kind != PlacementItemKind.SPLIT_STAMP) {
                editSecondHalf = false
            }
        }
    }

    fun buildOverlaySpecs(): List<PdfExtendedToolkit.PdfOverlaySpec> {
        val out = mutableListOf<PdfExtendedToolkit.PdfOverlaySpec>()
        items.forEach { item ->
            if (item.kind == PlacementItemKind.SPLIT_STAMP && item.pageIndex + 1 < pageCount) {
                val r = item.splitRatio.coerceIn(0.10f, 0.90f)
                out.add(
                    PdfExtendedToolkit.PdfOverlaySpec(
                        pageIndex = item.pageIndex,
                        bitmap = item.bitmap,
                        xFraction = item.xFrac,
                        yFraction = item.yFrac,
                        widthFraction = item.widthFrac,
                        opacity = item.opacity,
                        cropLeftFrac = 0f,
                        cropRightFrac = r
                    )
                )
                out.add(
                    PdfExtendedToolkit.PdfOverlaySpec(
                        pageIndex = item.pageIndex + 1,
                        bitmap = item.bitmap,
                        xFraction = item.secondPageXFrac,
                        yFraction = item.secondPageYFrac,
                        widthFraction = item.widthFrac,
                        opacity = item.opacity,
                        cropLeftFrac = r,
                        cropRightFrac = 1f
                    )
                )
            } else {
                out.add(
                    PdfExtendedToolkit.PdfOverlaySpec(
                        pageIndex = item.pageIndex,
                        bitmap = item.bitmap,
                        xFraction = item.xFrac,
                        yFraction = item.yFrac,
                        widthFraction = item.widthFrac,
                        opacity = item.opacity
                    )
                )
            }
        }
        return out
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        // Top bar
        Surface(color = cardColor, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.placement_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.placement_count_badge, items.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Button(
                    onClick = {
                        val hasStamp = items.any { it.kind != PlacementItemKind.SIGNATURE }
                        val prefix = if (hasStamp) "Stamped" else "Signed"
                        onApply(buildOverlaySpecs(), prefix)
                    },
                    enabled = items.isNotEmpty() && !isLoadingPdf && !isBusyStamp,
                    contentPadding = ButtonDefaults.ContentPadding,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.placement_apply))
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mode switch chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeMode == PlacementItemKind.SIGNATURE,
                    onClick = { activeMode = PlacementItemKind.SIGNATURE },
                    label = { Text(stringResource(R.string.placement_mode_sign), maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeMode == PlacementItemKind.FULL_STAMP,
                    onClick = { activeMode = PlacementItemKind.FULL_STAMP },
                    label = { Text(stringResource(R.string.placement_mode_stamp), maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeMode == PlacementItemKind.SPLIT_STAMP,
                    onClick = {
                        activeMode = PlacementItemKind.SPLIT_STAMP
                        if (pageCount >= 2 && currentPage >= pageCount - 1) {
                            currentPage = pageCount - 2
                        }
                    },
                    label = { Text(stringResource(R.string.placement_mode_split), maxLines = 1) },
                    enabled = pageCount >= 2,
                    modifier = Modifier.weight(1f)
                )
            }

            // Page navigator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardColor)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (currentPage > 0) currentPage -= 1
                    },
                    enabled = currentPage > 0
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                }
                Text(
                    text = if (selectedItem?.kind == PlacementItemKind.SPLIT_STAMP || activeMode == PlacementItemKind.SPLIT_STAMP && pageCount >= 2) {
                        val p1 = (currentPage + 1).coerceAtMost(pageCount)
                        val p2 = (currentPage + 2).coerceAtMost(pageCount)
                        stringResource(R.string.placement_page_pair, p1, p2, pageCount)
                    } else {
                        stringResource(R.string.placement_page_indicator, currentPage + 1, pageCount.coerceAtLeast(1))
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val maxPage = if (activeMode == PlacementItemKind.SPLIT_STAMP && pageCount >= 2) {
                    pageCount - 2
                } else {
                    (pageCount - 1).coerceAtLeast(0)
                }
                IconButton(
                    onClick = {
                        if (currentPage < maxPage) currentPage += 1
                    },
                    enabled = currentPage < maxPage
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }

            // Live interactive preview
            when {
                isLoadingPdf -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardColor),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accent)
                    }
                }
                previewError != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(previewError!!, color = MaterialTheme.colorScheme.error)
                    }
                }
                selectedItem?.kind == PlacementItemKind.SPLIT_STAMP && selectedItem.pageIndex + 1 < pageCount -> {
                    val splitR = selectedItem.splitRatio.coerceIn(0.10f, 0.90f)
                    val leftPct = (splitR * 100f).roundToInt()
                    val rightPct = 100 - leftPct
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InteractivePdfPageCanvas(
                            modifier = Modifier.weight(1f),
                            pageBitmap = renderedPages[selectedItem.pageIndex],
                            aspectRatio = pdfAspectRatio,
                            label = "Tr.${selectedItem.pageIndex + 1} ($leftPct%)",
                            highlighted = !editSecondHalf,
                            pageOverlays = listOf(selectedItem),
                            isSecondHalf = true.not(),
                            cropLeft = 0f,
                            cropRight = splitR,
                            accent = accent,
                            selectedId = selectedItem.id,
                            onSelectItem = {
                                selectedItemId = it
                                editSecondHalf = false
                            },
                            onDragItem = { dxFrac, dyFrac ->
                                editSecondHalf = false
                                updateSelected { cur ->
                                    val maxX = (1f - cur.widthFrac * splitR).coerceAtLeast(0f)
                                    val hFrac = cur.widthFrac * pdfAspectRatio *
                                        (cur.bitmap.height.toFloat() / cur.bitmap.width.toFloat().coerceAtLeast(1f))
                                    val maxY = (1f - hFrac).coerceAtLeast(0f)
                                    cur.copy(
                                        xFrac = (cur.xFrac + dxFrac).coerceIn(0f, maxX),
                                        yFrac = (cur.yFrac + dyFrac).coerceIn(0f, maxY)
                                    )
                                }
                            }
                        )
                        InteractivePdfPageCanvas(
                            modifier = Modifier.weight(1f),
                            pageBitmap = renderedPages[selectedItem.pageIndex + 1],
                            aspectRatio = pdfAspectRatio,
                            label = "Tr.${selectedItem.pageIndex + 2} ($rightPct%)",
                            highlighted = editSecondHalf,
                            pageOverlays = listOf(selectedItem),
                            isSecondHalf = true,
                            cropLeft = splitR,
                            cropRight = 1f,
                            accent = accent,
                            selectedId = selectedItem.id,
                            onSelectItem = {
                                selectedItemId = it
                                editSecondHalf = true
                            },
                            onDragItem = { dxFrac, dyFrac ->
                                editSecondHalf = true
                                updateSelected { cur ->
                                    val partW = cur.widthFrac * (1f - splitR)
                                    val maxX = (1f - partW).coerceAtLeast(0f)
                                    val hFrac = cur.widthFrac * pdfAspectRatio *
                                        (cur.bitmap.height.toFloat() / cur.bitmap.width.toFloat().coerceAtLeast(1f))
                                    val maxY = (1f - hFrac).coerceAtLeast(0f)
                                    cur.copy(
                                        secondPageXFrac = (cur.secondPageXFrac + dxFrac).coerceIn(0f, maxX),
                                        secondPageYFrac = (cur.secondPageYFrac + dyFrac).coerceIn(0f, maxY)
                                    )
                                }
                            }
                        )
                    }
                }
                else -> {
                    val pageItems = items.filter { it.pageIndex == currentPage }
                    InteractivePdfPageCanvas(
                        modifier = Modifier.fillMaxWidth(),
                        pageBitmap = renderedPages[currentPage],
                        aspectRatio = pdfAspectRatio,
                        label = stringResource(R.string.placement_drag_hint),
                        highlighted = true,
                        pageOverlays = pageItems,
                        isSecondHalf = false,
                        cropLeft = 0f,
                        cropRight = 1f,
                        accent = accent,
                        selectedId = selectedItemId,
                        onSelectItem = { selectedItemId = it },
                        onDragItem = { dxFrac, dyFrac ->
                            updateSelected { cur ->
                                val maxX = (1f - cur.widthFrac).coerceAtLeast(0f)
                                val hFrac = cur.widthFrac * pdfAspectRatio *
                                    (cur.bitmap.height.toFloat() / cur.bitmap.width.toFloat().coerceAtLeast(1f))
                                val maxY = (1f - hFrac).coerceAtLeast(0f)
                                cur.copy(
                                    xFrac = (cur.xFrac + dxFrac).coerceIn(0f, maxX),
                                    yFrac = (cur.yFrac + dyFrac).coerceIn(0f, maxY)
                                )
                            }
                        }
                    )
                }
            }

            // Quick tray of placed items (multi-signature / multi-stamp)
            if (items.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items.forEachIndexed { index, item ->
                        val isSel = item.id == selectedItemId
                        val tag = when (item.kind) {
                            PlacementItemKind.SIGNATURE -> "#${index + 1} Ký Tr.${item.pageIndex + 1}"
                            PlacementItemKind.FULL_STAMP -> "#${index + 1} Dấu Tr.${item.pageIndex + 1}"
                            PlacementItemKind.SPLIT_STAMP -> "#${index + 1} Giáp lai ${item.pageIndex + 1}-${item.pageIndex + 2}"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) accent.copy(alpha = 0.16f) else cardColor,
                            border = BorderStroke(1.dp, if (isSel) accent else Color.Gray.copy(alpha = 0.3f)),
                            modifier = Modifier.clickable {
                                selectedItemId = item.id
                                currentPage = item.pageIndex
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(tag, style = MaterialTheme.typography.labelMedium, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            items.remove(item)
                                            if (selectedItemId == item.id) {
                                                selectedItemId = items.lastOrNull()?.id
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // Action buttons (add signature / pick stamp / duplicate)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeMode == PlacementItemKind.SIGNATURE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDrawNewSignature,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.placement_draw_new), maxLines = 1)
                            }
                            if (selectedItem != null && pageCount > 0) {
                                Button(
                                    onClick = {
                                        val nextP = (selectedItem.pageIndex + 1).coerceAtMost(pageCount - 1)
                                        val dup = selectedItem.copy(id = nextItemId++, pageIndex = nextP)
                                        items.add(dup)
                                        selectedItemId = dup.id
                                        currentPage = nextP
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.85f))
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.placement_duplicate), maxLines = 1)
                                }
                            }
                        }
                        if (savedSignatures.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.placement_saved_sigs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                savedSignatures.forEach { saved ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .size(width = 88.dp, height = 46.dp)
                                            .clickable {
                                                addItem(PlacementItemKind.SIGNATURE, saved.bitmap, currentPage)
                                            }
                                    ) {
                                        Image(
                                            bitmap = saved.bitmap.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.padding(4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.placement_remove_white_bg),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(
                                checked = removeWhiteBg,
                                onCheckedChange = { removeWhiteBg = it }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    stampPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                if (isBusyStamp) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.placement_pick_stamp), maxLines = 1)
                            }
                            if (selectedItem != null && pageCount > 0) {
                                Button(
                                    onClick = {
                                        val nextP = if (selectedItem.kind == PlacementItemKind.SPLIT_STAMP && pageCount >= 2) {
                                            (selectedItem.pageIndex + 1).coerceAtMost(pageCount - 2)
                                        } else {
                                            (selectedItem.pageIndex + 1).coerceAtMost(pageCount - 1)
                                        }
                                        val dup = selectedItem.copy(id = nextItemId++, pageIndex = nextP)
                                        items.add(dup)
                                        selectedItemId = dup.id
                                        currentPage = nextP
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.85f))
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.placement_duplicate), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Coordinate Sliders (X, Y, Size, Opacity, Split Ratio)
            if (selectedItem != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Split stamp controls
                        if (selectedItem.kind == PlacementItemKind.SPLIT_STAMP) {
                            val leftPct = (selectedItem.splitRatio * 100f).roundToInt()
                            val rightPct = 100 - leftPct
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.placement_split_ratio, leftPct, rightPct),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = {
                                        updateSelected { cur ->
                                            val r = cur.splitRatio.coerceIn(0.10f, 0.90f)
                                            cur.copy(
                                                xFrac = (1f - cur.widthFrac * r).coerceIn(0f, 1f),
                                                secondPageXFrac = 0f,
                                                secondPageYFrac = cur.yFrac
                                            )
                                        }
                                    }
                                ) {
                                    Text(stringResource(R.string.placement_snap_seam), fontSize = 12.sp)
                                }
                            }
                            Slider(
                                value = selectedItem.splitRatio,
                                onValueChange = { r ->
                                    updateSelected { cur ->
                                        cur.copy(
                                            splitRatio = r,
                                            xFrac = (1f - cur.widthFrac * r).coerceIn(0f, 1f)
                                        )
                                    }
                                },
                                valueRange = 0.10f..0.90f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0.30f to "30/70", 0.50f to "50/50", 0.70f to "70/30").forEach { (rVal, label) ->
                                    FilterChip(
                                        selected = kotlin.math.abs(selectedItem.splitRatio - rVal) < 0.03f,
                                        onClick = {
                                            updateSelected { cur ->
                                                cur.copy(
                                                    splitRatio = rVal,
                                                    xFrac = (1f - cur.widthFrac * rVal).coerceIn(0f, 1f)
                                                )
                                            }
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = !editSecondHalf,
                                    onClick = { editSecondHalf = false },
                                    label = { Text("Trang ${selectedItem.pageIndex + 1} ($leftPct%)") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = editSecondHalf,
                                    onClick = { editSecondHalf = true },
                                    label = { Text("Trang ${selectedItem.pageIndex + 2} ($rightPct%)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val curX = if (selectedItem.kind == PlacementItemKind.SPLIT_STAMP && editSecondHalf) selectedItem.secondPageXFrac else selectedItem.xFrac
                        val curY = if (selectedItem.kind == PlacementItemKind.SPLIT_STAMP && editSecondHalf) selectedItem.secondPageYFrac else selectedItem.yFrac

                        Text("X: ${(curX * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = curX,
                            onValueChange = { v ->
                                updateSelected { cur ->
                                    if (cur.kind == PlacementItemKind.SPLIT_STAMP && editSecondHalf) {
                                        cur.copy(secondPageXFrac = v)
                                    } else {
                                        cur.copy(xFrac = v)
                                    }
                                }
                            },
                            valueRange = 0f..0.95f
                        )

                        Text("Y: ${(curY * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = curY,
                            onValueChange = { v ->
                                updateSelected { cur ->
                                    if (cur.kind == PlacementItemKind.SPLIT_STAMP && editSecondHalf) {
                                        cur.copy(secondPageYFrac = v)
                                    } else {
                                        cur.copy(yFrac = v)
                                    }
                                }
                            },
                            valueRange = 0f..0.95f
                        )

                        Text("${stringResource(R.string.placement_size)}: ${(selectedItem.widthFrac * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = selectedItem.widthFrac,
                            onValueChange = { v -> updateSelected { it.copy(widthFrac = v) } },
                            valueRange = 0.08f..0.65f
                        )

                        Text("${stringResource(R.string.placement_opacity)}: ${(selectedItem.opacity * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = selectedItem.opacity,
                            onValueChange = { v -> updateSelected { it.copy(opacity = v) } },
                            valueRange = 0.20f..1.0f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractivePdfPageCanvas(
    modifier: Modifier,
    pageBitmap: Bitmap?,
    aspectRatio: Float,
    label: String,
    highlighted: Boolean,
    pageOverlays: List<PlacementItem>,
    isSecondHalf: Boolean,
    cropLeft: Float,
    cropRight: Float,
    accent: Color,
    selectedId: Long?,
    onSelectItem: (Long) -> Unit,
    onDragItem: (Float, Float) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio.coerceIn(0.55f, 1.45f))
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(
                    width = if (highlighted) 2.dp else 1.dp,
                    color = if (highlighted) accent else Color.Gray.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(10.dp)
                )
                .onSizeChanged { boxSize = it }
        ) {
            if (pageBitmap != null) {
                Image(
                    bitmap = pageBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }

            if (boxSize.width > 0 && boxSize.height > 0) {
                pageOverlays.forEach { item ->
                    val isSplit = item.kind == PlacementItemKind.SPLIT_STAMP
                    val lF = if (isSplit) cropLeft.coerceIn(0f, 0.98f) else 0f
                    val rF = if (isSplit) cropRight.coerceIn(lF + 0.02f, 1f) else 1f
                    val drawBmp = remember(item.id, item.bitmap, lF, rF) {
                        if (lF > 0.001f || rF < 0.999f) {
                            val cx = (item.bitmap.width * lF).toInt().coerceIn(0, item.bitmap.width - 1)
                            val cw = (item.bitmap.width * (rF - lF)).toInt().coerceIn(1, item.bitmap.width - cx)
                            Bitmap.createBitmap(item.bitmap, cx, 0, cw, item.bitmap.height)
                        } else {
                            item.bitmap
                        }
                    }

                    val xF = if (isSplit && isSecondHalf) item.secondPageXFrac else item.xFrac
                    val yF = if (isSplit && isSecondHalf) item.secondPageYFrac else item.yFrac

                    val fullWpx = boxSize.width * item.widthFrac
                    val drawWpx = (fullWpx * (rF - lF)).coerceAtLeast(16f)
                    val drawHpx = (fullWpx * (item.bitmap.height.toFloat() / item.bitmap.width.toFloat().coerceAtLeast(1f))).coerceAtLeast(16f)

                    val offsetX = (boxSize.width * xF).coerceIn(0f, (boxSize.width - drawWpx).coerceAtLeast(0f)).roundToInt()
                    val offsetY = (boxSize.height * yF).coerceIn(0f, (boxSize.height - drawHpx).coerceAtLeast(0f)).roundToInt()

                    val isSel = item.id == selectedId
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(offsetX, offsetY) }
                            .size(
                                width = with(density) { drawWpx.toDp() },
                                height = with(density) { drawHpx.toDp() }
                            )
                            .border(
                                width = if (isSel) 1.5.dp else 0.8.dp,
                                color = if (isSel) accent else Color.Gray.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .pointerInput(item.id, boxSize) {
                                detectDragGestures(
                                    onDragStart = { onSelectItem(item.id) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (boxSize.width > 0 && boxSize.height > 0) {
                                            onDragItem(
                                                dragAmount.x / boxSize.width.toFloat(),
                                                dragAmount.y / boxSize.height.toFloat()
                                            )
                                        }
                                    }
                                )
                            }
                            .clickable { onSelectItem(item.id) }
                    ) {
                        Image(
                            bitmap = drawBmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(item.opacity)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
