package com.apexscan.pdf.ui.screens.viewer

import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.apexscan.pdf.R
import kotlinx.coroutines.delay

/** Đọc to từ trang đang xem đến hết (OCR + TextToSpeech của máy). */
@Composable
fun ReadAloud(session: ViewerSession, stage: StageState, enabled: Boolean, onFinished: () -> Unit) {
    if (!enabled) return
    val context = LocalContext.current
    val finished by rememberUpdatedState(onFinished)
    var ready by remember { mutableStateOf<Boolean?>(null) }
    val tts = remember { TextToSpeech(context.applicationContext) { ready = it == TextToSpeech.SUCCESS } }

    androidx.compose.runtime.DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    LaunchedEffect(ready) {
        val ok = ready ?: return@LaunchedEffect
        if (!ok) {
            Toast.makeText(context, R.string.viewer_tts_unavailable, Toast.LENGTH_SHORT).show()
            finished()
            return@LaunchedEffect
        }
        for (page in stage.currentPage until session.source.pageCount) {
            stage.list.animateScrollToItem(page)
            val lines = session.textIndex.lines(page)
            lines.joinToString(" ") { it.text }.chunked(3000).forEachIndexed { i, part ->
                tts.speak(part, TextToSpeech.QUEUE_ADD, null, "p$page-$i")
            }
            delay(400)
            while (tts.isSpeaking) delay(300)
        }
        finished()
    }
}
