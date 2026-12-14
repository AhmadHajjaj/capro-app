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
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

// ألوان الهوية، بنسخة داكنة وفاتحة
object Brand {
    var dark by mutableStateOf(true)

    // الحبر ثابت: لون الكتابة فوق الذهبي
    val Ink = Color(0xFF0B0E14)
    val Bg get() = if (dark) Ink else Color(0xFFF4F5F8)
    val Surface get() = if (dark) Color(0xFF121722) else Color(0xFFFFFFFF)
    val Raised get() = if (dark) Color(0xFF1A2030) else Color(0xFFEDEFF4)
    val Line get() = if (dark) Color(0xFF222936) else Color(0xFFDCE0E8)
    val Gold get() = if (dark) Color(0xFFF2B544) else Color(0xFFE0A22E)
    val Teal get() = if (dark) Color(0xFF3CC9B8) else Color(0xFF1F9E8F)
    val Text get() = if (dark) Color(0xFFF3F5F9) else Color(0xFF131824)
    val Muted get() = if (dark) Color(0xFFAEB6C6) else Color(0xFF5C6577)
    val Danger get() = if (dark) Color(0xFFFF6B6B) else Color(0xFFD64242)
}

@Composable
fun CaproTheme(content: @Composable () -> Unit) {
    val scheme = if (Brand.dark) darkColorScheme(
            primary = Brand.Gold,
            onPrimary = Brand.Ink,
            secondary = Brand.Teal,
            onSecondary = Brand.Ink,
            background = Brand.Bg,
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
        ) else lightColorScheme(
            primary = Brand.Gold,
            onPrimary = Brand.Ink,
            secondary = Brand.Teal,
            onSecondary = Brand.Ink,
            background = Brand.Bg,
            onBackground = Brand.Text,
            surface = Brand.Surface,
            onSurface = Brand.Text,
            surfaceVariant = Brand.Raised,
            onSurfaceVariant = Brand.Muted,
            surfaceContainer = Brand.Surface,
            surfaceContainerLow = Brand.Surface,
            surfaceContainerHigh = Brand.Surface,
            surfaceContainerHighest = Brand.Raised,
            outline = Brand.Line,
            outlineVariant = Brand.Line,
            error = Brand.Danger,
        )
    MaterialTheme(
        colorScheme = scheme,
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
            .background(Brand.Bg, RoundedCornerShape(size * 0.26f))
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
