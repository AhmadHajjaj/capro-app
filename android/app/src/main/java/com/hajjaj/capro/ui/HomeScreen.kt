package com.hajjaj.capro.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.TextSnippet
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
import com.hajjaj.capro.data.ScanDoc
import com.hajjaj.capro.data.ScanMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val ScanMode.icon: ImageVector
    get() = when (this) {
        ScanMode.Document -> Icons.Outlined.DocumentScanner
        ScanMode.IdCard -> Icons.Outlined.Badge
        ScanMode.Passport -> Icons.Outlined.MenuBook
        ScanMode.Text -> Icons.Outlined.TextSnippet
    }

// المستندات
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(actions: ScanActions) {
    val app = LocalApp.current
    var query by remember { mutableStateOf("") }
    var menuFor by remember { mutableStateOf<ScanDoc?>(null) }

    val q = query.trim()
    val docs = app.library.docs.let { all ->
        if (q.isEmpty()) all else all.filter { it.title.contains(q, true) || it.text.orEmpty().contains(q, true) }
    }

    Scaffold(
        containerColor = Brand.Ink,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!isWide()) {
                ExtendedFloatingActionButton(
                    onClick = { actions.scan(ScanMode.Document) },
                    containerColor = Brand.Gold,
                    contentColor = Brand.Ink,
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
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ScanMode.entries) { mode ->
                            Chip(mode.label, icon = mode.icon) { actions.scan(mode) }
                        }
                        item { Chip("استيراد", icon = Icons.Outlined.UploadFile) { actions.import() } }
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
        Text(if (searching) "ما لقينا شي" else "ابدأ بأول مستند", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            if (searching) "جرّب كلمة ثانية" else "اضغط «مسح» وصوّر أي ورقة، والباقي علينا",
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

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Brand.Surface) {
        Column(Modifier.padding(bottom = 24.dp)) {
            MenuRow(Icons.Outlined.IosShare, "مشاركة PDF") {
                app.scope.launch {
                    val file = app.run("نجهّز الملف…") { withContext(Dispatchers.IO) { Pdf.make(app.library.storage, doc) } }
                    if (file != null) Pdf.share(context, file)
                    onDismiss()
                }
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
        Confirm("حذف «${doc.title}»؟", "ما تقدر ترجعه بعد الحذف.", onDismiss = { deleting = false; onDismiss() }) {
            app.scope.launch { app.library.delete(doc.id) }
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
