package com.hajjaj.capro.data

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.core.Pdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// مكتبة المستندات
// الحالة تتغير على الخيط الرئيسي فقط، والشغل الثقيل بالخلفية
class Library(private val context: Context) {
    val storage = Storage(context)

    var docs by mutableStateOf(storage.load().sortedByDescending { it.createdAt })
        private set

    // التراجع: نسخ سابقة لكل مستند أثناء تحريره
    private val history = HashMap<String, ArrayDeque<ScanDoc>>()
    val undoable = mutableStateMapOf<String, Int>()
    private val edits = Mutex()

    init {
        storage.cleanOrphans(docs.map { it.id }.toSet())
        docs.forEach { sweepFiles(it) }

        // الجوالات اللي رامها قليل
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        Imaging.maxSide = when {
            am.isLowRamDevice || am.memoryClass < 128 -> 1400
            am.memoryClass < 256 -> 1800
            else -> 2200
        }
    }

    fun doc(id: String): ScanDoc? = docs.firstOrNull { it.id == id }

    private fun snapshot(id: String) {
        val doc = doc(id) ?: return
        val stack = history.getOrPut(id) { ArrayDeque() }
        stack.addLast(doc)
        while (stack.size > 15) stack.removeFirst()
        undoable[id] = stack.size
    }

    suspend fun undo(id: String): Boolean = edits.withLock {
        val stack = history[id] ?: return false
        val prev = stack.removeLastOrNull() ?: return false
        undoable[id] = stack.size
        if (doc(id) == null) return false
        change(id) { prev }
        true
    }

    // بعد الخروج من المحرر: نمسح الملفات اللي ما عاد لها استخدام
    suspend fun endEditing(id: String) = edits.withLock {
        history.remove(id)
        undoable.remove(id)
        doc(id)?.let { d -> withContext(Dispatchers.IO) { sweepFiles(d) } }
    }

    private fun sweepFiles(doc: ScanDoc) {
        val used = doc.pages.flatMap { p -> listOf(p.original, p.output) + p.stamps.map { it.file } }
            .map { storage.file(it).name }.toSet()
        storage.folder(doc.id).listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
    }

    private suspend fun commit(next: List<ScanDoc>) {
        docs = next
        withContext(Dispatchers.IO) { storage.save(next) }
    }

    private suspend fun change(id: String, block: (ScanDoc) -> ScanDoc) {
        commit(docs.map { if (it.id == id) block(it) else it })
    }

    // الاستيراد: الصور لمجلد صوري، وكل PDF لمجلد ملفات PDF
    suspend fun importFiles(sources: List<Uri>): Int {
        val created = withContext(Dispatchers.Default) {
            sources.mapNotNull { uri ->
                val id = UUID.randomUUID().toString()
                val pdf = isPdf(uri)
                val rels = runCatching { expand(listOf(uri), id) }.getOrDefault(emptyList())
                if (rels.isEmpty()) return@mapNotNull null
                val pages = rels.map { ScanPage(original = it, output = it, filter = PageFilter.Original) }
                ScanDoc(
                    id = id,
                    title = displayName(uri) ?: titleFor(ScanMode.Document),
                    createdAt = System.currentTimeMillis(),
                    pages = pages,
                    kind = if (pdf) DocKind.Document else DocKind.Image,
                    folder = if (pdf) DocFolder.Pdf else DocFolder.Images,
                )
            }
        }
        if (created.isNotEmpty()) commit(created + docs)
        return created.size
    }

    // صور بالترتيب في ملف PDF واحد
    suspend fun mergeImages(sources: List<Uri>): ScanDoc {
        val id = UUID.randomUUID().toString()
        val pages = withContext(Dispatchers.Default) {
            expand(sources, id).map { ScanPage(original = it, output = it, filter = PageFilter.Original) }
        }
        val doc = ScanDoc(id, "ملف مدمج ${stamp()}", System.currentTimeMillis(), pages, DocKind.Merged, folder = DocFolder.Pdf)
        commit(listOf(doc) + docs)
        return doc
    }

    // القص: الأصل يتبدل بالصورة المقصوصة، والتعديلات تنعاد عليه
    suspend fun replaceOriginal(id: String, page: ScanPage, cropped: File) = edits.withLock {
        snapshot(id)
        val rel = withContext(Dispatchers.IO) { storage.copy(cropped, id) }
        render(id, page.copy(original = rel, turns = 0))
    }

    fun inFolder(folder: DocFolder) = docs.filter { it.folder == folder }

