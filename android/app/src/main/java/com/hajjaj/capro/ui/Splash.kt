package com.hajjaj.capro.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.R
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val SplashBg = Color(0xFF0F1115)
private val LensBlue = Color(0xFF38BDF8)
private val LensDeep = Color(0xFF0EA5E9)

// شاشة البداية: العدسة تظهر، الحلقة الزرقاء ترتسم، ثم يلمع الفلاش والاسم
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val done by rememberUpdatedState(onDone)
    val glow = remember { Animatable(0f) }
    val lens = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val line = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { glow.animateTo(1f, tween(1400, easing = LinearOutSlowInEasing)) }
        launch { lens.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
        launch { ring.animateTo(1f, tween(1000, delayMillis = 300, easing = FastOutSlowInEasing)) }
        launch { delay(850); Sounds.play(Sound.Splash) }
        launch {
            delay(1250)
            flash.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        }
        launch { name.animateTo(1f, tween(700, delayMillis = 1000, easing = FastOutSlowInEasing)) }
        launch { line.animateTo(1f, tween(700, delayMillis = 1800, easing = FastOutSlowInEasing)) }
        delay(4000)
        done()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(SplashBg),
        contentAlignment = Alignment.Center,
    ) {
        // توهج أزرق خفيف خلف العدسة
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = glow.value }) {
            val c = Offset(size.width / 2, size.height * 0.45f)
            val r = size.minDimension * 0.62f
            drawCircle(Brush.radialGradient(listOf(LensBlue.copy(alpha = 0.16f), Color.Transparent), c, r), r, c)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val s = 240.dp
            Box(Modifier.size(s), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(R.drawable.capro_lens),
                    null,
                    Modifier
                        .size(s)
                        .graphicsLayer {
                            alpha = lens.value
                            val k = 0.86f + 0.14f * lens.value
                            scaleX = k
                            scaleY = k
                        },
                )
                Canvas(Modifier.size(s)) {
                    val u = size.width / 432f
                    val c = Offset(size.width / 2, size.height / 2)
                    val r = 183f * u
                    drawRing(c, r, u, ring.value)
                    if (flash.value > 0f) {
                        val a = Math.toRadians(-45.0)
                        drawFlare(Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()), u, flash.value)
                    }
                }
                Image(
                    painterResource(R.drawable.capro_text),
                    "CAPro",
                    Modifier
                        .size(s * (272f / 432f), s * (112f / 432f))
                        .graphicsLayer {
                            alpha = name.value
                            val k = 0.9f + 0.1f * name.value
                            scaleX = k
                            scaleY = k
                        },
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "الماسح الذكي للمستندات العربية",
                color = Color(0xFFAEB6C6),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.graphicsLayer {
                    alpha = line.value
                    translationY = (1f - line.value) * 16.dp.toPx()
                },
            )
        }
    }
}

// الحلقة ترتسم من مكان الفلاش وترجع له
private fun DrawScope.drawRing(c: Offset, r: Float, u: Float, p: Float) {
    if (p <= 0f) return
    val tl = Offset(c.x - r, c.y - r)
    val sz = Size(r * 2, r * 2)
    val sweep = 360f * p
    drawArc(LensBlue.copy(alpha = 0.28f), -45f, sweep, false, tl, sz, style = Stroke(16f * u, cap = StrokeCap.Round))
    drawArc(LensBlue.copy(alpha = 0.45f), -45f, sweep, false, tl, sz, style = Stroke(9f * u, cap = StrokeCap.Round))
    drawArc(
        Brush.sweepGradient(listOf(LensBlue, LensDeep, LensBlue), c),
        -45f, sweep, false, tl, sz, style = Stroke(5f * u, cap = StrokeCap.Round),
    )
}

// نجمة الفلاش: نواة بيضاء وأشعة متقاطعة وتوهج
private fun DrawScope.drawFlare(at: Offset, u: Float, p: Float) {
    val k = p.coerceAtLeast(0f)
    translate(at.x, at.y) {
        drawCircle(
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.95f),
                0.25f to Color(0xFFBFE9FF).copy(alpha = 0.55f),
                1f to LensBlue.copy(alpha = 0f),
                center = Offset.Zero,
                radius = 46f * u * k,
            ),
            46f * u * k,
            Offset.Zero,
        )
        rotate((1f - k) * 45f, Offset.Zero) {
            for ((ang, ln, w) in listOf(Triple(0f, 52f, 2.6f), Triple(90f, 52f, 2.6f), Triple(45f, 26f, 1.6f), Triple(135f, 26f, 1.6f))) {
                rotate(ang, Offset.Zero) {
                    val l = ln * u * k
                    val h = w * u
                    drawPath(Path().apply { moveTo(-l, 0f); lineTo(0f, -h); lineTo(l, 0f); lineTo(0f, h); close() }, Color.White.copy(alpha = 0.95f))
                }
            }
        }
        drawCircle(Color.White, 5.5f * u * k.coerceAtMost(1.2f), Offset.Zero)
    }
}
