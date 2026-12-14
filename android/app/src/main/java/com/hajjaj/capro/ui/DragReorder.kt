package com.hajjaj.capro.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListItemInfo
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
