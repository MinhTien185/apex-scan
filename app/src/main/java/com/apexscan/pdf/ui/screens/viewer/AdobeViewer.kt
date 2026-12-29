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

private val AdobeBar = Color(0xFF1D1D1D)
private val AdobeText = Color(0xFFE6E6E6)
private val AdobeBlue = Color(0xFF2680EB)

/** Giống Adobe Acrobat: công tắc đọc to, trang sát mép, tay kéo đen, thanh công cụ và lưới "Công cụ". */
@Composable
fun AdobeViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    var chrome by remember { mutableStateOf(true) }
    var menu by remember { mutableStateOf(false) }
    var tools by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    var extract by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    val scrolling = rememberScrollingRecently(stage.list)

    SystemBarIcons(darkIcons = false)
    KeepScreenOn(speaking)
    BackHandler(search.visible) { search.close() }
    ReadAloud(session, stage, speaking) { speaking = false }

    Column(Modifier.fillMaxSize().background(Color(0xFF111111))) {
        if (search.visible) SearchBar(search, session, stage, AdobeBar, AdobeText)
        else if (chrome) Surface(color = AdobeBar) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, "", AdobeText, session.back)
                Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF555555)))
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = speaking,
                    onCheckedChange = { speaking = it },
                    thumbContent = { Icon(if (speaking) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, stringResource(R.string.viewer_read_aloud), Modifier.size(16.dp)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = AdobeBlue, uncheckedTrackColor = Color(0xFF3A3A3A), uncheckedThumbColor = Color.White, uncheckedIconColor = Color.Black)
                )
                Spacer(Modifier.weight(1f))
                BarIcon(Icons.Rounded.Search, stringResource(R.string.viewer_search_hint), AdobeText, apexIcon = ApexIconId.SEARCH) { speaking = false; search.visible = true }
                BarIcon(Icons.Rounded.Share, stringResource(R.string.action_share), AdobeText, apexIcon = ApexIconId.SHARE, onClick = session.share)
                Box {
                    BarIcon(Icons.Rounded.MoreVert, stringResource(R.string.viewer_more), AdobeText) { menu = true }
                    DropdownMenu(menu, { menu = false }, containerColor = Color(0xFF2C2C2C)) {
                        listOf<Pair<Int, () -> Unit>>(
                            R.string.viewer_download to session.download,
                            R.string.viewer_open_external to session.openExternal,
                            R.string.tool_print to { session.tool(PdfToolType.PRINT_PDF) }
                        ).forEach { (label, action) ->
                            DropdownMenuItem(text = { Text(stringResource(label)) }, colors = MenuDefaults.itemColors(textColor = AdobeText), onClick = { menu = false; action() })
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            PageStage(
                source = session.source, state = stage,
                look = PageLook(gap = 2.dp),
                contentPadding = PaddingValues(),
                hits = search.hits, activeHit = search.active,
                onTap = { chrome = !chrome }
            )
            ScrollHandle(stage, session.source.pageCount, scrolling, 36.dp, Modifier.align(Alignment.TopEnd).padding(vertical = 16.dp)) {
                Surface(shape = RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50), color = Color(0xF21D1D1D)) {
                    Box(Modifier.width(48.dp).height(36.dp), contentAlignment = Alignment.Center) {
                        Text("${stage.currentPage + 1}", color = AdobeText, fontSize = 14.sp)
                    }
                }
            }
        }
        if (chrome) Surface(color = AdobeBar) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding(), verticalAlignment = Alignment.Top) {
                BottomItem(Icons.Rounded.Edit, stringResource(R.string.viewer_edit_pdf), AdobeText, Modifier.weight(1f), apexIcon = ApexIconId.EDIT) { session.tool(PdfToolType.ADD_LOGO_WATERMARK) }
                BottomItem(Icons.Rounded.ChatBubbleOutline, stringResource(R.string.viewer_comment), AdobeText, Modifier.weight(1f)) { note = true }
                BottomItem(Icons.Rounded.TextFields, stringResource(R.string.viewer_extract_text), AdobeText, Modifier.weight(1f), apexIcon = ApexIconId.OCR) { extract = true }
                BottomItem(Icons.Rounded.Draw, stringResource(R.string.viewer_fill_sign), AdobeText, Modifier.weight(1f), apexIcon = ApexIconId.SIGN) { session.tool(PdfToolType.SIGN_PDF) }
                BottomItem(Icons.Rounded.GridView, stringResource(R.string.viewer_tools), AdobeText, Modifier.weight(1f), apexIcon = ApexIconId.GRID) { tools = true }
            }
        }
    }

    if (tools) {
        val export = ViewerTool(Icons.Rounded.Description, R.string.tool_to_word, Color(0xFF33AB84)) { session.tool(PdfToolType.EXPORT_WORD) }
        val excel = ViewerTool(Icons.Rounded.TableChart, R.string.tool_to_excel, Color(0xFF33AB84)) { session.tool(PdfToolType.EXPORT_EXCEL) }
        val images = ViewerTool(Icons.Rounded.Image, R.string.tool_pdf_to_img, Color(0xFF29B5B5)) { session.tool(PdfToolType.PDF_TO_IMAGES) }
        val compress = ViewerTool(Icons.Rounded.Compress, R.string.tool_compress, Color(0xFF29B5B5)) { session.tool(PdfToolType.COMPRESS) }
        val lock = ViewerTool(Icons.Rounded.Lock, R.string.tool_lock_pdf, Color(0xFF8A7CF0)) { session.tool(PdfToolType.LOCK_PDF) }
        val split = ViewerTool(Icons.AutoMirrored.Rounded.CallSplit, R.string.tool_split, Color(0xFF8CC43C)) { session.tool(PdfToolType.SPLIT) }
        val stamp = ViewerTool(Icons.Rounded.CleaningServices, R.string.tool_stamp_short, Color(0xFF4A8EF0)) { session.tool(PdfToolType.REMOVE_STAMP) }
        val sign = ViewerTool(Icons.Rounded.Draw, R.string.tool_sign_pdf, Color(0xFFE59A35)) { session.tool(PdfToolType.SIGN_PDF) }
        val aloud = ViewerTool(Icons.AutoMirrored.Rounded.VolumeUp, R.string.viewer_read_aloud, AdobeBlue) { speaking = true }
        ToolGridSheet(
            tabs = listOf(
                R.string.viewer_tab_all to listOf(export, excel, images, compress, lock, split, stamp, sign, aloud),
                R.string.viewer_section_edit to listOf(sign, stamp, split, lock),
                R.string.viewer_section_convert to listOf(export, excel, images, compress)
            ),
            background = Color(0xFF222222), content = AdobeText, tiled = true
        ) { tools = false }
    }
    if (note) NoteDialog(session) { note = false }
    if (extract) ExtractTextDialog(session) { extract = false }
}
