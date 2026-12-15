package com.hajjaj.capro.ui

import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.hajjaj.capro.core.PdfQuality
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.size
import com.hajjaj.capro.data.DocFolder
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.core.Pdf
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import com.hajjaj.capro.data.ScanDoc
import com.hajjaj.capro.data.ScanMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val ScanMode.icon: ImageVector
    get() = when (this) {
        ScanMode.Document -> Icons.Outlined.DocumentScanner
        ScanMode.IdCard -> Icons.Outlined.Badge
        ScanMode.Text -> Icons.AutoMirrored.Outlined.TextSnippet
    }

// المستندات: مجلدين واستيراد
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen() {
    val app = LocalApp.current
    var query by remember { mutableStateOf("") }
    var menuFor by remember { mutableStateOf<ScanDoc?>(null) }

    val importer = rememberSmartImporter()

    val q = query.trim()
    val docs = app.library.docs.let { all ->
        if (q.isEmpty()) all else all.filter { it.title.contains(q, true) || it.text.orEmpty().contains(q, true) }
    }

    Scaffold(
        containerColor = Brand.Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!isWide()) {
                ExtendedFloatingActionButton(
                    onClick = { app.open(Screen.Camera()) },
                    containerColor = Brand.Accent,
                    contentColor = Brand.OnAccent,
                    icon = { Icon(Icons.Filled.DocumentScanner, null) },
                    text = { Text("مسح", fontWeight = FontWeight.Bold) },
                )
            }
        },
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(158.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .statusBarsPadding(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isWide()) {
                            CaproMark(40.dp)
                            Spacer(Modifier.width(12.dp))
                        }
                        CaproWordmark()
                    }
                    if (app.library.docs.isNotEmpty()) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("ابحث في العناوين والنصوص") },
                            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Brand.Muted) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions.Default,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = Brand.Surface,
                                focusedContainerColor = Brand.Surface,
                                unfocusedBorderColor = Brand.Line,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // المجلدات
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FolderCard(DocFolder.Images, Icons.Outlined.Image, app.library.inFolder(DocFolder.Images).size, Modifier.weight(1f))
                        FolderCard(DocFolder.Pdf, Icons.Outlined.PictureAsPdf, app.library.inFolder(DocFolder.Pdf).size, Modifier.weight(1f))
                    }

                    OutlinedButton(
                        onClick = importer,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Outlined.UploadFile, null, tint = Brand.Accent)
                        Spacer(Modifier.width(8.dp))
                        Text("استيراد صور أو PDF", color = Brand.Text)
                    }

                    if (docs.isNotEmpty()) {
                        Text(if (q.isEmpty()) "آخر المستندات" else "نتائج البحث", color = Brand.Muted, fontFamily = Alexandria, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (docs.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Empty(searching = q.isNotEmpty()) }
            } else {
                items(docs, key = { it.id }) { doc ->
                    DocCard(
                        doc,
                        Modifier.combinedClickable(
                            onClick = { app.open(Screen.Editor(doc.id)) },
                            onLongClick = { menuFor = doc },
                        ),
                    )
                }
            }
        }
    }

    menuFor?.let { doc -> DocMenu(doc) { menuFor = null } }
}

@Composable
private fun FolderCard(folder: DocFolder, icon: ImageVector, count: Int, modifier: Modifier) {
    val app = LocalApp.current
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .card(18)
            .clickable { app.open(Screen.Folder(folder)) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .background(Brand.Raised, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Brand.Accent) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(folder.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("$count ${if (count == 1) "ملف" else "ملفات"}", fontSize = 12.sp, color = Brand.Muted)
        }
    }
}

// محتوى مجلد
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(folder: DocFolder) {
    val app = LocalApp.current
    var menuFor by remember { mutableStateOf<ScanDoc?>(null) }
    val docs = app.library.inFolder(folder)

    val importer = rememberSmartImporter()

    Scaffold(
        containerColor = Brand.Bg,
        topBar = {
            TopAppBar(
                title = { Text(folder.label) },
                navigationIcon = { IconButton({ app.back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "رجوع") } },
                actions = { IconButton(importer) { Icon(Icons.Outlined.UploadFile, "استيراد") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Bg),
            )
        },
    ) { pad ->
        if (docs.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (folder == DocFolder.Images) "تحفظ الصور المستوردة في هذا المجلد" else "تحفظ المستندات الممسوحة وملفات PDF في هذا المجلد",
                    color = Brand.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(158.dp),
                contentPadding = PaddingValues(20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(pad),
            ) {
                items(docs, key = { it.id }) { doc ->
                    DocCard(
                        doc,
                        Modifier.combinedClickable(
                            onClick = { app.open(Screen.Editor(doc.id)) },
                            onLongClick = { menuFor = doc },
                        ),
                    )
                }
            }
        }
    }

    menuFor?.let { doc -> DocMenu(doc) { menuFor = null } }
}

@Composable
fun DocCard(doc: ScanDoc, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .card()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Thumb(doc.cover?.let { LocalApp.current.library.storage.file(it) }, Modifier.fillMaxSize())
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(doc.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${doc.pages.size} ${if (doc.pages.size == 1) "صفحة" else "صفحات"}",
                fontSize = 12.sp,
                color = Brand.Muted,
            )
        }
    }
}

