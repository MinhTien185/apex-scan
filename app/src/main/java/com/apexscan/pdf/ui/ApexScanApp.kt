package com.apexscan.pdf.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.apexscan.pdf.R
import com.apexscan.pdf.data.AppScreen
import com.apexscan.pdf.data.CompressPreset
import com.apexscan.pdf.data.DocumentRepository
import com.apexscan.pdf.data.PaperFilter
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.pdf.PdfExporter
import com.apexscan.pdf.pdf.PdfToolkit
import com.apexscan.pdf.ui.screens.CameraScanScreen
import com.apexscan.pdf.ui.screens.HomeScreen
import com.apexscan.pdf.ui.screens.ReviewExportScreen
import com.apexscan.pdf.ui.screens.TransformWarpScreen
import com.apexscan.pdf.util.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun ApexScanApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val repository = remember { DocumentRepository(context) }

    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    var documents by remember { mutableStateOf(repository.loadDocuments()) }
    val sessionPages = remember { mutableStateListOf<ScannedPage>() }
    var isBusy by remember { mutableStateOf(false) }

    // Quick PDF Tools state
    var pendingTool by remember { mutableStateOf<PdfToolType?>(null) }
    var activeToolUri by remember { mutableStateOf<Uri?>(null) }
    var activeToolPageCount by remember { mutableStateOf(0) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }

    fun copyUriToTempFile(uri: Uri): File? = runCatching {
        val target = File(repository.pagesDir, "import_${System.currentTimeMillis()}_${uri.hashCode()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        }
        target
    }.getOrNull()

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        copyUriToTempFile(uri)?.let { file ->
                            ScannedPage(
                                originalPath = file.absolutePath,
                                filter = PaperFilter.MAGIC_COLOR,
                                cropQuad = QuadPoints.FULL
                            )
                        }
                    }
                }
                sessionPages.addAll(imported)
                if (sessionPages.isNotEmpty()) currentScreen = AppScreen.Review
            }
        }
    }

    val mergePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.size < 2) {
            if (uris.isNotEmpty()) {
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.tool_need_two_pdfs))
                }
            }
            return@rememberLauncherForActivityResult
        }
        isBusy = true
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    PdfToolkit.mergePdfs(
                        context = context,
                        uris = uris,
                        outputTitle = "Merged_${System.currentTimeMillis() % 100000}",
                        exportsDir = repository.exportsDir
                    )
                }
            }.onSuccess { doc ->
                documents = repository.saveDocument(doc)
                isBusy = false
                snackbarHostState.showSnackbar(
                    context.getString(
                        R.string.tool_success_generic,
                        doc.title,
                        PdfToolkit.formatFileSize(doc.fileSizeBytes)
                    )
                )
            }.onFailure { err ->
                isBusy = false
                snackbarHostState.showSnackbar(
                    context.getString(R.string.tool_error, err.localizedMessage ?: "Error")
                )
            }
        }
    }

    val singlePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        activeToolUri = uri
        when (pendingTool) {
            PdfToolType.SPLIT -> {
                scope.launch {
                    activeToolPageCount = withContext(Dispatchers.IO) {
                        PdfToolkit.getPdfPageCount(context, uri)
                    }
                    showSplitDialog = true
                }
            }
            PdfToolType.COMPRESS -> showCompressDialog = true
            PdfToolType.WATERMARK -> showWatermarkDialog = true
            else -> Unit
        }
    }

    fun triggerPdfTool(tool: PdfToolType) {
        pendingTool = tool
        if (tool == PdfToolType.MERGE) {
            mergePdfPicker.launch(arrayOf("application/pdf"))
        } else {
            singlePdfPicker.launch(arrayOf("application/pdf"))
        }
    }

    fun openGalleryPicker() {
        galleryPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun openPdf(doc: ScanDocument) {
        val file = File(doc.pdfPath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
    }

    fun sharePdf(doc: ScanDocument) {
        val file = File(doc.pdfPath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, doc.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_pdf)))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                AppScreen.Home -> HomeScreen(
                    documents = documents,
                    isBusy = isBusy,
                    onStartCamera = { currentScreen = AppScreen.Camera },
                    onImportPhotos = { openGalleryPicker() },
                    onTriggerPdfTool = { triggerPdfTool(it) },
                    onOpenDocument = { openPdf(it) },
                    onShareDocument = { sharePdf(it) },
                    onDeleteDocument = { doc ->
                        documents = repository.deleteDocument(doc.id)
                    },
                    onToggleLanguage = { LocaleManager.toggleLanguage() }
                )

                is AppScreen.Transform -> {
                    val idx = (currentScreen as AppScreen.Transform).pageIndex
                    val target = sessionPages.getOrNull(idx)
                    if (target != null) {
                        TransformWarpScreen(
                            page = target,
                            onCancel = { currentScreen = AppScreen.Review },
                            onApply = { updated ->
                                if (idx in sessionPages.indices) sessionPages[idx] = updated
                                currentScreen = AppScreen.Review
                            }
                        )
                    } else {
                        currentScreen = AppScreen.Review
                    }
                }

                AppScreen.Camera -> CameraScanScreen(
                    capturedCount = sessionPages.size,
                    pagesDir = repository.pagesDir,
                    onBack = { currentScreen = AppScreen.Home },
                    onImageCaptured = { file, quad ->
                        sessionPages.add(
                            ScannedPage(
                                originalPath = file.absolutePath,
                                filter = PaperFilter.MAGIC_COLOR,
                                cropQuad = quad
                            )
                        )
                    },
                    onImportPhotos = { openGalleryPicker() },
                    onReviewPages = { currentScreen = AppScreen.Review }
                )

                AppScreen.Review -> ReviewExportScreen(
                    pages = sessionPages,
                    isExporting = isBusy,
                    onBack = { currentScreen = AppScreen.Camera },
                    onAddMore = { currentScreen = AppScreen.Camera },
                    onOpenTransform = { idx -> currentScreen = AppScreen.Transform(idx) },
                    onUpdatePage = { index, updated ->
                        if (index in sessionPages.indices) sessionPages[index] = updated
                    },
                    onApplyFilterAll = { filter ->
                        for (i in sessionPages.indices) {
                            sessionPages[i] = sessionPages[i].copy(filter = filter)
                        }
                    },
                    onDeletePage = { index ->
                        if (index in sessionPages.indices) {
                            sessionPages.removeAt(index)
                            if (sessionPages.isEmpty()) currentScreen = AppScreen.Camera
                        }
                    },
                    onMovePage = { from, to ->
                        if (from in sessionPages.indices && to in sessionPages.indices) {
                            val item = sessionPages.removeAt(from)
                            sessionPages.add(to, item)
                        }
                    },
                    onExportPdf = { docTitle ->
                        if (sessionPages.isEmpty()) return@ReviewExportScreen
                        isBusy = true
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    PdfExporter.exportToPdf(
                                        pages = sessionPages.toList(),
                                        title = docTitle,
                                        exportsDir = repository.exportsDir,
                                        tempDir = context.cacheDir
                                    )
                                }
                            }.onSuccess { doc ->
                                documents = repository.saveDocument(doc)
                                sessionPages.clear()
                                isBusy = false
                                currentScreen = AppScreen.Home
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.export_success, doc.sha256.take(12))
                                )
                            }.onFailure { err ->
                                isBusy = false
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.export_error, err.localizedMessage ?: "Error")
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    // Split PDF Dialog
    if (showSplitDialog && activeToolUri != null) {
        var rangeText by remember { mutableStateOf("1-${activeToolPageCount.coerceAtLeast(1)}") }
        AlertDialog(
            onDismissRequest = { showSplitDialog = false },
            title = { Text(stringResource(R.string.split_dialog_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.split_page_info, activeToolPageCount))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rangeText,
                        onValueChange = { rangeText = it },
                        label = { Text(stringResource(R.string.split_range_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = activeToolUri ?: return@TextButton
                    showSplitDialog = false
                    isBusy = true
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                PdfToolkit.splitPdf(
                                    context = context,
                                    uri = uri,
                                    pageRangeExpr = rangeText,
                                    outputTitle = "Split_${System.currentTimeMillis() % 100000}",
                                    exportsDir = repository.exportsDir
                                )
                            }
                        }.onSuccess { doc ->
                            documents = repository.saveDocument(doc)
                            isBusy = false
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    R.string.tool_success_generic,
                                    doc.title,
                                    PdfToolkit.formatFileSize(doc.fileSizeBytes)
                                )
                            )
                        }.onFailure {
                            isBusy = false
                            snackbarHostState.showSnackbar(context.getString(R.string.tool_invalid_range))
                        }
                    }
                }) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = {
                TextButton(onClick = { showSplitDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // Compress PDF Dialog
    if (showCompressDialog && activeToolUri != null) {
        var selectedPreset by remember { mutableStateOf(CompressPreset.BALANCED) }
        AlertDialog(
            onDismissRequest = { showCompressDialog = false },
            title = { Text(stringResource(R.string.compress_dialog_title)) },
            text = {
                Column {
                    listOf(
                        CompressPreset.HIGH to R.string.compress_level_light,
                        CompressPreset.BALANCED to R.string.compress_level_balanced,
                        CompressPreset.COMPACT to R.string.compress_level_strong
                    ).forEach { (preset, labelRes) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPreset = preset }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = selectedPreset == preset,
                                onClick = { selectedPreset = preset }
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(labelRes))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = activeToolUri ?: return@TextButton
                    showCompressDialog = false
                    isBusy = true
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                PdfToolkit.compressPdf(
                                    context = context,
                                    uri = uri,
                                    preset = selectedPreset,
                                    outputTitle = "Compressed_${System.currentTimeMillis() % 100000}",
                                    exportsDir = repository.exportsDir
                                )
                            }
                        }.onSuccess { (doc, originalBytes) ->
                            documents = repository.saveDocument(doc)
                            isBusy = false
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    R.string.tool_success_compress,
                                    PdfToolkit.formatFileSize(originalBytes),
                                    PdfToolkit.formatFileSize(doc.fileSizeBytes)
                                )
                            )
                        }.onFailure { err ->
                            isBusy = false
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.tool_error, err.localizedMessage ?: "Error")
                            )
                        }
                    }
                }) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = {
                TextButton(onClick = { showCompressDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // Watermark PDF Dialog
    if (showWatermarkDialog && activeToolUri != null) {
        val defaultStamp = stringResource(R.string.watermark_default)
        var stampText by remember { mutableStateOf(defaultStamp) }
        AlertDialog(
            onDismissRequest = { showWatermarkDialog = false },
            title = { Text(stringResource(R.string.watermark_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = stampText,
                    onValueChange = { stampText = it },
                    label = { Text(stringResource(R.string.watermark_text_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = activeToolUri ?: return@TextButton
                    showWatermarkDialog = false
                    isBusy = true
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                PdfToolkit.watermarkPdf(
                                    context = context,
                                    uri = uri,
                                    watermarkText = stampText,
                                    outputTitle = "Watermarked_${System.currentTimeMillis() % 100000}",
                                    exportsDir = repository.exportsDir
                                )
                            }
                        }.onSuccess { doc ->
                            documents = repository.saveDocument(doc)
                            isBusy = false
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    R.string.tool_success_generic,
                                    doc.title,
                                    PdfToolkit.formatFileSize(doc.fileSizeBytes)
                                )
                            )
                        }.onFailure { err ->
                            isBusy = false
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.tool_error, err.localizedMessage ?: "Error")
                            )
                        }
                    }
                }) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = {
                TextButton(onClick = { showWatermarkDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
