package com.apexscan.pdf.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.apexscan.pdf.data.DocumentNoteStore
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

private data class ViewerPalette(
    val barBg: Color,
    val barFg: Color,
    val stageTop: Color,
    val stageBottom: Color,
    val sheetBg: Color,
    val sheetFg: Color,
    val accent: Color,
    val pillBg: Color,
    val pillFg: Color,
    val isDark: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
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
    val systemDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var readerDark by remember(viewerStyle, systemDark) {
        mutableStateOf(
            when (viewerStyle) {
                PdfViewerStyle.GOOGLE_DRIVE,
                PdfViewerStyle.CAMSCANNER,
                PdfViewerStyle.ADOBE_ACROBAT,
                PdfViewerStyle.ONEDRIVE -> true
                PdfViewerStyle.MICROSOFT_WORD,
                PdfViewerStyle.WPS_OFFICE -> false
                PdfViewerStyle.IOS_QUICK_LOOK -> systemDark
            }
        )
    }
    var wpsReadMode by remember(viewerStyle) { mutableStateOf(false) }
    var keepScreenOn by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showGridSheet by remember { mutableStateOf(false) }
    var showMoreToolsSheet by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteText by remember(document.id) { mutableStateOf(DocumentNoteStore.getNote(context, document.id)) }

    // Apply FLAG_KEEP_SCREEN_ON cleanly
    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Fully synchronized per-app color palette
    val palette = remember(viewerStyle, readerDark, wpsReadMode) {
        when (viewerStyle) {
            PdfViewerStyle.IOS_QUICK_LOOK -> if (readerDark) {
                ViewerPalette(
                    barBg = Color(0xD90F172A), barFg = Color.White,
                    stageTop = Color(0xFF090D16), stageBottom = Color(0xFF131B2E),
                    sheetBg = Color(0xFF1E293B), sheetFg = Color.White,
                    accent = Color(0xFF38BDF8), pillBg = Color(0xCC1E293B), pillFg = Color.White, isDark = true
                )
            } else {
                ViewerPalette(
                    barBg = Color(0xEEF8FAFC), barFg = Color(0xFF0F172A),
                    stageTop = Color(0xFFEEF2F7), stageBottom = Color(0xFFE2E8F0),
                    sheetBg = Color.White, sheetFg = Color(0xFF0F172A),
                    accent = Color(0xFF0284C7), pillBg = Color(0xF0FFFFFF), pillFg = Color(0xFF0F172A), isDark = false
                )
            }
            PdfViewerStyle.GOOGLE_DRIVE -> if (readerDark) {
                ViewerPalette(
                    barBg = Color(0xFF1F1F1F), barFg = Color(0xFFE8EAED),
                    stageTop = Color(0xFF121212), stageBottom = Color(0xFF181818),
                    sheetBg = Color(0xFF28292C), sheetFg = Color(0xFFE8EAED),
                    accent = Color(0xFF8AB4F8), pillBg = Color(0xD9303134), pillFg = Color(0xFFE8EAED), isDark = true
                )
            } else {
                ViewerPalette(
                    barBg = Color.White, barFg = Color(0xFF202124),
                    stageTop = Color(0xFFF1F3F4), stageBottom = Color(0xFFE8EAED),
                    sheetBg = Color.White, sheetFg = Color(0xFF202124),
                    accent = Color(0xFF1A73E8), pillBg = Color(0xF2FFFFFF), pillFg = Color(0xFF202124), isDark = false
                )
            }
            PdfViewerStyle.CAMSCANNER -> ViewerPalette(
                barBg = if (readerDark) Color(0xFF1C1C1E) else Color.White,
                barFg = if (readerDark) Color.White else Color(0xFF111827),
                stageTop = if (readerDark) Color(0xFF0F0F11) else Color(0xFFF3F4F6),
                stageBottom = if (readerDark) Color(0xFF161618) else Color(0xFFE5E7EB),
                sheetBg = if (readerDark) Color(0xFF242428) else Color.White,
                sheetFg = if (readerDark) Color.White else Color(0xFF111827),
                accent = Color(0xFF10B981),
                pillBg = if (readerDark) Color(0xCC27272A) else Color(0xEEFFFFFF),
                pillFg = if (readerDark) Color.White else Color(0xFF111827),
                isDark = readerDark
            )
            PdfViewerStyle.MICROSOFT_WORD -> ViewerPalette(
                barBg = if (readerDark) Color(0xFF1B1B1D) else Color.White,
                barFg = if (readerDark) Color.White else Color(0xFF185ABD),
                stageTop = if (readerDark) Color(0xFF111113) else Color(0xFFF3F4F6),
                stageBottom = if (readerDark) Color(0xFF18181B) else Color(0xFFE5E7EB),
                sheetBg = if (readerDark) Color(0xFF252528) else Color.White,
                sheetFg = if (readerDark) Color.White else Color(0xFF1F2937),
                accent = Color(0xFF185ABD),
                pillBg = if (readerDark) Color(0xE6252528) else Color(0xF5FFFFFF),
                pillFg = if (readerDark) Color.White else Color(0xFF1F2937),
                isDark = readerDark
            )
            PdfViewerStyle.ADOBE_ACROBAT -> ViewerPalette(
                barBg = if (readerDark) Color(0xFF141414) else Color.White,
                barFg = if (readerDark) Color.White else Color(0xFF18181B),
                stageTop = if (readerDark) Color(0xFF0A0A0A) else Color(0xFFE5E7EB),
                stageBottom = if (readerDark) Color(0xFF141414) else Color(0xFFD4D4D8),
                sheetBg = if (readerDark) Color(0xFF1F1F22) else Color.White,
                sheetFg = if (readerDark) Color.White else Color(0xFF18181B),
                accent = Color(0xFFE11D48),
                pillBg = if (readerDark) Color(0xD927272A) else Color(0xF0FFFFFF),
                pillFg = if (readerDark) Color.White else Color(0xFF18181B),
                isDark = readerDark
            )
            PdfViewerStyle.WPS_OFFICE -> {
                val sepiaMode = wpsReadMode && !readerDark
                ViewerPalette(
                    barBg = if (readerDark) Color(0xFF1E1E20) else if (sepiaMode) Color(0xFFF6F1E7) else Color.White,
                    barFg = if (readerDark) Color.White else Color(0xFF1F2937),
                    stageTop = if (readerDark) Color(0xFF121214) else if (sepiaMode) Color(0xFFECE4D3) else Color(0xFFF3F4F6),
                    stageBottom = if (readerDark) Color(0xFF18181A) else if (sepiaMode) Color(0xFFE5DAC4) else Color(0xFFE5E7EB),
                    sheetBg = if (readerDark) Color(0xFF262629) else Color.White,
                    sheetFg = if (readerDark) Color.White else Color(0xFF1F2937),
                    accent = Color(0xFFEF4444),
                    pillBg = if (readerDark) Color(0xD9262629) else Color(0xF2FFFFFF),
                    pillFg = if (readerDark) Color.White else Color(0xFF1F2937),
                    isDark = readerDark
                )
            }
            PdfViewerStyle.ONEDRIVE -> ViewerPalette(
                barBg = if (readerDark) Color(0xFF121212) else Color.White,
                barFg = if (readerDark) Color.White else Color(0xFF111827),
                stageTop = if (readerDark) Color(0xFF0A0A0A) else Color(0xFFF1F5F9),
                stageBottom = if (readerDark) Color(0xFF121212) else Color(0xFFE2E8F0),
                sheetBg = if (readerDark) Color(0xFF1E1E1E) else Color.White,
                sheetFg = if (readerDark) Color.White else Color(0xFF111827),
                accent = Color(0xFF2563EB),
                pillBg = if (readerDark) Color(0xD9242424) else Color(0xF0FFFFFF),
                pillFg = if (readerDark) Color.White else Color(0xFF111827),
                isDark = readerDark
            )
        }
    }

    // Sync status bar icon color to the active PDF viewer header (crisp white icons on dark viewer!)
    DisposableEffect(palette.isDark) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val prevLight = controller?.isAppearanceLightStatusBars ?: true
        controller?.isAppearanceLightStatusBars = !palette.isDark
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLight
        }
    }

    val stageBrush = Brush.verticalGradient(listOf(palette.stageTop, palette.stageBottom))

    val pages = remember { mutableStateListOf<Bitmap>() }
    val thumbs = remember { mutableStateListOf<Bitmap>() }
    val listState = rememberLazyListState()
    val activePageIdx by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            if (info.visibleItemsInfo.isEmpty()) 0
            else {
                val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
                info.visibleItemsInfo.minByOrNull { kotlin.math.abs((it.offset + it.size / 2) - center) }?.index ?: 0
            }
        }
    }

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    // Password-protected PDF state
    var needsPassword by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var decryptedTempFile by remember { mutableStateOf<File?>(null) }

    // Continuous vertical pinch-to-zoom & pan state
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }

    fun renderPdfFile(file: File): Pair<List<Bitmap>, List<Bitmap>> {
        val rendered = mutableListOf<Bitmap>()
        val renderedThumbs = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(30)
                val maxW = if (count > 12) 1080 else 1440
                val maxH = if (count > 12) 1520 else 1920
                val scaleFactor = if (count > 12) 1.45f else 1.9f
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val w = (page.width * scaleFactor).toInt().coerceIn(640, maxW)
                        val h = (page.height * scaleFactor).toInt().coerceIn(840, maxH)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        rendered.add(bmp)
                        val tw = 160
                        val th = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * tw).toInt().coerceIn(120, 260)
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
                pages.clear(); thumbs.clear()
                pages.addAll(fullList); thumbs.addAll(thumbList)
                needsPassword = false; passwordError = null; isLoading = false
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

    DisposableEffect(Unit) { onDispose { decryptedTempFile?.delete() } }

    LaunchedEffect(document.pdfPath) {
        isLoading = true; loadError = null; needsPassword = false; passwordError = null
        pages.clear(); thumbs.clear(); scale = 1f; offsetX = 0f
        runCatching {
            withContext(Dispatchers.IO) {
                val file = File(document.pdfPath)
                if (!file.exists()) error("PDF file not found.")
                renderPdfFile(file)
            }
        }.onSuccess { (fullList, thumbList) ->
            pages.addAll(fullList); thumbs.addAll(thumbList); isLoading = false
        }.onFailure { err ->
            val msg = err.localizedMessage ?: err.message ?: ""
            if (err is SecurityException || msg.contains("password", ignoreCase = true)) {
                needsPassword = true; loadError = null
            } else {
                loadError = msg
            }
            isLoading = false
        }
    }

    val activeFile = decryptedTempFile ?: File(document.pdfPath)
    val pdfUri = remember(activeFile.absolutePath) { Uri.fromFile(activeFile) }

    val hasBottomBar = viewerStyle in setOf(
        PdfViewerStyle.CAMSCANNER,
        PdfViewerStyle.WPS_OFFICE,
        PdfViewerStyle.ADOBE_ACROBAT,
        PdfViewerStyle.IOS_QUICK_LOOK
    )
    val bottomContentPad = when (viewerStyle) {
        PdfViewerStyle.IOS_QUICK_LOOK -> 96.dp
        PdfViewerStyle.CAMSCANNER, PdfViewerStyle.WPS_OFFICE, PdfViewerStyle.ADOBE_ACROBAT -> 76.dp
        PdfViewerStyle.GOOGLE_DRIVE, PdfViewerStyle.MICROSOFT_WORD, PdfViewerStyle.ONEDRIVE -> 56.dp
    }

    Box(modifier = Modifier.fillMaxSize().background(stageBrush)) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = palette.accent)
        } else if (needsPassword) {
            // Solid, high-contrast Password Unlock Card (retaining v3.4.0 readability fix)
            val cardBg = if (palette.isDark) Color(0xFF1E293B) else Color.White
            val cardFg = if (palette.isDark) Color.White else Color(0xFF0F172A)
            val btnBg = Color(0xFF0EA5E9)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)),
                shadowElevation = 4.dp,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(btnBg.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = btnBg, modifier = Modifier.size(28.dp))
                    }
                    Text(stringResource(R.string.pdf_password_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cardFg, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.pdf_password_desc), style = MaterialTheme.typography.bodySmall, color = cardFg.copy(alpha = 0.68f), textAlign = TextAlign.Center)
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it; passwordError = null },
                        singleLine = true,
                        label = { Text(stringResource(R.string.pdf_password_hint)) },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null, tint = cardFg.copy(alpha = 0.7f))
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = cardFg,
                            unfocusedTextColor = cardFg,
                            focusedBorderColor = btnBg,
                            unfocusedBorderColor = cardFg.copy(alpha = 0.28f),
                            focusedLabelColor = btnBg,
                            unfocusedLabelColor = cardFg.copy(alpha = 0.65f)
                        ),
                        isError = passwordError != null,
                        supportingText = passwordError?.let { msg -> { Text(msg, color = Color(0xFFEF4444)) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { tryUnlock(passwordInput) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = btnBg, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pdf_password_unlock), fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        } else if (loadError != null || pages.isEmpty()) {
            Text(loadError ?: stringResource(R.string.tool_error, "Empty PDF"), modifier = Modifier.align(Alignment.Center).padding(24.dp), color = palette.barFg)
        } else {
            // CONTINUOUS VERTICAL SCROLL PDF STAGE (matching all 6 sample videos!)
            val hPad = if (viewerStyle == PdfViewerStyle.WPS_OFFICE && wpsReadMode) 2.dp else 10.dp
            val pageGap = if (viewerStyle == PdfViewerStyle.GOOGLE_DRIVE || viewerStyle == PdfViewerStyle.ONEDRIVE) 12.dp else 10.dp

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = 64.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = bottomContentPad + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    start = hPad,
                    end = hPad
                ),
                verticalArrangement = Arrangement.spacedBy(pageGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f; offsetX = 0f
                                } else {
                                    scale = 2.0f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                            scale = newScale
                            offsetX = if (newScale > 1.05f) {
                                (offsetX + pan.x).coerceIn(-600f, 600f)
                            } else {
                                0f
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                    }
            ) {
                itemsIndexed(pages) { _, bmp ->
                    val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.45f, 2.2f)
                    Surface(
                        shape = RoundedCornerShape(if (viewerStyle == PdfViewerStyle.WPS_OFFICE && wpsReadMode) 2.dp else 6.dp),
                        shadowElevation = if (palette.isDark) 3.dp else 4.dp,
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth().aspectRatio(ratio)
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

            // Scroll-synced Page Indicator / Flush-Right Draggable Scroll Handle
            val statusTopPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val badgeText = when (viewerStyle) {
                PdfViewerStyle.MICROSOFT_WORD -> stringResource(R.string.viewer_page_of, activePageIdx + 1, pages.size)
                else -> "${activePageIdx + 1}/${pages.size}"
            }

            if (viewerStyle == PdfViewerStyle.MICROSOFT_WORD || viewerStyle == PdfViewerStyle.ONEDRIVE) {
                // Centered bottom pill (Word "1 trên N" / OneDrive "1/N")
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.pillBg,
                    border = BorderStroke(1.dp, palette.barFg.copy(alpha = 0.14f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 20.dp + navBottomPad)
                        .clickable { showGridSheet = true }
                ) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.pillFg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else if (viewerStyle == PdfViewerStyle.IOS_QUICK_LOOK) {
                // iOS Quick Look top-left subtle page pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.pillBg,
                    border = BorderStroke(0.5.dp, palette.barFg.copy(alpha = 0.14f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 68.dp + statusTopPad, start = 14.dp)
                        .clickable { showGridSheet = true }
                ) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                // Google Drive / CamScanner / Adobe / WPS:
                // TRUE scroll-tracking, flush-right D-shaped draggable thumb (NOT stuck in center!)
                val rawScrollFraction by remember(pages.size) {
                    derivedStateOf {
                        val info = listState.layoutInfo
                        val total = info.totalItemsCount
                        if (total <= 1 || info.visibleItemsInfo.isEmpty()) 0f
                        else {
                            val avgItemPx = info.visibleItemsInfo.map { it.size }.average().toFloat() + info.mainAxisItemSpacing
                            val totalContentPx = (total * avgItemPx).coerceAtLeast(1f)
                            val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                            val maxScrollPx = (totalContentPx - viewportPx).coerceAtLeast(1f)
                            val currentPx = listState.firstVisibleItemIndex * avgItemPx + listState.firstVisibleItemScrollOffset
                            (currentPx / maxScrollPx).coerceIn(0f, 1f)
                        }
                    }
                }
                val smoothFraction by animateFloatAsState(
                    targetValue = rawScrollFraction,
                    animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium),
                    label = "scroll_thumb_smooth"
                )
                val railTop = 64.dp + statusTopPad + 8.dp
                val railBottom = bottomContentPad + navBottomPad + 8.dp

                BoxWithConstraints(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(top = railTop, bottom = railBottom)
                        .width(68.dp)
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val thumbHeightPx = with(density) { 36.dp.toPx() }
                    val trackRangePx = (constraints.maxHeight - thumbHeightPx).coerceAtLeast(1f)
                    val offsetY = (smoothFraction * trackRangePx).roundToInt()

                    // Subtle right-edge scroll track line
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(2.5.dp)
                            .background(palette.barFg.copy(alpha = 0.08f))
                    )

                    // Flush-right D-shaped draggable handle with smooth continuous pixel scrubbing
                    Surface(
                        shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 0.dp, bottomEnd = 0.dp),
                        color = palette.pillBg,
                        border = BorderStroke(0.75.dp, palette.barFg.copy(alpha = 0.16f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset { IntOffset(0, offsetY) }
                            .height(36.dp)
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { delta ->
                                    val info = listState.layoutInfo
                                    val total = info.totalItemsCount
                                    if (total > 1 && info.visibleItemsInfo.isNotEmpty()) {
                                        val avgItemPx = info.visibleItemsInfo.map { it.size }.average().toFloat() + info.mainAxisItemSpacing
                                        val totalContentPx = (total * avgItemPx).coerceAtLeast(1f)
                                        val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                                        val maxScrollPx = (totalContentPx - viewportPx).coerceAtLeast(1f)
                                        val targetFrac = ((offsetY + delta) / trackRangePx).coerceIn(0f, 1f)
                                        val targetPx = targetFrac * maxScrollPx
                                        val targetIdx = (targetPx / avgItemPx).toInt().coerceIn(0, total - 1)
                                        val targetOffset = (targetPx - targetIdx * avgItemPx).roundToInt().coerceAtLeast(0)
                                        scope.launch { listState.scrollToItem(targetIdx, targetOffset) }
                                    }
                                }
                            )
                            .clickable { showGridSheet = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 8.dp)
                        ) {
                            Text(
                                badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.pillFg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Adobe Acrobat Floating Circular Fill & Sign FAB
            AnimatedVisibility(
                visible = viewerStyle == PdfViewerStyle.ADOBE_ACROBAT,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 84.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            ) {
                FloatingActionButton(
                    onClick = { onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) },
                    shape = CircleShape,
                    containerColor = Color(0xFFE11D48),
                    contentColor = Color.White,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = stringResource(R.string.tool_sign_short), modifier = Modifier.size(24.dp))
                }
            }
        }

        // TOP BAR — Customized per app style!
        Surface(
            color = palette.barBg,
            shadowElevation = if (palette.isDark) 0.dp else 2.dp,
            border = if (viewerStyle == PdfViewerStyle.MICROSOFT_WORD && !palette.isDark) {
                BorderStroke(0.5.dp, Color(0xFFE5E7EB))
            } else null,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = palette.barFg)
                }

                if (viewerStyle == PdfViewerStyle.WPS_OFFICE) {
                    // WPS Signature "PDF | Chế độ đọc" pill toggle
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.barFg.copy(alpha = 0.08f)
                        ) {
                            Row(modifier = Modifier.padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                WpsModeChip(
                                    label = stringResource(R.string.viewer_mode_pdf),
                                    selected = !wpsReadMode,
                                    accent = palette.accent,
                                    fg = palette.barFg,
                                    onClick = { wpsReadMode = false }
                                )
                                WpsModeChip(
                                    label = stringResource(R.string.viewer_mode_read),
                                    selected = wpsReadMode,
                                    accent = palette.accent,
                                    fg = palette.barFg,
                                    onClick = { wpsReadMode = true }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = document.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.barFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    )
                }

                if (!needsPassword && pages.isNotEmpty() && viewerStyle != PdfViewerStyle.ONEDRIVE) {
                    IconButton(onClick = { showGridSheet = true }) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = palette.barFg)
                    }
                }

                IconButton(onClick = { showNoteDialog = true }) {
                    Icon(
                        Icons.Rounded.EditNote,
                        contentDescription = stringResource(R.string.doc_note_title),
                        tint = if (noteText.isNotBlank()) palette.accent else palette.barFg
                    )
                }
                if (viewerStyle != PdfViewerStyle.CAMSCANNER) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.barFg)
                    }
                }

                Box {
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = palette.barFg)
                    }
                    val menuColors = MenuDefaults.itemColors(
                        textColor = palette.sheetFg,
                        leadingIconColor = palette.sheetFg.copy(alpha = 0.85f),
                        trailingIconColor = palette.sheetFg
                    )
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        containerColor = palette.sheetBg
                    ) {
                        if (!hasBottomBar) {
                            DropdownMenuItem(
                                colors = menuColors,
                                text = { Text(stringResource(R.string.tool_sign_pdf)) },
                                leadingIcon = { Icon(Icons.Rounded.Draw, null, tint = palette.accent) },
                                onClick = { showOverflowMenu = false; onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) }
                            )
                            DropdownMenuItem(
                                colors = menuColors,
                                text = { Text(stringResource(R.string.tool_to_word)) },
                                leadingIcon = { Icon(Icons.Rounded.Description, null) },
                                onClick = { showOverflowMenu = false; onQuickEdit(PdfToolType.EXPORT_WORD, pdfUri) }
                            )
                            DropdownMenuItem(
                                colors = menuColors,
                                text = { Text(stringResource(R.string.viewer_more_tools)) },
                                leadingIcon = { Icon(Icons.Rounded.GridView, null) },
                                onClick = { showOverflowMenu = false; showMoreToolsSheet = true }
                            )
                            HorizontalDivider(color = palette.sheetFg.copy(alpha = 0.12f))
                        }
                        DropdownMenuItem(
                            colors = menuColors,
                            text = { Text(stringResource(R.string.viewer_zoom_in)) },
                            leadingIcon = { Icon(Icons.Rounded.ZoomIn, null) },
                            onClick = { scale = (scale + 0.5f).coerceAtMost(3.5f); showOverflowMenu = false }
                        )
                        DropdownMenuItem(
                            colors = menuColors,
                            text = { Text(stringResource(R.string.viewer_zoom_out)) },
                            leadingIcon = { Icon(Icons.Rounded.ZoomOut, null) },
                            onClick = { scale = (scale - 0.5f).coerceAtLeast(1f); if (scale == 1f) offsetX = 0f; showOverflowMenu = false }
                        )
                        DropdownMenuItem(
                            colors = menuColors,
                            text = {
                                Text(
                                    stringResource(R.string.viewer_toggle_theme) + " (" +
                                        stringResource(if (readerDark) R.string.viewer_theme_dark else R.string.viewer_theme_light) + ")"
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Brightness6, null) },
                            onClick = { readerDark = !readerDark; showOverflowMenu = false }
                        )
                        DropdownMenuItem(
                            colors = menuColors,
                            text = { Text(stringResource(R.string.viewer_keep_screen_on)) },
                            trailingIcon = { Switch(checked = keepScreenOn, onCheckedChange = { keepScreenOn = it }) },
                            onClick = { keepScreenOn = !keepScreenOn }
                        )
                        DropdownMenuItem(
                            colors = menuColors,
                            text = { Text(stringResource(R.string.tool_print)) },
                            leadingIcon = { Icon(Icons.Rounded.Print, null) },
                            onClick = { onQuickEdit(PdfToolType.PRINT_PDF, pdfUri); showOverflowMenu = false }
                        )
                        DropdownMenuItem(
                            colors = menuColors,
                            text = { Text(stringResource(R.string.viewer_open_external)) },
                            leadingIcon = { Icon(Icons.Rounded.OpenInNew, null) },
                            onClick = { onOpenExternal(); showOverflowMenu = false }
                        )
                    }
                }
            }
        }

        // BOTTOM BAR — Distinct per-app layout matching the 6 sample videos!
        if (!needsPassword && pages.isNotEmpty() && hasBottomBar) {
            Surface(
                color = palette.barBg,
                shadowElevation = 6.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                when (viewerStyle) {
                    PdfViewerStyle.CAMSCANNER -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerBottomAction(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), palette.accent, palette.barFg) { onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.Compress, stringResource(R.string.tool_compress), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.COMPRESS, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.Share, stringResource(R.string.action_share), palette.barFg, palette.barFg) { onShare() }
                            ViewerBottomAction(Icons.Rounded.Description, stringResource(R.string.tool_to_word), Color(0xFF3B82F6), palette.barFg) { onQuickEdit(PdfToolType.EXPORT_WORD, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.MoreVert, stringResource(R.string.viewer_more), palette.barFg, palette.barFg) { showMoreToolsSheet = true }
                        }
                    }
                    PdfViewerStyle.WPS_OFFICE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerBottomAction(Icons.Rounded.GridView, stringResource(R.string.viewer_more_tools), palette.accent, palette.barFg) { showMoreToolsSheet = true }
                            ViewerBottomAction(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.BrandingWatermark, stringResource(R.string.tool_logo_short), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.ADD_LOGO_WATERMARK, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.Share, stringResource(R.string.action_share), palette.barFg, palette.barFg) { onShare() }
                        }
                    }
                    PdfViewerStyle.ADOBE_ACROBAT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerBottomAction(Icons.Rounded.GridView, stringResource(R.string.viewer_more), palette.accent, palette.barFg) { showMoreToolsSheet = true }
                            ViewerBottomAction(Icons.Rounded.Description, stringResource(R.string.tool_to_word), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.EXPORT_WORD, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.Compress, stringResource(R.string.tool_compress), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.COMPRESS, pdfUri) }
                            ViewerBottomAction(Icons.Rounded.Print, stringResource(R.string.tool_print), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.PRINT_PDF, pdfUri) }
                        }
                    }
                    PdfViewerStyle.IOS_QUICK_LOOK -> {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp)) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(thumbs) { idx, thumb ->
                                    val sel = idx == activePageIdx
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = if (sel) 36.dp else 30.dp, height = 46.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .border(if (sel) 2.dp else 0.5.dp, if (sel) palette.accent else palette.barFg.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                                            .clickable { scope.launch { listState.animateScrollToItem(idx) } }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 8.dp, end = 8.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                ViewerBottomAction(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), palette.accent, palette.barFg) { onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) }
                                ViewerBottomAction(Icons.Rounded.BrandingWatermark, stringResource(R.string.tool_logo_short), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.ADD_LOGO_WATERMARK, pdfUri) }
                                ViewerBottomAction(Icons.Rounded.Compress, stringResource(R.string.tool_compress), palette.barFg, palette.barFg) { onQuickEdit(PdfToolType.COMPRESS, pdfUri) }
                                ViewerBottomAction(Icons.Rounded.MoreVert, stringResource(R.string.viewer_more), palette.barFg, palette.barFg) { showMoreToolsSheet = true }
                            }
                        }
                    }
                    else -> Unit
                }
                }
            }
        }

        // All Pages Grid Overview Sheet (themed to active viewer palette!)
        if (showGridSheet) {
            ModalBottomSheet(
                onDismissRequest = { showGridSheet = false },
                containerColor = palette.sheetBg,
                contentColor = palette.sheetFg,
                dragHandle = { BottomSheetDefaults.DragHandle(color = palette.sheetFg.copy(alpha = 0.28f)) }
            ) {
                Text(
                    "${document.title} (${pages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.sheetFg,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(420.dp)
                ) {
                    itemsIndexed(thumbs) { index, thumb ->
                        val sel = index == activePageIdx
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.72f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) palette.accent else palette.sheetFg.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        showGridSheet = false
                                        scope.launch { listState.animateScrollToItem(index) }
                                    }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) palette.accent else palette.sheetFg,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Categorized More Tools Sheet (matching Adobe / WPS / CamScanner, themed!)
        if (showMoreToolsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showMoreToolsSheet = false },
                containerColor = palette.sheetBg,
                contentColor = palette.sheetFg,
                dragHandle = { BottomSheetDefaults.DragHandle(color = palette.sheetFg.copy(alpha = 0.28f)) }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(stringResource(R.string.viewer_more_tools), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.sheetFg)

                    ToolSectionLabel(stringResource(R.string.viewer_section_edit), palette.sheetFg)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ViewerBottomAction(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.SIGN_PDF, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.BrandingWatermark, stringResource(R.string.tool_logo_short), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.ADD_LOGO_WATERMARK, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.CleaningServices, stringResource(R.string.tool_stamp_short), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.REMOVE_STAMP, pdfUri) }
                        ViewerBottomAction(Icons.AutoMirrored.Rounded.CallSplit, stringResource(R.string.tool_split), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.SPLIT, pdfUri) }
                    }

                    HorizontalDivider(color = palette.sheetFg.copy(alpha = 0.1f))
                    ToolSectionLabel(stringResource(R.string.viewer_section_convert), palette.sheetFg)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ViewerBottomAction(Icons.Rounded.Description, stringResource(R.string.tool_to_word), Color(0xFF3B82F6), palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.EXPORT_WORD, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.TableChart, stringResource(R.string.tool_to_excel), Color(0xFF10B981), palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.EXPORT_EXCEL, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.DocumentScanner, stringResource(R.string.tool_ocr), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.OCR_EXTRACT, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.Image, stringResource(R.string.tool_pdf_to_img), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.PDF_TO_IMAGES, pdfUri) }
                    }

                    HorizontalDivider(color = palette.sheetFg.copy(alpha = 0.1f))
                    ToolSectionLabel(stringResource(R.string.viewer_section_security), palette.sheetFg)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        ViewerBottomAction(Icons.Rounded.Compress, stringResource(R.string.tool_compress), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.COMPRESS, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.Lock, stringResource(R.string.tool_lock_pdf), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.LOCK_PDF, pdfUri) }
                        ViewerBottomAction(Icons.Rounded.Print, stringResource(R.string.tool_print), palette.accent, palette.sheetFg) { showMoreToolsSheet = false; onQuickEdit(PdfToolType.PRINT_PDF, pdfUri) }
                    }
                }
            }
        }

        // Persistent Document Note Dialog (inspired by Scanny NoteActivity)
        if (showNoteDialog) {
            AlertDialog(
                onDismissRequest = { showNoteDialog = false },
                containerColor = palette.sheetBg,
                titleContentColor = palette.sheetFg,
                textContentColor = palette.sheetFg,
                title = { Text(stringResource(R.string.doc_note_title), fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text(stringResource(R.string.doc_note_hint), color = palette.sheetFg.copy(alpha = 0.5f)) },
                        minLines = 3,
                        maxLines = 8,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.sheetFg,
                            unfocusedTextColor = palette.sheetFg,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.sheetFg.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            DocumentNoteStore.saveNote(context, document.id, noteText)
                            showNoteDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White)
                    ) { Text(stringResource(R.string.action_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { showNoteDialog = false }) {
                        Text(stringResource(R.string.action_cancel), color = palette.sheetFg)
                    }
                }
            )
        }
    }
}

@Composable
private fun WpsModeChip(label: String, selected: Boolean, accent: Color, fg: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else Color.Transparent,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else fg.copy(alpha = 0.72f),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ToolSectionLabel(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color.copy(alpha = 0.65f)
    )
}

@Composable
private fun ViewerBottomAction(icon: ImageVector, label: String, iconTint: Color, textTint: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = textTint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
