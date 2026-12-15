package com.hajjaj.capro.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import kotlinx.coroutines.launch

private class Intro(val icon: ImageVector, val title: String, val body: String)

// التعريف: يظهر مرة وحدة عند أول تشغيل
private val intro = listOf(
    Intro(Icons.Outlined.DocumentScanner, "مسح ذكي", "صور المستند ويضبط التطبيق الحواف والأبعاد تلقائيا"),
    Intro(Icons.Outlined.Draw, "توقيع وختم وقوالب", "وقع على مستنداتك وأضف ختمك وجهز معاملاتك بخطوات واضحة"),
    Intro(Icons.Outlined.Lock, "خصوصية تامة", "كل المعالجة على جهازك ويمكنك قفل التطبيق بالبصمة"),
)

@Composable
fun WelcomeScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { intro.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == intro.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(Brand.Bg)
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CaproWordmark(22.sp)
            Spacer(Modifier.weight(1f))
            if (!last) TextButton(onDone) { Text("تخطي", color = Brand.Muted) }
        }

        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i ->
            val item = intro[i]
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .size(132.dp)
                        .background(Brand.Accent.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(92.dp).background(Brand.Accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(item.icon, null, tint = Brand.OnAccent, modifier = Modifier.size(44.dp)) }
                }
                Spacer(Modifier.height(36.dp))
                Text(item.title, fontSize = 26.sp, fontFamily = Alexandria, fontWeight = FontWeight.Bold, color = Brand.Text)
                Spacer(Modifier.height(12.dp))
                Text(
                    item.body,
                    fontSize = 16.sp,
                    color = Brand.Muted,
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp,
                    modifier = Modifier.widthIn(max = 320.dp),
                )
            }
        }

        // مؤشر الصفحات
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 24.dp)) {
            intro.indices.forEach { i ->
                val on = i == pager.currentPage
                val w by animateDpAsState(if (on) 26.dp else 8.dp, label = "dot")
                val c by animateColorAsState(if (on) Brand.Accent else Brand.Line, label = "dot")
                Box(Modifier.height(8.dp).width(w).background(c, RoundedCornerShape(50)))
            }
        }

        Button(
            onClick = {
                if (last) {
                    Sounds.play(Sound.Success)
                    onDone()
                } else {
                    Sounds.play(Sound.Tick)
                    scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }
            },
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
        ) {
            if (last) Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(20.dp))
            if (last) Spacer(Modifier.width(8.dp))
            Text(if (last) "ابدأ الآن" else "التالي", fontFamily = Alexandria, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        }
    }
}
