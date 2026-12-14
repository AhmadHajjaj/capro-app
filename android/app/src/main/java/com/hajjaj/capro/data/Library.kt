package com.hajjaj.capro.data

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hajjaj.capro.core.Imaging
import com.hajjaj.capro.core.Pdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    init {
        storage.cleanOrphans(docs.map { it.id }.toSet())

        // الجوالات اللي رامها قليل
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        Imaging.maxSide = when {
            am.isLowRamDevice || am.memoryClass < 128 -> 1400
            am.memoryClass < 256 -> 1800
            else -> 2200
        }
    }

    fun doc(id: String): ScanDoc? = docs.firstOrNull { it.id == id }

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
    suspend fun replaceOriginal(id: String, page: ScanPage, cropped: File) {
        val rel = withContext(Dispatchers.IO) { storage.copy(cropped, id) }
        val old = page.original
        update(id, page.copy(original = rel, turns = 0))
        storage.remove(old)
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

    suspend fun addPages(id: String, sources: List<Uri>, filter: PageFilter) {
        val added = withContext(Dispatchers.Default) {
            expand(sources, id).map { renderNew(it, filter, id) }
        }
        change(id) { it.copy(pages = it.pages + added) }
    }

    // كل تعديل يعيد رسم الصفحة من الأصل
    suspend fun update(id: String, page: ScanPage) {
        val output = withContext(Dispatchers.Default) { Imaging.render(storage, page, id) }
        val old = page.output
        change(id) { doc -> doc.copy(pages = doc.pages.map { if (it.id == page.id) page.copy(output = output) else it }) }
        if (old != page.original) storage.remove(old)
    }

    suspend fun removePage(id: String, pageId: String) {
        val page = doc(id)?.pages?.firstOrNull { it.id == pageId } ?: return
        change(id) { doc -> doc.copy(pages = doc.pages.filterNot { it.id == pageId }) }
        storage.remove(page.original)
        if (page.output != page.original) storage.remove(page.output)
    }

    suspend fun movePage(id: String, from: Int, to: Int) {
        change(id) { doc ->
            val list = doc.pages.toMutableList()
            if (from !in list.indices || to !in list.indices) return@change doc
            list.add(to, list.removeAt(from))
            doc.copy(pages = list)
        }
    }

    suspend fun setPageOrder(id: String, ids: List<String>) {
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

    companion object {
        fun stamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        fun titleFor(mode: ScanMode) = "${mode.label} ${stamp()}"
    }
}
