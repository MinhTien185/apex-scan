package com.apexscan.pdf.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ripple
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.BuildConfig
import com.apexscan.pdf.R
import com.apexscan.pdf.data.AccentPalette
import com.apexscan.pdf.data.AppSettings
import com.apexscan.pdf.data.LogoStyle
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import com.apexscan.pdf.data.PdfQuality
import com.apexscan.pdf.data.PdfViewerStyle
import com.apexscan.pdf.data.PdfPageSize
import com.apexscan.pdf.data.PdfMarginMode
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.data.ThemeMode
import com.apexscan.pdf.pdf.PdfToolkit
import com.apexscan.pdf.ui.components.AnimatedAppLogo
import com.apexscan.pdf.ui.components.AnimatedNavIcon
import com.apexscan.pdf.ui.components.AnimatedToolIcon
import com.apexscan.pdf.ui.components.LanguageSwitchPill
import com.apexscan.pdf.ui.components.NavIconKind
import com.apexscan.pdf.ui.theme.LocalAccentPrimary
import com.apexscan.pdf.ui.theme.LocalAccentContent
import com.apexscan.pdf.ui.theme.LocalAccentSecondary
import com.apexscan.pdf.ui.theme.LocalIsDarkTheme
import com.apexscan.pdf.ui.theme.ObsidianNavy
import com.apexscan.pdf.ui.theme.SapphireAura
import com.apexscan.pdf.ui.theme.VioletAura
import com.apexscan.pdf.ui.theme.liquidGlassFill
import com.apexscan.pdf.ui.theme.liquidRimBrush
import java.text.DateFormat
import java.util.Date

/**
 * Tap trung toan bo hang so thoi gian & thong so chuyen dong cho thanh dieu huong duoi
 * va chuyen tab (PHAN 1 - Microsoft Word style).
 */
private object NavMotionTokens {
    const val PILL_MOVE_MS = 250
    const val LABEL_REVEAL_MS = 250
    const val PAGE_EXIT_FADE_MS = 90
    const val PAGE_ENTER_DELAY_MS = 90
    const val PAGE_ENTER_MS = 180
    const val PAGE_ENTER_SLIDE_DP = 8
    val CAPSULE_HEIGHT = 56.dp
    val ITEM_HEIGHT = 44.dp
    val ICON_SIZE = 22.dp
    val EASING = FastOutSlowInEasing
}

private data class ToolIconItem(
    val type: PdfToolType?,
    val titleRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val action: () -> Unit
)

