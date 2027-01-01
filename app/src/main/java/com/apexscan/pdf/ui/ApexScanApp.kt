package com.apexscan.pdf.ui

import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import android.provider.OpenableColumns
import android.os.ParcelFileDescriptor
import android.graphics.pdf.PdfRenderer
import android.content.ClipData
import android.app.Activity
import android.graphics.Bitmap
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import com.apexscan.pdf.ui.tasks.TaskStatusBanner
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.apexscan.pdf.R
import com.apexscan.pdf.data.AppScreen
import com.apexscan.pdf.data.AppSettings
import com.apexscan.pdf.data.CompressPreset
import com.apexscan.pdf.data.DocumentRepository
import com.apexscan.pdf.data.LauncherIconSwitcher
import com.apexscan.pdf.data.LogoPlacement
import com.apexscan.pdf.data.PaperFilter
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.ScanDocument
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.pdf.AdvancedToolsEngine
import com.apexscan.pdf.pdf.SmartOcrExtractor
import com.apexscan.pdf.pdf.BookSpreadSplitter
import com.apexscan.pdf.ui.screens.QrGeneratorDialog
import com.apexscan.pdf.pdf.PdfExporter
import com.apexscan.pdf.pdf.PdfExtendedToolkit
import com.apexscan.pdf.pdf.PdfProToolkit
import com.apexscan.pdf.data.local.ExternalFileBridge
import com.apexscan.pdf.data.local.LocalStoragePaths
import com.apexscan.pdf.domain.backup.BackupUseCases
import com.apexscan.pdf.domain.ocr.OcrUseCases
import com.apexscan.pdf.ui.documents.DocumentInsightDialog
import com.apexscan.pdf.ui.components.ApexIconId
import com.apexscan.pdf.ui.components.CompressPdfDialog
import com.apexscan.pdf.ui.components.LockPdfDialog
import com.apexscan.pdf.ui.components.LogoWatermarkOptionsDialog
import com.apexscan.pdf.ui.components.SplitPdfDialog
import com.apexscan.pdf.ui.components.TextResultDialog
import com.apexscan.pdf.ui.components.WatermarkPdfDialog
import com.apexscan.pdf.pdf.PdfToolkit
import com.apexscan.pdf.ui.screens.CameraScanScreen
import com.apexscan.pdf.ui.screens.HomeScreen
import com.apexscan.pdf.ui.screens.PdfPreviewScreen
import com.apexscan.pdf.ui.screens.ReviewExportScreen
import com.apexscan.pdf.ui.screens.PdfPageOrganizerScreen
import com.apexscan.pdf.ui.screens.PdfPlacementScreen
import com.apexscan.pdf.ui.screens.SignaturePadScreen
import com.apexscan.pdf.ui.screens.TransformWarpScreen
import com.apexscan.pdf.util.LocaleManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

