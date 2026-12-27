package com.apexscan.pdf.ui.screens.viewer

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.ScanDocument
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Mọi thứ một giao diện xem trước cần: nguồn trang và các hành động. */
class ViewerSession(
    val document: ScanDocument,
    val source: PdfPageSource,
    val textIndex: PdfTextIndex,
    val back: () -> Unit,
    val share: () -> Unit,
    val openExternal: () -> Unit,
    val download: () -> Unit,
    private val quickEdit: (PdfToolType, Uri) -> Unit
) {
    fun tool(type: PdfToolType) = quickEdit(type, Uri.fromFile(source.file))
}

@OptIn(DelicateCoroutinesApi::class)
@Composable
fun ViewerHost(
    document: ScanDocument,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onQuickEdit: (PdfToolType, Uri) -> Unit,
    content: @Composable (ViewerSession) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember(document.pdfPath) { mutableStateOf<PdfPageSource?>(null) }
    var error by remember(document.pdfPath) { mutableStateOf<String?>(null) }
    var needsPassword by remember(document.pdfPath) { mutableStateOf(false) }
    var password by remember(document.pdfPath) { mutableStateOf("") }
    var wrongPassword by remember(document.pdfPath) { mutableStateOf(false) }

    LaunchedEffect(document.pdfPath) {
        runCatching { withContext(Dispatchers.IO) { PdfPageSource(File(document.pdfPath)) } }
            .onSuccess { source = it }
            .onFailure { e ->
                if (e is SecurityException) needsPassword = true
                else error = e.localizedMessage ?: "PDF"
            }
    }

    fun unlock() {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    val out = File.createTempFile("apex_unlocked_", ".pdf", context.cacheDir)
                    PDDocument.load(File(document.pdfPath), password).use {
                        it.isAllSecurityToBeRemoved = true
                        it.save(out)
                    }
                    PdfPageSource(out)
                }
            }.onSuccess { source = it; needsPassword = false }
                .onFailure { wrongPassword = true }
        }
    }

    val current = source
    DisposableEffect(current) {
        onDispose {
            if (current != null) {
                GlobalScope.launch(Dispatchers.IO) {
                    current.close()
                    if (current.file.name.startsWith("apex_unlocked_")) current.file.delete()
                }
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    // Lưu file gốc (giữ nguyên mật khẩu nếu có).
                    context.contentResolver.openOutputStream(uri)!!.use { out -> File(document.pdfPath).inputStream().use { it.copyTo(out) } }
                }.isSuccess
            }
            Toast.makeText(context, if (ok) R.string.viewer_saved else R.string.viewer_save_failed, Toast.LENGTH_SHORT).show()
        }
    }

    if (current == null) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
                IconButton(onClick = onBack, modifier = Modifier.padding(top = 36.dp, start = 6.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
                when {
                    needsPassword -> Column(
                        Modifier.align(Alignment.Center).fillMaxWidth().padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.pdf_password_title), style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; wrongPassword = false },
                            label = { Text(stringResource(R.string.pdf_password_hint)) },
                            visualTransformation = PasswordVisualTransformation(),
                            isError = wrongPassword,
                            supportingText = if (wrongPassword) {
                                { Text(stringResource(R.string.pdf_password_wrong)) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { unlock() }, enabled = password.isNotBlank()) { Text(stringResource(R.string.pdf_password_unlock)) }
                    }
                    error != null -> Text(error.orEmpty(), Modifier.align(Alignment.Center).padding(24.dp))
                    else -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
            }
        }
    } else {
        val index = remember(current) { PdfTextIndex(current) }
        DisposableEffect(index) { onDispose { index.close() } }
        content(
            ViewerSession(document, current, index, onBack, onShare, onOpenExternal, { saveLauncher.launch("${document.title}.pdf") }, onQuickEdit)
        )
    }
}

/** Đổi màu biểu tượng thanh trạng thái theo nền thanh trên. */
@Composable
fun SystemBarIcons(darkIcons: Boolean) {
    val context = LocalContext.current
    DisposableEffect(darkIcons) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val before = controller?.isAppearanceLightStatusBars ?: true
        controller?.isAppearanceLightStatusBars = darkIcons
        onDispose { controller?.isAppearanceLightStatusBars = before }
    }
}

@Composable
fun KeepScreenOn(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(enabled) {
        val window = (context as? Activity)?.window
        if (enabled) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}