@Composable
fun HomeScreen(
    documents: List<ScanDocument>,
    settings: AppSettings,
    isBusy: Boolean,
    entranceActive: Boolean = false,
    entranceStarted: Boolean = true,
    activeTab: Int = 0,
    onSelectTab: (Int) -> Unit = {},
    onHeroLogoBoundsChanged: ((Rect) -> Unit)? = null,
    onUpdateSettings: (AppSettings) -> Unit,
    onStartCamera: () -> Unit,
    onImportPhotos: () -> Unit,
    onTriggerPdfTool: (PdfToolType) -> Unit,
    onOpenDocument: (ScanDocument) -> Unit,
    onShareDocument: (ScanDocument) -> Unit,
    onDeleteDocument: (ScanDocument) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val showHero by animateFloatAsState(
        targetValue = if (!entranceActive || entranceStarted) 1f else 0f,
        animationSpec = tween(
            durationMillis = SplashMotionTokens.HOME_ITEM_ENTER_MS,
            delayMillis = 0,
            easing = SplashMotionTokens.EASING
        ),
        label = "home_hero_enter"
    )
    val showQuick by animateFloatAsState(
        targetValue = if (!entranceActive || entranceStarted) 1f else 0f,
        animationSpec = tween(
            durationMillis = SplashMotionTokens.HOME_ITEM_ENTER_MS,
            delayMillis = SplashMotionTokens.HOME_STAGGER_MS,
            easing = SplashMotionTokens.EASING
        ),
        label = "home_quick_enter"
    )
    val showSearch by animateFloatAsState(
        targetValue = if (!entranceActive || entranceStarted) 1f else 0f,
        animationSpec = tween(
            durationMillis = SplashMotionTokens.HOME_ITEM_ENTER_MS,
            delayMillis = SplashMotionTokens.HOME_STAGGER_MS * 2,
            easing = SplashMotionTokens.EASING
        ),
        label = "home_search_enter"
    )
    val showDocs by animateFloatAsState(
        targetValue = if (!entranceActive || entranceStarted) 1f else 0f,
        animationSpec = tween(
            durationMillis = SplashMotionTokens.HOME_ITEM_ENTER_MS,
            delayMillis = SplashMotionTokens.HOME_STAGGER_MS * 3,
            easing = SplashMotionTokens.EASING
        ),
        label = "home_docs_enter"
    )
    val showBottomNav by animateFloatAsState(
        targetValue = if (!entranceActive || entranceStarted) 1f else 0f,
        animationSpec = tween(
            durationMillis = SplashMotionTokens.HOME_ITEM_ENTER_MS,
            delayMillis = SplashMotionTokens.HOME_STAGGER_MS * 2,
            easing = SplashMotionTokens.EASING
        ),
        label = "home_nav_enter"
    )
    val itemSlidePx = with(density) { SplashMotionTokens.HOME_ITEM_SLIDE_DP.dp.toPx() }
    val navSlidePx = with(density) { SplashMotionTokens.BOTTOM_NAV_SLIDE_DP.dp.toPx() }
    val accent = LocalAccentPrimary.current
    val accentContent = LocalAccentContent.current
    val secondary = LocalAccentSecondary.current

    var pendingDeleteDoc by remember { mutableStateOf<ScanDocument?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(documents, query) {
        if (query.isBlank()) documents
        else documents.filter { it.title.contains(query, ignoreCase = true) }
    }
    val totalPages = remember(documents) { documents.sumOf { it.pageCount } }
    val glassBorder = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.92f)

    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF070E1B), Color(0xFF0D1829), Color(0xFF08121E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFEEF3FA), Color(0xFFF6F9FC), Color(0xFFEBF7F3)))
    }

    val allCatalog = listOf(
        ToolIconItem(PdfToolType.ID_CARD, R.string.tool_id_card, Icons.Rounded.Badge, Color(0xFF10B981)) { onTriggerPdfTool(PdfToolType.ID_CARD) },
        ToolIconItem(PdfToolType.OCR_EXTRACT, R.string.tool_ocr, Icons.Rounded.TextSnippet, Color(0xFF14B8A6)) { onTriggerPdfTool(PdfToolType.OCR_EXTRACT) },
        ToolIconItem(PdfToolType.SCAN_QR, R.string.tool_qr, Icons.Rounded.QrCodeScanner, Color(0xFF06B6D4)) { onTriggerPdfTool(PdfToolType.SCAN_QR) },
        ToolIconItem(PdfToolType.TIMESTAMP, R.string.tool_timestamp, Icons.Rounded.Schedule, Color(0xFF6366F1)) { onTriggerPdfTool(PdfToolType.TIMESTAMP) },
        ToolIconItem(PdfToolType.RESTORE_PHOTO, R.string.tool_restore_photo, Icons.Rounded.PhotoFilter, Color(0xFFF97316)) { onTriggerPdfTool(PdfToolType.RESTORE_PHOTO) },
        ToolIconItem(PdfToolType.EXPORT_WORD, R.string.tool_to_word, Icons.Rounded.Article, Color(0xFF2563EB)) { onTriggerPdfTool(PdfToolType.EXPORT_WORD) },
        ToolIconItem(PdfToolType.EXPORT_EXCEL, R.string.tool_to_excel, Icons.Rounded.TableChart, Color(0xFF16A34A)) { onTriggerPdfTool(PdfToolType.EXPORT_EXCEL) },
        ToolIconItem(PdfToolType.PDF_TO_IMAGES, R.string.tool_pdf_to_img, Icons.Rounded.Image, Color(0xFF10B981)) { onTriggerPdfTool(PdfToolType.PDF_TO_IMAGES) },
        ToolIconItem(PdfToolType.PDF_TO_LONG_IMAGE, R.string.tool_pdf_to_long, Icons.Rounded.ViewDay, Color(0xFF0EA5E9)) { onTriggerPdfTool(PdfToolType.PDF_TO_LONG_IMAGE) },
        ToolIconItem(PdfToolType.MERGE, R.string.tool_merge, Icons.Rounded.MergeType, Color(0xFF14B8A6)) { onTriggerPdfTool(PdfToolType.MERGE) },
        ToolIconItem(PdfToolType.SPLIT, R.string.tool_split, Icons.AutoMirrored.Rounded.CallSplit, Color(0xFF3B82F6)) { onTriggerPdfTool(PdfToolType.SPLIT) },
        ToolIconItem(PdfToolType.SIGN_PDF, R.string.tool_sign_pdf, Icons.Rounded.Draw, Color(0xFF10B981)) { onTriggerPdfTool(PdfToolType.SIGN_PDF) },
        ToolIconItem(PdfToolType.ADD_LOGO_WATERMARK, R.string.tool_logo_watermark, Icons.Rounded.Verified, Color(0xFF3B82F6)) { onTriggerPdfTool(PdfToolType.ADD_LOGO_WATERMARK) },
        ToolIconItem(PdfToolType.REMOVE_STAMP, R.string.tool_remove_stamp, Icons.Rounded.CleaningServices, Color(0xFF6366F1)) { onTriggerPdfTool(PdfToolType.REMOVE_STAMP) },
        ToolIconItem(PdfToolType.WATERMARK, R.string.tool_watermark, Icons.Rounded.BrandingWatermark, Color(0xFF8B5CF6)) { onTriggerPdfTool(PdfToolType.WATERMARK) },
        ToolIconItem(PdfToolType.COMPRESS, R.string.tool_compress, Icons.Rounded.Compress, Color(0xFFF59E0B)) { onTriggerPdfTool(PdfToolType.COMPRESS) },
        ToolIconItem(PdfToolType.LOCK_PDF, R.string.tool_lock_pdf, Icons.Rounded.Lock, Color(0xFF22C55E)) { onTriggerPdfTool(PdfToolType.LOCK_PDF) },
        ToolIconItem(PdfToolType.PRINT_PDF, R.string.tool_print_pdf, Icons.Rounded.Print, Color(0xFF06B6D4)) { onTriggerPdfTool(PdfToolType.PRINT_PDF) },
        ToolIconItem(PdfToolType.QR_GENERATE, R.string.tool_qr_generate, Icons.Rounded.QrCode2, Color(0xFF0EA5E9)) { onTriggerPdfTool(PdfToolType.QR_GENERATE) },
        ToolIconItem(PdfToolType.SPLIT_BOOK, R.string.tool_split_book, Icons.Rounded.MenuBook, Color(0xFFEC4899)) { onTriggerPdfTool(PdfToolType.SPLIT_BOOK) }
    )

    val quickFavorites = remember(settings.quickTools, allCatalog) {
        settings.quickTools.mapNotNull { t -> allCatalog.find { it.type == t } }
            .ifEmpty { allCatalog.take(5) }
    }

    val scanTools = allCatalog.filter {
        it.type in listOf(PdfToolType.ID_CARD, PdfToolType.OCR_EXTRACT, PdfToolType.SCAN_QR, PdfToolType.QR_GENERATE, PdfToolType.TIMESTAMP, PdfToolType.RESTORE_PHOTO)
    } + ToolIconItem(null, R.string.action_import_gallery, Icons.Rounded.PhotoLibrary, Color(0xFF0EA5E9), onImportPhotos)

    val convertTools = allCatalog.filter {
        it.type in listOf(PdfToolType.EXPORT_WORD, PdfToolType.EXPORT_EXCEL, PdfToolType.PDF_TO_IMAGES, PdfToolType.PDF_TO_LONG_IMAGE, PdfToolType.MERGE, PdfToolType.SPLIT, PdfToolType.SPLIT_BOOK)
    }

    val editTools = allCatalog.filter {
        it.type in listOf(PdfToolType.SIGN_PDF, PdfToolType.ADD_LOGO_WATERMARK, PdfToolType.REMOVE_STAMP, PdfToolType.WATERMARK, PdfToolType.COMPRESS, PdfToolType.LOCK_PDF, PdfToolType.PRINT_PDF)
    }

    Box(modifier = Modifier.fillMaxSize().background(bgBrush)) {
        // Ambient iOS Liquid Glass Aurora Orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val a = if (isDark) 0.24f else 0.26f
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = a), Color.Transparent), Offset(size.width * 0.14f, size.height * 0.10f), size.width * 0.62f), size.width * 0.62f, Offset(size.width * 0.14f, size.height * 0.10f))
            drawCircle(Brush.radialGradient(listOf(secondary.copy(alpha = a * 0.9f), Color.Transparent), Offset(size.width * 0.88f, size.height * 0.28f), size.width * 0.56f), size.width * 0.56f, Offset(size.width * 0.88f, size.height * 0.28f))
            drawCircle(Brush.radialGradient(listOf(VioletAura.copy(alpha = a * 0.65f), Color.Transparent), Offset(size.width * 0.25f, size.height * 0.76f), size.width * 0.56f), size.width * 0.56f, Offset(size.width * 0.25f, size.height * 0.76f))
            drawCircle(Brush.radialGradient(listOf(SapphireAura.copy(alpha = a * 0.65f), Color.Transparent), Offset(size.width * 0.86f, size.height * 0.88f), size.width * 0.52f), size.width * 0.52f, Offset(size.width * 0.86f, size.height * 0.88f))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onDragEnd = {
                            if (totalDrag < -90f && activeTab < 2) {
                                onSelectTab(activeTab + 1)
                            } else if (totalDrag > 90f && activeTab > 0) {
                                onSelectTab(activeTab - 1)
                            }
                            totalDrag = 0f
                        },
                        onDragCancel = { totalDrag = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            totalDrag += dragAmount
                        }
                    )
                }
        ) {
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val enterOffsetPx = with(density) { NavMotionTokens.PAGE_ENTER_SLIDE_DP.dp.roundToPx() }
                (fadeIn(
                    animationSpec = tween(
                        durationMillis = NavMotionTokens.PAGE_ENTER_MS,
                        delayMillis = NavMotionTokens.PAGE_ENTER_DELAY_MS,
                        easing = NavMotionTokens.EASING
                    )
                ) + slideInVertically(
                    animationSpec = tween(
                        durationMillis = NavMotionTokens.PAGE_ENTER_MS,
                        delayMillis = NavMotionTokens.PAGE_ENTER_DELAY_MS,
                        easing = NavMotionTokens.EASING
                    ),
                    initialOffsetY = { enterOffsetPx }
                )).togetherWith(
                    fadeOut(
                        animationSpec = tween(
                            durationMillis = NavMotionTokens.PAGE_EXIT_FADE_MS,
                            easing = NavMotionTokens.EASING
                        )
                    )
                ).using(SizeTransform(clip = false))
            },
            label = "main_tabs"
        ) { tab ->
            when (tab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Brand Card (Fixed EN contrast!)
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = ObsidianNavy,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = showHero
                                    translationY = (1f - showHero) * itemSlidePx
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(Brush.linearGradient(listOf(Color(0xFF0A111F), Color(0xFF0F1E33), accent.copy(alpha = 0.22f))))
                                    .padding(16.dp)
                            ) {
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        AnimatedAppLogo(
                                            style = settings.logoStyle,
                                            contentDescription = stringResource(R.string.app_name),
                                            modifier = Modifier
                                                .size(50.dp)
                                                .onGloballyPositioned { coords ->
                                                    onHeroLogoBoundsChanged?.invoke(coords.boundsInRoot())
                                                }
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                            Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.74f))
                                        }
                                        LanguageSwitchPill(
                                            label = stringResource(R.string.language_toggle),
                                            onClick = onToggleLanguage,
                                            onDarkSurface = true
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatBadge(stringResource(R.string.stats_docs, documents.size), accent)
                                        StatBadge(stringResource(R.string.stats_pages, totalPages), accent)
                                        Spacer(Modifier.weight(1f))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                            modifier = Modifier.clickable(onClick = onImportPhotos)
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(stringResource(R.string.import_btn), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Customizable Quick Access Row (Clean crisp glass pills)
                    item {
                        Column(
                            modifier = Modifier.graphicsLayer {
                                alpha = showQuick
                                translationY = (1f - showQuick) * itemSlidePx
                            }
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.quick_access_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = stringResource(R.string.customize_quick),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onSelectTab(2) }.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(quickFavorites, key = { it.titleRes }) { tool ->
                                QuickChipClean(tool, isDark)
                            }
                        }
                        }
                    }

                    // Search Bar
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = showSearch
                                    translationY = (1f - showSearch) * itemSlidePx
                                },
                            placeholder = { Text(stringResource(R.string.search_placeholder)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = liquidGlassFill(isDark),
                                unfocusedContainerColor = liquidGlassFill(isDark),
                                focusedBorderColor = accent,
                                unfocusedBorderColor = glassBorder
                            )
                        )
                    }

                    // Documents
                    if (filtered.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = liquidGlassFill(isDark),
                                border = BorderStroke(1.dp, glassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = showDocs
                                        translationY = (1f - showDocs) * itemSlidePx
                                    }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 34.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(64.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stringResource(R.string.empty_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(16.dp))
                                    Button(
                                        onClick = onStartCamera,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF042F2E))
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_scan_camera), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                stringResource(R.string.recent_documents),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .graphicsLayer {
                                        alpha = showDocs
                                        translationY = (1f - showDocs) * itemSlidePx
                                    }
                            )
                        }
                        items(filtered, key = { it.id }) { doc ->
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    alpha = showDocs
                                    translationY = (1f - showDocs) * itemSlidePx
                                }
                            ) {
                            DocumentGlassCard(
                                document = doc,
                                isDark = isDark,
                                accent = accent,
                                secondary = secondary,
                                borderColor = glassBorder,
                                onOpen = { onOpenDocument(doc) },
                                onShare = { onShareDocument(doc) },
                                onDelete = { pendingDeleteDoc = doc }
                            )
                            }
                        }
                    }
                }

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(stringResource(R.string.tools_section_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.tools_hub_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            LanguageSwitchPill(stringResource(R.string.language_toggle), onToggleLanguage)
                        }
                    }
                    item { ToolCategoryCard(stringResource(R.string.cat_scan), scanTools, isDark, accent, glassBorder) }
                    item { ToolCategoryCard(stringResource(R.string.cat_convert), convertTools, isDark, accent, glassBorder) }
                    item { ToolCategoryCard(stringResource(R.string.cat_edit), editTools, isDark, accent, glassBorder) }
                }

                else -> AboutSettingsTab(
                    settings = settings,
                    allCatalog = allCatalog.filter { it.type != null },
                    isDark = isDark,
                    accent = accent,
                    borderColor = glassBorder,
                    onUpdateSettings = onUpdateSettings,
                    onToggleLanguage = onToggleLanguage
                )
            }
        }

        }

        // Subtle bottom fade scrim so scrolled text fades cleanly behind the floating capsule
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(104.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            (if (isDark) Color(0xFF0A111F) else Color(0xFFF1F5F9)).copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Floating Microsoft Word-style expanding pill nav + Camera orb (centered cluster!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = showBottomNav
                    translationY = (1f - showBottomNav) * navSlidePx
                }
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            WordStyleBottomNav(
                activeTab = activeTab,
                accent = accentContent,
                isDark = isDark,
                onSelectTab = onSelectTab
            )

            // Preserved orange/accent Camera orb right beside the expanding pill
            Box(
                modifier = Modifier
                    .size(NavMotionTokens.CAPSULE_HEIGHT)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accent, secondary)))
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    .clickable(onClick = onStartCamera),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = stringResource(R.string.action_scan_camera),
                    tint = Color(0xFF042F2E),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        pendingDeleteDoc?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDeleteDoc = null },
                title = { Text(stringResource(R.string.delete_confirm_title)) },
                text = { Text(stringResource(R.string.delete_confirm_message, target.title)) },
                confirmButton = {
                    TextButton(onClick = {
                        pendingDeleteDoc = null
                        onDeleteDocument(target)
                    }) { Text(stringResource(R.string.action_delete), color = Color(0xFFDC2626)) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteDoc = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        if (isBusy) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(18.dp), color = ObsidianNavy, border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))) {
                    Row(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = accent, strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(stringResource(R.string.processing), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSettingsTab(
    settings: AppSettings,
    allCatalog: List<ToolIconItem>,
    isDark: Boolean,
    accent: Color,
    borderColor: Color,
    onUpdateSettings: (AppSettings) -> Unit,
    onToggleLanguage: () -> Unit
) {
    var expandGuide by remember { mutableStateOf(true) }
    var expandWhatsNew by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // App Identity Card
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AnimatedAppLogo(
                        style = settings.logoStyle,
                        contentDescription = null,
                        modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall, color = accent, fontWeight = FontWeight.SemiBold)
                        Text("SHA-256: 58:47:02:93:…:E6:41", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LanguageSwitchPill(stringResource(R.string.language_toggle), onToggleLanguage)
                }
            }
        }

        // Theme Mode & Accent Colors
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings(settings.copy(themeMode = mode)) },
                                label = { Text(stringResource(mode.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.22f))
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.settings_accent_color), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentPalette.entries.forEach { pal ->
                            val selected = settings.accentPalette == pal
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(pal.primaryColor, pal.secondaryColor)))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f), CircleShape)
                                    .clickable { onUpdateSettings(settings.copy(accentPalette = pal)) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF042F2E), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Logo Style Switcher (4 custom styles!)
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_logo_style), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LogoStyle.entries.chunked(4).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { style ->
                                    val sel = settings.logoStyle == style
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (sel) accent.copy(alpha = 0.16f) else Color.Transparent)
                                            .border(if (sel) 1.5.dp else 0.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(14.dp))
                                            .clickable { onUpdateSettings(settings.copy(logoStyle = style)) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                    ) {
                                        AnimatedAppLogo(style = style, contentDescription = null, animate = sel, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(style.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 2,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // PDF Viewer Style Picker (iOS / Drive / Word / Adobe / Minimal)
        item {
            GlassCard(isDark, accent, borderColor) {
                Text(stringResource(R.string.viewer_style_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.viewer_style_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfViewerStyle.entries.chunked(3).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { vStyle ->
                                val sel = settings.pdfViewerStyle == vStyle
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) accent.copy(alpha = 0.22f) else Color.Transparent,
                                    border = BorderStroke(1.dp, if (sel) accent else borderColor),
                                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                        onUpdateSettings(settings.copy(pdfViewerStyle = vStyle))
                                    }
                                ) {
                                    Text(stringResource(vStyle.labelRes), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Auto-Capture Timer Customizer
        item {
            GlassCard(isDark, accent, borderColor) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.auto_capture_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.auto_capture_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1000L to "1s", 1500L to "1.5s", 2000L to "2s", 3000L to "3s", 4000L to "4s").forEach { (ms, label) ->
                        val selected = settings.autoCaptureDelayMs == ms
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) accent else borderColor),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                onUpdateSettings(settings.copy(autoCaptureDelayMs = ms))
                            }
                        ) {
                            Text(label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // PDF Export Customization Defaults
        item {
            GlassCard(isDark, accent, borderColor) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.pdf_defaults_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.pdf_size_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfPageSize.entries.forEach { size ->
                        val selected = settings.pdfPageSize == size
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) accent else borderColor),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                onUpdateSettings(settings.copy(pdfPageSize = size))
                            }
                        ) {
                            Text(stringResource(size.labelRes), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.pdf_margin_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfMarginMode.entries.forEach { m ->
                        val selected = settings.pdfMarginMode == m
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) accent else borderColor),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                onUpdateSettings(settings.copy(pdfMarginMode = m))
                            }
                        ) {
                            Text(stringResource(m.labelRes), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.pdf_quality_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfQuality.entries.forEach { q ->
                        val selected = settings.pdfQuality == q
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) accent else borderColor),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                onUpdateSettings(settings.copy(pdfQuality = q))
                            }
                        ) {
                            Text(stringResource(q.labelRes), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.pdf_page_numbers), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = settings.pdfShowPageNumbers,
                        onCheckedChange = { onUpdateSettings(settings.copy(pdfShowPageNumbers = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color(0xFF042F2E))
                    )
                }
            }
        }

        // Quick Access Customizer
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.customize_quick), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.customize_quick_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    allCatalog.chunked(3).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { item ->
                                val t = item.type ?: return@forEach
                                val checked = settings.quickTools.contains(t)
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        val updated = if (checked && settings.quickTools.size > 1) {
                                            settings.quickTools - t
                                        } else if (!checked) {
                                            settings.quickTools + t
                                        } else settings.quickTools
                                        onUpdateSettings(settings.copy(quickTools = updated))
                                    },
                                    label = { Text(stringResource(item.titleRes), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.22f)),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // What's New Changelog
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expandWhatsNew = !expandWhatsNew },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.whats_new_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Icon(if (expandWhatsNew) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
                    }
                    AnimatedVisibility(visible = expandWhatsNew) {
                        Text(
                            text = stringResource(R.string.whats_new_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }

        // Full User Guide (HDSD)
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expandGuide = !expandGuide },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Icon(if (expandGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
                    }
                    AnimatedVisibility(visible = expandGuide) {
                        Text(
                            text = stringResource(R.string.guide_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class WordNavTab(
    val index: Int,
    val labelRes: Int,
    val kind: NavIconKind
)

/**
 * Thanh dieu huong duoi kieu Microsoft Word:
 * - Mot nen vien thuoc duy nhat truot & co gian muot theo vi tri/chieu rong muc dang chon
 * - Muc chon: icon dac + nhan ben phai icon (lo dan tu trai sang phai)
 * - Muc chua chon: chi co icon vien, khong nhan
 * - Nhan lien tuc: chuyen huong animation ngay tu vi tri hien tai (khong nhay ve dau)
 */
@Composable
private fun WordStyleBottomNav(
    activeTab: Int,
    accent: Color,
    isDark: Boolean,
    onSelectTab: (Int) -> Unit
) {
    val tabs = remember {
        listOf(
            WordNavTab(0, R.string.nav_files, NavIconKind.FILES),
            WordNavTab(1, R.string.nav_tools, NavIconKind.TOOLS),
            WordNavTab(2, R.string.nav_about, NavIconKind.SETTINGS)
        )
    }
    val itemBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val navTransition = updateTransition(targetState = activeTab, label = "word_nav_transition")
    val pillX = navTransition.animateFloat(
        transitionSpec = { tween(NavMotionTokens.PILL_MOVE_MS, easing = NavMotionTokens.EASING) },
        label = "pill_x"
    ) { tabIdx -> itemBounds[tabIdx]?.first ?: 0f }
    val pillWidth = navTransition.animateFloat(
        transitionSpec = { tween(NavMotionTokens.PILL_MOVE_MS, easing = NavMotionTokens.EASING) },
        label = "pill_width"
    ) { tabIdx -> itemBounds[tabIdx]?.second ?: 0f }

    val capsuleBg = if (isDark) Color(0xF5161F30) else Color(0xFFFFFFFF)
    val capsuleBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE5E7EB)
    val pillBg = accent.copy(alpha = if (isDark) 0.24f else 0.16f)
    val activeFg = if (isDark) Color.White else Color(0xFF0F172A)
    val inactiveFg = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = capsuleBg,
        border = BorderStroke(1.dp, capsuleBorder),
        shadowElevation = 8.dp,
        modifier = Modifier
            .wrapContentWidth()
            .height(NavMotionTokens.CAPSULE_HEIGHT)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Single shared sliding + resizing pill background (drawn via graphicsLayer)
            if (pillWidth.value > 0f) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = pillX.value
                        }
                        .width(with(LocalDensity.current) { pillWidth.value.toDp() })
                        .height(NavMotionTokens.ITEM_HEIGHT)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBg)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = activeTab == tab.index
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val showFilled = selected || pressed
                    val label = stringResource(tab.labelRes)

                    Box(
                        modifier = Modifier
                            .height(NavMotionTokens.ITEM_HEIGHT)
                            .onGloballyPositioned { coords ->
                                val x = coords.positionInParent().x
                                val w = coords.size.width.toFloat()
                                val prev = itemBounds[tab.index]
                                if (prev == null || prev.first != x || prev.second != w) {
                                    itemBounds[tab.index] = x to w
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (pressed && !selected) {
                                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = accent.copy(alpha = 0.22f)),
                                onClick = { onSelectTab(tab.index) }
                            )
                            .padding(horizontal = if (selected) 14.dp else 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            AnimatedNavIcon(
                                kind = tab.kind,
                                selected = selected,
                                pressed = pressed,
                                tint = if (selected) accent else if (pressed) activeFg else inactiveFg,
                                contentDescription = label,
                                modifier = Modifier.size(NavMotionTokens.ICON_SIZE)
                            )
                            AnimatedVisibility(
                                visible = selected,
                                enter = expandHorizontally(
                                    animationSpec = tween(NavMotionTokens.LABEL_REVEAL_MS, easing = NavMotionTokens.EASING),
                                    expandFrom = Alignment.Start
                                ) + fadeIn(
                                    animationSpec = tween(NavMotionTokens.LABEL_REVEAL_MS, easing = NavMotionTokens.EASING)
                                ),
                                exit = shrinkHorizontally(
                                    animationSpec = tween(NavMotionTokens.LABEL_REVEAL_MS - 40, easing = NavMotionTokens.EASING),
                                    shrinkTowards = Alignment.Start
                                ) + fadeOut(
                                    animationSpec = tween(NavMotionTokens.LABEL_REVEAL_MS - 80, easing = NavMotionTokens.EASING)
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        color = activeFg,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickChipClean(item: ToolIconItem, isDark: Boolean) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(liquidGlassFill(isDark))
            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.9f), RoundedCornerShape(18.dp))
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = item.action)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape).background(item.tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedToolIcon(item.type, item.icon, item.tint, pressed, Modifier.size(21.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(item.titleRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ToolCategoryCard(
    title: String,
    items: List<ToolIconItem>,
    isDark: Boolean,
    accent: Color,
    borderColor: Color
) {
    Surface(shape = RoundedCornerShape(22.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${items.size}", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            }
            items.chunked(4).forEachIndexed { rowIdx, rowItems ->
                if (rowIdx > 0) Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    rowItems.forEachIndexed { colIdx, item ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(interactionSource = interactionSource, indication = ripple(), onClick = item.action)
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Box(modifier = Modifier.size(50.dp).clip(CircleShape).background(item.tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                AnimatedToolIcon(
                                    type = item.type,
                                    icon = item.icon,
                                    tint = item.tint,
                                    pressed = pressed,
                                    modifier = Modifier.size(24.dp),
                                    appearDelayMs = (rowIdx * 4 + colIdx) * 60L
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(stringResource(item.titleRes), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(text: String, accent: Color) {
    Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.10f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))) {
        Text(text = text, color = accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun DocumentGlassCard(
    document: ScanDocument,
    isDark: Boolean,
    accent: Color,
    secondary: Color,
    borderColor: Color,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(document.createdAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(document.createdAtMillis))
    }
    val sizeLabel = remember(document.fileSizeBytes) {
        if (document.fileSizeBytes > 0) PdfToolkit.formatFileSize(document.fileSizeBytes) else ""
    }

    Surface(shape = RoundedCornerShape(18.dp), color = liquidGlassFill(isDark), border = BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), secondary.copy(alpha = 0.16f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(document.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val pagesLabel = if (document.pageCount == 1) stringResource(R.string.page_single) else stringResource(R.string.pages_count, document.pageCount)
                val meta = buildString {
                    append(pagesLabel)
                    if (sizeLabel.isNotBlank()) append(" · $sizeLabel")
                    append(" · $dateLabel")
                }
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (document.sha256.isNotBlank()) {
                    Text("${stringResource(R.string.sha256_label)}: ${document.sha256.take(16)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = accent, maxLines = 1)
                }
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share_pdf))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_document), tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun GlassCard(
    isDark: Boolean,
    accent: Color,
    borderColor: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = liquidGlassFill(isDark),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}
