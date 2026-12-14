package com.hajjaj.capro.core

import android.content.Context
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

// قراءة النص العربي والإنجليزي على الجهاز
object TextReader {
    private val langs = listOf("ara", "eng")

    // ملفات اللغات تُنسخ من التطبيق أول مرة
    private fun dataPath(context: Context): String {
        val dir = File(context.filesDir, "tesseract/tessdata").apply { mkdirs() }
        for (lang in langs) {
            val target = File(dir, "$lang.traineddata")
            if (target.exists()) continue
            context.assets.open("tessdata/$lang.traineddata").use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
        }
        return dir.parentFile!!.absolutePath
    }

    // تُستدعى من خيط خلفي
    fun read(context: Context, image: File): String = readAll(context, listOf(image))

    // عدة صفحات بتهيئة واحدة، والصفحات مفصولة بخط
    fun readAll(context: Context, images: List<File>): String {
        val api = TessBaseAPI()
        try {
            if (!api.init(dataPath(context), langs.joinToString("+"))) return ""
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            api.setVariable("preserve_interword_spaces", "1")
            return images.filter { it.exists() }.map { f ->
                api.setImage(f)
                clean(api.getUTF8Text().orEmpty()).also { api.clear() }
            }.filter { it.isNotBlank() }.joinToString("\n\n— — —\n\n")
        } finally {
            api.recycle()
        }
    }

    private fun clean(raw: String) = raw
        .replace("\r", "")
        .replace(Regex("[ \\t]+\\n"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}
