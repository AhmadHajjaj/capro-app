package com.hajjaj.capro.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.data.ScanPage
import com.hajjaj.capro.data.Stamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// توقيع أو ختم أثناء التعديل
private class Mark(val file: String, val image: Bitmap, cx: Float, cy: Float, scale: Float, rotation: Float) {
    var cx by androidx.compose.runtime.mutableFloatStateOf(cx)
    var cy by androidx.compose.runtime.mutableFloatStateOf(cy)
    var scale by androidx.compose.runtime.mutableFloatStateOf(scale)
    var rotation by androidx.compose.runtime.mutableFloatStateOf(rotation)
}

// تحريك التواقيع والأختام بحرية: سحب بإصبع، وتكبير وتدوير بإصبعين
@Composable
fun StampEditor(page: ScanPage, newMark: Pair<String, Float>?, onCancel: () -> Unit, onDone: (List<Stamp>) -> Unit) {
    val app = LocalApp.current
    val storage = app.library.storage
    val marks = remember { mutableStateListOf<Mark>() }
    var selected by remember { mutableIntStateOf(-1) }

    // الصفحة بدون تواقيع، والتواقيع فوقها كعناصر تتحرك
    val base by produceState<Bitmap?>(null, page) {
        value = withContext(Dispatchers.Default) {
            val bg = Imaging.bitmap(storage, page.copy(stamps = emptyList()))
            val loaded = page.stamps.mapNotNull { s ->
                val img = runCatching { Imaging.decode(storage.file(s.file), 1400) }.getOrNull() ?: return@mapNotNull null
                val (x, y) = Imaging.center(s, bg.width, bg.height, img)
                Mark(s.file, img, x / bg.width, y / bg.height, s.scale, s.rotation)
            }
            val fresh = newMark?.let { (file, scale) ->
                runCatching { Imaging.decode(storage.file(file), 1400) }.getOrNull()?.let { Mark(file, it, 0.5f, 0.75f, scale, 0f) }
            }
            withContext(Dispatchers.Main) {
                marks.clear()
                marks.addAll(loaded)
                if (fresh != null) marks.add(fresh)
                selected = marks.lastIndex
            }
            bg
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding(),
    ) {
        Text(
            "اسحب بإصبع واحد وكبّر أو دوّر بإصبعين",
            color = Brand.Muted,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
        )

        Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            val bg = base
            if (bg == null) {
                CircularProgressIndicator(color = Brand.Accent)
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Canvas(bg, marks, selected) { selected = it }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onCancel) { Text("إلغاء", color = Brand.Text) }
            TextButton(
                onClick = {
                    if (selected in marks.indices) {
                        marks.removeAt(selected)
                        selected = marks.lastIndex
                    }
                },
                enabled = selected in marks.indices,
            ) { Text("حذف المحدد", color = Brand.Danger) }
            Box(Modifier.weight(1f))
            Button(
                onClick = {
                    onDone(marks.map { Stamp(file = it.file, scale = it.scale, cx = it.cx, cy = it.cy, rotation = it.rotation) })
                },
                enabled = base != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
                modifier = Modifier.height(48.dp),
            ) { Text("تم", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun Canvas(bg: Bitmap, marks: List<Mark>, selected: Int, onSelect: (Int) -> Unit) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }
        val s = min(boxW / bg.width, boxH / bg.height)
        val w = bg.width * s
        val h = bg.height * s
        val left = (boxW - w) / 2
        val top = (boxH - h) / 2
        val image = remember(bg) { bg.asImageBitmap() }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(marks.size) {
                    // لمسة على توقيع تحدده
                    detectTapGestures { at ->
                        val hit = marks.indices.reversed().firstOrNull { i ->
                            val m = marks[i]
                            val mw = m.scale * w
                            val mh = mw * m.image.height / m.image.width
                            // نرجع اللمسة لاتجاه التوقيع قبل الميلان
                            val dx = at.x - (left + m.cx * w)
                            val dy = at.y - (top + m.cy * h)
                            val r = Math.toRadians(-m.rotation.toDouble())
                            val lx = dx * cos(r) - dy * sin(r)
                            val ly = dx * sin(r) + dy * cos(r)
                            kotlin.math.abs(lx) <= mw / 2 + 24 && kotlin.math.abs(ly) <= mh / 2 + 24
                        }
                        onSelect(hit ?: -1)
                    }
                }
                .pointerInput(marks.size, selected) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val m = marks.getOrNull(selected) ?: return@detectTransformGestures
                        m.cx = (m.cx + pan.x / w).coerceIn(0f, 1f)
                        m.cy = (m.cy + pan.y / h).coerceIn(0f, 1f)
                        m.scale = (m.scale * zoom).coerceIn(0.05f, 1.2f)
                        m.rotation += rotation
                    }
                }
        ) {
            Image(image, null, Modifier.fillMaxSize())

            marks.forEachIndexed { i, m ->
                val mw = m.scale * w
                val mh = mw * m.image.height / m.image.width
                val bmp = remember(m.image) { m.image.asImageBitmap() }
                Image(
                    bmp,
                    null,
                    Modifier
                        .offset { IntOffset((left + m.cx * w - mw / 2).roundToInt(), (top + m.cy * h - mh / 2).roundToInt()) }
                        .size(with(density) { mw.toDp() }, with(density) { mh.toDp() })
                        .graphicsLayer { rotationZ = m.rotation }
                        .then(if (i == selected) Modifier.border(1.5.dp, Brand.Accent, RoundedCornerShape(4.dp)) else Modifier),
                )
            }
        }
    }
}
