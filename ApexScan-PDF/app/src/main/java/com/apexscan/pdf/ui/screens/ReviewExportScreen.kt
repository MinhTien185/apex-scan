package com.apexscan.pdf.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PaperFilter
import com.apexscan.pdf.data.QuadPoints
import com.apexscan.pdf.data.ScannedPage
import com.apexscan.pdf.image.DocumentEdgeDetector
import com.apexscan.pdf.image.PaperFilterProcessor
import com.apexscan.pdf.image.SurfaceWarpEngine
import com.apexscan.pdf.ui.theme.EmeraldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewExportScreen(
    pages: List<ScannedPage>,
    isExporting: Boolean,
    onBack: () -> Unit,
    onAddMore: () -> Unit,
    onOpenTransform: (Int) -> Unit,
    onUpdatePage: (Int, ScannedPage) -> Unit,
    onApplyFilterAll: (PaperFilter) -> Unit,
    onDeletePage: (Int) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onExportPdf: (String) -> Unit
) {
    var selectedIndex by remember(pages.size) {
        mutableIntStateOf(if (pages.isEmpty()) 0 else 0.coerceIn(0, pages.lastIndex))
    }
    if (selectedIndex >= pages.size && pages.isNotEmpty()) {
        selectedIndex = pages.lastIndex
    }

    val defaultStamp = remember {
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    }
    val defaultPrefix = stringResource(R.string.default_doc_name, defaultStamp)
    var docName by remember { mutableStateOf(defaultPrefix) }

    val currentPage = pages.getOrNull(selectedIndex)
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(
        currentPage?.originalPath,
        currentPage?.filter,
        currentPage?.rotationDegrees,
        currentPage?.cropQuad,
        currentPage?.warpParams,
        currentPage?.fillMode,
        currentPage?.fillPadding,
        currentPage?.fillAspect
    ) {
        if (currentPage == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.Default) {
            val base = PaperFilterProcessor.loadNormalizedBitmap(currentPage.originalPath, 1024)
                ?: return@withContext null
            val geom = SurfaceWarpEngine.processGeometry(
                source = base,
                cropQuad = currentPage.cropQuad,
                warpParams = currentPage.warpParams,
                fillMode = currentPage.fillMode,
                fillPadding = currentPage.fillPadding,
                fillAspect = currentPage.fillAspect
            )
            if (geom != base) base.recycle()
            val rotated = if (currentPage.rotationDegrees % 360 != 0) {
                val r = PaperFilterProcessor.rotateBitmap(geom, currentPage.rotationDegrees)
                if (r != geom) geom.recycle()
                r
            } else geom
            val filtered = PaperFilterProcessor.applyFilter(rotated, currentPage.filter)
            if (filtered != rotated) rotated.recycle()
            filtered
        }
        previewBitmap = rendered
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.review_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (pages.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.page_indicator, selectedIndex + 1, pages.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onAddMore) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = stringResource(R.string.add_more_pages))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = docName,
                onValueChange = { docName = it },
                label = { Text(stringResource(R.string.doc_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0F172A)),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                } else {
                    CircularProgressIndicator(color = EmeraldAccent)
                }
            }

            Spacer(Modifier.height(8.dp))

            if (currentPage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(enabled = selectedIndex > 0, onClick = { selectedIndex -= 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.move_left))
                    }
                    IconButton(
                        onClick = {
                            onUpdatePage(
                                selectedIndex,
                                currentPage.copy(rotationDegrees = (currentPage.rotationDegrees + 90) % 360)
                            )
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = stringResource(R.string.rotate_page))
                    }
                    // Open Photoshop-like Transform, Fold Warp & Paper Fill Studio
                    IconButton(onClick = { onOpenTransform(selectedIndex) }) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.studio_title),
                            tint = EmeraldAccent
                        )
                    }
                    IconButton(
                        onClick = {
                            val bmp = PaperFilterProcessor.loadNormalizedBitmap(currentPage.originalPath, 640)
                            val detected = if (bmp != null) {
                                val q = DocumentEdgeDetector().detectStaticQuad(bmp)
                                bmp.recycle()
                                q
                            } else QuadPoints.FULL
                            onUpdatePage(selectedIndex, currentPage.copy(cropQuad = detected))
                        }
                    ) {
                        Icon(Icons.Rounded.Crop, contentDescription = stringResource(R.string.auto_crop))
                    }
                    IconButton(
                        onClick = {
                            val nextIdx = (selectedIndex - 1).coerceAtLeast(0)
                            onDeletePage(selectedIndex)
                            selectedIndex = nextIdx
                        }
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.remove_page),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    IconButton(enabled = selectedIndex < pages.lastIndex, onClick = { selectedIndex += 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = stringResource(R.string.move_right))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.filter_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { onApplyFilterAll(currentPage.filter) }) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.apply_all))
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 10.dp)
                ) {
                    items(PaperFilter.entries) { filter ->
                        FilterChip(
                            selected = currentPage.filter == filter,
                            onClick = {
                                onUpdatePage(selectedIndex, currentPage.copy(filter = filter))
                            },
                            label = { Text(stringResource(filter.labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            Button(
                onClick = { onExportPdf(docName) },
                enabled = pages.isNotEmpty() && !isExporting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(bottom = 8.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.exporting))
                } else {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_pdf), fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
