package com.hajjaj.capro.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import kotlinx.coroutines.launch

// الاستيراد بلا حد: الصور تروح لشاشة الترتيب، وملفات PDF تنحفظ مباشرة
@Composable
fun rememberSmartImporter(closeCurrent: Boolean = false): () -> Unit {
    val app = LocalApp.current
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        // من الكاميرا نرجع للمستندات أول
        if (closeCurrent) app.back()
        val (pdfs, images) = uris.partition {
            context.contentResolver.getType(it) == "application/pdf" || it.path.orEmpty().endsWith(".pdf", true)
        }
        if (pdfs.isNotEmpty()) app.scope.launch {
            val n = app.run("جار الاستيراد") { app.library.importFiles(pdfs) }
            if (n != null && n > 0 && images.isEmpty()) {
                Sounds.play(Sound.Success)
                app.message = "تم الحفظ في مجلد ملفات PDF"
            }
        }
        if (images.isNotEmpty()) app.open(Screen.Import(images))
    }
    val latest by rememberUpdatedState(launcher)
    return remember { { latest.launch(arrayOf("image/*", "application/pdf")) } }
}

// ترتيب الصور المستوردة ثم حفظها أو دمجها
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(picked: List<Uri>) {
    val app = LocalApp.current
    val items = remember { mutableStateListOf<Uri>().apply { addAll(picked) } }
    val gridState = rememberLazyGridState()
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    // صورة مختارة بانتظار صورة ثانية للتبديل
    var picked1 by remember { mutableStateOf<Int?>(null) }

    fun swap(a: Int, b: Int) {
        if (a == b || a !in items.indices || b !in items.indices) return
        val t = items[a]
        items[a] = items[b]
        items[b] = t
        Sounds.play(Sound.Tick)
    }

    val drag = rememberGridSwapState(gridState) { a, b -> picked1 = null; swap(a, b) }

    fun save(merge: Boolean) {
        val list = items.toList()
        app.back()
        app.scope.launch {
            val ok = app.run(if (merge) "جار دمج الصور" else "جار الاستيراد") {
                if (merge) app.library.mergeImages(list) else app.library.importFiles(list)
            }
            if (ok != null) {
                Sounds.play(Sound.Success)
                app.message = if (merge) "تم الدمج في ملف PDF واحد" else "تم الحفظ في مجلد صوري"
            }
        }
    }

    Scaffold(
        containerColor = Brand.Bg,
        topBar = {
            TopAppBar(
                title = { Text("${items.size} صورة") },
                navigationIcon = { IconButton({ app.back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "رجوع") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Bg),
            )
        },
        bottomBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brand.Surface)
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { save(merge = false) },
                    enabled = items.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) { Text("حفظ في صوري", color = Brand.Text) }
                Button(
                    onClick = { save(merge = true) },
                    enabled = items.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
                ) { Text("دمج في PDF", fontWeight = FontWeight.Bold) }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Text(
                if (picked1 != null) "اختر الصورة التي تريد تبديل مكانها مع الصورة ${picked1!! + 1}"
                else "اسحب الصورة فوق أخرى لتبديل مكانيهما أو المس صورتين بالتتابع",
                color = Brand.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { gridOrigin = it.positionInRoot() }
                    .gridSwapContainer(drag),
                columns = GridCells.Adaptive(104.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(items, key = { _, u -> u.toString() }) { i, uri ->
                    val number = i + 1
                    val lifted = drag.from == i
                    val marked = drag.target == i || picked1 == i
                    Box(
                        Modifier
                            .gridSwapItem(drag, i) { gridOrigin }
                            .aspectRatio(3f / 4f)
                            .graphicsLayer { alpha = if (lifted) 0.3f else 1f }
                            .clip(RoundedCornerShape(12.dp))
                            .border(3.dp, if (marked) Brand.Accent else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable {
                                val first = picked1
                                when (first) {
                                    null -> picked1 = i
                                    i -> picked1 = null
                                    else -> { picked1 = null; swap(first, i) }
                                }
                            }
                    ) {
                        UriThumb(uri, Modifier.fillMaxSize())
                        run {
                            Box(
                                Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(26.dp)
                                    .background(Brand.Accent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { Text("$number", color = Brand.OnAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        }
                        if (!lifted) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .clickable { picked1 = null; items.remove(uri) },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Close, "إزالة", tint = Color.White, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
            // الصورة المسحوبة تتبع الإصبع
            drag.from?.let { f ->
                items.getOrNull(f)?.let { uri ->
                    val d = LocalDensity.current
                    val w = drag.size.width
                    val h = drag.size.height
                    Box(
                        Modifier
                            .align(AbsoluteAlignment.TopLeft)
                            .absoluteOffset { IntOffset((drag.pointer.x - w / 2).toInt(), (drag.pointer.y - h / 2).toInt()) }
                            .size(with(d) { w.toDp() }, with(d) { h.toDp() })
                            .graphicsLayer { scaleX = 1.08f; scaleY = 1.08f; shadowElevation = 24f }
                            .clip(RoundedCornerShape(12.dp))
                            .border(3.dp, Brand.Accent, RoundedCornerShape(12.dp))
                    ) {
                        UriThumb(uri, Modifier.fillMaxSize())
                        Box(
                            Modifier.align(Alignment.TopStart).padding(6.dp).size(26.dp).background(Brand.Accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("${f + 1}", color = Brand.OnAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            }
        }
    }
}
