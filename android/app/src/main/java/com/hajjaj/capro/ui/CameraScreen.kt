package com.hajjaj.capro.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.Screen
import com.hajjaj.capro.core.Crop
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import com.hajjaj.capro.data.DocKind
import com.hajjaj.capro.data.DocTemplate
import com.hajjaj.capro.data.Library
import com.hajjaj.capro.data.PageFilter
import com.hajjaj.capro.data.ScanMode
import com.hajjaj.capro.data.templates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

// أوضاع شريط الكاميرا
private enum class CamMode(val label: String, val scan: ScanMode?) {
    Templates("القوالب", null),
    Text("قراءة نص", ScanMode.Text),
    IdCard("هوية", ScanMode.IdCard),
    Document("مستند", ScanMode.Document),
}

private enum class Flash(val mode: Int, val icon: ImageVector) {
    Off(ImageCapture.FLASH_MODE_OFF, Icons.Outlined.FlashOff),
    Auto(ImageCapture.FLASH_MODE_AUTO, Icons.Outlined.FlashAuto),
    On(ImageCapture.FLASH_MODE_ON, Icons.Outlined.FlashOn),
}

// تشغيل قالب: خانة خانة
private class TemplateRun(val template: DocTemplate, val draft: String = UUID.randomUUID().toString()) {
    var slot by mutableIntStateOf(0)
    val filled = mutableStateMapOf<Int, List<String>>()
}

