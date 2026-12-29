package com.apexscan.pdf.ui.screens.viewer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.ui.components.ApexIconId

private val WordText = Color(0xFF444444)
private val WordStage = Color(0xFFEDEDED)

/** Giống Microsoft 365: nền sáng, tên file giữa hàng trên, hàng công cụ bên dưới, nhãn "1 trên N". */
@Composable
fun WordViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    var full by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    var awake by remember { mutableStateOf(false) }
    val scrolling = rememberScrollingRecently(stage.list)

    SystemBarIcons(darkIcons = true)
    KeepScreenOn(awake)
    BackHandler(search.visible) { search.close() }
    BackHandler(full) { full = false }

    Column(Modifier.fillMaxSize().background(WordStage)) {
        if (search.visible) SearchBar(search, session, stage, Color.White, WordText)
        else if (!full) Surface(color = Color.White, shadowElevation = 2.dp) {
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Text(
                    "${session.document.title}.pdf", color = Color(0xFF777777), fontSize = 14.sp, maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BarIcon(Icons.Rounded.Close, stringResource(R.string.action_cancel), WordText, session.back)
                    BarIcon(Icons.Rounded.EditNote, stringResource(R.string.tool_sign_pdf), WordText, apexIcon = ApexIconId.SIGN) { session.tool(PdfToolType.SIGN_PDF) }
                    BarIcon(Icons.Rounded.SaveAlt, stringResource(R.string.viewer_download), WordText, apexIcon = ApexIconId.DOWNLOAD, onClick = session.download)
                    BarIcon(Icons.Rounded.Search, stringResource(R.string.viewer_search_hint), WordText, apexIcon = ApexIconId.SEARCH) { search.visible = true }
                    BarIcon(Icons.Rounded.OpenInFull, stringResource(R.string.viewer_fullscreen), WordText) { full = true }
                    BarIcon(Icons.Rounded.Share, stringResource(R.string.action_share), WordText, apexIcon = ApexIconId.SHARE, onClick = session.share)
                    Box {
                        BarIcon(Icons.Rounded.MoreHoriz, stringResource(R.string.viewer_more), WordText) { menu = true }
                        DropdownMenu(menu, { menu = false }, containerColor = Color.White) {
                            @Composable
                            fun item(icon: ImageVector, label: Int, close: Boolean = true, action: () -> Unit) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(icon, null) },
                                    text = { Text(stringResource(label)) },
                                    colors = MenuDefaults.itemColors(textColor = WordText, leadingIconColor = WordText),
                                    onClick = { if (close) menu = false; action() }
                                )
                            }
                            item(Icons.Rounded.ZoomIn, R.string.viewer_zoom_in, false) { stage.zoomTo(stage.scale + 0.5f) }
                            item(Icons.Rounded.ZoomOut, R.string.viewer_zoom_out, false) { stage.zoomTo(stage.scale - 0.5f) }
                            HorizontalDivider()
                            item(Icons.Rounded.Save, R.string.viewer_download) { session.download() }
                            item(Icons.Rounded.Description, R.string.tool_to_word) { session.tool(PdfToolType.EXPORT_WORD) }
                            item(Icons.Rounded.Print, R.string.tool_print) { session.tool(PdfToolType.PRINT_PDF) }
                            HorizontalDivider()
                            item(Icons.Rounded.StickyNote2, R.string.doc_note_title) { note = true }
                            item(if (awake) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, R.string.viewer_keep_screen_on) { awake = !awake }
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            PageStage(
                source = session.source, state = stage,
                look = PageLook(sideMargin = 2.dp, gap = 6.dp, border = Color(0xFFCCCCCC), elevation = 2.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                hits = search.hits, activeHit = search.active,
                onTap = { if (full) full = false }
            )
            androidx.compose.animation.AnimatedVisibility(scrolling, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) {
                Surface(shape = RoundedCornerShape(4.dp), color = Color(0xCC333333)) {
                    Text(stringResource(R.string.viewer_page_of, stage.currentPage + 1, session.source.pageCount), color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
    if (note) NoteDialog(session) { note = false }
}
