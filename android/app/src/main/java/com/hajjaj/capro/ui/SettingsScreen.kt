package com.hajjaj.capro.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalContext
import com.hajjaj.capro.ThemeMode
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.hajjaj.capro.LocalApp
import com.hajjaj.capro.core.AppLock
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import androidx.compose.material.icons.outlined.VolumeUp
import com.hajjaj.capro.data.PageFilter
import kotlinx.coroutines.launch

// الإعدادات
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val activity = LocalActivity.current as? FragmentActivity
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        app.scope.launch {
            val ok = app.run("جار تصدير النسخة") {
                context.contentResolver.openOutputStream(uri)?.use { app.library.exportBackup(it) } ?: error("no stream")
            }
            if (ok != null) {
                Sounds.play(Sound.Success)
                app.message = "تم حفظ النسخة الاحتياطية"
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        app.scope.launch {
            val n = app.run("جار الاستعادة") {
                context.contentResolver.openInputStream(uri)?.use { app.library.importBackup(it) } ?: error("no stream")
            }
            when {
                n == null -> app.message = "الملف ليس نسخة احتياطية من كابرو"
                n == 0 -> app.message = "كل المستندات موجودة مسبقا"
                else -> {
                    Sounds.play(Sound.Success)
                    app.message = "تمت استعادة $n مستند"
                }
            }
        }
    }

    Scaffold(
        containerColor = Brand.Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("الإعدادات") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.Bg)) },
    ) { pad ->
      Column(Modifier.padding(pad).fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Label("الخصوصية")
            Row(
                Modifier
                    .fillMaxWidth()
                    .card()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Lock, null, tint = Brand.Accent)
                Spacer(Modifier.width(14.dp))
                Text("تفعيل البصمة", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(
                    checked = app.lock,
                    onCheckedChange = { on ->
                        if (!on) {
                            app.updateLock(false)
                        } else if (activity == null || !AppLock.available(activity)) {
                            app.message = "هذا الجهاز لا يدعم القفل"
                        } else {
                            // نتأكد من صاحب الجهاز قبل التفعيل
                            scope.launch { if (AppLock.unlock(activity)) app.updateLock(true) }
                        }
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Accent, checkedThumbColor = Brand.Ink),
                )
            }

            Label("المظهر")
            Row(
                Modifier
                    .fillMaxWidth()
                    .card()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { t ->
                    val on = app.theme == t
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .background(if (on) Brand.Accent else Brand.Raised, RoundedCornerShape(12.dp))
                            .clickable {
                                Sounds.play(Sound.Tick)
                                app.updateTheme(t)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t.label, fontWeight = FontWeight.SemiBold, color = if (on) Brand.Ink else Brand.Text)
                    }
                }
            }

            Label("البحث")
            Row(
                Modifier
                    .fillMaxWidth()
                    .card()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.ManageSearch, null, tint = Brand.Accent)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("قراءة النص تلقائيا", fontWeight = FontWeight.SemiBold)
                    Text("للبحث داخل محتوى المستندات", fontSize = 13.sp, color = Brand.Muted)
                }
                Switch(
                    checked = app.autoRead,
                    onCheckedChange = { app.updateAutoRead(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Accent, checkedThumbColor = Brand.Ink),
                )
            }

            Label("النسخ الاحتياطي")
            Column(Modifier.fillMaxWidth().card()) {
                BackupRow(Icons.Outlined.CloudUpload, "تصدير نسخة احتياطية", "ملف واحد يضم كل المستندات") {
                    if (app.library.docs.isEmpty()) app.message = "لا توجد مستندات للتصدير" else exporter.launch("CAPro-${backupDate()}.zip")
                }
                HorizontalDivider(color = Brand.Line)
                BackupRow(Icons.Outlined.CloudDownload, "استعادة نسخة احتياطية", "تضاف المستندات دون حذف الموجود") {
                    importer.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed"))
                }
            }

            Label("الصوت")
            Row(
                Modifier
                    .fillMaxWidth()
                    .card()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.VolumeUp, null, tint = Brand.Accent)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("أصوات التطبيق", fontWeight = FontWeight.SemiBold)
                    Text("تتوقف تلقائيا في الوضع الصامت", fontSize = 13.sp, color = Brand.Muted)
                }
                Switch(
                    checked = app.sounds,
                    onCheckedChange = { on ->
                        app.updateSounds(on)
                        if (on) Sounds.play(Sound.Success)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Accent, checkedThumbColor = Brand.Ink),
                )
            }

            Label("عن التطبيق")
            Column(
                Modifier
                    .fillMaxWidth()
                    .card()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CaproMark(64.dp)
                CaproWordmark(26.sp)
                Text("كابرو الماسح الذكي للمستندات العربية", color = Brand.Muted)
                Spacer(Modifier.height(4.dp))
                Text("الإصدار 1.0.0", fontSize = 13.sp, color = Brand.Muted)
            }

        }

      }
    }
}

private fun backupDate() = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(java.util.Date())

@Composable
private fun BackupRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, hint: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Brand.Accent)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(hint, fontSize = 13.sp, color = Brand.Muted)
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = Brand.Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, start = 4.dp))
}

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    val activity = LocalActivity.current as? FragmentActivity
    val scope = rememberCoroutineScope()
    var trying by remember { mutableStateOf(false) }

    fun unlock() {
        if (trying || activity == null) return
        trying = true
        scope.launch {
            val ok = AppLock.unlock(activity)
            trying = false
            if (ok) {
                Sounds.play(Sound.Unlock)
                onUnlock()
            }
        }
    }

    LaunchedEffect(Unit) { unlock() }

    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CaproMark(96.dp)
        Spacer(Modifier.height(20.dp))
        CaproWordmark(30.sp)
        Spacer(Modifier.height(8.dp))
        Text("مستنداتك مقفلة", color = Brand.Muted)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = ::unlock,
            enabled = !trying,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Accent, contentColor = Brand.Ink),
            modifier = Modifier.height(52.dp).widthIn(min = 200.dp),
        ) {
            Icon(Icons.Outlined.Fingerprint, null)
            Spacer(Modifier.width(8.dp))
            Text("فتح", fontWeight = FontWeight.Bold)
        }
    }
}
