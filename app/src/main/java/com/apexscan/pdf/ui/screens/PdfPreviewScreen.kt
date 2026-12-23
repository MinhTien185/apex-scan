package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.ScanDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Apple Quick Look-inspired Liquid Glass PDF Preview:
 * - Floating translucent top bar (Back, Title + Page Counter, Share, Open External)
 * - Pinch-to-zoom & pan on active page
 * - Floating bottom thumbnail scrubber strip
 * - Floating Liquid Glass quick-edit action capsule
 */
@Composable
fun PdfPreviewScreen(
    document: ScanDocument,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onQuickEdit: (PdfToolType, Uri) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val glassBg = if (isDark) Color(0xCC0F172A) else Color(0xCCF8FAFC)
    val glassBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)

    val pages = remember { mutableStateListOf<Bitmap>() }
    val thumbs = remember { mutableStateListOf<Bitmap>() }
    var activePageIdx by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(document.pdfPath) {
        isLoading = true
        loadError = null
        pages.clear()
        thumbs.clear()
        activePageIdx = 0
        runCatching {
            withContext(Dispatchers.IO) {
                val file = File(document.pdfPath)
                if (!file.exists()) error("PDF file not found.")
                val rendered = mutableListOf<Bitmap>()
                val renderedThumbs = mutableListOf<Bitmap>()
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(30)
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val w = (page.width * 1.9f).toInt().coerceIn(720, 1440)
                                val h = (page.height * 1.9f).toInt().coerceIn(960, 1920)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                rendered.add(bmp)

                                val tw = 112
                                val th = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * tw).toInt().coerceIn(90, 180)
                                renderedThumbs.add(Bitmap.createScaledBitmap(bmp, tw, th, true))
                            }
                        }
                    }
                }
                rendered to renderedThumbs
            }
        }.onSuccess { (fullList, thumbList) ->
            pages.addAll(fullList)
            thumbs.addAll(thumbList)
            isLoading = false
        }.onFailure { err ->
            loadError = err.localizedMessage
            isLoading = false
        }
    }

    LaunchedEffect(activePageIdx) {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(listOf(Color(0xFF070D19), Color(0xFF0F172A)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFEAF0F7), Color(0xFFDDE6F1)))
                }
            )
    ) {
        // Main Pinch-to-Zoom Document Stage
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = accent)
        } else if (loadError != null || pages.isEmpty()) {
            Text(
                text = loadError ?: stringResource(R.string.tool_error, "Empty PDF"),
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                color = MaterialTheme.colorScheme.onBackground
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 74.dp, bottom = 152.dp, start = 14.dp, end = 14.dp)
                    .pointerInput(activePageIdx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activePageIdx,
                    transitionSpec = { fadeIn().togetherWith(fadeOut()) },
                    label = "pdf_page_switch"
                ) { idx ->
                    val bmp = pages.getOrNull(idx)
                    if (bmp != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 12.dp,
                            color = Color.White,
                            modifier = Modifier.graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // Floating Apple Quick Look Top Liquid Glass Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = glassBg,
                border = BorderStroke(1.dp, glassBorder),
                shadowElevation = 6.dp
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = glassBg,
                border = BorderStroke(1.dp, glassBorder),
                shadowElevation = 6.dp,
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = document.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (pages.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "${activePageIdx + 1}/${pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = glassBg,
                border = BorderStroke(1.dp, glassBorder),
                shadowElevation = 6.dp
            ) {
                Row {
                    IconButton(onClick = onShare, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenExternal, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Bottom Floating Thumbnail Scrubber + Quick Edit Capsule
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (thumbs.size > 1) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = glassBg,
                    border = BorderStroke(1.dp, glassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(thumbs) { index, thumb ->
                            val selected = index == activePageIdx
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = if (selected) 36.dp else 30.dp, height = if (selected) 48.dp else 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else Color.White.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { activePageIdx = index }
                            )
                        }
                    }
                }
            }

            // Floating Quick Edit Liquid Glass Bar
            val pdfUri = remember(document.pdfPath) { Uri.fromFile(File(document.pdfPath)) }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = glassBg,
                border = BorderStroke(1.dp, glassBorder),
                shadowElevation = 10.dp,
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        QuickLookAction(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), accent) {
                            onQuickEdit(PdfToolType.SIGN_PDF, pdfUri)
                        }
                    }
                    item {
                        QuickLookAction(Icons.Rounded.BrandingWatermark, stringResource(R.string.tool_logo_short), accent) {
                            onQuickEdit(PdfToolType.ADD_LOGO_WATERMARK, pdfUri)
                        }
                    }
                    item {
                        QuickLookAction(Icons.Rounded.Compress, stringResource(R.string.tool_compress), accent) {
                            onQuickEdit(PdfToolType.COMPRESS, pdfUri)
                        }
                    }
                    item {
                        QuickLookAction(Icons.AutoMirrored.Rounded.CallSplit, stringResource(R.string.tool_split), accent) {
                            onQuickEdit(PdfToolType.SPLIT, pdfUri)
                        }
                    }
                    item {
                        QuickLookAction(Icons.Rounded.CleaningServices, stringResource(R.string.tool_stamp_short), accent) {
                            onQuickEdit(PdfToolType.REMOVE_STAMP, pdfUri)
                        }
                    }
                    item {
                        QuickLookAction(Icons.Rounded.Lock, stringResource(R.string.tool_lock_pdf), accent) {
                            onQuickEdit(PdfToolType.LOCK_PDF, pdfUri)
                        }
                    }
                    item {
                        QuickLookAction(Icons.Rounded.Print, stringResource(R.string.tool_print), accent) {
                            onQuickEdit(PdfToolType.PRINT_PDF, pdfUri)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLookAction(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
