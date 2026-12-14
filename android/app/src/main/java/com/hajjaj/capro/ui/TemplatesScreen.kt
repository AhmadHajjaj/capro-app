package com.hajjaj.capro.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.data.DocKind
import com.hajjaj.capro.data.Library
import com.hajjaj.capro.data.templates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

// القوالب
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen() {
    val app = LocalApp.current

    Scaffold(
        containerColor = Brand.Ink,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("القوالب") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Ink)) },
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(300.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(pad),
        ) {
            items(templates, key = { it.id }) { t ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .card()
                        .clickable { app.open(Screen.Fill(t.id)) }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(Brand.Raised, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.Dashboard, null, tint = Brand.Gold, modifier = Modifier.size(20.dp)) }
                        Spacer(Modifier.width(12.dp))
                        Text(t.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        t.slots.joinToString(" · ") { it.label },
                        color = Brand.Muted,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// تعبئة قالب معاملة
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateFillScreen(templateId: String) {
    val app = LocalApp.current
    val template = remember(templateId) { templates.first { it.id == templateId } }

    // مسودة مؤقتة، تنحذف بعد الحفظ أو عند التشغيل التالي
    val draft = remember { UUID.randomUUID().toString() }
    val filled = remember { mutableStateMapOf<Int, List<String>>() }
    var choosing by remember { mutableStateOf<Int?>(null) }
    var active by remember { mutableStateOf(0) }
    var confirmPartial by remember { mutableStateOf(false) }

    val done = filled.values.count { it.isNotEmpty() }

    fun fill(i: Int, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val slot = template.slots[i]
        val filter = app.filter
        app.scope.launch {
            val outputs = app.run("نجهّز «${slot.label}»…") {
                withContext(Dispatchers.Default) {
                    var originals = app.library.expand(uris, draft)
                    if (slot.mode.onA4) originals = listOf(Imaging.composeA4(app.library.storage, originals.take(slot.mode.maxPages), draft))
                    originals.map { app.library.renderNew(it, filter, draft).output }
                }
            }
            if (outputs != null) filled[i] = outputs
        }
    }

    val scanner = rememberScanner { fill(active, it) }
    val importer = rememberImporter { fill(active, it) }

    fun finish() {
        val files = template.slots.indices.flatMap { filled[it].orEmpty() }.map { app.library.storage.file(it) }
        app.scope.launch {
            val doc = app.run("نجمع الملف…") {
                app.library.merge(files, "${template.title} ${Library.stamp()}", DocKind.Template)
            }
            if (doc != null) {
                app.library.storage.removeFolder(draft)
                app.back()
                app.open(Screen.Editor(doc.id))
            }
        }
    }

    Scaffold(
        containerColor = Brand.Ink,
        topBar = {
            TopAppBar(
                title = { Text(template.title) },
                navigationIcon = { IconButton({ app.back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "رجوع") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Ink),
            )
        },
        bottomBar = {
            Button(
                onClick = { if (done < template.slots.size) confirmPartial = true else finish() },
                enabled = done > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Gold, contentColor = Brand.Ink),
            ) { Text("تجميع في ملف واحد", fontWeight = FontWeight.Bold) }
        },
    ) { pad ->
        LazyColumn(
            Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(Modifier.padding(bottom = 8.dp)) {
                    Text("$done من ${template.slots.size}", color = Brand.Muted)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { done.toFloat() / template.slots.size },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                        color = Brand.Gold,
                        trackColor = Brand.Raised,
                    )
                }
            }
            itemsIndexed(template.slots) { i, slot ->
                val ready = filled[i].orEmpty().isNotEmpty()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .card(16)
                        .clickable { choosing = i }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (ready) {
                        Thumb(app.library.storage.file(filled[i]!!.first()), Modifier.size(40.dp, 52.dp).clip(RoundedCornerShape(6.dp)), maxSide = 160)
                    } else {
                        Box(
                            Modifier
                                .size(40.dp, 52.dp)
                                .background(Brand.Raised, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.Add, null, tint = Brand.Gold) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(slot.label, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (ready) "جاهز · اضغط للاستبدال" else slot.mode.hint,
                            fontSize = 13.sp,
                            color = if (ready) Brand.Teal else Brand.Muted,
                        )
                    }
                    Icon(
                        if (ready) Icons.Outlined.CheckCircle else Icons.Outlined.ChevronLeft,
                        null,
                        tint = if (ready) Brand.Teal else Brand.Muted,
                    )
                }
            }
        }
    }

    choosing?.let { i ->
        ModalBottomSheet(onDismissRequest = { choosing = null }, containerColor = Brand.Surface) {
            Column(Modifier.padding(bottom = 24.dp)) {
                Text(template.slots[i].label, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                MenuRow(template.slots[i].mode.icon, "تصوير") {
                    active = i
                    choosing = null
                    scanner(template.slots[i].mode)
                }
                MenuRow(Icons.Outlined.UploadFile, "من الملفات") {
                    active = i
                    choosing = null
                    importer()
                }
            }
        }
    }

    if (confirmPartial) {
        Confirm(
            "باقي ${template.slots.size - done} من المستندات",
            "تبي تحفظ الملف بالموجود؟",
            action = "احفظ",
            onDismiss = { confirmPartial = false },
        ) { finish() }
    }
}
