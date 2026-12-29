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
private val IosBlue = Color(0xFF007AFF)

/** Kiểu iOS Quick Look: thanh sáng/tối theo giao diện app, dải ảnh thu nhỏ ở đáy. */
@Composable
fun QuickLookViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    val scope = rememberCoroutineScope()
    val strip = androidx.compose.foundation.lazy.rememberLazyListState()
    var chrome by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf(false) }
    val bar = MaterialTheme.colorScheme.surface
    val text = MaterialTheme.colorScheme.onSurface
    val light = bar.red + bar.green + bar.blue > 1.5f

    SystemBarIcons(darkIcons = light)
    BackHandler(search.visible) { search.close() }
    LaunchedEffect(stage.currentPage) { strip.animateScrollToItem((stage.currentPage - 3).coerceAtLeast(0)) }

    Column(Modifier.fillMaxSize().background(if (light) Color(0xFFE9E9EE) else Color.Black)) {
        if (search.visible) SearchBar(search, session, stage, bar, text)
        else if (chrome) Surface(color = bar) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, "", IosBlue, session.back)
                Text(session.document.title, color = text, fontSize = 16.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f))
                BarIcon(Icons.Rounded.Search, stringResource(R.string.viewer_search_hint), IosBlue, apexIcon = ApexIconId.SEARCH) { search.visible = true }
                BarIcon(Icons.Rounded.IosShare, stringResource(R.string.action_share), IosBlue, apexIcon = ApexIconId.SHARE, onClick = session.share)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            PageStage(
                source = session.source, state = stage,
                look = PageLook(sideMargin = 8.dp, gap = 10.dp, elevation = 3.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                hits = search.hits, activeHit = search.active,
                onTap = { chrome = !chrome }
            )
        }
        if (chrome) Surface(color = bar) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                LazyRow(state = strip, contentPadding = PaddingValues(12.dp, 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(session.source.pageCount) { index ->
                        PageThumb(
                            session, index,
                            Modifier.width(34.dp).height(46.dp)
                                .border(if (index == stage.currentPage) 2.dp else 0.5.dp, if (index == stage.currentPage) IosBlue else text.copy(alpha = 0.3f))
                                .clickable { scope.launch { stage.list.animateScrollToItem(index) } }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.Top) {
                    BottomItem(Icons.Rounded.Draw, stringResource(R.string.tool_sign_short), IosBlue, Modifier.weight(1f), apexIcon = ApexIconId.SIGN) { session.tool(PdfToolType.SIGN_PDF) }
                    BottomItem(Icons.Rounded.EditNote, stringResource(R.string.viewer_comment), IosBlue, Modifier.weight(1f)) { note = true }
                    BottomItem(Icons.Rounded.Compress, stringResource(R.string.tool_compress), IosBlue, Modifier.weight(1f), apexIcon = ApexIconId.COMPRESS) { session.tool(PdfToolType.COMPRESS) }
                    BottomItem(Icons.Rounded.Print, stringResource(R.string.tool_print), IosBlue, Modifier.weight(1f), apexIcon = ApexIconId.PRINT) { session.tool(PdfToolType.PRINT_PDF) }
                }
            }
        }
    }
    if (note) NoteDialog(session) { note = false }
}
