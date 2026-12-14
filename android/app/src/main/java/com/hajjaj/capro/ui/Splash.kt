package com.hajjaj.capro.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2

// شاشة البداية: الشعار يرتسم، وبعده الاسم
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val done by rememberUpdatedState(onDone)
    val glow = remember { Animatable(0f) }
    val arc = remember { Animatable(0f) }
    val kaf = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val line = remember { Animatable(0f) }
    val by = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { glow.animateTo(1f, tween(1400, easing = LinearOutSlowInEasing)) }
        launch { arc.animateTo(1f, tween(1100, delayMillis = 200, easing = FastOutSlowInEasing)) }
        launch { kaf.animateTo(1f, tween(600, delayMillis = 900, easing = FastOutSlowInEasing)) }
        launch { delay(850); Sounds.play(Sound.Splash) }
        launch { name.animateTo(1f, tween(700, delayMillis = 1300, easing = FastOutSlowInEasing)) }
        launch { line.animateTo(1f, tween(700, delayMillis = 1800, easing = FastOutSlowInEasing)) }
        launch { by.animateTo(1f, tween(900, delayMillis = 2400, easing = LinearOutSlowInEasing)) }
        delay(4000)
        done()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brand.Ink),
        contentAlignment = Alignment.Center,
    ) {
        // توهج ذهبي خفيف خلف الشعار
        Canvas(Modifier.fillMaxSize().alpha(glow.value)) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Brand.Gold.copy(alpha = 0.18f), Brand.Gold.copy(alpha = 0f)),
                    center = Offset(size.width / 2, size.height * 0.44f),
                    radius = size.minDimension * 0.6f,
                ),
                center = Offset(size.width / 2, size.height * 0.44f),
                radius = size.minDimension * 0.6f,
            )
        }

        // توقيع المطور في الأسفل
        Text(
            "By Ahmed Hajjaj",
            color = Brand.Muted.copy(alpha = 0.7f),
            fontSize = 12.sp,
            letterSpacing = 1.5.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .alpha(by.value),
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AnimatedMark(arc.value, kaf.value)
            Spacer(Modifier.height(28.dp))
            Box(
                Modifier.graphicsLayer {
                    alpha = name.value
                    translationY = (1f - name.value) * 24.dp.toPx()
                }
            ) { CaproWordmark(40.sp) }
            Spacer(Modifier.height(10.dp))
            Text(
                "الماسح الذكي للمستندات العربية",
                color = Brand.Muted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.graphicsLayer {
                    alpha = line.value
                    translationY = (1f - line.value) * 16.dp.toPx()
                },
            )
        }
    }
}

// القوس يرتسم، والكاف تطلع بعده
@Composable
private fun AnimatedMark(arcProgress: Float, kafProgress: Float) {
    val size = 132.dp
    val fontSize = with(LocalDensity.current) { (size * 0.4f).toSp() }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val u = this.size.width / 48f
            val start = Math.toDegrees(atan2(-10.0, 9.8)).toFloat()
            val sweep = -(360f + 2 * start) * arcProgress
            drawArc(
                color = Brand.Text,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset((25.2f - 14f) * u, (24f - 14f) * u),
                size = Size(28f * u, 28f * u),
                style = Stroke(width = 4.5f * u, cap = StrokeCap.Round),
            )
        }
        Text(
            "ك",
            color = Brand.Gold,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .alpha(kafProgress)
                .scale(0.6f + 0.4f * kafProgress),
        )
    }
}
