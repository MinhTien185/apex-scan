package com.apexscan.pdf.ui.screens.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Stable
class StageState(val list: LazyListState) {
    var scale by mutableFloatStateOf(1f)
    var offsetX by mutableFloatStateOf(0f)
    var viewportWidth = 0f

    /** Trang chiếm giữa màn hình (0-based). */
    val currentPage by derivedStateOf {
        val info = list.layoutInfo
        val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
        info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - center) }?.index ?: 0
    }

    fun zoomTo(target: Float, centroidY: Float = 0f) {
        val next = target.coerceIn(1f, 4f)
        val factor = next / scale
        scale = next
        offsetX = clampX(offsetX * factor)
        // Giữ nguyên điểm đang chụm ở đúng chỗ theo chiều dọc.
        list.dispatchRawDelta((list.firstVisibleItemScrollOffset + centroidY) * (factor - 1f))
    }

    fun panX(dx: Float) {
        offsetX = clampX(offsetX + dx)
    }

    private fun clampX(x: Float): Float {
        val limit = viewportWidth * (scale - 1f) / 2f
        return x.coerceIn(-limit, limit)
    }
}

data class PageLook(
    val sideMargin: Dp = 0.dp,
    val gap: Dp = 8.dp,
    val border: Color? = null,
    val elevation: Dp = 0.dp
)

/** Danh sách trang cuộn dọc: chụm để phóng to, chạm đúp, chạm đơn. */
@Composable
fun PageStage(
    source: PdfPageSource,
    state: StageState,
    look: PageLook,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    hits: List<SearchHit> = emptyList(),
    activeHit: Int = -1,
    onTap: () -> Unit = {}
) {
    val tap by rememberUpdatedState(onTap)
    BoxWithConstraints(modifier.fillMaxSize()) {
        state.viewportWidth = constraints.maxWidth.toFloat()
        val pageWidth = maxWidth - look.sideMargin * 2
        val renderWidth = constraints.maxWidth.coerceIn(720, 1440)
        // Phóng to sâu thì render nét hơn.
        val targetWidth = if (state.scale > 1.6f) 2160 else renderWidth
        val xOffset = state.offsetX.roundToInt()

        LazyColumn(
            state = state.list,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(look.gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val fingers = event.changes.count { it.pressed }
                            if (fingers >= 2) {
                                val pan = event.calculatePan()
                                state.zoomTo(state.scale * event.calculateZoom(), event.calculateCentroid().y.takeIf { !it.isNaN() } ?: 0f)
                                state.panX(pan.x)
                                state.list.dispatchRawDelta(-pan.y)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (state.scale > 1f) {
                                state.panX(event.calculatePan().x)
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .pointerInput(state) {
                    detectTapGestures(
                        onTap = { tap() },
                        onDoubleTap = { state.zoomTo(if (state.scale > 1.05f) 1f else 2.2f, it.y) }
                    )
                }
        ) {
            items(source.pageCount) { index ->
                val bitmap by produceState(source.cached(index, targetWidth), source, index, targetWidth) {
                    source.render(index, targetWidth)?.let { value = it }
                }
                Box(
                    Modifier
                        .requiredWidth(pageWidth * state.scale)
                        .offset { IntOffset(xOffset, 0) }
                        .aspectRatio(source.ratios[index])
                        .shadow(look.elevation, RectangleShape)
                        .background(Color.White)
                        .then(if (look.border != null) Modifier.border(0.5.dp, look.border, RectangleShape) else Modifier)
                        .drawWithContent {
                            drawContent()
                            hits.forEachIndexed { i, hit ->
                                if (hit.page == index) drawRect(
                                    color = if (i == activeHit) Color(0x99FF8A00) else Color(0x66FFE100),
                                    topLeft = Offset(hit.box.left * size.width, hit.box.top * size.height),
                                    size = Size(hit.box.width() * size.width, hit.box.height() * size.height)
                                )
                            }
                        }
                ) {
                    bitmap?.let {
                        Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

/** true khi đang cuộn và thêm một lúc sau đó, dùng cho số trang / tay kéo. */
@Composable
fun rememberScrollingRecently(list: LazyListState, linger: Long = 1600L): Boolean {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(list.isScrollInProgress) {
        if (list.isScrollInProgress) visible = true
        else {
            delay(linger)
            visible = false
        }
    }
    return visible
}

/** Tay kéo sát mép phải; nội dung (hình dáng) do từng giao diện quyết định. */
@Composable
fun ScrollHandle(
    state: StageState,
    pageCount: Int,
    visible: Boolean,
    handleHeight: Dp,
    modifier: Modifier = Modifier,
    handle: @Composable () -> Unit
) {
    if (pageCount < 2) return
    val scope = rememberCoroutineScope()
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val scrollFraction by remember(pageCount) {
        derivedStateOf {
            val list = state.list
            val first = list.layoutInfo.visibleItemsInfo.firstOrNull()
            when {
                first == null -> 0f
                !list.canScrollForward -> 1f
                else -> ((first.index + list.firstVisibleItemScrollOffset.toFloat() / first.size.coerceAtLeast(1)) / (pageCount - 1)).coerceIn(0f, 1f)
            }
        }
    }
    AnimatedVisibility(visible || dragFraction != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        BoxWithConstraints(Modifier.fillMaxHeight().width(120.dp), contentAlignment = Alignment.TopEnd) {
            val track = (constraints.maxHeight - with(LocalDensity.current) { handleHeight.toPx() }).coerceAtLeast(1f)
            val y = (dragFraction ?: scrollFraction) * track
            Box(
                Modifier
                    .offset { IntOffset(0, y.roundToInt()) }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            val next = ((dragFraction ?: scrollFraction) + delta / track).coerceIn(0f, 1f)
                            dragFraction = next
                            val position = next * (pageCount - 1)
                            val index = position.toInt()
                            val size = state.list.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
                            scope.launch { state.list.scrollToItem(index, ((position - index) * size).toInt()) }
                        },
                        onDragStopped = { dragFraction = null }
                    )
            ) { handle() }
        }
    }
}

@Composable
fun rememberStage(): StageState {
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    return remember(list) { StageState(list) }
}
