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
import com.apexscan.pdf.data.DocumentFilterMode
import com.apexscan.pdf.data.DocumentQueryEngine
import com.apexscan.pdf.data.DocumentSortOption
import com.apexscan.pdf.data.ThemeMode
import com.apexscan.pdf.pdf.PdfToolkit
import com.apexscan.pdf.ui.components.AnimatedAppLogo
import com.apexscan.pdf.ui.components.AnimatedNavIcon
import com.apexscan.pdf.ui.components.AnimatedToolIcon
import com.apexscan.pdf.ui.components.ApexIconId
import com.apexscan.pdf.ui.components.ApexIcon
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


@Composable
fun HomeScreen(
    documents: List<ScanDocument>,
    settings: AppSettings,
    isBusy: Boolean,
    activeTaskIcon: ApexIconId? = null,
    activeTaskLabel: String = "",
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
    onToggleLanguage: () -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onToggleFavoriteBatch: (Set<String>) -> Unit = {},
    onMoveToFolder: (Set<String>, String) -> Unit = { _, _ -> },
    onMoveToTrash: (Set<String>) -> Unit = {},
    onRestoreFromTrash: (Set<String>) -> Unit = {},
    onPermanentDelete: (Set<String>) -> Unit = {}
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
    var filterMode by remember { mutableStateOf(DocumentFilterMode.ALL) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(DocumentSortOption.NEWEST) }
    var isGridView by remember { mutableStateOf(false) }
    var multiSelectActive by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoveFolderDialog by remember { mutableStateOf(false) }

    val availableFolders = remember(documents) { DocumentQueryEngine.availableFolders(documents) }
    val trashCount = remember(documents) { documents.count { it.isTrashed } }
    val favoriteCount = remember(documents) { documents.count { !it.isTrashed && it.isFavorite } }
    val filtered = remember(documents, query, filterMode, selectedFolder, sortOption) {
        DocumentQueryEngine.filterAndSort(documents, query, filterMode, selectedFolder, sortOption)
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
        ToolIconItem(PdfToolType.SPLIT_BOOK, R.string.tool_split_book, Icons.Rounded.MenuBook, Color(0xFFEC4899)) { onTriggerPdfTool(PdfToolType.SPLIT_BOOK) },
        ToolIconItem(PdfToolType.ORGANIZE_PAGES, R.string.tool_organize_pages, Icons.Rounded.ViewDay, Color(0xFF6366F1)) { onTriggerPdfTool(PdfToolType.ORGANIZE_PAGES) }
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
        it.type in listOf(PdfToolType.ORGANIZE_PAGES, PdfToolType.SIGN_PDF, PdfToolType.ADD_LOGO_WATERMARK, PdfToolType.REMOVE_STAMP, PdfToolType.WATERMARK, PdfToolType.COMPRESS, PdfToolType.LOCK_PDF, PdfToolType.PRINT_PDF)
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

                    // Document Manager Controls (Filter / Folders / Sort / Grid-List / Multi-Select)
                    item {
                        DocumentManagerControls(
                            filterMode = filterMode,
                            onFilterModeChange = {
                                filterMode = it
                                selectedIds = emptySet()
                            },
                            selectedFolder = selectedFolder,
                            onSelectFolder = {
                                selectedFolder = it
                                selectedIds = emptySet()
                            },
                            folders = availableFolders,
                            sortOption = sortOption,
                            onSortChange = { sortOption = it },
                            isGridView = isGridView,
                            onToggleGridView = { isGridView = !isGridView },
                            multiSelectActive = multiSelectActive,
                            onToggleMultiSelect = {
                                multiSelectActive = !multiSelectActive
                                if (!multiSelectActive) selectedIds = emptySet()
                            },
                            trashCount = trashCount,
                            favoriteCount = favoriteCount,
                            isDark = isDark,
                            accent = accent,
                            borderColor = glassBorder
                        )
                    }

                    if (multiSelectActive && selectedIds.isNotEmpty()) {
                        item {
                            BatchActionBar(
                                selectedCount = selectedIds.size,
                                inTrash = filterMode == DocumentFilterMode.TRASH,
                                accent = accent,
                                isDark = isDark,
                                borderColor = glassBorder,
                                onClear = {
                                    selectedIds = emptySet()
                                    multiSelectActive = false
                                },
                                onFavorite = {
                                    onToggleFavoriteBatch(selectedIds)
                                    selectedIds = emptySet()
                                    multiSelectActive = false
                                },
                                onMoveFolder = { showMoveFolderDialog = true },
                                onTrashOrRestore = {
                                    if (filterMode == DocumentFilterMode.TRASH) {
                                        onRestoreFromTrash(selectedIds)
                                    } else {
                                        onMoveToTrash(selectedIds)
                                    }
                                    selectedIds = emptySet()
                                    multiSelectActive = false
                                },
                                onPermanentDelete = {
                                    onPermanentDelete(selectedIds)
                                    selectedIds = emptySet()
                                    multiSelectActive = false
                                }
                            )
                        }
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
                        if (isGridView) {
                            val rows = filtered.chunked(2)
                            items(rows.size, key = { "grid_${rows[it].first().id}" }) { rowIndex ->
                                val rowDocs = rows[rowIndex]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            alpha = showDocs
                                            translationY = (1f - showDocs) * itemSlidePx
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowDocs.forEach { doc ->
                                        val isSel = doc.id in selectedIds
                                        DocumentGlassCard(
                                            document = doc,
                                            isDark = isDark,
                                            accent = accent,
                                            secondary = secondary,
                                            borderColor = glassBorder,
                                            compactGrid = true,
                                            multiSelectActive = multiSelectActive,
                                            isSelected = isSel,
                                            modifier = Modifier.weight(1f),
                                            onOpen = {
                                                if (multiSelectActive) {
                                                    selectedIds = if (isSel) selectedIds - doc.id else selectedIds + doc.id
                                                } else if (!doc.isTrashed) {
                                                    onOpenDocument(doc)
                                                }
                                            },
                                            onShare = { onShareDocument(doc) },
                                            onDelete = {
                                                if (doc.isTrashed) pendingDeleteDoc = doc else onMoveToTrash(setOf(doc.id))
                                            },
                                            onToggleFavorite = { onToggleFavorite(doc.id) },
                                            onRestore = { onRestoreFromTrash(setOf(doc.id)) }
                                        )
                                    }
                                    if (rowDocs.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { doc ->
                                val isSel = doc.id in selectedIds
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
                                        multiSelectActive = multiSelectActive,
                                        isSelected = isSel,
                                        onOpen = {
                                            if (multiSelectActive) {
                                                selectedIds = if (isSel) selectedIds - doc.id else selectedIds + doc.id
                                            } else if (!doc.isTrashed) {
                                                onOpenDocument(doc)
                                            }
                                        },
                                        onShare = { onShareDocument(doc) },
                                        onDelete = {
                                            if (doc.isTrashed) pendingDeleteDoc = doc else onMoveToTrash(setOf(doc.id))
                                        },
                                        onToggleFavorite = { onToggleFavorite(doc.id) },
                                        onRestore = { onRestoreFromTrash(setOf(doc.id)) }
                                    )
                                }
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

        if (showMoveFolderDialog) {
            MoveToFolderDialog(
                existingFolders = availableFolders,
                onDismiss = { showMoveFolderDialog = false },
                onConfirm = { targetFolder ->
                    onMoveToFolder(selectedIds, targetFolder)
                    showMoveFolderDialog = false
                    selectedIds = emptySet()
                    multiSelectActive = false
                }
            )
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
                Surface(shape = RoundedCornerShape(22.dp), color = ObsidianNavy, border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ApexIcon(
                            id = activeTaskIcon ?: ApexIconId.VIEW_PDF,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tile = true,
                            tint = Color.White,
                            animate = true
                        )
                        Text(
                            text = activeTaskLabel.ifBlank { stringResource(R.string.processing) },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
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

