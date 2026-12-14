package com.hajjaj.capro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2

// ألوان الهوية
object Brand {
    val Ink = Color(0xFF0B0E14)
    val Surface = Color(0xFF121722)
    val Raised = Color(0xFF1A2030)
    val Line = Color(0xFF222936)
    val Gold = Color(0xFFF2B544)
    val Teal = Color(0xFF3CC9B8)
    val Text = Color(0xFFF3F5F9)
    val Muted = Color(0xFFAEB6C6)
    val Danger = Color(0xFFFF6B6B)
}

@Composable
fun CaproTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Brand.Gold,
            onPrimary = Brand.Ink,
            secondary = Brand.Teal,
            onSecondary = Brand.Ink,
            background = Brand.Ink,
            onBackground = Brand.Text,
            surface = Brand.Surface,
            onSurface = Brand.Text,
            surfaceVariant = Brand.Raised,
            onSurfaceVariant = Brand.Muted,
            surfaceContainer = Brand.Surface,
            surfaceContainerHigh = Brand.Raised,
            outline = Brand.Line,
            outlineVariant = Brand.Line,
            error = Brand.Danger,
        ),
        content = content,
    )
}

// رمز CAPro: حرف C يحضن «ك»
@Composable
fun CaproMark(size: Dp = 40.dp, tile: Boolean = true) {
    val inner = if (tile) size * 0.72f else size
    val mark = @Composable {
        Box(Modifier.size(inner), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(inner)) {
                val u = this.size.width / 48f
                val start = Math.toDegrees(atan2(-10.0, 9.8)).toFloat()
                drawArc(
                    color = Brand.Text,
                    startAngle = start,
                    sweepAngle = -(360f + 2 * start),
                    useCenter = false,
                    topLeft = Offset((25.2f - 14f) * u, (24f - 14f) * u),
                    size = Size(28f * u, 28f * u),
                    style = Stroke(width = 4.5f * u, cap = StrokeCap.Round),
                )
            }
            val fontSize = with(LocalDensity.current) { (inner * 0.4f).toSp() }
            Text("ك", color = Brand.Gold, fontSize = fontSize, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = inner * 0.04f))
        }
    }

    if (!tile) {
        mark()
        return
    }
    Box(
        Modifier
            .size(size)
            .background(Brand.Ink, RoundedCornerShape(size * 0.26f))
            .border(1.dp, Brand.Line, RoundedCornerShape(size * 0.26f)),
        contentAlignment = Alignment.Center,
    ) { mark() }
}

@Composable
fun CaproWordmark(size: TextUnit = 22.sp) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Brand.Text, fontWeight = FontWeight.Bold)) { append("CA") }
                withStyle(SpanStyle(color = Brand.Gold, fontWeight = FontWeight.Medium)) { append("Pro") }
            },
            fontSize = size,
        )
    }
}
