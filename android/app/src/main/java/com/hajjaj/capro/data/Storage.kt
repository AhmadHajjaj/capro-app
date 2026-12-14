package com.hajjaj.capro.data

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONArray
import java.io.File
import java.util.UUID

// التخزين داخل مجلد التطبيق الخاص فقط
class Storage(context: Context) {
    val root = File(context.filesDir, "capro").apply { mkdirs() }
    private val cache = File(context.cacheDir, "share").apply { mkdirs() }
    private val index = File(root, "index.json")

    fun file(rel: String) = File(root, rel)

    fun folder(docId: String) = File(root, "docs/$docId")

    fun newPath(docId: String, ext: String = "jpg"): String {
        folder(docId).mkdirs()
        return "docs/$docId/${UUID.randomUUID()}.$ext"
    }

    fun writeJpeg(bitmap: Bitmap, docId: String, quality: Int = 90): String {
        val rel = newPath(docId)
        file(rel).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }
        return rel
    }

    fun writePng(bitmap: Bitmap, docId: String): String {
        val rel = newPath(docId, "png")
        file(rel).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return rel
    }

    fun copy(source: File, docId: String): String {
        val rel = newPath(docId, source.extension.ifEmpty { "jpg" })
        source.copyTo(file(rel), overwrite = true)
        return rel
    }

    fun remove(rel: String) {
        file(rel).delete()
    }

    fun removeFolder(docId: String) {
        folder(docId).deleteRecursively()
    }

    // مجلدات ما لها مستند (مسودات القوالب مثلاً)
    fun cleanOrphans(keep: Set<String>) {
        File(root, "docs").listFiles()?.filter { it.name !in keep }?.forEach { it.deleteRecursively() }
    }

    fun shareFile(name: String) = File(cache, name)

    fun load(): List<ScanDoc> = runCatching {
        JSONArray(index.readText()).objects().map { it.toDoc() }
    }.getOrDefault(emptyList())

    // كتابة آمنة: ملف مؤقت ثم إعادة تسمية
    fun save(docs: List<ScanDoc>) {
        val tmp = File(root, "index.json.tmp")
        tmp.writeText(JSONArray(docs.map { it.toJson() }).toString())
        tmp.renameTo(index)
    }
}
