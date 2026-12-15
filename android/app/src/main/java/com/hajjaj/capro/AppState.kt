package com.hajjaj.capro

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import com.hajjaj.capro.core.PdfQuality
import com.hajjaj.capro.core.TextReader
import com.hajjaj.capro.data.CaptureQuality
import com.hajjaj.capro.data.DocFolder
import com.hajjaj.capro.data.Library
import com.hajjaj.capro.data.PageFilter
import com.hajjaj.capro.data.ScanMode
import com.hajjaj.capro.data.enumOr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

enum class Section(val title: String) {
    Docs("المستندات"),
    Merge("دمج PDF"),
    Settings("الإعدادات"),
}

// الشاشات اللي تنفتح فوق
sealed interface Screen {
    data class Editor(val docId: String) : Screen
    data class Text(val docId: String) : Screen
    data class Folder(val folder: DocFolder) : Screen
    data class Camera(val addTo: String? = null) : Screen
    data class Import(val uris: List<Uri>) : Screen
}

// المظهر
enum class ThemeMode(val label: String) {
    Dark("داكن"),
    Light("فاتح"),
}

// حالة التطبيق المشتركة
class AppState(context: Context) {
    val app: Context = context.applicationContext
    val library = Library(app)

    // نطاق يعيش مع التطبيق،
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var section by mutableStateOf(Section.Docs)
    val stack = mutableStateListOf<Screen>()

    var busy by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)

    var lock by mutableStateOf(prefs.getBoolean("lock", false))
        private set
    var filter by mutableStateOf(enumOr(prefs.getString("filter", null), PageFilter.Enhanced))
        private set

    var sounds by mutableStateOf(prefs.getBoolean("sounds", true))
        private set

    var theme by mutableStateOf(enumOr(prefs.getString("theme", null), ThemeMode.Dark))
        private set
    var pdfQuality by mutableStateOf(enumOr(prefs.getString("pdfQuality", null), PdfQuality.Medium))
        private set
    var captureQuality by mutableStateOf(enumOr(prefs.getString("captureQuality", null), CaptureQuality.Standard))

    fun changeCaptureQuality(q: CaptureQuality) {
        captureQuality = q
        prefs.edit().putString("captureQuality", q.name).apply()
    }

    var autoRead by mutableStateOf(prefs.getBoolean("autoRead", true))
        private set
    var welcomed by mutableStateOf(prefs.getBoolean("welcomed", false))
        private set

    fun updateTheme(t: ThemeMode) {
        theme = t
        prefs.edit().putString("theme", t.name).apply()
    }

    fun updatePdfQuality(q: PdfQuality) {
        pdfQuality = q
        prefs.edit().putString("pdfQuality", q.name).apply()
    }

    fun updateAutoRead(on: Boolean) {
        autoRead = on
        prefs.edit().putBoolean("autoRead", on).apply()
        if (on) readPending()
    }

    fun finishWelcome() {
        welcomed = true
        prefs.edit().putBoolean("welcomed", true).apply()
    }

    // قراءة النص بالخلفية لكل
    private val reader = Executors.newSingleThreadExecutor { r ->
        Thread(r, "capro-text").apply { priority = Thread.MIN_PRIORITY }
    }.asCoroutineDispatcher()
    private var reading: Job? = null

    fun readPending() {
        if (!autoRead || reading?.isActive == true) return
        reading = scope.launch {
            // نترك الواجهة تفتح أول،
            delay(10_000)
            while (autoRead) {
                val doc = library.docs.firstOrNull { it.text == null } ?: break
                val pages = doc.pages.map { it.output }
                val text = withContext(reader) {
                    runCatching { TextReader.readAll(app, pages.take(40).map { library.storage.file(it) }) }.getOrDefault("")
                }
                // نحفظ فقط إذا المستند
                val now = library.doc(doc.id) ?: continue
                if (now.pages.map { it.output } == pages) library.setText(doc.id, text)
                delay(2_000)
            }
        }
    }

    init {
        scope.launch(Dispatchers.IO) { library.sweepAll() }
        scope.launch {
            snapshotFlow { library.docs.count { it.text == null } }.collect { if (it > 0) readPending() }
        }
    }

    fun updateSounds(on: Boolean) {
        sounds = on
        Sounds.enabled = on
        prefs.edit().putBoolean("sounds", on).apply()
    }

    fun updateLock(on: Boolean) {
        lock = on
        prefs.edit().putBoolean("lock", on).apply()
    }

    fun updateFilter(f: PageFilter) {
        filter = f
        prefs.edit().putString("filter", f.name).apply()
    }

    fun open(screen: Screen) = stack.add(screen)

    fun back(): Boolean = stack.removeLastOrNull() != null

    suspend fun <T> run(label: String, work: suspend () -> T): T? {
        busy = label
        return try {
            work()
        } catch (e: CancellationException) {
            throw e
        } catch (e: OutOfMemoryError) {
            message = "ذاكرة الجهاز لا تكفي"
            null
        } catch (e: Exception) {
            Sounds.play(Sound.Error)
            message = "حدث خطأ أثناء العملية"
            null
        } finally {
            busy = null
        }
    }

    // بعد الماسح أو الاستيراد
    suspend fun finish(sources: List<Uri>, mode: ScanMode) {
        if (sources.isEmpty()) return

        val doc = run("جار تجهيز المستند") { library.create(sources, mode, filter) } ?: return
        Sounds.play(Sound.Success)

        if (mode == ScanMode.Text) {
            run("جار قراءة النص") {
                val file = library.storage.file(doc.pages.first().output)
                val text = withContext(reader) { TextReader.read(app, file) }
                library.setText(doc.id, text)
            }
            open(Screen.Text(doc.id))
        } else {
            open(Screen.Editor(doc.id))
        }
    }
}

val LocalApp = staticCompositionLocalOf<AppState> { error("AppState missing") }
