package com.hajjaj.capro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.hajjaj.capro.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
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

    // الحبر ثابت للخلفية الداكنة
    // الداكن: طبقات متدرجة بلمسة زرقاء خفيفة، ونص أبيض غير حاد
    val Ink = Color(0xFF0F1115)
    // الفاتح رمادي ناعم بدل الأبيض الساطع حتى لا يرهق العين
    val Bg get() = if (dark) Color(0xFF0D1015) else Color(0xFFE8EBF0)
    val Surface get() = if (dark) Color(0xFF151A22) else Color(0xFFF3F5F8)
    val Raised get() = if (dark) Color(0xFF1D2430) else Color(0xFFDDE2E9)
    val Line get() = if (dark) Color(0xFF262E3A) else Color(0xFFCCD3DD)
    // لون التمييز: أزرق العدسة، وبالفاتح أزرق أعمق وأهدأ
    val Accent get() = if (dark) Color(0xFF4BA6D6) else Color(0xFF2B6E9E)
    // الكتابة فوق لون التمييز
    val OnAccent get() = if (dark) Color(0xFF0A1219) else Color.White
    val Lens get() = if (dark) Color(0xFF38BDF8) else Color(0xFF2B79AE)
    val Teal get() = if (dark) Color(0xFF45B8A9) else Color(0xFF2A8A7E)
    val Text get() = if (dark) Color(0xFFE6EAF0) else Color(0xFF1A2130)
    val Muted get() = if (dark) Color(0xFF939DAE) else Color(0xFF586274)
    val Danger get() = if (dark) Color(0xFFEF7069) else Color(0xFFBF3A30)
}

// خط الإسكندرية للعناوين
val Alexandria = FontFamily(
    Font(R.font.alexandria_medium, FontWeight.Medium),
    Font(R.font.alexandria_semibold, FontWeight.SemiBold),
    Font(R.font.alexandria_bold, FontWeight.Bold),
)

private val CaproType = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = Alexandria),
        displayMedium = t.displayMedium.copy(fontFamily = Alexandria),
        displaySmall = t.displaySmall.copy(fontFamily = Alexandria),
        headlineLarge = t.headlineLarge.copy(fontFamily = Alexandria),
        headlineMedium = t.headlineMedium.copy(fontFamily = Alexandria),
        headlineSmall = t.headlineSmall.copy(fontFamily = Alexandria),
        titleLarge = t.titleLarge.copy(fontFamily = Alexandria, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun CaproTheme(content: @Composable () -> Unit) {
    val scheme = if (Brand.dark) darkColorScheme(
            primary = Brand.Accent,
            onPrimary = Brand.OnAccent,
            secondary = Brand.Teal,
            onSecondary = Brand.OnAccent,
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
            primary = Brand.Accent,
            onPrimary = Brand.OnAccent,
            secondary = Brand.Teal,
            onSecondary = Brand.OnAccent,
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
        typography = CaproType,
        content = content,
    )
}

// رمز CAPro: عدسة بحلقة زرقاء، نفس أيقونة التطبيق
@Composable
fun CaproMark(size: Dp = 40.dp, tile: Boolean = true) {
    Image(painterResource(R.drawable.capro_icon), "CAPro", Modifier.size(size))
}

@Composable
fun CaproWordmark(size: TextUnit = 22.sp) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Brand.Text, fontWeight = FontWeight.Bold)) { append("CA") }
                withStyle(SpanStyle(color = Brand.Lens, fontWeight = FontWeight.Bold)) { append("Pro") }
            },
            fontSize = size,
            fontFamily = Alexandria,
        )
    }
}
