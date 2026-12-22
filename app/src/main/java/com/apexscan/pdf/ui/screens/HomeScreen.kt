package com.apexscan.pdf.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.pdf.PdfToolkit
import com.apexscan.pdf.ui.components.LanguageSwitchPill
import com.apexscan.pdf.ui.theme.CyanGlow
import com.apexscan.pdf.ui.theme.EmeraldAccent
import com.apexscan.pdf.ui.theme.GlassBorderDark
import com.apexscan.pdf.ui.theme.GlassBorderLight
import com.apexscan.pdf.ui.theme.ObsidianNavy
import com.apexscan.pdf.ui.theme.SapphireAura
import com.apexscan.pdf.ui.theme.VioletAura
import com.apexscan.pdf.ui.theme.liquidGlassFill
import com.apexscan.pdf.ui.theme.liquidRimBrush
import java.text.DateFormat
import java.util.Date

private data class ToolIconItem(
    val titleRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val bgTint: Color,
    val action: () -> Unit
)

@Composable
fun HomeScreen(
    documents: List<ScanDocument>,
    isBusy: Boolean,
    onStartCamera: () -> Unit,
    onImportPhotos: () -> Unit,
    onTriggerPdfTool: (PdfToolType) -> Unit,
    onOpenDocument: (ScanDocument) -> Unit,
    onShareDocument: (ScanDocument) -> Unit,
    onDeleteDocument: (ScanDocument) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Home/Files, 1 = All Tools
    var query by remember { mutableStateOf("") }

    val filtered = remember(documents, query) {
        if (query.isBlank()) documents
        else documents.filter { it.title.contains(query, ignoreCase = true) }
    }
    val totalPages = remember(documents) { documents.sumOf { it.pageCount } }
    val glassBorder = if (isDark) GlassBorderDark else GlassBorderLight

    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF070E1B), Color(0xFF0D1829), Color(0xFF08121E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFEEF3FA), Color(0xFFF6F9FC), Color(0xFFEBF7F3)))
    }

    val quickFavorites = listOf(
        ToolIconItem(R.string.tool_ocr, Icons.Rounded.TextSnippet, Color(0xFF14B8A6), Color(0xFF14B8A6).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.OCR_EXTRACT) },
        ToolIconItem(R.string.tool_merge, Icons.Rounded.MergeType, Color(0xFF10B981), Color(0xFF10B981).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.MERGE) },
        ToolIconItem(R.string.tool_sign_pdf, Icons.Rounded.Draw, Color(0xFF3B82F6), Color(0xFF3B82F6).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.SIGN_PDF) },
        ToolIconItem(R.string.tool_compress, Icons.Rounded.Compress, Color(0xFFF59E0B), Color(0xFFF59E0B).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.COMPRESS) },
        ToolIconItem(R.string.tool_lock_pdf, Icons.Rounded.Lock, Color(0xFF22C55E), Color(0xFF22C55E).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.LOCK_PDF) },
        ToolIconItem(R.string.tool_qr, Icons.Rounded.QrCodeScanner, Color(0xFF06B6D4), Color(0xFF06B6D4).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.SCAN_QR) }
    )

    val scanTools = listOf(
        ToolIconItem(R.string.tool_id_card, Icons.Rounded.Badge, Color(0xFF10B981), Color(0xFF10B981).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.ID_CARD) },
        ToolIconItem(R.string.tool_ocr, Icons.Rounded.TextSnippet, Color(0xFF14B8A6), Color(0xFF14B8A6).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.OCR_EXTRACT) },
        ToolIconItem(R.string.tool_qr, Icons.Rounded.QrCodeScanner, Color(0xFF06B6D4), Color(0xFF06B6D4).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.SCAN_QR) },
        ToolIconItem(R.string.tool_timestamp, Icons.Rounded.Schedule, Color(0xFF6366F1), Color(0xFF6366F1).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.TIMESTAMP) },
        ToolIconItem(R.string.tool_restore_photo, Icons.Rounded.PhotoFilter, Color(0xFFF97316), Color(0xFFF97316).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.RESTORE_PHOTO) },
        ToolIconItem(R.string.action_import_gallery, Icons.Rounded.PhotoLibrary, Color(0xFF0EA5E9), Color(0xFF0EA5E9).copy(alpha = 0.16f), onImportPhotos)
    )

    val convertTools = listOf(
        ToolIconItem(R.string.tool_to_word, Icons.Rounded.Article, Color(0xFF2563EB), Color(0xFF2563EB).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.EXPORT_WORD) },
        ToolIconItem(R.string.tool_to_excel, Icons.Rounded.TableChart, Color(0xFF16A34A), Color(0xFF16A34A).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.EXPORT_EXCEL) },
        ToolIconItem(R.string.tool_pdf_to_img, Icons.Rounded.Image, Color(0xFF10B981), Color(0xFF10B981).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.PDF_TO_IMAGES) },
        ToolIconItem(R.string.tool_pdf_to_long, Icons.Rounded.ViewDay, Color(0xFF0EA5E9), Color(0xFF0EA5E9).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.PDF_TO_LONG_IMAGE) },
        ToolIconItem(R.string.tool_merge, Icons.Rounded.MergeType, Color(0xFF14B8A6), Color(0xFF14B8A6).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.MERGE) },
        ToolIconItem(R.string.tool_split, Icons.AutoMirrored.Rounded.CallSplit, Color(0xFF3B82F6), Color(0xFF3B82F6).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.SPLIT) }
    )

    val editTools = listOf(
        ToolIconItem(R.string.tool_sign_pdf, Icons.Rounded.Draw, Color(0xFF10B981), Color(0xFF10B981).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.SIGN_PDF) },
        ToolIconItem(R.string.tool_logo_watermark, Icons.Rounded.Verified, Color(0xFF3B82F6), Color(0xFF3B82F6).copy(alpha = 0.18f)) { onTriggerPdfTool(PdfToolType.ADD_LOGO_WATERMARK) },
        ToolIconItem(R.string.tool_remove_stamp, Icons.Rounded.CleaningServices, Color(0xFF6366F1), Color(0xFF6366F1).copy(alpha = 0.18f)) { onTriggerPdfTool(PdfToolType.REMOVE_STAMP) },
        ToolIconItem(R.string.tool_watermark, Icons.Rounded.BrandingWatermark, Color(0xFF8B5CF6), Color(0xFF8B5CF6).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.WATERMARK) },
        ToolIconItem(R.string.tool_compress, Icons.Rounded.Compress, Color(0xFFF59E0B), Color(0xFFF59E0B).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.COMPRESS) },
        ToolIconItem(R.string.tool_lock_pdf, Icons.Rounded.Lock, Color(0xFF22C55E), Color(0xFF22C55E).copy(alpha = 0.18f)) { onTriggerPdfTool(PdfToolType.LOCK_PDF) },
        ToolIconItem(R.string.tool_print_pdf, Icons.Rounded.Print, Color(0xFF06B6D4), Color(0xFF06B6D4).copy(alpha = 0.16f)) { onTriggerPdfTool(PdfToolType.PRINT_PDF) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        // iOS 27 Liquid Glass Ambient Aurora Orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val orbAlpha = if (isDark) 0.24f else 0.28f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EmeraldAccent.copy(alpha = orbAlpha), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.14f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanGlow.copy(alpha = orbAlpha * 0.9f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.28f),
                    radius = size.width * 0.56f
                ),
                radius = size.width * 0.56f,
                center = Offset(size.width * 0.88f, size.height * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(VioletAura.copy(alpha = orbAlpha * 0.72f), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.76f),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.25f, size.height * 0.76f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SapphireAura.copy(alpha = orbAlpha * 0.75f), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.88f),
                    radius = size.width * 0.52f
                ),
                radius = size.width * 0.52f,
                center = Offset(size.width * 0.86f, size.height * 0.88f)
            )
        }
        Crossfade(targetState = activeTab, label = "home_tabs") { tab ->
            if (tab == 0) {
                // TAB 0: Clean, airy Files & Quick Actions
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Compact Brand Hero Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = ObsidianNavy,
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.25f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0A111F), Color(0xFF0F1E33), Color(0xFF0C2A29))
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.apexscan_logo),
                                            contentDescription = stringResource(R.string.app_name),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .border(1.dp, EmeraldAccent.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.home_subtitle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                        LanguageSwitchPill(
                                            label = stringResource(R.string.language_toggle),
                                            onClick = onToggleLanguage
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatBadge(stringResource(R.string.stats_docs, documents.size))
                                        StatBadge(stringResource(R.string.stats_pages, totalPages))
                                        Spacer(Modifier.weight(1f))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                            modifier = Modifier.clickable(onClick = onImportPhotos)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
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

                    // Horizontal Quick Favorites Strip
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.quick_access_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.see_all_tools),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeTab = 1 }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(quickFavorites) { tool ->
                                QuickChipCard(tool, glassBorder)
                            }
                        }
                    }

                    // Search Bar
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.search_placeholder)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = EmeraldAccent,
                                unfocusedBorderColor = glassBorder
                            )
                        )
                    }

                    // Recent Documents List
                    if (filtered.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, glassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(32.dp))
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stringResource(R.string.empty_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(16.dp))
                                    Button(
                                        onClick = onStartCamera,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF042F2E))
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
                                text = stringResource(R.string.recent_documents),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }
                        items(filtered, key = { it.id }) { doc ->
                            DocumentGlassCard(
                                document = doc,
                                borderColor = glassBorder,
                                onOpen = { onOpenDocument(doc) },
                                onShare = { onShareDocument(doc) },
                                onDelete = { onDeleteDocument(doc) }
                            )
                        }
                    }
                }
            } else {
                // TAB 1: Dedicated Organized All Tools Hub
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.tools_section_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.tools_hub_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LanguageSwitchPill(
                                label = stringResource(R.string.language_toggle),
                                onClick = onToggleLanguage
                            )
                        }
                    }
                    item { ToolCategoryCard(stringResource(R.string.cat_scan), scanTools, glassBorder) }
                    item { ToolCategoryCard(stringResource(R.string.cat_convert), convertTools, glassBorder) }
                    item { ToolCategoryCard(stringResource(R.string.cat_edit), editTools, glassBorder) }
                }
            }
        }

        // Floating Liquid Glass Bottom Navigation Capsule + Center Scan Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 28.dp, vertical = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = liquidGlassFill(isDark),
                border = BorderStroke(1.2.dp, liquidRimBrush(isDark)),
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth().height(66.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    NavTabItem(
                        selected = activeTab == 0,
                        icon = Icons.Rounded.FolderOpen,
                        label = stringResource(R.string.nav_files),
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 0 }
                    )

                    // Iconic Center Camera Shutter FAB
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(EmeraldAccent, CyanGlow)))
                            .clickable(onClick = onStartCamera),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.action_scan_camera),
                            tint = Color(0xFF042F2E),
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    NavTabItem(
                        selected = activeTab == 1,
                        icon = Icons.Rounded.Apps,
                        label = stringResource(R.string.nav_tools),
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 1 }
                    )
                }
            }
        }

        // Busy Loading Overlay
        if (isBusy) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianNavy,
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = EmeraldAccent, strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(stringResource(R.string.processing), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) EmeraldAccent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickChipCard(item: ToolIconItem, borderColor: Color) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier.width(86.dp).clickable(onClick = item.action)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(item.bgTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(20.dp))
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
}

@Composable
private fun ToolCategoryCard(
    title: String,
    items: List<ToolIconItem>,
    borderColor: Color
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "${items.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            items.chunked(4).forEachIndexed { rowIdx, rowItems ->
                if (rowIdx > 0) Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    rowItems.forEach { item ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = item.action)
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(50.dp).clip(CircleShape).background(item.bgTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(item.titleRes),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Text(
            text = text,
            color = EmeraldAccent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DocumentGlassCard(
    document: ScanDocument,
    borderColor: Color,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(document.createdAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(document.createdAtMillis))
    }
    val sizeLabel = remember(document.fileSizeBytes) {
        if (document.fileSizeBytes > 0) PdfToolkit.formatFileSize(document.fileSizeBytes) else ""
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(EmeraldAccent.copy(alpha = 0.22f), CyanGlow.copy(alpha = 0.16f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = EmeraldAccent)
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
                    Text(
                        text = "${stringResource(R.string.sha256_label)}: ${document.sha256.take(16)}…",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = EmeraldAccent,
                        maxLines = 1
                    )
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
