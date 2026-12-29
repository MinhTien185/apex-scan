package com.apexscan.pdf.ui.screens.viewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.DocumentNoteStore
import com.apexscan.pdf.ui.components.ApexIcon
import com.apexscan.pdf.ui.components.ApexIconId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun BarIcon(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    BarIcon(icon = icon, label = label, tint = tint, apexIcon = null, onClick = onClick)
}

@Composable
fun BarIcon(icon: ImageVector, label: String, tint: Color, apexIcon: ApexIconId?, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        if (apexIcon != null) {
            ApexIcon(id = apexIcon, contentDescription = label, modifier = Modifier.size(22.dp), tile = false, tint = tint, animate = false)
        } else {
            Icon(icon, contentDescription = label, tint = tint)
        }
    }
}

/** Nút thanh dưới: biểu tượng trên, chữ dưới. */
@Composable
fun BottomItem(icon: ImageVector, label: String, color: Color, modifier: Modifier = Modifier, apexIcon: ApexIconId? = null, onClick: () -> Unit) {
    Column(
        modifier.clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (apexIcon != null) {
            ApexIcon(id = apexIcon, contentDescription = label, modifier = Modifier.size(24.dp), tile = false, tint = color, animate = false)
        } else {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp))
        }
        Text(label, color = color, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp))
    }
}

/** Trạng thái tìm kiếm: kết quả và vị trí đang chọn. */
class SearchState {
    var visible by mutableStateOf(false)
    var query by mutableStateOf("")
    var hits by mutableStateOf<List<SearchHit>>(emptyList())
    var active by mutableIntStateOf(-1)
    var scanningPage by mutableIntStateOf(0)
    var done by mutableStateOf(false)
    var job: Job? = null

    fun close() {
        job?.cancel()
        visible = false; query = ""; hits = emptyList(); active = -1; scanningPage = 0; done = false
    }
}

@Composable
fun SearchBar(search: SearchState, session: ViewerSession, stage: StageState, background: Color, content: Color) {
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun jump(index: Int) {
        if (search.hits.isEmpty()) return
        search.active = (index + search.hits.size) % search.hits.size
        val hit = search.hits[search.active]
        scope.launch {
            stage.list.scrollToItem(hit.page)
            val size = stage.list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == hit.page }?.size ?: 0
            stage.list.scrollToItem(hit.page, (hit.box.top * size - size * 0.15f).toInt().coerceAtLeast(0))
        }
    }

    fun run() {
        search.job?.cancel()
        search.done = false; search.hits = emptyList(); search.active = -1
        search.job = scope.launch {
            val found = try {
                session.textIndex.search(search.query) { search.scanningPage = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            search.scanningPage = 0
            search.hits = found
            search.done = true
            jump(0)
        }
    }

    Surface(color = background, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.statusBarsPadding().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            BarIcon(Icons.Rounded.Close, stringResource(R.string.action_cancel), content) { search.close() }
            Box(Modifier.weight(1f)) {
                if (search.query.isEmpty()) Text(stringResource(R.string.viewer_search_hint), color = content.copy(alpha = 0.5f))
                BasicTextField(
                    value = search.query,
                    onValueChange = { search.query = it; search.done = false },
                    singleLine = true,
                    textStyle = TextStyle(color = content, fontSize = 16.sp),
                    cursorBrush = SolidColor(content),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { run() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
            if (search.scanningPage > 0) {
                CircularProgressIndicator(Modifier.size(18.dp), color = content, strokeWidth = 2.dp)
                Text(" ${search.scanningPage}/${session.source.pageCount}", color = content, fontSize = 12.sp)
            } else if (search.done) {
                Text(if (search.hits.isEmpty()) "0" else "${search.active + 1}/${search.hits.size}", color = content, fontSize = 13.sp)
            }
            BarIcon(Icons.Rounded.KeyboardArrowUp, "▲", content) { jump(search.active - 1) }
            BarIcon(Icons.Rounded.KeyboardArrowDown, "▼", content) { jump(search.active + 1) }
        }
    }
}

@Composable
fun NoteDialog(session: ViewerSession, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(DocumentNoteStore.getNote(context, session.document.id)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.doc_note_title)) },
        text = {
            OutlinedTextField(text, { text = it }, placeholder = { Text(stringResource(R.string.doc_note_hint)) }, minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            TextButton(onClick = { DocumentNoteStore.saveNote(context, session.document.id, text); onDismiss() }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

/** Trích xuất văn bản bằng OCR, cho chọn hoặc sao chép. */
@Composable
fun ExtractTextDialog(session: ViewerSession, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf<String?>(null) }
    val failed = stringResource(R.string.viewer_ocr_failed)
    LaunchedEffect(Unit) { text = runCatching { session.textIndex.fullText() }.getOrDefault(failed) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.viewer_extract_text)) },
        text = {
            val value = text
            if (value == null) CircularProgressIndicator()
            else SelectionContainer {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) { Text(value) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = text != null,
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(session.document.title, text))
                    onDismiss()
                }
            ) { Text(stringResource(R.string.viewer_copy)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
