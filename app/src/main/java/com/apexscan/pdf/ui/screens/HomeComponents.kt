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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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


internal data class ToolIconItem(
    val type: PdfToolType?,
    val titleRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val action: () -> Unit
)


@Composable
internal fun QuickChipClean(item: ToolIconItem, isDark: Boolean) {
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
internal fun ToolCategoryCard(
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
internal fun StatBadge(text: String, accent: Color) {
    Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.10f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))) {
        Text(text = text, color = accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
internal fun DocumentGlassCard(
    document: ScanDocument,
    isDark: Boolean,
    accent: Color,
    secondary: Color,
    borderColor: Color,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    multiSelectActive: Boolean = false,
    isSelected: Boolean = false,
    compactGrid: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(document.createdAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(document.createdAtMillis))
    }
    val sizeLabel = remember(document.fileSizeBytes) {
        if (document.fileSizeBytes > 0) PdfToolkit.formatFileSize(document.fileSizeBytes) else ""
    }
    val pagesLabel = if (document.pageCount == 1) stringResource(R.string.page_single) else stringResource(R.string.pages_count, document.pageCount)
    val effectiveBorder = if (isSelected) accent else borderColor
    val borderWidth = if (isSelected) 2.dp else 1.dp

    if (compactGrid) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = liquidGlassFill(isDark),
            border = BorderStroke(borderWidth, effectiveBorder),
            modifier = modifier.fillMaxWidth().clickable(onClick = onOpen)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), secondary.copy(alpha = 0.16f)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                    if (multiSelectActive) {
                        Icon(
                            if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    } else if (onToggleFavorite != null && !document.isTrashed) {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                            Icon(
                                if (document.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = stringResource(R.string.dm_favorite_action),
                                tint = if (document.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(document.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    buildString {
                        append(pagesLabel)
                        if (sizeLabel.isNotBlank()) append(" · $sizeLabel")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (document.folder.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.14f)) {
                        Text(
                            document.folder,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = liquidGlassFill(isDark),
        border = BorderStroke(borderWidth, effectiveBorder),
        modifier = modifier.fillMaxWidth().clickable(onClick = onOpen)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (multiSelectActive) {
                Icon(
                    if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), secondary.copy(alpha = 0.16f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(document.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = buildString {
                    append(pagesLabel)
                    if (sizeLabel.isNotBlank()) append(" · $sizeLabel")
                    append(" · $dateLabel")
                }
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (document.folder.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.14f)) {
                            Text(
                                document.folder,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (document.sha256.isNotBlank()) {
                        Text("${stringResource(R.string.sha256_label)}: ${document.sha256.take(12)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (!multiSelectActive) {
                if (document.isTrashed && onRestore != null) {
                    IconButton(onClick = onRestore) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = stringResource(R.string.dm_restore), tint = accent)
                    }
                } else {
                    if (onToggleFavorite != null) {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                            Icon(
                                if (document.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = stringResource(R.string.dm_favorite_action),
                                tint = if (document.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share_pdf), modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_document), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
internal fun GlassCard(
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
