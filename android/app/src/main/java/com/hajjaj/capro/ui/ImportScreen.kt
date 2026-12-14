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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
    // ترتيب جديد باللمس: الصورة اللي تلمسها تاخذ الرقم التالي
    val tapped = remember { mutableStateListOf<Uri>() }
    var ordering by remember { mutableStateOf(false) }

    fun finishOrdering() {
        val rest = items.filter { it !in tapped }
        items.clear()
        items.addAll(tapped + rest)
        tapped.clear()
        ordering = false
    }

    fun save(merge: Boolean) {
        if (ordering) finishOrdering()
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
        containerColor = Brand.Ink,
        topBar = {
            TopAppBar(
                title = { Text("${items.size} صورة") },
                navigationIcon = { IconButton({ app.back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "رجوع") } },
                actions = {
                    if (ordering) {
                        TextButton(::finishOrdering) { Text("اعتماد الترتيب", color = Brand.Gold, fontWeight = FontWeight.Bold) }
                    } else {
                        TextButton({ tapped.clear(); ordering = true }) { Text("ترتيب جديد", color = Brand.Gold) }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Ink),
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
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Gold, contentColor = Brand.Ink),
                ) { Text("دمج في PDF", fontWeight = FontWeight.Bold) }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Text(
                if (ordering) "المس الصور بالترتيب الذي تريده" else "هذا ترتيب الصور في الملف",
                color = Brand.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(items, key = { _, u -> u.toString() }) { i, uri ->
                    val number = if (ordering) tapped.indexOf(uri).takeIf { it >= 0 }?.plus(1) else i + 1
                    val on = !ordering || number != null
                    Box(
                        Modifier
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, if (ordering && number != null) Brand.Gold else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable(enabled = ordering) {
                                if (uri in tapped) tapped.remove(uri) else tapped.add(uri)
                            }
                    ) {
                        UriThumb(uri, Modifier.fillMaxSize())
                        if (!on) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
                        if (number != null) {
                            Box(
                                Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(26.dp)
                                    .background(Brand.Gold, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { Text("$number", color = Brand.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        }
                        if (!ordering) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .clickable { items.remove(uri) },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Close, "إزالة", tint = Color.White, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}
