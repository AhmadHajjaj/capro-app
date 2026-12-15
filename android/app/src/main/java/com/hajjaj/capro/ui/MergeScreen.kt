package com.hajjaj.capro.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import com.hajjaj.capro.data.ScanDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private data class MergeItem(val file: File, val label: String, val id: String = UUID.randomUUID().toString())

// دمج PDF
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeScreen() {
    val app = LocalApp.current
    val items = remember { mutableStateListOf<MergeItem>() }
    var title by remember { mutableStateOf("ملف مدمج") }
    var picking by remember { mutableStateOf(false) }

    // الملفات الخارجية تتحول صفحات مؤقتة
    val importer = rememberImporter { uris: List<Uri> ->
        app.scope.launch {
            val added = app.run("جار قراءة الملفات") {
                withContext(Dispatchers.Default) {
                    val temp = UUID.randomUUID().toString()
                    app.library.expand(uris, temp).mapIndexed { i, rel ->
                        MergeItem(app.library.storage.file(rel), "ملف ${i + 1}")
                    }
                }
            }
            if (added != null) items += added
        }
    }

    Scaffold(
        containerColor = Brand.Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(title = { Text("دمج PDF") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Bg))
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton({ picking = true }, Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Outlined.Folder, null)
                    Spacer(Modifier.width(8.dp))
                    Text("من مستنداتي")
                }
                OutlinedButton({ importer() }, Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Outlined.UploadFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text("من الملفات")
                }
            }

            if (items.isEmpty()) {
                Text(
                    "اختر المستندات أو ملفات PDF ثم رتبها وادمجها في ملف واحد",
                    color = Brand.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 80.dp),
                )
            } else {
                val listState = rememberLazyListState()
                val drag = rememberDragState(listState) { from, to -> items.add(to, items.removeAt(from)) }
                Text("اضغط مطولا على الصفحة واسحبها لتغيير الترتيب", fontSize = 12.sp, color = Brand.Muted, modifier = Modifier.padding(top = 12.dp))
                LazyColumn(
                    Modifier.weight(1f).dragContainer(drag),
                    state = listState,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(items, key = { _, it -> it.id }) { i, item ->
                        Row(
                            Modifier
                                .dragItem(drag, i)
                                .fillMaxWidth()
                                .card(16)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Thumb(item.file, Modifier.size(40.dp, 52.dp).clip(RoundedCornerShape(6.dp)), maxSide = 160)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("صفحة ${i + 1}", fontSize = 12.sp, color = Brand.Muted)
                            }
                            IconButton({ items.removeAt(i) }) { Icon(Icons.Outlined.Close, "إزالة") }
                            Icon(Icons.Outlined.DragHandle, null, tint = Brand.Muted)
                        }
                    }
                }

                OutlinedTextField(title, { title = it }, label = { Text("اسم الملف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val name = title.trim().ifEmpty { "ملف مدمج" }
                        val files = items.map { it.file }
                        app.scope.launch {
                            val doc = app.run("جار دمج الصفحات") { app.library.merge(files, name) }
                            if (doc != null) {
                                Sounds.play(Sound.Success)
                                items.clear()
                                app.open(Screen.Editor(doc.id))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(bottom = 0.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.MergeType, null)
                    Spacer(Modifier.width(8.dp))
                    Text("دمج ${items.size} صفحة", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (picking) {
        DocPicker(app.library.docs, onDismiss = { picking = false }) { docs ->
            docs.forEach { doc ->
                doc.pages.forEachIndexed { i, p ->
                    items += MergeItem(app.library.storage.file(p.output), "${doc.title} · ${i + 1}")
                }
            }
        }
    }
}

// اختيار مستندات من المكتبة
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocPicker(docs: List<ScanDoc>, onDismiss: () -> Unit, onPick: (List<ScanDoc>) -> Unit) {
    val chosen = remember { mutableStateListOf<String>() }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Brand.Surface) {
        if (docs.isEmpty()) {
            Text("لا توجد مستندات بعد", color = Brand.Muted, modifier = Modifier.padding(32.dp).align(Alignment.CenterHorizontally))
            return@ModalBottomSheet
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            itemsIndexed(docs, key = { _, d -> d.id }) { _, doc ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(doc.id in chosen, { on -> if (on) chosen.add(doc.id) else chosen.remove(doc.id) })
                    Column(Modifier.weight(1f)) {
                        Text(doc.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${doc.pages.size} صفحة", fontSize = 12.sp, color = Brand.Muted)
                    }
                }
            }
        }
        Button(
            onClick = {
                onPick(docs.filter { it.id in chosen })
                onDismiss()
            },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
        ) { Text("إضافة ${chosen.size}", fontWeight = FontWeight.Bold) }
    }
}
