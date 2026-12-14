package com.hajjaj.capro

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.hajjaj.capro.core.Sound
import com.hajjaj.capro.core.Sounds
import com.hajjaj.capro.core.TextReader
import com.hajjaj.capro.data.DocFolder
import com.hajjaj.capro.data.Library
import com.hajjaj.capro.data.PageFilter
import com.hajjaj.capro.data.ScanMode
import com.hajjaj.capro.data.enumOr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext

enum class Section(val title: String) {
    Docs("المستندات"),
    Merge("دمج PDF"),
    Settings("الإعدادات"),
}

// الشاشات اللي تنفتح فوق الأقسام
sealed interface Screen {
    data class Editor(val docId: String) : Screen
    data class Text(val docId: String) : Screen
    data class Folder(val folder: DocFolder) : Screen
    data class Camera(val addTo: String? = null) : Screen
    data class Import(val uris: List<Uri>) : Screen
}

// حالة التطبيق المشتركة
class AppState(context: Context) {
    val app: Context = context.applicationContext
    val library = Library(app)

    // نطاق يعيش مع التطبيق، حتى ما ينقطع الحفظ لما تتسكر الشاشة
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
            message = "حجم الصورة أكبر من ذاكرة الجهاز المتاحة"
            null
        } catch (e: Exception) {
            Sounds.play(Sound.Error)
            message = "حدث خطأ يرجى المحاولة مرة أخرى"
            null
        } finally {
            busy = null
        }
    }

    // بعد الماسح أو الاستيراد
    suspend fun finish(sources: List<Uri>, mode: ScanMode) {
        if (sources.isEmpty()) return
        if (mode == ScanMode.IdCard && sources.size < 2) message = "تم تصوير وجه واحد فقط من الهوية"

        val doc = run("جار تجهيز المستند") { library.create(sources, mode, filter) } ?: return
        Sounds.play(Sound.Success)

        if (mode == ScanMode.Text) {
            run("جار قراءة النص") {
                val file = library.storage.file(doc.pages.first().output)
                val text = withContext(Dispatchers.Default) { TextReader.read(app, file) }
                library.setText(doc.id, text)
            }
            open(Screen.Text(doc.id))
        } else {
            open(Screen.Editor(doc.id))
        }
    }
}

val LocalApp = staticCompositionLocalOf<AppState> { error("AppState missing") }
