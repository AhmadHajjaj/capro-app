package com.hajjaj.capro.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.core.Gallery
import com.hajjaj.capro.core.Pdf
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.automirrored.outlined.BrandingWatermark
import com.hajjaj.capro.data.DocFolder
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import com.hajjaj.capro.core.TextReader
import com.hajjaj.capro.data.PageFilter
import com.hajjaj.capro.data.ScanDoc
import com.hajjaj.capro.data.ScanMode
import com.hajjaj.capro.data.ScanPage
import com.hajjaj.capro.data.Stamp
import com.hajjaj.capro.data.StampSpot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private class Tool(val icon: ImageVector, val title: String, val danger: Boolean = false, val action: () -> Unit)

private class PendingMark(val image: Bitmap, val scale: Float)

// تعديل المستند
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(docId: String) {
    val app = LocalApp.current
    // عند الخروج: ينتهي التراجع
    DisposableEffect(docId) { onDispose { app.scope.launch { app.library.endEditing(docId) } } }
    var sharingPdf by remember { mutableStateOf(false) }
    val doc = app.library.doc(docId)
    if (doc == null || doc.pages.isEmpty()) {
        LaunchedEffect(Unit) { app.back() }
        return
    }

    val context = LocalContext.current
    val wide = isWide()
    val pager = rememberPagerState { doc.pages.size }
    val index = pager.currentPage.coerceIn(0, doc.pages.lastIndex)
    val page = doc.pages[index]

    var signing by remember { mutableStateOf(false) }
    var watermarking by remember { mutableStateOf(false) }
    // العلامة الجديدة تنطبق على كل الصفحات
    var stampAll by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingMark?>(null) }
    var placing by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var arranging by remember { mutableStateOf(false) }
    var showPages by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var cropping by remember { mutableStateOf(false) }

    // حفظ الصفحة الحالية في معرض الصور
    val askStorage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) app.scope.launch {
            val saved = withContext(Dispatchers.IO) { Gallery.save(context, app.library.storage.file(page.output), doc.title) }
            app.message = if (saved) "تم حفظ الصورة في معرض الصور" else "تعذر حفظ الصورة"
        }
    }
    fun saveToGallery() {
        if (android.os.Build.VERSION.SDK_INT < 29 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            askStorage.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        app.scope.launch {
            val saved = withContext(Dispatchers.IO) { Gallery.save(context, app.library.storage.file(page.output), doc.title) }
            if (saved) Sounds.play(Sound.Success)
            app.message = if (saved) "تم حفظ الصورة في معرض الصور" else "تعذر حفظ الصورة"
        }
    }

    // كل تعديل يُطبّق على نسخة ثم يُحفظ
    fun edit(change: (ScanPage) -> ScanPage) {
        val next = change(page)
        app.scope.launch { app.run("جار تطبيق التعديل") { app.library.update(doc.id, next) } }
    }

    // الختم: صورة من الجهاز
    val sealPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) app.scope.launch {
            val bmp = withContext(Dispatchers.IO) { runCatching { Imaging.decode(context.contentResolver, uri, 1400) }.getOrNull() }
            if (bmp != null) pending = PendingMark(bmp, 0.22f)
        }
    }

    val addFromFiles = rememberImporter { uris -> app.scope.launch { app.run("جار إضافة الصفحات") { app.library.addPages(doc.id, uris, app.filter) } } }

    val tools = buildList {
        add(Tool(Icons.Outlined.Crop, "قص") { cropping = true })
        add(Tool(Icons.AutoMirrored.Outlined.RotateRight, "تدوير") { edit { it.copy(turns = (it.turns + 1) % 4) } })
        add(Tool(Icons.Outlined.Draw, "توقيع") { signing = true })
        add(Tool(Icons.Outlined.Verified, "ختم") { sealPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
        add(Tool(Icons.AutoMirrored.Outlined.BrandingWatermark, "علامة مائية") { watermarking = true })
        add(Tool(Icons.AutoMirrored.Outlined.TextSnippet, "قراءة النص") {
            app.scope.launch {
                val ok = app.run("جار قراءة النص") {
                    val text = withContext(Dispatchers.Default) {
                        TextReader.readAll(app.app, doc.pages.map { app.library.storage.file(it.output) })
                    }
                    app.library.setText(doc.id, text)
                }
                if (ok != null) app.open(Screen.Text(doc.id))
            }
        })
        add(Tool(Icons.Outlined.SaveAlt, "حفظ كصورة") { saveToGallery() })
        add(Tool(Icons.Outlined.AddPhotoAlternate, "إضافة صفحة") { adding = true })
        add(Tool(Icons.Outlined.ViewAgenda, "الصفحات") { showPages = true })
        if (page.stamps.isNotEmpty()) {
            add(Tool(Icons.Outlined.OpenWith, "تحريك العناصر") { arranging = true })
            add(Tool(Icons.Outlined.LayersClear, "إزالة العناصر") { edit { it.copy(stamps = emptyList()) } })
        }
        add(Tool(Icons.Outlined.Delete, "حذف", danger = true) { deleting = true })
    }

    if (sharingPdf) ShareSheet(doc) { sharingPdf = false }

    Scaffold(
        containerColor = Brand.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        doc.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { renaming = true },
                    )
                },
                navigationIcon = {
                    IconButton({ app.back() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "رجوع") }
                },
                actions = {
                    IconButton(
                        onClick = {
                            Sounds.play(Sound.Tick)
                            app.scope.launch { app.library.undo(doc.id) }
                        },
                        enabled = (app.library.undoable[doc.id] ?: 0) > 0,
                    ) { Icon(Icons.AutoMirrored.Outlined.Undo, "تراجع") }
                    IconButton({
                        if (doc.folder == DocFolder.Images) app.scope.launch { shareDoc(app, context, doc) } else sharingPdf = true
                    }) { Icon(Icons.Outlined.IosShare, "مشاركة") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Bg),
            )
        },
    ) { pad ->
        val viewer = @Composable { modifier: Modifier ->
            Box(modifier) {
                HorizontalPager(pager, Modifier.fillMaxSize(), key = { doc.pages[it].id }) { i ->
                    Thumb(
                        app.library.storage.file(doc.pages[i].output),
                        Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        maxSide = Imaging.maxSide,
                        fit = true,
                    )
                }
                if (doc.pages.size > 1) {
                    Text(
                        "${index + 1} من ${doc.pages.size}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .background(Brand.Bg.copy(alpha = 0.85f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        if (wide) {
            Row(Modifier.padding(pad).fillMaxSize()) {
                viewer(Modifier.weight(1f).fillMaxHeight())
                SidePanel(page, tools) { f -> edit { it.copy(filter = f) } }
            }
        } else {
            Column(Modifier.padding(pad).fillMaxSize()) {
                viewer(Modifier.weight(1f).fillMaxWidth())
                BottomTools(page, tools) { f -> edit { it.copy(filter = f) } }
            }
        }
    }

    // القص يشتغل على الأصل
    if (cropping) {
        CropView(
            app.library.storage.file(page.original),
            onCancel = { cropping = false },
            turns = page.turns,
            autoDetect = false,
            onDone = { out ->
                cropping = false
                app.scope.launch { app.run("جار قص الصفحة") { app.library.replaceOriginal(doc.id, page, out) } }
            },
        )
    }

    if (watermarking) {
        WatermarkDialog(doc.pages.size, onDismiss = { watermarking = false }) { bmp, all ->
            watermarking = false
            stampAll = all
            pending = PendingMark(bmp, 0.6f)
        }
    }

    if (signing) {
        SignDialog(onDismiss = { signing = false }) { bmp ->
            signing = false
            pending = PendingMark(bmp, 0.28f)
        }
    }

    // التوقيع الجديد ينحفظ ثم
    pending?.let { mark ->
        LaunchedEffect(mark) {
            val file = withContext(Dispatchers.IO) { app.library.storage.writePng(mark.image, doc.id) }
            pending = null
            placing = file to mark.scale
        }
    }

    if (placing != null || arranging) {
        StampEditor(
            page = page,
            newMark = placing,
            onCancel = { placing = null; arranging = false; stampAll = false },
            onDone = { stamps ->
                val fresh = placing?.first?.let { f -> stamps.firstOrNull { it.file == f } }
                placing = null
                arranging = false
                if (stampAll && fresh != null) {
                    stampAll = false
                    app.scope.launch {
                        val ok = app.run("جار تطبيق العلامة على كل الصفحات") { app.library.stampAll(doc.id, page.copy(stamps = stamps), fresh) }
                        if (ok != null) Sounds.play(Sound.Success)
                    }
                } else {
                    stampAll = false
                    edit { it.copy(stamps = stamps) }
                }
            },
        )
    }

    if (adding) {
        ModalBottomSheet(onDismissRequest = { adding = false }, containerColor = Brand.Surface) {
            Column(Modifier.padding(bottom = 24.dp)) {
                MenuRow(ScanMode.Document.icon, "من الكاميرا") { adding = false; app.open(Screen.Camera(addTo = doc.id)) }
                MenuRow(Icons.Outlined.AddPhotoAlternate, "من الملفات") { adding = false; addFromFiles() }
            }
        }
    }

    if (showPages) PagesSheet(doc) { showPages = false }

    if (renaming) {
        AskText("اسم المستند", doc.title, onDismiss = { renaming = false }) { name ->
            app.scope.launch { app.library.rename(doc.id, name) }
        }
    }

    if (deleting) {
        val last = doc.pages.size == 1
        Confirm(
            if (last) "حذف المستند" else "حذف الصفحة ${index + 1}",
            if (last) "هذه آخر صفحة وسيحذف المستند بالكامل" else "لا يمكن استعادتها بعد الحذف",
            onDismiss = { deleting = false },
        ) {
            Sounds.play(Sound.Delete)
            app.scope.launch {
                if (last) {
                    app.back()
                    app.library.delete(doc.id)
                } else {
                    app.library.removePage(doc.id, page.id)
                }
            }
        }
    }
}

// الجوال: شريط سفلي
@Composable
private fun BottomTools(page: ScanPage, tools: List<Tool>, onFilter: (PageFilter) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brand.Surface)
            .navigationBarsPadding()
            .padding(vertical = 12.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(PageFilter.entries) { f -> Chip(f.label, selected = page.filter == f) { if (page.filter != f) onFilter(f) } }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 8.dp)) {
            items(tools) { t ->
                Column(
                    Modifier
                        .width(76.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = t.action),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = if (t.danger) Brand.Danger else Brand.Text)
                    Spacer(Modifier.height(6.dp))
                    Text(t.title, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// التابلت: لوحة جانبية
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SidePanel(page: ScanPage, tools: List<Tool>, onFilter: (PageFilter) -> Unit) {
    Column(
        Modifier
            .width(320.dp)
            .fillMaxHeight()
            .background(Brand.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("الفلاتر", color = Brand.Muted, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PageFilter.entries.forEach { f -> Chip(f.label, selected = page.filter == f) { if (page.filter != f) onFilter(f) } }
        }
        Spacer(Modifier.height(16.dp))
        Text("الأدوات", color = Brand.Muted, fontWeight = FontWeight.SemiBold)
        tools.forEach { t ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = t.action),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(t.icon, null, tint = if (t.danger) Brand.Danger else Brand.Accent)
                Spacer(Modifier.width(14.dp))
                Text(t.title, color = if (t.danger) Brand.Danger else Brand.Text)
            }
        }
    }
}

// ترتيب الصفحات
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PagesSheet(doc: ScanDoc, onDismiss: () -> Unit) {
    val app = LocalApp.current
    // نسخة محلية تتحرك مع
    val pages = remember { mutableStateListOf<ScanPage>().apply { addAll(app.library.doc(doc.id)?.pages.orEmpty()) } }
    val listState = rememberLazyListState()
    val drag = rememberDragState(
        listState,
        onEnd = { app.scope.launch { app.library.setPageOrder(doc.id, pages.map { it.id }) } },
    ) { from, to -> pages.add(to, pages.removeAt(from)) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Brand.Surface) {
        Text("اضغط مطولا على الصفحة واسحبها لتغيير الترتيب", fontSize = 12.sp, color = Brand.Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        LazyColumn(
            Modifier.padding(horizontal = 16.dp).dragContainer(drag),
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            itemsIndexed(pages, key = { _, p -> p.id }) { i, p ->
                Row(
                    Modifier.dragItem(drag, i).fillMaxWidth().background(Brand.Surface).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Thumb(app.library.storage.file(p.output), Modifier.size(44.dp, 58.dp).clip(RoundedCornerShape(6.dp)), maxSide = 160)
                    Spacer(Modifier.width(14.dp))
                    Text("صفحة ${i + 1}", Modifier.weight(1f))
                    Icon(Icons.Outlined.DragHandle, null, tint = Brand.Muted)
                }
                HorizontalDivider(color = Brand.Line)
            }
        }
    }
}

// لوحة التوقيع
@Composable
private fun SignDialog(onDismiss: () -> Unit, onDone: (Bitmap) -> Unit) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val ink = Color(0xFF13254D)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Brand.Bg) {
            Column(Modifier.systemBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("التوقيع", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton({ strokes.clear() }) { Text("مسح") }
                    TextButton(onDismiss) { Text("إلغاء") }
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { current = listOf(it) },
                                onDrag = { change, _ -> current = current + change.position },
                                onDragEnd = {
                                    strokes.add(current)
                                    current = emptyList()
                                },
                            )
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        (strokes + listOf(current)).forEach { pts ->
                            if (pts.size < 2) return@forEach
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path, ink, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
                Text("يحفظ التوقيع على جهازك فقط", color = Brand.Muted, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Button(
                    onClick = { exportSignature(strokes, ink)?.let(onDone) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.OnAccent),
                ) { Text("اعتماد التوقيع", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// التوقيع كصورة شفافة بحدود الرسم فقط
private fun exportSignature(strokes: List<List<Offset>>, ink: Color): Bitmap? {
    val points = strokes.flatten()
    if (points.size < 2) return null

    val pad = 16f
    val minX = points.minOf { it.x } - pad
    val minY = points.minOf { it.y } - pad
    val w = max(1, (points.maxOf { it.x } - minX + pad).roundToInt())
    val h = max(1, (points.maxOf { it.y } - minY + pad).roundToInt())
    val scale = min(2f, 2400f / max(w, h))

    val bmp = Bitmap.createBitmap((w * scale).roundToInt(), (h * scale).roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(255, (ink.red * 255).roundToInt(), (ink.green * 255).roundToInt(), (ink.blue * 255).roundToInt())
        style = Paint.Style.STROKE
        strokeWidth = 8f * scale / 2
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    for (pts in strokes) {
        if (pts.size < 2) continue
        val path = Path()
        path.moveTo((pts[0].x - minX) * scale, (pts[0].y - minY) * scale)
        pts.drop(1).forEach { path.lineTo((it.x - minX) * scale, (it.y - minY) * scale) }
        canvas.drawPath(path, paint)
    }
    return bmp
}
