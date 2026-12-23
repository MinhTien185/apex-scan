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
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.PdfViewerStyle
import com.apexscan.pdf.data.ScanDocument
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfPreviewScreen(
    document: ScanDocument,
    viewerStyle: PdfViewerStyle = PdfViewerStyle.IOS_QUICK_LOOK,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onQuickEdit: (PdfToolType, Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = when (viewerStyle) {
        PdfViewerStyle.IOS_QUICK_LOOK -> MaterialTheme.colorScheme.primary
        PdfViewerStyle.GOOGLE_DRIVE -> Color(0xFF1A73E8)
        PdfViewerStyle.MICROSOFT_WORD -> Color(0xFF185ABD)
        PdfViewerStyle.ADOBE_ACROBAT -> Color(0xFFDC2626)
        PdfViewerStyle.MINIMAL_ZEN -> MaterialTheme.colorScheme.primary
    }
    val glassBg = when (viewerStyle) {
        PdfViewerStyle.IOS_QUICK_LOOK -> if (isDark) Color(0xCC0F172A) else Color(0xCCF8FAFC)
        PdfViewerStyle.GOOGLE_DRIVE -> if (isDark) Color(0xF0202124) else Color(0xF7FFFFFF)
        PdfViewerStyle.MICROSOFT_WORD -> Color(0xF5185ABD)
        PdfViewerStyle.ADOBE_ACROBAT -> Color(0xF5B91C1C)
        PdfViewerStyle.MINIMAL_ZEN -> if (isDark) Color(0x99000000) else Color(0x99FFFFFF)
    }
    val glassBorder = if (viewerStyle == PdfViewerStyle.IOS_QUICK_LOOK) {
        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    val stageBrush = when (viewerStyle) {
        PdfViewerStyle.IOS_QUICK_LOOK -> if (isDark) Brush.verticalGradient(listOf(Color(0xFF070D19), Color(0xFF0F172A))) else Brush.verticalGradient(listOf(Color(0xFFEAF0F7), Color(0xFFDDE6F1)))
        PdfViewerStyle.GOOGLE_DRIVE -> if (isDark) Brush.verticalGradient(listOf(Color(0xFF17171A), Color(0xFF202124))) else Brush.verticalGradient(listOf(Color(0xFFF1F3F4), Color(0xFFE8EAED)))
        PdfViewerStyle.MICROSOFT_WORD -> if (isDark) Brush.verticalGradient(listOf(Color(0xFF0D1B2A), Color(0xFF132238))) else Brush.verticalGradient(listOf(Color(0xFFE6EEF8), Color(0xFFD9E5F4)))
        PdfViewerStyle.ADOBE_ACROBAT -> Brush.verticalGradient(listOf(Color(0xFF1A1A1A), Color(0xFF2A2A2A)))
        PdfViewerStyle.MINIMAL_ZEN -> if (isDark) Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF0B0B0F))) else Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF5F5F7)))
    }

    val pages = remember { mutableStateListOf<Bitmap>() }
    val thumbs = remember { mutableStateListOf<Bitmap>() }
    var activePageIdx by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    // Password-protected PDF state
    var needsPassword by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var decryptedTempFile by remember { mutableStateOf<File?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    fun renderPdfFile(file: File): Pair<List<Bitmap>, List<Bitmap>> {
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
        return rendered to renderedThumbs
    }

    fun tryUnlock(password: String) {
        if (password.isBlank()) {
            passwordError = context.getString(R.string.pdf_password_empty)
            return
        }
        isLoading = true
        passwordError = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    val srcFile = File(document.pdfPath)
                    val outTemp = File.createTempFile("apex_unlocked_", ".pdf", context.cacheDir)
                    PDDocument.load(srcFile, password).use { pdDoc ->
                        pdDoc.isAllSecurityToBeRemoved = true
                        pdDoc.save(outTemp)
                    }
                    val rendered = renderPdfFile(outTemp)
                    Triple(outTemp, rendered.first, rendered.second)
                }
            }.onSuccess { (tempFile, fullList, thumbList) ->
                decryptedTempFile?.delete()
                decryptedTempFile = tempFile
                pages.clear()
                thumbs.clear()
                pages.addAll(fullList)
                thumbs.addAll(thumbList)
                needsPassword = false
                passwordError = null
                isLoading = false
            }.onFailure { err ->
                isLoading = false
                passwordError = if (err is InvalidPasswordException || (err.message?.contains("password", ignoreCase = true) == true)) {
                    context.getString(R.string.pdf_password_wrong)
                } else {
                    err.localizedMessage ?: context.getString(R.string.pdf_password_wrong)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            decryptedTempFile?.delete()
        }
    }

    LaunchedEffect(document.pdfPath) {
        isLoading = true
        loadError = null
        needsPassword = false
        passwordError = null
        pages.clear()
        thumbs.clear()
        activePageIdx = 0
        runCatching {
            withContext(Dispatchers.IO) {
                val file = File(document.pdfPath)
                if (!file.exists()) error("PDF file not found.")
                renderPdfFile(file)
            }
        }.onSuccess { (fullList, thumbList) ->
            pages.addAll(fullList)
            thumbs.addAll(thumbList)
            isLoading = false
        }.onFailure { err ->
            val msg = err.localizedMessage ?: err.message ?: ""
            if (err is SecurityException || msg.contains("password", ignoreCase = true)) {
                needsPassword = true
                loadError = null
            } else {
                loadError = msg
            }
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
            .background(stageBrush)
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = accent)
        } else if (needsPassword) {
            // Sleek Liquid Glass Password Prompt!
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = glassBg,
                border = BorderStroke(1.dp, glassBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = stringResource(R.string.pdf_password_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.pdf_password_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it; passwordError = null },
                        singleLine = true,
                        label = { Text(stringResource(R.string.pdf_password_hint)) },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        isError = passwordError != null,
                        supportingText = passwordError?.let { msg -> { Text(msg, color = Color(0xFFEF4444)) } },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { tryUnlock(passwordInput) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF042F2E)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pdf_password_unlock), fontWeight = FontWeight.Bold)
                    }
                }
            }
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
                        var pageSwipeAccum = 0f
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale > 1.05f) {
                                offsetX += pan.x
                                offsetY += pan.y
                                pageSwipeAccum = 0f
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                                pageSwipeAccum += pan.x
                                if (pageSwipeAccum < -120f && activePageIdx < pages.lastIndex) {
                                    activePageIdx += 1
                                    pageSwipeAccum = 0f
                                } else if (pageSwipeAccum > 120f && activePageIdx > 0) {
                                    activePageIdx -= 1
                                    pageSwipeAccum = 0f
                                }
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

        // Top Floating Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = glassBg, border = BorderStroke(1.dp, glassBorder), shadowElevation = 6.dp) {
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
                        Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.18f)) {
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

            Surface(shape = CircleShape, color = glassBg, border = BorderStroke(1.dp, glassBorder), shadowElevation = 6.dp) {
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

        // Bottom Thumbnail Scrubber + Quick Edit Capsule (shown when unlocked)
        if (!needsPassword && pages.isNotEmpty()) {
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
                                        .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                        .clickable { activePageIdx = index }
                                )
                            }
                        }
                    }
                }

                val activeFile = decryptedTempFile ?: File(document.pdfPath)
                val pdfUri = remember(activeFile.absolutePath) { Uri.fromFile(activeFile) }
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
                        item { QuickLookAction(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), accent) { onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) } }
                        item { QuickLookAction(Icons.Rounded.BrandingWatermark, stringResource(R.string.tool_logo_short), accent) { onQuickEdit(PdfToolType.ADD_LOGO_WATERMARK, pdfUri) } }
                        item { QuickLookAction(Icons.Rounded.Compress, stringResource(R.string.tool_compress), accent) { onQuickEdit(PdfToolType.COMPRESS, pdfUri) } }
                        item { QuickLookAction(Icons.AutoMirrored.Rounded.CallSplit, stringResource(R.string.tool_split), accent) { onQuickEdit(PdfToolType.SPLIT, pdfUri) } }
                        item { QuickLookAction(Icons.Rounded.CleaningServices, stringResource(R.string.tool_stamp_short), accent) { onQuickEdit(PdfToolType.REMOVE_STAMP, pdfUri) } }
                        item { QuickLookAction(Icons.Rounded.Lock, stringResource(R.string.tool_lock_pdf), accent) { onQuickEdit(PdfToolType.LOCK_PDF, pdfUri) } }
                        item { QuickLookAction(Icons.Rounded.Print, stringResource(R.string.tool_print), accent) { onQuickEdit(PdfToolType.PRINT_PDF, pdfUri) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLookAction(icon: ImageVector, label: String, accent: Color, onClick: () -> Unit) {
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
