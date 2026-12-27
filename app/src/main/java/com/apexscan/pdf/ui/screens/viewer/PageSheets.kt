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
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.launch
@Composable
fun PageThumb(session: ViewerSession, index: Int, modifier: Modifier) {
    val bitmap by produceState(session.source.cached(index, 360), index) {
        session.source.render(index, 360)?.let { value = it }
    }
    Box(modifier.background(Color.White)) {
        bitmap?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
    }
}

/** Bảng chọn trang dạng lưới 3 cột. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagesSheet(session: ViewerSession, stage: StageState, background: Color, content: Color, accent: Color, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = background, contentColor = content) {
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.height(440.dp)
        ) {
            items(session.source.pageCount) { index ->
                val selected = index == stage.currentPage
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PageThumb(
                        session, index,
                        Modifier.fillMaxWidth().aspectRatio(0.72f)
                            .border(if (selected) 2.dp else 1.dp, if (selected) accent else content.copy(alpha = 0.2f))
                            .clickable { scope.launch { stage.list.scrollToItem(index) }; onDismiss() }
                    )
                    Text("${index + 1}", color = if (selected) accent else content, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
