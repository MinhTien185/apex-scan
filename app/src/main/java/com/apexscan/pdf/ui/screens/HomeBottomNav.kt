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
internal object NavMotionTokens {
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


internal data class WordNavTab(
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
internal fun WordStyleBottomNav(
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

