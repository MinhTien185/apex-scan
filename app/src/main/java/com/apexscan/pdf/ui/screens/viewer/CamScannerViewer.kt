package com.apexscan.pdf.ui.screens.viewer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.ui.components.ApexIcon
import com.apexscan.pdf.ui.components.ApexIconId
import kotlinx.coroutines.launch

private val CamBar = Color(0xFF2B2B2D)
private val CamStage = Color(0xFF1F1F20)
private val CamText = Color(0xFFEDEDED)
private val CamAccent = Color(0xFF19BCAA)

/** Đầu tay kéo hình lá cờ nhọn về bên trái. */
private val FlagShape = GenericShape { size, _ ->
    moveTo(0f, size.height / 2f)
    lineTo(size.height * 0.45f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.height * 0.45f, size.height)
    close()
}

/** Giống CamScanner: thanh xám đậm, xem lưới 2 cột ngay tại chỗ, 5 nút dưới, bảng "thêm". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CamScannerViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    val scope = rememberCoroutineScope()
    var grid by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    var extract by remember { mutableStateOf(false) }
    val scrolling = rememberScrollingRecently(stage.list)

    SystemBarIcons(darkIcons = false)
    BackHandler(search.visible) { search.close() }
    BackHandler(grid) { grid = false }

    Column(Modifier.fillMaxSize().background(CamStage)) {
        if (search.visible) {
            SearchBar(search, session, stage, CamBar, CamText)
        } else {
            Surface(color = CamBar, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.statusBarsPadding().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, "", CamText, session.back)
                    Text(session.document.title, color = CamText, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
                    BarIcon(Icons.Rounded.Search, stringResource(R.string.viewer_search_hint), CamText, apexIcon = ApexIconId.SEARCH) { grid = false; search.visible = true }
                    BarIcon(if (grid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView, stringResource(R.string.viewer_pages), CamText) { grid = !grid }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (grid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(session.source.pageCount) { index ->
                        val thumb by produceState(session.source.cached(index, 360), index) {
                            session.source.render(index, 360)?.let { value = it }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.75f)
                                    .background(CamBar)
                                    .border(if (index == stage.currentPage) 2.dp else 0.dp, if (index == stage.currentPage) CamAccent else Color.Transparent)
                                    .clickable { grid = false; scope.launch { stage.list.scrollToItem(index) } }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                thumb?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
                            }
                            Text("%02d".format(index + 1), color = CamText, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            } else {
                PageStage(
                    source = session.source,
                    state = stage,
                    look = PageLook(sideMargin = 3.dp, gap = 12.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    hits = search.hits,
                    activeHit = search.active
                )
                ScrollHandle(
                    state = stage,
                    pageCount = session.source.pageCount,
                    visible = scrolling,
                    handleHeight = 32.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(vertical = 40.dp)
                ) {
                    Surface(shape = FlagShape, color = Color(0xE6232325), modifier = Modifier.width(52.dp).height(32.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${stage.currentPage + 1}", color = CamText, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }

        Surface(color = CamBar, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.navigationBarsPadding(), verticalAlignment = Alignment.Top) {
                BottomItem(Icons.Rounded.BrandingWatermark, stringResource(R.string.tool_logo_short), CamText, Modifier.weight(1f), apexIcon = ApexIconId.LOGO) { session.tool(PdfToolType.ADD_LOGO_WATERMARK) }
                BottomItem(Icons.Rounded.PictureAsPdf, stringResource(R.string.viewer_edit_pdf), CamText, Modifier.weight(1f), apexIcon = ApexIconId.EDIT) { session.tool(PdfToolType.SIGN_PDF) }
                BottomItem(Icons.Rounded.Share, stringResource(R.string.action_share), CamText, Modifier.weight(1f), apexIcon = ApexIconId.SHARE, onClick = session.share)
                BottomItem(Icons.Rounded.Description, stringResource(R.string.tool_to_word), CamText, Modifier.weight(1f), apexIcon = ApexIconId.WORD) { session.tool(PdfToolType.EXPORT_WORD) }
                BottomItem(Icons.Rounded.MoreVert, stringResource(R.string.viewer_more), CamText, Modifier.weight(1f)) { more = true }
            }
        }
    }

    if (more) {
        ModalBottomSheet(onDismissRequest = { more = false }, containerColor = CamBar, contentColor = CamText) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                Text(session.document.title, color = CamText, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                val rows = listOf(
                    Triple(Icons.Rounded.Description, R.string.tool_to_word) { session.tool(PdfToolType.EXPORT_WORD) },
                    Triple(Icons.Rounded.TableChart, R.string.tool_to_excel) { session.tool(PdfToolType.EXPORT_EXCEL) },
                    Triple(Icons.Rounded.Draw, R.string.tool_sign_pdf) { session.tool(PdfToolType.SIGN_PDF) },
                    Triple(Icons.Rounded.TextFields, R.string.viewer_extract_text) { extract = true },
                    Triple(Icons.Rounded.Lock, R.string.tool_lock_pdf) { session.tool(PdfToolType.LOCK_PDF) },
                    Triple(Icons.Rounded.Compress, R.string.tool_compress) { session.tool(PdfToolType.COMPRESS) },
                    Triple(Icons.AutoMirrored.Rounded.CallSplit, R.string.tool_split) { session.tool(PdfToolType.SPLIT) },
                    Triple(Icons.Rounded.CleaningServices, R.string.tool_stamp_short) { session.tool(PdfToolType.REMOVE_STAMP) },
                    Triple(Icons.Rounded.Image, R.string.tool_pdf_to_img) { session.tool(PdfToolType.PDF_TO_IMAGES) },
                    Triple(Icons.Rounded.EditNote, R.string.doc_note_title) { note = true },
                    Triple(Icons.Rounded.Download, R.string.viewer_download, session.download),
                    Triple(Icons.Rounded.Print, R.string.tool_print) { session.tool(PdfToolType.PRINT_PDF) }
                )
                rows.forEach { (icon, label, action) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { more = false; action() }.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val rowApex = viewerLabelToApexIcon(label)
                        if (rowApex != null) {
                            ApexIcon(id = rowApex, contentDescription = null, modifier = Modifier.size(28.dp), tile = true, tint = Color.White, animate = false)
                        } else {
                            Icon(icon, null, tint = CamText, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(stringResource(label), color = CamText, fontSize = 15.sp)
                    }
                }
            }
        }
    }
    if (note) NoteDialog(session) { note = false }
    if (extract) ExtractTextDialog(session) { extract = false }
}
