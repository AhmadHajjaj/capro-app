package com.hajjaj.capro.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.content.FileProvider
import com.hajjaj.capro.data.ScanDoc
import com.hajjaj.capro.data.Storage
import java.io.File
import kotlin.math.min

// جودة الملف: الحجم مقابل الوضوح
enum class PdfQuality(val label: String, val hint: String, val maxSide: Int, val jpeg: Int) {
    High("عالية", "أوضح صورة", 2200, 90),
    Medium("متوسطة", "مناسبة للطباعة والبريد", 1600, 80),
    Small("صغيرة", "للمراسلة والمواقع الحكومية", 1100, 62),
}

// ملفات PDF نظيفة بدون أي شعار أو علامة مائية
object Pdf {
    private const val A4_W = 595
    private const val A4_H = 842

    // تُستدعى من خيط خلفي
    fun make(storage: Storage, doc: ScanDoc, quality: PdfQuality = PdfQuality.Medium, password: String? = null): File {
        val file = storage.shareFile("${safeName(doc.title)}.pdf")
        file.outputStream().buffered().use { out ->
            val pdf = PdfWriter(out, password?.takeIf { it.isNotEmpty() })
            doc.pages.forEach { page ->
                val src = runCatching { Imaging.decode(storage.file(page.output)) }.getOrNull() ?: return@forEach
                val k = min(1f, quality.maxSide.toFloat() / maxOf(src.width, src.height))
                val bmp = if (k < 1f) Bitmap.createScaledBitmap(src, (src.width * k).toInt(), (src.height * k).toInt(), true) else src
                val s = min(A4_W.toFloat() / bmp.width, A4_H.toFloat() / bmp.height)
                val w = bmp.width * s
                val h = bmp.height * s
                pdf.page(PdfWriter.jpeg(bmp, quality.jpeg), bmp.width, bmp.height, A4_W.toFloat(), A4_H.toFloat(), (A4_W - w) / 2, (A4_H - h) / 2, w, h)
                if (bmp !== src) bmp.recycle()
                src.recycle()
            }
            pdf.finish()
        }
        return file
    }

    // صفحات PDF خارجي كصور، عشان ندمجها
    fun pages(context: Context, uri: Uri): List<Bitmap> {
        val fd = context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyList()
        return PdfRenderer(fd).use { renderer ->
            (0 until renderer.pageCount).map { i ->
                renderer.openPage(i).use { page ->
                    val w = min(1654, Imaging.maxSide)
                    val h = w * page.height / page.width
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    Canvas(bmp).drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    bmp
                }
            }
        }
    }

    fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "مشاركة PDF"))
    }

    fun shareImages(context: Context, files: List<File>) {
        val uris = ArrayList(files.map { copy ->
            // نسخة في مجلد المشاركة حتى يقدر يقراها التطبيق الثاني
            val out = File(File(context.cacheDir, "share").apply { mkdirs() }, "${copy.nameWithoutExtension}.jpg")
            copy.copyTo(out, overwrite = true)
            FileProvider.getUriForFile(context, "${context.packageName}.files", out)
        })
        val send = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
        send.setType("image/jpeg").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "مشاركة"))
    }

    fun shareText(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, "مشاركة النص"))
    }

    private fun safeName(title: String): String =
        title.replace(Regex("[\\\\/:*?\"<>|]"), "-").trim().ifEmpty { "CAPro" }
}
