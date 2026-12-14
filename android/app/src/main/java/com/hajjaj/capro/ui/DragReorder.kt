package com.hajjaj.capro.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

// الترتيب بالسحب: ضغطة مطولة ثم اسحب للمكان اللي تبيه
class DragState(val list: LazyListState, private val move: () -> (Int, Int) -> Unit, private val end: () -> () -> Unit) {
    var dragging by mutableStateOf<Int?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    private fun item(i: Int): LazyListItemInfo? = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }

    fun start(y: Float) {
        list.layoutInfo.visibleItemsInfo
            .firstOrNull { y.toInt() in it.offset..(it.offset + it.size) }
            ?.let { dragging = it.index; offset = 0f }
    }

    fun drag(dy: Float) {
        val current = dragging ?: return
        offset += dy
        val info = item(current) ?: return
        val middle = info.offset + offset + info.size / 2f
        val target = list.layoutInfo.visibleItemsInfo.firstOrNull {
            it.index != current && middle.toInt() in it.offset..(it.offset + it.size)
        } ?: return
        move()(current, target.index)
        offset += info.offset - target.offset
        dragging = target.index
    }

    fun stop() {
        if (dragging != null) end()()
        dragging = null
        offset = 0f
    }
}

@Composable
fun rememberDragState(list: LazyListState, onEnd: () -> Unit = {}, onMove: (Int, Int) -> Unit): DragState {
    val move by rememberUpdatedState(onMove)
    val end by rememberUpdatedState(onEnd)
    return remember(list) { DragState(list, { move }, { end }) }
}

fun Modifier.dragContainer(state: DragState): Modifier = pointerInput(state) {
    detectDragGesturesAfterLongPress(
        onDragStart = { state.start(it.y) },
        onDrag = { change, amount ->
            change.consume()
            state.drag(amount.y)
        },
        onDragEnd = { state.stop() },
        onDragCancel = { state.stop() },
    )
}

// العنصر المسحوب يرتفع ويتبع الإصبع
fun Modifier.dragItem(state: DragState, index: Int): Modifier =
    if (state.dragging == index) {
        zIndex(1f).graphicsLayer {
            translationY = state.offset
            scaleX = 1.03f
            scaleY = 1.03f
            shadowElevation = 16f
        }
    } else this

// الشبكة: تبديل صورتين بالسحب، مع نزول تلقائي للصور البعيدة
class GridSwapState(val grid: LazyGridState) {
    var onDrop: (Pair<Int, Int>?) -> Unit = {}
    var from by mutableStateOf<Int?>(null)
        private set
    var target by mutableStateOf<Int?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set
    var size by mutableStateOf(Size.Zero)
        private set

    // أماكن الصور على الشاشة نسبة للشبكة
    val rects = HashMap<Int, Rect>()

    private fun hit(at: Offset): Int? {
        val visible = grid.layoutInfo.visibleItemsInfo.map { it.index }.toSet()
        return rects.entries.firstOrNull { it.key in visible && it.value.contains(at) }?.key
    }

    fun start(at: Offset) {
        val i = hit(at) ?: return
        from = i
        size = rects[i]?.size ?: Size.Zero
        pointer = at
        target = null
    }

    fun move(at: Offset) {
        if (from == null) return
        pointer = at
        refresh()
    }

    fun refresh() {
        val f = from ?: return
        target = hit(pointer)?.takeIf { it != f }
    }

    // يرجع الزوج المطلوب تبديله
    fun stop(): Pair<Int, Int>? {
        val pair = from?.let { f -> target?.let { f to it } }
        from = null
        target = null
        return pair
    }
}

@Composable
fun rememberGridSwapState(grid: LazyGridState, onSwap: (Int, Int) -> Unit): GridSwapState {
    val swap by rememberUpdatedState(onSwap)
    val state = remember(grid) { GridSwapState(grid) }
    val dragging = state.from != null
    // نزول وصعود تلقائي قرب الحواف
    LaunchedEffect(dragging) {
        if (!dragging) return@LaunchedEffect
        while (state.from != null) {
            val h = grid.layoutInfo.viewportSize.height.toFloat()
            val edge = h * 0.15f
            val y = state.pointer.y
            val speed = when {
                y < edge -> -(edge - y) / edge * 28f
                y > h - edge -> (y - (h - edge)) / edge * 28f
                else -> 0f
            }
            if (speed != 0f) {
                grid.scrollBy(speed)
                state.refresh()
            }
            withFrameNanos { }
        }
    }
    return remember(state) {
        state.also { it.onDrop = { p -> p?.let { (a, b) -> swap(a, b) } } }
    }
}

fun Modifier.gridSwapContainer(state: GridSwapState): Modifier = pointerInput(state) {
    detectDragGesturesAfterLongPress(
        onDragStart = { state.start(it) },
        onDrag = { change, _ ->
            change.consume()
            state.move(change.position)
        },
        onDragEnd = { state.onDrop(state.stop()) },
        onDragCancel = { state.stop() },
    )
}

// تسجيل مكان كل صورة نسبة للشبكة
fun Modifier.gridSwapItem(state: GridSwapState, index: Int, gridOrigin: () -> Offset): Modifier =
    onGloballyPositioned {
        val p = it.positionInRoot() - gridOrigin()
        state.rects[index] = Rect(p, Size(it.size.width.toFloat(), it.size.height.toFloat()))
    }
