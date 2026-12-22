package com.apexscan.pdf.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import java.text.DateFormat
import java.util.Date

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
    var query by remember { mutableStateOf("") }
    val filtered = remember(documents, query) {
        if (query.isBlank()) documents
        else documents.filter { it.title.contains(query, ignoreCase = true) }
    }
    val totalPages = remember(documents) { documents.sumOf { it.pageCount } }
    val glassBorder = if (isDark) GlassBorderDark else GlassBorderLight

    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF070E1B), Color(0xFF0E1A2D), Color(0xFF091220))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFEEF4FB), Color(0xFFF6F9FC), Color(0xFFEDF7F4))
        )
    }

    Scaffold(containerColor = Color.Transparent) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Hero Liquid Glass Header with Custom Logo
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ObsidianNavy,
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.28f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF0B1221),
                                            Color(0xFF102034),
                                            Color(0xFF0D2B2B)
                                        )
                                    )
                                )
                                .padding(18.dp)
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
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                1.dp,
                                                EmeraldAccent.copy(alpha = 0.45f),
                                                RoundedCornerShape(14.dp)
                                            )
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

                                Spacer(Modifier.height(14.dp))

                                // Compact stat badges
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatBadge(stringResource(R.string.stats_docs, documents.size))
                                    StatBadge(stringResource(R.string.stats_pages, totalPages))
                                }

                                Spacer(Modifier.height(16.dp))

                                // Primary CTAs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onStartCamera,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldAccent,
                                            contentColor = Color(0xFF042F2E)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text(stringResource(R.string.action_scan_camera), fontWeight = FontWeight.Bold, maxLines = 1)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clickable(onClick = onImportPhotos)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = stringResource(R.string.action_import_gallery),
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Quick PDF Tools 2x2 Glass Grid
                item {
                    Text(
                        text = stringResource(R.string.tools_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolCard(
                                title = stringResource(R.string.tool_merge),
                                subtitle = stringResource(R.string.tool_merge_desc),
                                icon = Icons.Rounded.MergeType,
                                tint = EmeraldAccent,
                                borderColor = glassBorder,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerPdfTool(PdfToolType.MERGE) }
                            )
                            QuickToolCard(
                                title = stringResource(R.string.tool_split),
                                subtitle = stringResource(R.string.tool_split_desc),
                                icon = Icons.AutoMirrored.Rounded.CallSplit,
                                tint = CyanGlow,
                                borderColor = glassBorder,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerPdfTool(PdfToolType.SPLIT) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickToolCard(
                                title = stringResource(R.string.tool_compress),
                                subtitle = stringResource(R.string.tool_compress_desc),
                                icon = Icons.Rounded.Compress,
                                tint = Color(0xFFF59E0B),
                                borderColor = glassBorder,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerPdfTool(PdfToolType.COMPRESS) }
                            )
                            QuickToolCard(
                                title = stringResource(R.string.tool_watermark),
                                subtitle = stringResource(R.string.tool_watermark_desc),
                                icon = Icons.Rounded.BrandingWatermark,
                                tint = Color(0xFF8B5CF6),
                                borderColor = glassBorder,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerPdfTool(PdfToolType.WATERMARK) }
                            )
                        }
                    }
                }

                // 3. Search Bar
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

                // 4. Document List or Empty State
                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 34.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.empty_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = stringResource(R.string.recent_documents),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 4.dp)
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

            // Busy Loading Overlay
            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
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
                            CircularProgressIndicator(
                                color = EmeraldAccent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.processing),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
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
private fun QuickToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(EmeraldAccent.copy(alpha = 0.22f), CyanGlow.copy(alpha = 0.16f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = EmeraldAccent)
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val pagesLabel = if (document.pageCount == 1) {
                    stringResource(R.string.page_single)
                } else {
                    stringResource(R.string.pages_count, document.pageCount)
                }
                val meta = buildString {
                    append(pagesLabel)
                    if (sizeLabel.isNotBlank()) append(" · $sizeLabel")
                    append(" · $dateLabel")
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_document),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