@Composable
private fun Empty(searching: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CaproMark(72.dp)
        Spacer(Modifier.height(6.dp))
        Text(if (searching) "لا توجد نتائج" else "لا توجد مستندات بعد", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            if (searching) "جرب كلمة بحث أخرى" else "اضغط على زر المسح لتصوير مستندك الأول",
            color = Brand.Muted,
            textAlign = TextAlign.Center,
        )
    }
}

// خيارات المستند
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocMenu(doc: ScanDoc, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val context = LocalContext.current
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }

    if (sharing) {
        ShareSheet(doc) { sharing = false; onDismiss() }
        return
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Brand.Surface) {
        Column(Modifier.padding(bottom = 24.dp)) {
            MenuRow(Icons.Outlined.IosShare, if (doc.folder == DocFolder.Images) "مشاركة" else "مشاركة PDF") {
                if (doc.folder == DocFolder.Images) app.scope.launch {
                    shareDoc(app, context, doc)
                    onDismiss()
                } else sharing = true
            }
            MenuRow(Icons.Outlined.DriveFileRenameOutline, "إعادة تسمية") { renaming = true }
            MenuRow(Icons.Outlined.Delete, "حذف", danger = true) { deleting = true }
        }
    }

    if (renaming) {
        AskText("اسم المستند", doc.title, onDismiss = { renaming = false; onDismiss() }) { name ->
            app.scope.launch { app.library.rename(doc.id, name) }
        }
    }

    if (deleting) {
        Confirm("حذف ${doc.title}", "لا يمكن استعادته بعد الحذف", onDismiss = { deleting = false; onDismiss() }) {
            Sounds.play(Sound.Delete)
            app.scope.launch { app.library.delete(doc.id) }
        }
    }
}

// الصور تتشارك صور، والباقي PDF
suspend fun shareDoc(app: com.hajjaj.capro.AppState, context: android.content.Context, doc: ScanDoc, password: String? = null) {
    if (doc.folder == DocFolder.Images) {
        Pdf.shareImages(context, doc.pages.map { app.library.storage.file(it.output) })
    } else {
        val quality = app.pdfQuality
        val file = app.run("جار تجهيز الملف") { withContext(Dispatchers.IO) { Pdf.make(app.library.storage, doc, quality, password) } }
        if (file != null) Pdf.share(context, file)
    }
}

// قبل المشاركة: الجودة وقفل الملف
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(doc: ScanDoc, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val context = LocalContext.current
    var locking by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    // كلمة السر بالإنجليزي والأرقام
    val valid = !locking || password.length >= 4

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Brand.Surface) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("مشاركة PDF", fontSize = 20.sp, fontFamily = Alexandria, fontWeight = FontWeight.SemiBold)
            Text("جودة الملف", color = Brand.Muted, fontWeight = FontWeight.SemiBold)
            PdfQuality.entries.forEach { q ->
                val on = app.pdfQuality == q
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) Brand.Accent.copy(alpha = 0.14f) else Brand.Raised)
                        .border(1.5.dp, if (on) Brand.Accent else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { app.updatePdfQuality(q) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(q.label, fontWeight = FontWeight.SemiBold)
                        Text(q.hint, fontSize = 13.sp, color = Brand.Muted)
                    }
                    if (on) Icon(Icons.Filled.CheckCircle, null, tint = Brand.Accent)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Outlined.Lock, null, tint = Brand.Accent)
                Spacer(Modifier.width(12.dp))
                Text("قفل الملف بكلمة سر", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(
                    checked = locking,
                    onCheckedChange = { locking = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Accent, checkedThumbColor = Brand.OnAccent),
                )
            }
            if (locking) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { v -> password = v.filter { it.code in 33..126 }.take(32) },
                    singleLine = true,
                    label = { Text("كلمة السر") },
                    supportingText = { Text("أحرف إنجليزية أو أرقام ولا تقل عن 4") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Button(
                onClick = {
                    val pw = password.takeIf { locking }
                    app.scope.launch { shareDoc(app, context, doc, pw) }
                    onDismiss()
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
            ) {
                Icon(Icons.Outlined.IosShare, null)
                Spacer(Modifier.width(8.dp))
                Text("مشاركة", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MenuRow(icon: ImageVector, title: String, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) Brand.Danger else Brand.Text
    ListItem(
        headlineContent = { Text(title, color = tint) },
        leadingContent = { Icon(icon, null, tint = tint) },
        colors = ListItemDefaults.colors(containerColor = Brand.Surface),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
fun AskText(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Brand.Surface,
        title = { Text(title) },
        text = { OutlinedTextField(value, { value = it }, singleLine = true) },
        confirmButton = { TextButton({ onSave(value); onDismiss() }) { Text("حفظ") } },
        dismissButton = { TextButton(onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun Confirm(title: String, body: String, action: String = "حذف", onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Brand.Surface,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton({ onConfirm(); onDismiss() }) { Text(action, color = Brand.Danger) } },
        dismissButton = { TextButton(onDismiss) { Text("إلغاء") } },
    )
}