    private fun isPdf(uri: Uri): Boolean =
        context.contentResolver.getType(uri) == "application/pdf" || uri.path.orEmpty().endsWith(".pdf", ignoreCase = true)

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.substringBeforeLast('.') else null
        }
    }.getOrNull()

    // مستند جديد
    suspend fun create(sources: List<Uri>, mode: ScanMode, filter: PageFilter): ScanDoc {
        val id = UUID.randomUUID().toString()
        val pages = withContext(Dispatchers.Default) {
            var originals = expand(sources, id)
            if (mode.onA4) originals = listOf(Imaging.composeA4(storage, originals.take(mode.maxPages), id))
            originals.map { rel -> renderNew(rel, filter, id) }
        }

        val kind = when (mode) {
            ScanMode.IdCard -> DocKind.IdCard
            else -> DocKind.Document
        }
        val doc = ScanDoc(id, titleFor(mode), System.currentTimeMillis(), pages, kind)
        commit(listOf(doc) + docs)
        return doc
    }

    suspend fun addPages(id: String, sources: List<Uri>, filter: PageFilter) = edits.withLock {
        val added = withContext(Dispatchers.Default) {
            expand(sources, id).map { renderNew(it, filter, id) }
        }
        snapshot(id)
        change(id) { it.copy(pages = it.pages + added, text = null) }
    }

    // كل تعديل يعيد رسم الصفحة من الأصل
    // الملفات القديمة تبقى حتى يمكن التراجع
    suspend fun update(id: String, page: ScanPage) = edits.withLock {
        snapshot(id)
        render(id, page)
    }

    private suspend fun render(id: String, page: ScanPage) {
        val output = withContext(Dispatchers.Default) { Imaging.render(storage, page, id) }
        change(id) { doc -> doc.copy(pages = doc.pages.map { if (it.id == page.id) page.copy(output = output) else it }) }
    }

    suspend fun removePage(id: String, pageId: String) = edits.withLock {
        if (doc(id)?.pages?.any { it.id == pageId } != true) return@withLock
        snapshot(id)
        change(id) { doc -> doc.copy(pages = doc.pages.filterNot { it.id == pageId }, text = null) }
    }

    suspend fun movePage(id: String, from: Int, to: Int) {
        snapshot(id)
        change(id) { doc ->
            val list = doc.pages.toMutableList()
            if (from !in list.indices || to !in list.indices) return@change doc
            list.add(to, list.removeAt(from))
            doc.copy(pages = list)
        }
    }

    suspend fun setPageOrder(id: String, ids: List<String>) {
        if (doc(id)?.pages?.map { it.id } == ids) return
        snapshot(id)
        change(id) { doc ->
            val byId = doc.pages.associateBy { it.id }
            doc.copy(pages = ids.mapNotNull { byId[it] } + doc.pages.filter { it.id !in ids })
        }
    }

    suspend fun rename(id: String, title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty()) change(id) { it.copy(title = clean) }
    }

    suspend fun setText(id: String, text: String) = change(id) { it.copy(text = text) }

    suspend fun delete(id: String) {
        history.remove(id)
        undoable.remove(id)
        commit(docs.filterNot { it.id == id })
        withContext(Dispatchers.IO) { storage.removeFolder(id) }
    }

    // الدمج: صفحات جاهزة في مستند جديد
    suspend fun merge(files: List<File>, title: String, kind: DocKind = DocKind.Merged): ScanDoc {
        val id = UUID.randomUUID().toString()
        val pages = withContext(Dispatchers.IO) {
            files.map { f -> storage.copy(f, id).let { ScanPage(original = it, output = it, filter = PageFilter.Original) } }
        }
        val doc = ScanDoc(id, title, System.currentTimeMillis(), pages, kind)
        commit(listOf(doc) + docs)
        return doc
    }

    fun renderNew(rel: String, filter: PageFilter, id: String): ScanPage {
        val page = ScanPage(original = rel, output = rel, filter = filter)
        return page.copy(output = Imaging.render(storage, page, id))
    }

    // صور وملفات PDF إلى صفحات محفوظة، من خيط خلفي
    fun expand(sources: List<Uri>, id: String): List<String> = sources.flatMap { uri ->
        if (isPdf(uri)) {
            Pdf.pages(context, uri).map { storage.writeJpeg(it, id) }
        } else {
            // كل الصيغ (حتى HEIC) تتحول JPEG
            listOfNotNull(runCatching { storage.writeJpeg(Imaging.decode(context.contentResolver, uri), id, 92) }.getOrNull())
        }
    }

    // نسخة احتياطية: ملف مضغوط فيه الفهرس وكل الصفحات
    suspend fun exportBackup(out: OutputStream) = withContext(Dispatchers.IO) {
        val current = docs
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(BACKUP_INDEX))
            zip.write(org.json.JSONArray(current.map { it.toJson() }).toString().toByteArray())
            zip.closeEntry()
            current.forEach { doc ->
                storage.folder(doc.id).listFiles()?.forEach { f ->
                    zip.putNextEntry(ZipEntry("docs/${doc.id}/${f.name}"))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    // الاستعادة تضيف المستندات الناقصة فقط ولا تمس الموجود
    suspend fun importBackup(input: InputStream): Int {
        val temp = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            val restored = withContext(Dispatchers.IO) {
                val base = temp.canonicalPath + File.separator
                ZipInputStream(input.buffered()).use { zip ->
                    while (true) {
                        val e = zip.nextEntry ?: break
                        val target = File(temp, e.name)
                        // حماية من مسارات خارج المجلد
                        if (!target.canonicalPath.startsWith(base) || e.isDirectory) continue
                        target.parentFile?.mkdirs()
                        target.outputStream().use { zip.copyTo(it) }
                    }
                }
                val index = File(temp, BACKUP_INDEX)
                if (!index.exists()) throw IllegalArgumentException("not a backup")
                val have = docs.map { it.id }.toSet()
                org.json.JSONArray(index.readText()).objects().map { it.toDoc() }
                    .filter { it.id !in have && it.id.matches(Regex("[A-Za-z0-9-]+")) }
                    .filter { d ->
                        val from = File(temp, "docs/${d.id}")
                        from.exists() && from.copyRecursively(storage.folder(d.id), overwrite = true)
                    }
            }
            if (restored.isNotEmpty()) commit((restored + docs).sortedByDescending { it.createdAt })
            return restored.size
        } finally {
            withContext(Dispatchers.IO) { temp.deleteRecursively() }
        }
    }

    companion object {
        const val BACKUP_INDEX = "capro-backup.json"

        fun stamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        fun titleFor(mode: ScanMode) = "${mode.label} ${stamp()}"
    }
}
