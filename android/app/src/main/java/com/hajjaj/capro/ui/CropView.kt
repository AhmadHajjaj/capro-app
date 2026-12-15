package com.hajjaj.capro.ui

import android.graphics.Bitmap
import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hajjaj.capro.core.Crop
import com.hajjaj.capro.core.Imaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.min

// شاشة القص: أربع زوايا تنسحب
@Composable
fun CropView(source: File, onCancel: () -> Unit, turns: Int = 0, autoDetect: Boolean = true, onDone: (File) -> Unit) {
    val scope = rememberCoroutineScope()
    val corners = remember { mutableStateListOf<PointF>() }
    var saving by remember { mutableStateOf(false) }

    val bitmap by produceState<Bitmap?>(null, source) {
        value = withContext(Dispatchers.IO) {
            runCatching { Imaging.decode(source) }.getOrNull()?.let { raw ->
                // نعرض الصفحة بنفس تدويرها في المحرر
                if (turns % 4 == 0) raw else android.graphics.Bitmap.createBitmap(
                    raw, 0, 0, raw.width, raw.height, android.graphics.Matrix().apply { postRotate(90f * (turns % 4)) }, true,
                )
            }?.also { bmp ->
                // الصفحة المقصوصة سابقاً تبدأ كاملة، والصورة الجديدة تنكشف حوافها
                val found = if (autoDetect) Crop.detect(bmp) else Crop.full()
                withContext(Dispatchers.Main) { corners.clear(); corners.addAll(found) }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding(),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            val bmp = bitmap
            if (bmp == null || corners.size < 4) {
                CircularProgressIndicator(color = Brand.Accent)
            } else {
                // اتجاه الرسم ثابت حتى ما تنعكس الإحداثيات
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    CropArea(bmp, corners)
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onCancel) { Text("إعادة التصوير", color = Brand.Text) }
            TextButton({ corners.clear(); corners.addAll(Crop.full()) }) { Text("الكل", color = Brand.Text) }
            TextButton({ bitmap?.let { corners.clear(); corners.addAll(Crop.detect(it)) } }) { Text("تلقائي", color = Brand.Text) }
            Box(Modifier.weight(1f))
            Button(
                onClick = {
                    val bmp = bitmap ?: return@Button
                    saving = true
                    scope.launch {
                        val out = withContext(Dispatchers.Default) {
                            val dir = File(source.parentFile, "crop").apply { mkdirs() }
                            Crop.apply(bmp, corners.toList(), File(dir, "${UUID.randomUUID()}.jpg"))
                        }
                        saving = false
                        onDone(out)
                    }
                },
                enabled = !saving && bitmap != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
                modifier = Modifier.height(48.dp),
            ) { Text("تم", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun CropArea(bmp: Bitmap, corners: MutableList<PointF>) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }
        val s = min(boxW / bmp.width, boxH / bmp.height)
        val w = bmp.width * s
        val h = bmp.height * s
        val left = (boxW - w) / 2
        val top = (boxH - h) / 2
        val image = remember(bmp) { bmp.asImageBitmap() }
        var dragging by remember { mutableStateOf(-1) }

        Image(image, null, Modifier.fillMaxSize())

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(bmp) {
                    detectDragGestures(
                        onDragStart = { at ->
                            // أقرب زاوية للإصبع
                            dragging = corners.indices.minByOrNull { i ->
                                hypot(left + corners[i].x * w - at.x, top + corners[i].y * h - at.y)
                            } ?: -1
                        },
                        onDrag = { change, delta ->
                            change.consume()
                            if (dragging >= 0) {
                                val c = corners[dragging]
                                corners[dragging] = PointF(
                                    (c.x + delta.x / w).coerceIn(0f, 1f),
                                    (c.y + delta.y / h).coerceIn(0f, 1f),
                                )
                            }
                        },
                        onDragEnd = { dragging = -1 },
                    )
                }
        ) {
            val pts = corners.map { Offset(left + it.x * w, top + it.y * h) }
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(path, Brand.Accent.copy(alpha = 0.12f))
            drawPath(path, Brand.Accent, style = Stroke(width = 2.dp.toPx()))
            pts.forEachIndexed { i, p ->
                drawCircle(Color.White, radius = if (i == dragging) 16.dp.toPx() else 12.dp.toPx(), center = p)
                drawCircle(Brand.Accent, radius = if (i == dragging) 12.dp.toPx() else 8.dp.toPx(), center = p)
            }
        }
    }
}
