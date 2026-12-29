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
private val OneBar = Color(0xFF141414)
private val OneText = Color(0xFFF0F0F0)
private val OneSheet = Color(0xFF242424)

/** Giống OneDrive: thanh đen, nền trang trắng, nhãn trang giữa màn hình, chạm để ẩn/hiện thanh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneDriveViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    var chrome by remember { mutableStateOf(true) }
    var menu by remember { mutableStateOf(false) }
    var pages by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    var awake by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    val scrolling = rememberScrollingRecently(stage.list)

    SystemBarIcons(darkIcons = !chrome && !dark)
    KeepScreenOn(awake)
    BackHandler(search.visible) { search.close() }

    Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF101010) else Color.White)) {
        PageStage(
            source = session.source, state = stage,
            look = PageLook(sideMargin = 3.dp, gap = 8.dp, border = Color(0xFFBDBDBD)),
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp
            ),
            hits = search.hits, activeHit = search.active,
            onTap = { chrome = !chrome }
        )
        AnimatedVisibility(scrolling, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 40.dp)) {
            Surface(shape = RoundedCornerShape(4.dp), color = Color(0xCC333333)) {
                Text("${stage.currentPage + 1}/${session.source.pageCount}", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
        if (search.visible) SearchBar(search, session, stage, OneBar, OneText)
        else AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut()) {
            Surface(color = OneBar, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.statusBarsPadding().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, "", OneText, session.back)
                    Text(session.document.title, color = OneText, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    BarIcon(Icons.Rounded.GridView, stringResource(R.string.viewer_pages), OneText, apexIcon = ApexIconId.GRID) { pages = true }
                    BarIcon(Icons.Rounded.Search, stringResource(R.string.viewer_search_hint), OneText, apexIcon = ApexIconId.SEARCH) { search.visible = true }
                    BarIcon(Icons.Rounded.MoreHoriz, stringResource(R.string.viewer_more), OneText) { menu = true }
                }
            }
        }
    }

    if (menu) {
        ModalBottomSheet(onDismissRequest = { menu = false }, containerColor = OneSheet, contentColor = OneText) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                Column(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF363636))
                        .clickable { menu = false; session.share() }.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Share, null, tint = OneText)
                    Text(stringResource(R.string.action_share), color = OneText, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
                @Composable
                fun row(icon: ImageVector, label: Int, checked: Boolean? = null, action: () -> Unit) {
                    Row(
                        Modifier.fillMaxWidth().clickable { if (checked == null) menu = false; action() }.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = OneText)
                        Text(stringResource(label), color = OneText, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 18.dp))
                        if (checked != null) Switch(checked, { action() })
                    }
                }
                row(Icons.Rounded.Contrast, R.string.viewer_toggle_theme, dark) { dark = !dark }
                row(Icons.Rounded.Lightbulb, R.string.viewer_keep_screen_on, awake) { awake = !awake }
                row(Icons.Rounded.Draw, R.string.tool_sign_pdf) { session.tool(PdfToolType.SIGN_PDF) }
                row(Icons.Rounded.Download, R.string.viewer_download) { session.download() }
                row(Icons.Rounded.StickyNote2, R.string.doc_note_title) { note = true }
                row(Icons.Rounded.Print, R.string.tool_print) { session.tool(PdfToolType.PRINT_PDF) }
            }
        }
    }
    if (pages) PagesSheet(session, stage, OneSheet, OneText, Color(0xFF4A9EFF)) { pages = false }
    if (note) NoteDialog(session) { note = false }
}