@Composable
fun ApexScanApp(
    settings: AppSettings,
    homeEntranceActive: Boolean = false,
    homeEntranceStarted: Boolean = true,
    onHeroLogoBoundsChanged: ((Rect) -> Unit)? = null,
    externalPdfUri: Uri? = null,
    onConsumeExternalPdf: () -> Unit = {},
    onUpdateSettings: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val repository = remember { DocumentRepository(context) }

    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showRemoveStampWarning by remember { mutableStateOf(false) }
    var documents by remember { mutableStateOf(repository.loadDocuments()) }
    val apexViewModel: ApexScanViewModel = viewModel()
    val sessionPages = apexViewModel.sessionPages
    val taskState by apexViewModel.taskState.collectAsState()
    val isBusy = taskState.isBusy

    var pendingTool by remember { mutableStateOf<PdfToolType?>(null) }
    var showQrGenerateDialog by remember { mutableStateOf(false) }
    var activeToolUri by remember { mutableStateOf<Uri?>(null) }
    var activeLogoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingSignatureBmp by remember { mutableStateOf<Bitmap?>(null) }
    var activeToolPageCount by remember { mutableStateOf(0) }

    var showSplitDialog by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showLogoOptionsDialog by remember { mutableStateOf(false) }
    var pendingStampUri by remember { mutableStateOf<Uri?>(null) }
    var placementReturnTarget by remember { mutableStateOf<AppScreen.PdfPlacement?>(null) }
    var textResultDialogTitle by remember { mutableStateOf<String?>(null) }
    var textResultDialogBody by remember { mutableStateOf("") }

    fun showMsg(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val allowedShareDirs = remember(repository) {
        listOf(repository.exportsDir, repository.pagesDir, LocalStoragePaths.cacheExportsDir(context))
    }

    fun shareExportedFile(file: File, mimeType: String, chooserTitle: String) {
        if (!file.exists() || file.length() <= 0L) {
            showMsg(context.getString(R.string.tool_error, file.name))
            return
        }
        runCatching {
            ExternalFileBridge.launchShareIntent(context, file, allowedShareDirs, mimeType, chooserTitle)
        }.onFailure { err ->
            showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: err.javaClass.simpleName))
        }
    }

    fun copyUriToTempFile(uri: Uri): File? = runCatching {
        val target = File(repository.pagesDir, "import_${System.currentTimeMillis()}_${uri.hashCode()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        }
        target
    }.getOrNull()

    fun openExternalPdf(doc: ScanDocument) {
        val file = File(doc.pdfPath)
        if (!file.exists() || file.length() <= 0L) {
            showMsg(context.getString(R.string.tool_error, doc.title))
            return
        }
        runCatching {
            ExternalFileBridge.launchOpenPdfIntent(context, file, allowedShareDirs, doc.title)
        }.onFailure { err ->
            showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: err.javaClass.simpleName))
        }
    }

    fun sharePdf(doc: ScanDocument) {
        val file = File(doc.pdfPath)
        if (!file.exists() || file.length() <= 0L) {
            showMsg(context.getString(R.string.tool_error, doc.title))
            return
        }
        runCatching {
            ExternalFileBridge.launchShareIntent(
                context = context,
                file = file,
                allowedDirs = allowedShareDirs,
                mimeType = "application/pdf",
                chooserTitle = context.getString(R.string.share_pdf),
                subject = doc.title
            )
        }.onFailure { err ->
            showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: err.javaClass.simpleName))
        }
    }

    LaunchedEffect(externalPdfUri) {
        val uri = externalPdfUri ?: return@LaunchedEffect
        onConsumeExternalPdf()
        // Launch on rememberCoroutineScope() so clearing externalPdfUri does NOT cancel this import.
        scope.launch {
            apexViewModel.startTask(context.getString(R.string.open_pdf), ApexIconId.VIEW_PDF)
            try {
                val doc = withContext(Dispatchers.IO) {
                    ExternalFileBridge.importExternalPdf(context, uri, repository.exportsDir)
                }
                documents = repository.saveDocument(doc)
                apexViewModel.finishTask()
                currentScreen = AppScreen.PdfPreview(doc)
            } catch (e: CancellationException) {
                apexViewModel.finishTask()
                throw e
            } catch (err: Throwable) {
                apexViewModel.finishTask()
                showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: err.javaClass.simpleName))
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        copyUriToTempFile(uri)?.let { file ->
                            ScannedPage(originalPath = file.absolutePath, filter = PaperFilter.MAGIC_COLOR, cropQuad = QuadPoints.FULL)
                        }
                    }
                }
                sessionPages.addAll(imported)
                if (sessionPages.isNotEmpty()) currentScreen = AppScreen.Review
            }
        }
    }

    val idCardPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 2)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        apexViewModel.startTask(context.getString(R.string.tool_id_card), ApexIconId.ID_CARD)
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    PdfExtendedToolkit.createIdCardPdf(context, uris[0], uris.getOrNull(1), repository.exportsDir)
                }
            }.onSuccess { doc ->
                documents = repository.saveDocument(doc)
                apexViewModel.finishTask()
                showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes)))
            }.onFailure { err ->
                apexViewModel.finishTask()
                showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: "Error"))
            }
        }
    }

    val ocrOrQrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        apexViewModel.startTask(context.getString(if (pendingTool == PdfToolType.SCAN_QR) R.string.tool_qr else R.string.tool_ocr), if (pendingTool == PdfToolType.SCAN_QR) ApexIconId.SCAN_QR else ApexIconId.OCR)
        scope.launch {
            if (pendingTool == PdfToolType.SCAN_QR) {
                runCatching {
                    withContext(Dispatchers.IO) { AdvancedToolsEngine.scanBarcodesFromImageUri(context, uri) }
                }.onSuccess { values ->
                    apexViewModel.finishTask()
                    if (values.isEmpty()) showMsg(context.getString(R.string.qr_empty))
                    else {
                        textResultDialogTitle = context.getString(R.string.tool_qr)
                        textResultDialogBody = values.joinToString("\n\n")
                    }
                }.onFailure { err ->
                    apexViewModel.finishTask()
                    showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: "Error"))
                }
            } else {
                runCatching {
                    withContext(Dispatchers.IO) { AdvancedToolsEngine.extractTextFromImageUri(context, uri) }
                }.onSuccess { txt ->
                    apexViewModel.finishTask()
                    textResultDialogTitle = context.getString(R.string.tool_ocr)
                    textResultDialogBody = if (txt.isBlank()) {
                        context.getString(R.string.ocr_empty)
                    } else {
                        val entities = SmartOcrExtractor.extract(txt)
                        val isVi = java.util.Locale.getDefault().language.startsWith("vi")
                        txt + entities.formatSummary(isVi)
                    }
                }.onFailure { err ->
                    apexViewModel.finishTask()
                    showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: "Error"))
                }
            }
        }
    }

    val restorePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        apexViewModel.startTask(context.getString(R.string.tool_restore_photo), ApexIconId.RESTORE)
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { PdfExtendedToolkit.restorePhotoToGallery(context, uri) }
            }.onSuccess { name ->
                apexViewModel.finishTask()
                showMsg(context.getString(R.string.saved_to_gallery, name))
            }.onFailure { err ->
                apexViewModel.finishTask()
                showMsg(context.getString(R.string.tool_error, err.localizedMessage ?: "Error"))
            }
        }
    }

    val logoImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { logoUri ->
        val targetPdf = activeToolUri
        if (logoUri == null || targetPdf == null) return@rememberLauncherForActivityResult
        activeLogoUri = logoUri
        pendingStampUri = logoUri
        currentScreen = AppScreen.PdfPlacement(targetPdf.toString(), "STAMP")
    }

    fun executeToolOnUri(tool: PdfToolType, uri: Uri) {
        pendingTool = tool
        activeToolUri = uri
        when (tool) {
            PdfToolType.SPLIT -> scope.launch {
                activeToolPageCount = withContext(Dispatchers.IO) { PdfToolkit.getPdfPageCount(context, uri) }
                showSplitDialog = true
            }
            PdfToolType.COMPRESS -> showCompressDialog = true
            PdfToolType.WATERMARK -> showWatermarkDialog = true
            PdfToolType.LOCK_PDF -> showLockDialog = true
            PdfToolType.ADD_LOGO_WATERMARK -> logoImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            PdfToolType.PDF_TO_IMAGES -> {
                apexViewModel.startTask(context.getString(R.string.tool_pdf_to_img), ApexIconId.PDF_IMAGES)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfExtendedToolkit.pdfToImages(context, uri) } }
                        .onSuccess { c -> apexViewModel.finishTask(); showMsg(context.getString(R.string.saved_images_count, c)) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            PdfToolType.PDF_TO_LONG_IMAGE -> {
                apexViewModel.startTask(context.getString(R.string.tool_pdf_to_long), ApexIconId.LONG_IMAGE)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfExtendedToolkit.pdfToLongImage(context, uri) } }
                        .onSuccess { n -> apexViewModel.finishTask(); showMsg(context.getString(R.string.saved_to_gallery, n)) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            PdfToolType.REMOVE_STAMP -> {
                apexViewModel.startTask(context.getString(R.string.tool_remove_stamp), ApexIconId.REMOVE_STAMP)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfExtendedToolkit.removeStampsAndWatermarks(context, uri, repository.exportsDir) } }
                        .onSuccess { doc -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes))) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            PdfToolType.TIMESTAMP -> {
                apexViewModel.startTask(context.getString(R.string.tool_timestamp), ApexIconId.TIMESTAMP)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfExtendedToolkit.addTimestampToPdf(context, uri, repository.exportsDir) } }
                        .onSuccess { doc -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes))) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            PdfToolType.SIGN_PDF -> {
                currentScreen = AppScreen.PdfPlacement(uri.toString(), "SIGN")
            }
            PdfToolType.ORGANIZE_PAGES -> {
                currentScreen = AppScreen.PdfOrganizer(uri.toString())
            }
            PdfToolType.SPLIT_BOOK -> {
                apexViewModel.startTask(context.getString(R.string.tool_split_book), ApexIconId.SPLIT_BOOK)
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val outFile = BookSpreadSplitter.splitDoublePagePdf(context, uri)
                            val count = android.os.ParcelFileDescriptor.open(outFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { pfd -> android.graphics.pdf.PdfRenderer(pfd).use { it.pageCount } }
                            val doc = ScanDocument(
                                title = outFile.nameWithoutExtension,
                                pdfPath = outFile.absolutePath,
                                sha256 = com.apexscan.pdf.pdf.PdfExporter.computeSha256(outFile),
                                pageCount = count,
                                fileSizeBytes = outFile.length()
                            )
                            doc
                        }
                    }.onSuccess { doc ->
                        documents = repository.saveDocument(doc)
                        apexViewModel.finishTask()
                        showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes)))
                    }.onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            PdfToolType.PRINT_PDF -> PdfExtendedToolkit.printPdf(context, uri)
            PdfToolType.EXPORT_WORD -> {
                apexViewModel.startTask(context.getString(R.string.tool_to_word), ApexIconId.WORD)
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val txt = AdvancedToolsEngine.extractTextFromPdfUri(context, uri)
                            AdvancedToolsEngine.exportTextToDocx(txt, repository.exportsDir)
                        }
                    }.onSuccess { docx ->
                        apexViewModel.finishTask()
                        showMsg(context.getString(R.string.exported_file_ready, docx.name))
                        shareExportedFile(docx, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", context.getString(R.string.tool_to_word))
                    }.onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            PdfToolType.EXPORT_EXCEL -> {
                apexViewModel.startTask(context.getString(R.string.tool_to_excel), ApexIconId.EXCEL)
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val rows = AdvancedToolsEngine.extractTableRowsFromPdfUri(context, uri)
                            AdvancedToolsEngine.exportRowsToXlsx(rows, repository.exportsDir)
                        }
                    }.onSuccess { xlsx ->
                        apexViewModel.finishTask()
                        showMsg(context.getString(R.string.exported_file_ready, xlsx.name))
                        shareExportedFile(
                            xlsx,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            context.getString(R.string.tool_to_excel)
                        )
                    }.onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
            else -> Unit
        }
    }

    val mergePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.size < 2) {
            if (uris.isNotEmpty()) showMsg(context.getString(R.string.tool_need_two_pdfs))
            return@rememberLauncherForActivityResult
        }
        apexViewModel.startTask(context.getString(R.string.tool_merge), ApexIconId.MERGE)
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { PdfToolkit.mergePdfs(context, uris, "Merged_${System.currentTimeMillis() % 100000}", repository.exportsDir) } }
                .onSuccess { doc -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes))) }
                .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
        }
    }

    val singlePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val tool = pendingTool ?: return@rememberLauncherForActivityResult
        if (uri != null) executeToolOnUri(tool, uri)
    }

    fun triggerPdfTool(tool: PdfToolType) {
        pendingTool = tool
        when (tool) {
            PdfToolType.MERGE -> mergePdfPicker.launch(arrayOf("application/pdf"))
            PdfToolType.ID_CARD -> idCardPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            PdfToolType.RESTORE_PHOTO -> restorePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            PdfToolType.SIGN_PDF -> singlePdfPicker.launch(arrayOf("application/pdf"))
            PdfToolType.QR_GENERATE -> showQrGenerateDialog = true
            PdfToolType.OCR_EXTRACT, PdfToolType.SCAN_QR -> ocrOrQrImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            else -> singlePdfPicker.launch(arrayOf("application/pdf"))
        }
    }

    fun exportLibraryBackup(asCsv: Boolean) {
        scope.launch {
            apexViewModel.startTask(context.getString(if (asCsv) R.string.eco_export_csv else R.string.eco_export_markdown), ApexIconId.DOWNLOAD)
            runCatching {
                withContext(Dispatchers.IO) {
                    val outDir = LocalStoragePaths.cacheExportsDir(context)
                    val ext = if (asCsv) "csv" else "md"
                    val outFile = java.io.File(outDir, "apexscan_library_${System.currentTimeMillis() % 100000}.$ext")
                    val content = if (asCsv) BackupUseCases.exportCsv(documents) else BackupUseCases.exportMarkdown(documents)
                    outFile.writeText(content, Charsets.UTF_8)
                    outFile
                }
            }.onSuccess { file ->
                apexViewModel.finishTask()
                apexViewModel.finishTask()
                shareExportedFile(file, if (asCsv) "text/csv" else "text/markdown", context.getString(R.string.eco_backup_ready))
            }.onFailure { e ->
                apexViewModel.finishTask()
                apexViewModel.failTask(e)
                showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error"))
            }
        }
    }

    fun openGalleryPicker() {
        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

        if (showQrGenerateDialog) {
            QrGeneratorDialog(
                onDismiss = { showQrGenerateDialog = false },
                onShareQrFile = { file ->
                    showQrGenerateDialog = false
                    shareExportedFile(file, "image/png", context.getString(R.string.tool_qr_generate))
                }
            )
        }
    if (showRemoveStampWarning) {
        AlertDialog(
            onDismissRequest = { showRemoveStampWarning = false },
            title = { Text(stringResource(R.string.remove_stamp_warning_title)) },
            text = { Text(stringResource(R.string.remove_stamp_warning_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveStampWarning = false
                    pendingTool = PdfToolType.REMOVE_STAMP
                    singlePdfPicker.launch(arrayOf("application/pdf"))
                }) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveStampWarning = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TaskStatusBanner(
                taskState = taskState,
                isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                accent = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                onDismissError = { apexViewModel.clearError() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(10f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
            BackHandler(enabled = currentScreen != AppScreen.Home) {
                currentScreen = when (currentScreen) {
                    is AppScreen.Transform -> AppScreen.Review
                    else -> AppScreen.Home
                }
            }
            when (val screen = currentScreen) {
                AppScreen.Home -> HomeScreen(
                    documents = documents,
                    settings = settings,
                    isBusy = isBusy,
                    entranceActive = homeEntranceActive,
                    entranceStarted = homeEntranceStarted,
                    onHeroLogoBoundsChanged = onHeroLogoBoundsChanged,
                    onUpdateSettings = { updated ->
                    val logoChanged = updated.logoStyle != settings.logoStyle
                    onUpdateSettings(updated)
                    if (logoChanged) {
                        LauncherIconSwitcher.apply(context, updated.logoStyle)
                        showMsg(context.getString(R.string.logo_launcher_updated))
                    }
                },
                    onStartCamera = { currentScreen = AppScreen.Camera },
                    onImportPhotos = { openGalleryPicker() },
                    onTriggerPdfTool = { triggerPdfTool(it) },
                    onOpenDocument = { currentScreen = AppScreen.PdfPreview(it) },
                    onShareDocument = { sharePdf(it) },
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    onDeleteDocument = { doc ->
                        val (removed, remaining) = repository.removeDocumentFromIndex(doc.id)
                        documents = remaining
                        if (removed != null) {
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.doc_deleted_snackbar, removed.title),
                                    actionLabel = context.getString(R.string.action_undo),
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    documents = repository.saveDocument(removed)
                                } else {
                                    repository.commitDeleteFile(removed)
                                }
                            }
                        }
                    },
                    onToggleLanguage = { LocaleManager.toggleLanguage() },
                    onToggleFavorite = { docId ->
                        documents = repository.toggleFavorite(docId)
                    },
                    onToggleFavoriteBatch = { ids ->
                        documents = repository.toggleFavoriteBatch(ids)
                    },
                    onMoveToFolder = { ids, folder ->
                        documents = repository.moveToFolder(ids, folder)
                        showMsg(
                            if (folder.isBlank()) context.getString(R.string.dm_folder_cleared)
                            else context.getString(R.string.dm_moved_to_folder, folder)
                        )
                    },
                    onMoveToTrash = { ids ->
                        documents = repository.moveToTrash(ids)
                        showMsg(context.getString(R.string.dm_moved_to_trash, ids.size))
                    },
                    onRestoreFromTrash = { ids ->
                        documents = repository.restoreFromTrash(ids)
                        showMsg(context.getString(R.string.dm_restored_count, ids.size))
                    },
                    onPermanentDelete = { ids ->
                        documents = repository.permanentlyDelete(ids)
                        showMsg(context.getString(R.string.dm_deleted_count, ids.size))
                    }
                )

                is AppScreen.PdfPreview -> PdfPreviewScreen(
                    document = screen.document,
                    viewerStyle = settings.pdfViewerStyle,
                    onBack = { currentScreen = AppScreen.Home },
                    onShare = { sharePdf(screen.document) },
                    onOpenExternal = { openExternalPdf(screen.document) },
                    onQuickEdit = { tool, uri -> executeToolOnUri(tool, uri) }
                )

                AppScreen.SignaturePad -> SignaturePadScreen(
                    onCancel = {
                        val back = placementReturnTarget
                        placementReturnTarget = null
                        currentScreen = back ?: AppScreen.Home
                    },
                    onDone = { bmp ->
                        pendingSignatureBmp = bmp
                        val back = placementReturnTarget
                        placementReturnTarget = null
                        if (back != null) {
                            currentScreen = back
                        } else {
                            val prevUri = activeToolUri
                            currentScreen = AppScreen.Home
                            if (prevUri != null && pendingTool == PdfToolType.SIGN_PDF) {
                                executeToolOnUri(PdfToolType.SIGN_PDF, prevUri)
                            } else {
                                pendingTool = PdfToolType.SIGN_PDF
                                singlePdfPicker.launch(arrayOf("application/pdf"))
                            }
                        }
                    }
                )

                is AppScreen.PdfOrganizer -> PdfPageOrganizerScreen(
                    pdfUriString = screen.pdfUriString,
                    isBusy = isBusy,
                    onCancel = { currentScreen = AppScreen.Home },
                    onExport = { plan ->
                        scope.launch {
                            apexViewModel.startTask(context.getString(R.string.pro_organizer_title), ApexIconId.ORGANIZE)
                            val title = "Organized_${System.currentTimeMillis() % 100000}"
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    PdfProToolkit.applyPagePlan(
                                        context = context,
                                        sourceUri = Uri.parse(screen.pdfUriString),
                                        plan = plan,
                                        outputTitle = title,
                                        outputDir = repository.exportsDir
                                    )
                                }
                            }.onSuccess { doc ->
                                documents = repository.saveDocument(doc)
                                apexViewModel.finishTask()
                                apexViewModel.finishTask()
                                currentScreen = AppScreen.Home
                                showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes)))
                            }.onFailure { e ->
                                apexViewModel.finishTask()
                                apexViewModel.failTask(e)
                                showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error"))
                            }
                        }
                    }
                )

                is AppScreen.PdfPlacement -> PdfPlacementScreen(
                    pdfUri = Uri.parse(screen.pdfUriString),
                    initialMode = screen.initialMode,
                    incomingSignature = pendingSignatureBmp,
                    incomingStampUri = pendingStampUri,
                    onConsumeIncomingSignature = { pendingSignatureBmp = null },
                    onConsumeIncomingStamp = { pendingStampUri = null },
                    onDrawNewSignature = {
                        placementReturnTarget = screen
                        currentScreen = AppScreen.SignaturePad
                    },
                    onCancel = {
                        pendingSignatureBmp = null
                        pendingStampUri = null
                        placementReturnTarget = null
                        currentScreen = AppScreen.Home
                    },
                    onApply = { overlays, prefix ->
                        apexViewModel.startTask(context.getString(R.string.tool_sign_pdf), ApexIconId.SIGN)
                        val targetUri = Uri.parse(screen.pdfUriString)
                        currentScreen = AppScreen.Home
                        pendingSignatureBmp = null
                        pendingStampUri = null
                        placementReturnTarget = null
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    PdfExtendedToolkit.applyOverlaysToPdf(
                                        context = context,
                                        pdfUri = targetUri,
                                        overlays = overlays,
                                        exportsDir = repository.exportsDir,
                                        titlePrefix = prefix
                                    )
                                }
                            }.onSuccess { doc ->
                                documents = repository.saveDocument(doc)
                                apexViewModel.finishTask()
                                showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes)))
                            }.onFailure { e ->
                                apexViewModel.finishTask()
                                showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error"))
                            }
                        }
                    }
                )

                is AppScreen.Transform -> {
                    val idx = screen.pageIndex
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
                    } else currentScreen = AppScreen.Review
                }

                AppScreen.Camera -> CameraScanScreen(
                    capturedCount = sessionPages.size,
                    autoCaptureDelayMs = settings.autoCaptureDelayMs,
                    pagesDir = repository.pagesDir,
                    onBack = { currentScreen = AppScreen.Home },
                    onImageCaptured = { file, quad ->
                        sessionPages.add(ScannedPage(originalPath = file.absolutePath, filter = PaperFilter.MAGIC_COLOR, cropQuad = quad))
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
                    onUpdatePage = { index, updated -> if (index in sessionPages.indices) sessionPages[index] = updated },
                    onApplyFilterAll = { filter ->
                        for (i in sessionPages.indices) sessionPages[i] = sessionPages[i].copy(filter = filter)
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
                        apexViewModel.startTask(context.getString(R.string.processing), ApexIconId.VIEW_PDF)
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    PdfExporter.exportToPdf(
                                        pages = sessionPages.toList(),
                                        title = docTitle,
                                        exportsDir = repository.exportsDir,
                                        tempDir = context.cacheDir,
                                        pageSize = settings.pdfPageSize,
                                        marginMode = settings.pdfMarginMode,
                                        quality = settings.pdfQuality,
                                        showPageNumbers = settings.pdfShowPageNumbers
                                    )
                                }
                            }.onSuccess { doc ->
                                documents = repository.saveDocument(doc)
                                sessionPages.clear()
                                apexViewModel.finishTask()
                                currentScreen = AppScreen.PdfPreview(doc)
                                showMsg(context.getString(R.string.export_success, doc.sha256.take(12)))
                            }.onFailure { err ->
                                apexViewModel.finishTask()
                                showMsg(context.getString(R.string.export_error, err.localizedMessage ?: "Error"))
                            }
                        }
                    }
                )
            }
        }
    }

    // Logo Watermark Styles Dialog (Center / Tiled / Corner / Header + Opacity + Size!)
    if (showLogoOptionsDialog && activeToolUri != null && activeLogoUri != null) {
        LogoWatermarkOptionsDialog(
            onDismiss = { showLogoOptionsDialog = false },
            onApply = { placement, alpha, scaleFrac ->
                val pdfU = activeToolUri ?: return@LogoWatermarkOptionsDialog
                val logoU = activeLogoUri ?: return@LogoWatermarkOptionsDialog
                showLogoOptionsDialog = false
                apexViewModel.startTask(context.getString(R.string.tool_logo_short), ApexIconId.LOGO)
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            PdfExtendedToolkit.addLogoWatermark(
                                context = context,
                                pdfUri = pdfU,
                                logoUri = logoU,
                                exportsDir = repository.exportsDir,
                                alpha = alpha,
                                scaleFraction = scaleFrac,
                                placement = placement
                            )
                        }
                    }.onSuccess { doc ->
                        documents = repository.saveDocument(doc)
                        apexViewModel.finishTask()
                        showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes)))
                    }.onFailure { e ->
                        apexViewModel.finishTask()
                        showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error"))
                    }
                }
            }
        )
    }

    if (showSplitDialog && activeToolUri != null) {
        SplitPdfDialog(
            pageCount = activeToolPageCount,
            onDismiss = { showSplitDialog = false },
            onApply = { rangeText ->
                val uri = activeToolUri ?: return@SplitPdfDialog
                showSplitDialog = false
                apexViewModel.startTask(context.getString(R.string.tool_split), ApexIconId.SPLIT)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfToolkit.splitPdf(context, uri, rangeText, "Split_${System.currentTimeMillis() % 100000}", repository.exportsDir) } }
                        .onSuccess { doc -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes))) }
                        .onFailure { apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_invalid_range)) }
                }
            }
        )
    }

    if (showCompressDialog && activeToolUri != null) {
        CompressPdfDialog(
            onDismiss = { showCompressDialog = false },
            onApply = { selectedPreset ->
                val uri = activeToolUri ?: return@CompressPdfDialog
                showCompressDialog = false
                apexViewModel.startTask(context.getString(R.string.tool_compress), ApexIconId.COMPRESS)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfToolkit.compressPdf(context, uri, selectedPreset, "Compressed_${System.currentTimeMillis() % 100000}", repository.exportsDir) } }
                        .onSuccess { (doc, orig) -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_success_compress, PdfToolkit.formatFileSize(orig), PdfToolkit.formatFileSize(doc.fileSizeBytes))) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
        )
    }

    if (showWatermarkDialog && activeToolUri != null) {
        WatermarkPdfDialog(
            onDismiss = { showWatermarkDialog = false },
            onApply = { stampText ->
                val uri = activeToolUri ?: return@WatermarkPdfDialog
                showWatermarkDialog = false
                apexViewModel.startTask(context.getString(R.string.tool_watermark), ApexIconId.WATERMARK)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { PdfToolkit.watermarkPdf(context, uri, stampText, "Watermarked_${System.currentTimeMillis() % 100000}", repository.exportsDir) } }
                        .onSuccess { doc -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_success_generic, doc.title, PdfToolkit.formatFileSize(doc.fileSizeBytes))) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
        )
    }

    if (showLockDialog && activeToolUri != null) {
        LockPdfDialog(
            onDismiss = { showLockDialog = false },
            onApply = { passwordText ->
                val uri = activeToolUri ?: return@LockPdfDialog
                showLockDialog = false
                apexViewModel.startTask(context.getString(R.string.tool_lock_pdf), ApexIconId.LOCK)
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { AdvancedToolsEngine.lockPdfWithPassword(context, uri, passwordText, repository.exportsDir) } }
                        .onSuccess { doc -> documents = repository.saveDocument(doc); apexViewModel.finishTask(); showMsg(context.getString(R.string.lock_success, doc.title)) }
                        .onFailure { e -> apexViewModel.finishTask(); showMsg(context.getString(R.string.tool_error, e.localizedMessage ?: "Error")) }
                }
            }
        )
    }

    textResultDialogTitle?.let { dialogTitle ->
        TextResultDialog(
            title = dialogTitle,
            initialBody = textResultDialogBody,
            onDismiss = { textResultDialogTitle = null },
            onCopy = { copiedText ->
                clipboardManager.setText(AnnotatedString(copiedText))
                showMsg(context.getString(R.string.copied_to_clipboard))
                textResultDialogTitle = null
            }
        )
    }
}