// شاشة الكاميرا: الأوضاع والفلاتر والقوالب في مكان واحد
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(addTo: String?) {
    val app = LocalApp.current
    val context = LocalContext.current
    val owner = LocalActivity.current as LifecycleOwner

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) askCamera.launch(Manifest.permission.CAMERA) }

    var mode by remember { mutableStateOf(CamMode.Document) }
    var batch by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(Flash.Off) }
    var choosingTemplate by remember { mutableStateOf(false) }
    var run by remember { mutableStateOf<TemplateRun?>(null) }
    var cropping by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    val shots = remember { mutableStateListOf<File>() }

    val shotsDir = remember { File(context.cacheDir, "camera").apply { mkdirs() } }

    // الكاميرا
    val preview = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val capture = remember {
        // الأجهزة الضعيفة تصوّر بدقة أقل
        val target = if (Imaging.maxSide <= 1400) Size(1600, 1200) else Size(2592, 1944)
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(ResolutionStrategy(target, ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
                    .build()
            )
            .build()
    }

    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect
        val provider = suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({ cont.resume(future.get()) }, ContextCompat.getMainExecutor(context))
        }
        val view = Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
        runCatching {
            provider.unbindAll()
            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, view, capture)
        }.onFailure { app.message = "تعذر تشغيل الكاميرا" }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() } }
    }

    LaunchedEffect(flash) { capture.flashMode = flash.mode }

    // الوضع الحالي، ومع القالب حسب الخانة
    val current = run
    val slot = current?.let { it.template.slots[it.slot] }
    val scanMode = slot?.mode ?: mode.scan ?: ScanMode.Document
    val needed = if (scanMode == ScanMode.IdCard) 2 else 1

    fun close() {
        shots.forEach { it.delete() }
        app.back()
    }

    fun uris(files: List<File>) = files.map { Uri.fromFile(it) }

    // نهاية المسح العادي
    fun finishNormal(files: List<File>) {
        val list = uris(files)
        app.back()
        app.scope.launch {
            if (addTo != null) {
                if (app.run("جار إضافة الصفحات") { app.library.addPages(addTo, list, app.filter) } != null) Sounds.play(Sound.Success)
            } else {
                app.finish(list, scanMode)
            }
        }
    }

    // الخانة التالية، أو نجمع الملف إذا خلصت
    fun advance(r: TemplateRun) {
        if (r.slot < r.template.slots.lastIndex) {
            r.slot++
            return
        }
        val files = r.template.slots.indices.flatMap { r.filled[it].orEmpty() }.map { app.library.storage.file(it) }
        if (files.isEmpty()) {
            app.message = "لم يتم تصوير أي مستند"
            run = null
            return
        }
        run = null
        app.back()
        app.scope.launch {
            val doc = app.run("جار تجميع الملف") { app.library.merge(files, "${r.template.title} ${Library.stamp()}", DocKind.Template) }
            app.library.storage.removeFolder(r.draft)
            if (doc != null) {
                Sounds.play(Sound.Success)
                app.open(Screen.Editor(doc.id))
            }
        }
    }

    // خانة القالب جاهزة
    fun fillSlot(r: TemplateRun, files: List<File>) {
        val s = r.template.slots[r.slot]
        val filter = app.filter
        busy = true
        app.scope.launch {
            val outputs = app.run("جار تجهيز ${s.label}") {
                withContext(Dispatchers.Default) {
                    var originals = app.library.expand(uris(files), r.draft)
                    if (s.mode.onA4) originals = listOf(Imaging.composeA4(app.library.storage, originals.take(s.mode.maxPages), r.draft))
                    originals.map { app.library.renderNew(it, filter, r.draft).output }
                }
            }
            busy = false
            if (outputs != null) r.filled[r.slot] = outputs
            advance(r)
        }
    }

    fun handle(file: File) {
        shots += file
        val r = run
        when {
            r != null && shots.size >= needed -> { fillSlot(r, shots.toList()); shots.clear() }
            r != null -> Unit
            batch && scanMode == ScanMode.Document -> Unit
            shots.size >= needed -> { finishNormal(shots.toList()); shots.clear() }
        }
    }

    fun shoot() {
        if (busy || !granted) return
        busy = true
        Sounds.play(Sound.Shutter)
        val file = File(shotsDir, "${UUID.randomUUID()}.jpg")
        capture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    busy = false
                    // الدفعة تنضبط تلقائياً، والباقي يمر على شاشة القص بالحواف المكتشفة
                    if (batch && run == null && scanMode == ScanMode.Document) {
                        app.scope.launch {
                            val out = withContext(Dispatchers.Default) { runCatching { Crop.auto(file) }.getOrDefault(file) }
                            if (out != file) file.delete()
                            handle(out)
                        }
                    } else {
                        cropping = file
                    }
                }

                override fun onError(e: ImageCaptureException) {
                    busy = false
                    app.message = "تعذر التصوير يرجى المحاولة مرة أخرى"
                }
            },
        )
    }

    // الاستيراد من الكاميرا
    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) app.scope.launch {
            val n = app.run("جار الاستيراد") { app.library.importFiles(uris) }
            if (n != null && n > 0) { Sounds.play(Sound.Success); app.message = "تم الحفظ في مجلد صوري"; app.back() }
        }
    }
    val pickFiles = rememberImporter { uris ->
        if (uris.isNotEmpty()) app.scope.launch {
            val n = app.run("جار الاستيراد") { app.library.importFiles(uris) }
            if (n != null && n > 0) { Sounds.play(Sound.Success); app.message = "تم الاستيراد"; app.back() }
        }
    }

    BackHandler {
        when {
            cropping != null -> cropping = null
            run != null -> run = null
            else -> close()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize()) {
            // الشريط العلوي
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(::close) { Icon(Icons.Outlined.Close, "إغلاق", tint = Color.White) }
                Spacer(Modifier.weight(1f))
                IconButton({ flash = Flash.entries[(flash.ordinal + 1) % Flash.entries.size] }) {
                    Icon(flash.icon, "الفلاش", tint = if (flash == Flash.Off) Color.White else Brand.Gold)
                }
            }

            // المعاينة
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (granted) {
                    AndroidView({ preview }, Modifier.fillMaxSize())
                } else {
                    Text(
                        "يلزم السماح باستخدام الكاميرا للتصوير",
                        color = Brand.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center).padding(32.dp).clickable { askCamera.launch(Manifest.permission.CAMERA) },
                    )
                }

                // إرشاد: القالب أو وجه البطاقة
                val hint = when {
                    current != null && slot != null ->
                        "${slot.label}  ${current.slot + 1} من ${current.template.slots.size}" +
                            if (needed == 2) (if (shots.isEmpty()) " الوجه الأمامي" else " الوجه الخلفي") else ""
                    scanMode == ScanMode.IdCard -> if (shots.isEmpty()) "صوّر الوجه الأمامي للهوية" else "صوّر الوجه الخلفي للهوية"
                    else -> null
                }
                if (hint != null) {
                    Row(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(hint, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (current != null) {
                            Spacer(Modifier.width(10.dp))
                            Text("تخطٍ", color = Brand.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { shots.clear(); advance(current) })
                        }
                    }
                }

                // فردي أو دفعة، للمستندات فقط
                if (run == null && (mode == CamMode.Document || addTo != null)) {
                    Row(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(4.dp),
                    ) {
                        Toggle("فردي", !batch) { Sounds.play(Sound.Tick); batch = false }
                        Toggle("دفعة", batch) { Sounds.play(Sound.Tick); batch = true }
                    }
                }
            }

            // الفلاتر
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PageFilter.entries.forEach { f ->
                    val on = app.filter == f
                    Text(
                        f.label,
                        color = if (on) Brand.Ink else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (on) Brand.Gold else Color.White.copy(alpha = 0.1f))
                            .clickable { Sounds.play(Sound.Tick); app.updateFilter(f) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }

            // شريط الأوضاع
            if (addTo == null && run == null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    CamMode.entries.reversed().forEach { m ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                            shots.clear()
                            Sounds.play(Sound.Tick)
                            if (m == CamMode.Templates) choosingTemplate = true else mode = m
                        }) {
                            Text(
                                m.label,
                                color = if (mode == m) Brand.Gold else Color.White,
                                fontSize = 15.sp,
                                fontWeight = if (mode == m) FontWeight.Bold else FontWeight.Normal,
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.size(18.dp, 3.dp).background(if (mode == m) Brand.Gold else Color.Transparent, RoundedCornerShape(2.dp)))
                        }
                    }
                }
            }

            // الأزرار السفلية
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (addTo == null && run == null) {
                        SmallAction(Icons.Outlined.UploadFile, "استيراد ملفات") { pickFiles() }
                        SmallAction(Icons.Outlined.PhotoLibrary, "استيراد صور") {
                            pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                }

                // زر التصوير
                Box(
                    Modifier
                        .size(78.dp)
                        .border(4.dp, if (busy) Brand.Muted else Brand.Gold, CircleShape)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(enabled = !busy) { shoot() },
                )

                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (batch && shots.isNotEmpty() && run == null) {
                        Button(
                            onClick = { finishNormal(shots.toList()); shots.clear() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Brand.Gold, contentColor = Brand.Ink),
                        ) { Text("تم ${shots.size}", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        // القص بعد كل صورة
        cropping?.let { file ->
            CropView(
                file,
                onCancel = { file.delete(); cropping = null },
                onDone = { out -> cropping = null; file.delete(); handle(out) },
            )
        }
    }

    if (choosingTemplate) {
        ModalBottomSheet(onDismissRequest = { choosingTemplate = false }, containerColor = Brand.Surface) {
            Column(Modifier.padding(bottom = 24.dp)) {
                Text("اختر القالب", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                templates.forEach { t ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                choosingTemplate = false
                                mode = CamMode.Templates
                                run = TemplateRun(t)
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(t.title, fontWeight = FontWeight.SemiBold)
                        Text(t.slots.joinToString(" · ") { it.label }, color = Brand.Muted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (on) Brand.Ink else Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (on) Brand.Gold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
    )
}

@Composable
private fun SmallAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, fontSize = 11.sp)
    }
}
