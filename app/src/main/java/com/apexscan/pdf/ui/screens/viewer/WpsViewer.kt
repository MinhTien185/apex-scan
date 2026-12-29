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
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.launch
private val WpsText = Color(0xFF222222)
private val WpsStage = Color(0xFFF5F5F5)
private val WpsRed = Color(0xFFE8453C)

/** Giống WPS Office: công tắc "PDF | Chế độ đọc", nhãn trang góc trái, thanh dưới và bảng "Thêm". */
@Composable
fun WpsViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    var reading by remember { mutableStateOf(false) }
    var pages by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var convert by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    val scrolling = rememberScrollingRecently(stage.list)

    SystemBarIcons(darkIcons = true)
    BackHandler(search.visible) { search.close() }

    Column(Modifier.fillMaxSize().background(WpsStage)) {
        if (search.visible) SearchBar(search, session, stage, Color.White, WpsText)
        else Surface(color = Color.White) {
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, "", WpsText, session.back)
                    Spacer(Modifier.weight(1f))
                    BarIcon(Icons.Rounded.Search, stringResource(R.string.viewer_search_hint), WpsText, apexIcon = ApexIconId.SEARCH) { reading = false; search.visible = true }
                    BarIcon(Icons.Rounded.Share, stringResource(R.string.action_share), WpsText, apexIcon = ApexIconId.SHARE, onClick = session.share)
                }
                Row(Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF2F2F2)).padding(3.dp)) {
                    listOf(false to R.string.viewer_mode_pdf, true to R.string.viewer_mode_read).forEach { (mode, label) ->
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if (reading == mode) Color.White else Color.Transparent)
                                .clickable { reading = mode }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(stringResource(label), color = WpsText, fontSize = 15.sp) }
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (reading) {
                WpsReadingPane(session, stage.currentPage)
            } else {
                PageStage(
                    source = session.source, state = stage,
                    look = PageLook(gap = 8.dp, elevation = 1.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    hits = search.hits, activeHit = search.active
                )
                ScrollHandle(stage, session.source.pageCount, scrolling, 36.dp, Modifier.align(Alignment.TopEnd).padding(vertical = 16.dp)) {
                    Surface(shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp), color = Color.White, shadowElevation = 3.dp) {
                        Box(Modifier.width(48.dp).height(36.dp), contentAlignment = Alignment.Center) {
                            Text("${stage.currentPage + 1}", color = WpsText, fontSize = 14.sp)
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(scrolling, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopStart).padding(16.dp)) {
                    Surface(shape = RoundedCornerShape(4.dp), color = Color(0x99333333)) {
                        Text("${stage.currentPage + 1}/${session.source.pageCount}", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }

        Surface(color = Color.White, shadowElevation = 4.dp) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding(), verticalAlignment = Alignment.Top) {
                BottomItem(Icons.AutoMirrored.Rounded.FormatListBulleted, stringResource(R.string.viewer_pages), WpsText, Modifier.weight(1f), apexIcon = ApexIconId.GRID) { pages = true }
                BottomItem(Icons.Rounded.EditNote, stringResource(R.string.viewer_comment), WpsText, Modifier.weight(1f)) { note = true }
                BottomItem(Icons.Rounded.Draw, stringResource(R.string.tool_sign_pdf), WpsText, Modifier.weight(1f), apexIcon = ApexIconId.SIGN) { session.tool(PdfToolType.SIGN_PDF) }
                BottomItem(Icons.Rounded.MoreVert, stringResource(R.string.viewer_more), WpsText, Modifier.weight(1f)) { more = true }
            }
        }
    }

    if (more) {
        ToolGridSheet(
            tabs = listOf(
                R.string.viewer_more to listOf(
                    ViewerTool(Icons.Rounded.GridView, R.string.viewer_pages, WpsText) { pages = true },
                    ViewerTool(Icons.AutoMirrored.Rounded.CallSplit, R.string.tool_split, WpsText) { session.tool(PdfToolType.SPLIT) },
                    ViewerTool(Icons.Rounded.PictureAsPdf, R.string.viewer_section_convert, WpsRed) { convert = true },
                    ViewerTool(Icons.Rounded.BrandingWatermark, R.string.viewer_watermark, WpsText) { session.tool(PdfToolType.WATERMARK) },
                    ViewerTool(Icons.Rounded.Compress, R.string.tool_compress, WpsText) { session.tool(PdfToolType.COMPRESS) },
                    ViewerTool(Icons.Rounded.Lock, R.string.tool_lock_pdf, WpsText) { session.tool(PdfToolType.LOCK_PDF) },
                    ViewerTool(Icons.Rounded.Download, R.string.viewer_download, WpsText, session.download),
                    ViewerTool(Icons.Rounded.Print, R.string.tool_print, WpsText) { session.tool(PdfToolType.PRINT_PDF) }
                )
            ),
            background = Color.White, content = WpsText, tiled = false
        ) { more = false }
    }
    if (convert) {
        ToolGridSheet(
            tabs = listOf(
                R.string.viewer_section_convert to listOf(
                    ViewerTool(Icons.Rounded.Description, R.string.tool_to_word, Color(0xFF2B7CD3)) { session.tool(PdfToolType.EXPORT_WORD) },
                    ViewerTool(Icons.Rounded.TableChart, R.string.tool_to_excel, Color(0xFF1E8E3E)) { session.tool(PdfToolType.EXPORT_EXCEL) },
                    ViewerTool(Icons.Rounded.Image, R.string.tool_pdf_to_img, Color(0xFFE59A35)) { session.tool(PdfToolType.PDF_TO_IMAGES) }
                )
            ),
            background = Color.White, content = WpsText, tiled = false
        ) { convert = false }
    }
    if (pages) PagesSheet(session, stage, Color.White, WpsText, WpsRed) { pages = false }
    if (note) NoteDialog(session) { note = false }
}

/** Chế độ đọc: chữ nhận dạng được dàn lại theo bề ngang màn hình. */
@Composable
private fun WpsReadingPane(session: ViewerSession, startPage: Int) {
    val start = remember { startPage }
    val list = androidx.compose.foundation.lazy.rememberLazyListState(start)
    SelectionContainer {
        LazyColumn(state = list, contentPadding = PaddingValues(20.dp), modifier = Modifier.fillMaxSize().background(Color(0xFFFBF7EE))) {
            items(session.source.pageCount) { page ->
                val text by produceState<String?>(null, page) {
                    value = runCatching { session.textIndex.lines(page).joinToString("\n") { it.text } }.getOrDefault("")
                }
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    Text("— ${page + 1} —", color = Color(0xFF999999), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    val value = text
                    if (value == null) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = WpsRed)
                    else Text(value, color = WpsText, fontSize = 18.sp, lineHeight = 28.sp)
                }
            }
        }
    }
}
