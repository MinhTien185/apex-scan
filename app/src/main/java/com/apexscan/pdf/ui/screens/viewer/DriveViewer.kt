package com.apexscan.pdf.ui.screens.viewer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.ui.components.ApexIconId

private val DriveBar = Color(0xFF1F1F1F)
private val DriveStage = Color(0xFF141414)
private val DriveText = Color(0xFFE3E3E3)
private val DrivePill = Color(0xFF303134)

/** Giống Google Drive: nền tối, thanh trên tự ẩn khi cuộn, số trang + nút cuộn tròn, FAB ký tên. */
@Composable
fun DriveViewer(session: ViewerSession) {
    val stage = rememberStage()
    val search = remember { SearchState() }
    var chrome by remember { mutableStateOf(true) }
    var menu by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    val scrolling = rememberScrollingRecently(stage.list)
    val hideOnScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f) chrome = false else if (available.y > 8f) chrome = true
                return Offset.Zero
            }
        }
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    SystemBarIcons(darkIcons = false)
    BackHandler(search.visible) { search.close() }

    Box(Modifier.fillMaxSize().background(DriveStage).nestedScroll(hideOnScroll)) {
        PageStage(
            source = session.source,
            state = stage,
            look = PageLook(gap = 14.dp),
            contentPadding = PaddingValues(top = statusTop + 56.dp, bottom = navBottom),
            hits = search.hits,
            activeHit = search.active,
            onTap = { chrome = !chrome }
        )

        ScrollHandle(
            state = stage,
            pageCount = session.source.pageCount,
            visible = scrolling,
            handleHeight = 44.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = statusTop + 64.dp, bottom = navBottom + 96.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = DrivePill) {
                    Text("${stage.currentPage + 1}/${session.source.pageCount}", color = DriveText, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
                Surface(shape = CircleShape, color = DrivePill, modifier = Modifier.size(44.dp).offset(x = 12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = DriveText, modifier = Modifier.size(18.dp))
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = DriveText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        AnimatedVisibility(
            chrome && !search.visible,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 24.dp)
        ) {
            FloatingActionButton(
                onClick = { session.tool(PdfToolType.SIGN_PDF) },
                shape = RoundedCornerShape(16.dp),
                containerColor = Color(0xFFE8DEF8),
                contentColor = Color(0xFF21005D)
            ) { Icon(Icons.Rounded.Draw, stringResource(R.string.tool_sign_pdf)) }
        }

        AnimatedVisibility(
            chrome && !search.visible,
            enter = slideInVertically { -it }, exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(color = DriveBar, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.statusBarsPadding().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, "", DriveText, session.back)
                    Text(session.document.title, color = DriveText, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    BarIcon(Icons.Rounded.FindInPage, stringResource(R.string.viewer_search_hint), DriveText, apexIcon = ApexIconId.SEARCH) { search.visible = true }
                    BarIcon(Icons.Rounded.Share, stringResource(R.string.action_share), DriveText, apexIcon = ApexIconId.SHARE, onClick = session.share)
                    Box {
                        BarIcon(Icons.Rounded.MoreVert, stringResource(R.string.viewer_more), DriveText) { menu = true }
                        DropdownMenu(menu, { menu = false }, containerColor = DrivePill) {
                            val items = listOf<Pair<Int, () -> Unit>>(
                                R.string.viewer_send_file to session.share,
                                R.string.viewer_open_external to session.openExternal,
                                R.string.viewer_download to session.download,
                                R.string.tool_print to { session.tool(PdfToolType.PRINT_PDF) },
                                R.string.doc_note_title to { note = true }
                            )
                            items.forEach { (label, action) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(label), fontSize = 16.sp) },
                                    colors = MenuDefaults.itemColors(textColor = DriveText),
                                    onClick = { menu = false; action() }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (search.visible) SearchBar(search, session, stage, DriveBar, DriveText)
        if (note) NoteDialog(session) { note = false }
    }
}
