package com.hajjaj.capro.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.hajjaj.capro.R
import kotlin.math.ceil

// ألوان العلامة المائية
private val inks = listOf(
    Color(0xFF8A919E) to "رمادي",
    Color(0xFFC62828) to "أحمر",
    Color(0xFF1565C0) to "أزرق",
    Color(0xFF111111) to "أسود",
)

// العلامة المائية: نص يكتبه المستخدم بلون وشفافية، ثم يتحرك مثل التوقيع
@Composable
fun WatermarkDialog(pages: Int, onDismiss: () -> Unit, onDone: (Bitmap, Boolean) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var ink by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(35) }
    var all by remember { mutableStateOf(false) }
    val opacity = level / 100f
    val color = inks[ink].first

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Brand.Surface,
        title = { Text("علامة مائية", fontFamily = Alexandria, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    singleLine = true,
                    placeholder = { Text("مثل نسخة للاطلاع فقط") },
                    modifier = Modifier.fillMaxWidth(),
                )
                // معاينة
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text.ifBlank { "معاينة" },
                        color = color,
                        modifier = Modifier.graphicsLayer { alpha = opacity },
                        fontFamily = Alexandria,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("اللون", color = Brand.Muted, modifier = Modifier.padding(end = 4.dp))
                    inks.forEachIndexed { i, (c, name) ->
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(3.dp, if (i == ink) Brand.Accent else Color.Transparent, CircleShape)
                                .clickable { ink = i },
                        ) { Text(name, color = Color.Transparent, fontSize = 1.sp) }
                    }
                }
                OpacityCounter(level) { level = it }
                // خيار اختياري: نفس العلامة بنفس المكان على كل الصفحات
                if (pages > 1) Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { all = !all }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("تطبيق على كل الصفحات", fontWeight = FontWeight.SemiBold)
                        Text("$pages صفحات بنفس المكان والحجم", fontSize = 12.sp, color = Brand.Muted)
                    }
                    Switch(
                        checked = all,
                        onCheckedChange = { all = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Brand.Accent, checkedThumbColor = Brand.OnAccent),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onDone(watermarkBitmap(context, text.trim(), color.copy(alpha = opacity).toArgb()), all) },
                enabled = text.isNotBlank(),
            ) { Text("إضافة") }
        },
        dismissButton = { TextButton(onDismiss) { Text("إلغاء") } },
    )
}

// عداد الشفافية من 1 إلى 100: زر ناقص وزائد مع ضغط مستمر، وشريط للتغيير السريع
@Composable
private fun OpacityCounter(value: Int, onChange: (Int) -> Unit) {
    val current by rememberUpdatedState(value)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brand.Raised)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("درجة الظهور", color = Brand.Muted, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−") { onChange((current - 1).coerceAtLeast(1)) }
            Text(
                "$value",
                fontFamily = Alexandria,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                color = Brand.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 86.dp),
            )
            StepButton("+") { onChange((current + 1).coerceAtMost(100)) }
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(1, 100)) },
            valueRange = 1f..100f,
            colors = SliderDefaults.colors(thumbColor = Brand.Accent, activeTrackColor = Brand.Accent, inactiveTrackColor = Brand.Line),
        )
        Row(Modifier.fillMaxWidth()) {
            Text("1", color = Brand.Muted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("100", color = Brand.Muted, fontSize = 12.sp)
        }
    }
}

// زر يكرر الخطوة طالما الإصبع ضاغط
@Composable
private fun StepButton(label: String, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Brand.Surface)
            .border(1.dp, Brand.Line, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    step()
                    val job = kotlinx.coroutines.MainScope().launch {
                        delay(400)
                        while (true) {
                            step()
                            delay(60)
                        }
                    }
                    waitForUpOrCancellation()
                    job.cancel()
                }
            },
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Brand.Accent) }
}

// النص يُرسم بصورة شفافة الخلفية بدقة عالية حتى يبقى واضحا عند التكبير
fun watermarkBitmap(context: Context, text: String, argb: Int): Bitmap {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = runCatching { ResourcesCompat.getFont(context, R.font.alexandria_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        textSize = 160f
        // اللون كامل، والشفافية تنطبق على الطبقة كلها حتى لا تغمق نقاط اتصال الحروف
        color = argb or (0xFF shl 24)
    }
    val fm = paint.fontMetrics
    val pad = 24f
    val w = ceil(paint.measureText(text) + pad * 2).toInt().coerceAtLeast(1)
    val h = ceil(fm.descent - fm.ascent + pad * 2).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.saveLayerAlpha(null, (argb ushr 24) and 0xFF)
    canvas.drawText(text, pad, pad - fm.ascent, paint)
    canvas.restore()
    return bmp
}
