package com.apexscan.pdf.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apexscan.pdf.R
import com.apexscan.pdf.data.CaptureMode
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.image.DocumentEdgeDetector
import com.apexscan.pdf.image.ScanCoachingHint
import com.apexscan.pdf.image.ScanQualityAdvisor
import com.apexscan.pdf.ui.theme.EmeraldAccent
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun CameraScanScreen(
    capturedCount: Int,
    pagesDir: File,
    autoCaptureDelayMs: Long = 2000L,
    onBack: () -> Unit,
    onImageCaptured: (File, QuadPoints) -> Unit,
    onImportPhotos: () -> Unit,
    onReviewPages: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var captureMode by remember { mutableStateOf(CaptureMode.AUTO) }
    var flashEnabled by remember { mutableStateOf(false) }
    var detectedQuad by remember { mutableStateOf(QuadPoints()) }
    var stabilityProgress by remember { mutableFloatStateOf(0f) }
    var coachingHint by remember { mutableStateOf(ScanCoachingHint.SEARCHING) }
    var isCapturing by remember { mutableStateOf(false) }
    var lastCapturedToast by remember { mutableStateOf(false) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val edgeDetector = remember { DocumentEdgeDetector(requiredStableFrames = 8) }
    LaunchedEffect(autoCaptureDelayMs) {
        edgeDetector.setAutoCaptureDelayMs(autoCaptureDelayMs)
    }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val isDisposed = remember { AtomicBoolean(false) }
    val isAnalyzing = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            analyzerExecutor.shutdownNow()
        }
    }

    fun triggerCapture() {
        if (isCapturing || isDisposed.get()) return
        isCapturing = true
        val outputFile = File(pagesDir.apply { mkdirs() }, "page_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        val quadSnapshot = detectedQuad
        runCatching {
            imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        isCapturing = false
                        lastCapturedToast = true
                        edgeDetector.markCaptured()
                        onImageCaptured(outputFile, quadSnapshot)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        isCapturing = false
                        cameraError = exception.localizedMessage
                    }
                }
            )
        }.onFailure { err ->
            isCapturing = false
            cameraError = err.localizedMessage
        }
    }

    LaunchedEffect(lastCapturedToast) {
        if (lastCapturedToast) {
            kotlinx.coroutines.delay(900)
            lastCapturedToast = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasPermission) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.camera_permission_title), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.camera_permission_desc), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(stringResource(R.string.grant_permission))
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = onImportPhotos) {
                    Text(stringResource(R.string.action_import_gallery))
                }
            }
        } else if (cameraError != null) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.camera_error_title), style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(cameraError ?: "", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onImportPhotos) {
                    Text(stringResource(R.string.action_import_gallery))
                }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                    val mainExecutor = ContextCompat.getMainExecutor(ctx)
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        if (isDisposed.get()) return@addListener
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            // Safe threading: capture imageProxy -> bitmap on analyzer thread OR
                            // post previewView.bitmap strictly on Main thread!
                            var lastFrameMs = 0L
                            analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                                try {
                                    val now = System.currentTimeMillis()
                                    if (isDisposed.get() || isAnalyzing.get() || (now - lastFrameMs) < 180L) {
                                        return@setAnalyzer
                                    }
                                    lastFrameMs = now
                                    isAnalyzing.set(true)
                                    val bmp = runCatching { imageProxy.toBitmap() }.getOrNull()
                                    if (bmp != null) {
                                        val result = runCatching { edgeDetector.analyzeFrame(bmp, now) }.getOrNull()
                                        runCatching { bmp.recycle() }
                                        if (result != null && !isDisposed.get()) {
                                            mainExecutor.execute {
                                                detectedQuad = result.quad
                                                stabilityProgress = result.stabilityProgress
                                                coachingHint = ScanQualityAdvisor.assess(result.quad, result.confidence, result.sharpness, result.stabilityProgress).hint
                                                if (captureMode == CaptureMode.AUTO && result.isStable && !isCapturing) {
                                                    triggerCapture()
                                                }
                                            }
                                        }
                                    }
                                } catch (_: Throwable) {
                                    // Never crash camera pipeline on transient frame errors
                                } finally {
                                    isAnalyzing.set(false)
                                    imageProxy.close()
                                }
                            }

                            provider.unbindAll()
                            cameraRef = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture,
                                analysis
                            )
                        }.onFailure { err ->
                            mainExecutor.execute {
                                cameraError = err.localizedMessage ?: "Camera init failed"
                            }
                        }
                    }, mainExecutor)
                    previewView
                }
            )

            // Live Quadrilateral Document Boundary Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val q = detectedQuad
                val p1 = Offset(q.topLeftX * w, q.topLeftY * h)
                val p2 = Offset(q.topRightX * w, q.topRightY * h)
                val p3 = Offset(q.bottomRightX * w, q.bottomRightY * h)
                val p4 = Offset(q.bottomLeftX * w, q.bottomLeftY * h)

                val path = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    close()
                }
                val activeColor = if (stabilityProgress > 0.55f) EmeraldAccent else Color.White.copy(alpha = 0.85f)
                drawPath(path, color = activeColor.copy(alpha = 0.14f))
                drawPath(path, color = activeColor, style = Stroke(width = 6f))
                listOf(p1, p2, p3, p4).forEach { corner ->
                    drawCircle(color = activeColor, radius = 12f, center = corner)
                }
            }
        }

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 40.dp, start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
            }

            Surface(color = Color.Black.copy(alpha = 0.55f), shape = RoundedCornerShape(24.dp)) {
                Row(modifier = Modifier.padding(4.dp)) {
                    ModeChip(captureMode == CaptureMode.AUTO, stringResource(R.string.capture_auto), Icons.Rounded.AutoAwesome) { captureMode = CaptureMode.AUTO }
                    ModeChip(captureMode == CaptureMode.MANUAL, stringResource(R.string.capture_manual), Icons.Rounded.TouchApp) { captureMode = CaptureMode.MANUAL }
                }
            }

            IconButton(
                onClick = {
                    flashEnabled = !flashEnabled
                    runCatching { cameraRef?.cameraControl?.enableTorch(flashEnabled) }
                },
                modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = stringResource(if (flashEnabled) R.string.flash_on else R.string.flash_off),
                    tint = if (flashEnabled) EmeraldAccent else Color.White
                )
            }
        }

        // Center Status Pill
        Surface(
            color = Color.Black.copy(alpha = 0.58f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 148.dp)
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (lastCapturedToast) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.status_captured), color = Color.White, fontWeight = FontWeight.SemiBold)
                } else {
                    val statusText = if (captureMode == CaptureMode.MANUAL) {
                        stringResource(R.string.status_manual_ready)
                    } else {
                        when (coachingHint) {
                            ScanCoachingHint.SEARCHING -> stringResource(R.string.status_searching)
                            ScanCoachingHint.MOVE_CLOSER -> stringResource(R.string.smart_scan_move_closer)
                            ScanCoachingHint.ADJUST_ANGLE -> stringResource(R.string.smart_scan_adjust_angle)
                            ScanCoachingHint.BLURRY -> stringResource(R.string.smart_scan_blurry)
                            ScanCoachingHint.HOLD_STEADIER -> stringResource(R.string.status_hold_steady)
                            ScanCoachingHint.READY -> stringResource(R.string.smart_scan_ready)
                        }
                    }
                    val statusTint = when (coachingHint) {
                        ScanCoachingHint.READY -> EmeraldAccent
                        ScanCoachingHint.MOVE_CLOSER, ScanCoachingHint.ADJUST_ANGLE, ScanCoachingHint.BLURRY -> Color(0xFFFBBF24)
                        else -> Color.White
                    }
                    Text(statusText, color = statusTint, style = MaterialTheme.typography.bodyMedium, fontWeight = if (coachingHint == ScanCoachingHint.READY) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onImportPhotos)) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.import_btn), color = Color.White, style = MaterialTheme.typography.labelSmall)
            }

            Box(
                modifier = Modifier.size(78.dp).clickable(enabled = hasPermission && !isCapturing && cameraError == null) { triggerCapture() },
                contentAlignment = Alignment.Center
            ) {
                if (captureMode == CaptureMode.AUTO && stabilityProgress > 0f) {
                    CircularProgressIndicator(
                        progress = { stabilityProgress },
                        modifier = Modifier.size(78.dp),
                        color = EmeraldAccent,
                        strokeWidth = 5.dp,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(if (isCapturing) EmeraldAccent else Color.White)
                )
            }

            Button(onClick = onReviewPages, enabled = capturedCount > 0, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                Text(text = stringResource(R.string.review_pages, capturedCount), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ModeChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) EmeraldAccent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = if (selected) Color(0xFF042F2E) else Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = label, color = if (selected) Color(0xFF042F2E) else Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}
