package com.hajjaj.capro.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.content.FileProvider
import com.hajjaj.capro.data.ScanDoc
import com.hajjaj.capro.data.Storage
import java.io.File
import kotlin.math.min

// ملفات PDF نظيفة بدون أي شعار أو علامة مائية
object Pdf {
    private const val A4_W = 595
    private const val A4_H = 842

    // تُستدعى من خيط خلفي
    fun make(storage: Storage, doc: ScanDoc): File {
        val pdf = PdfDocument()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

        doc.pages.forEachIndexed { i, page ->
            val sheet = pdf.startPage(PdfDocument.PageInfo.Builder(A4_W, A4_H, i + 1).create())
            runCatching { Imaging.decode(storage.file(page.output)) }.getOrNull()?.let { bmp ->
                val s = min(A4_W.toFloat() / bmp.width, A4_H.toFloat() / bmp.height)
                val w = bmp.width * s
                val h = bmp.height * s
                val left = (A4_W - w) / 2
                val top = (A4_H - h) / 2
                sheet.canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), paint)
            }
            pdf.finishPage(sheet)
        }

        val file = storage.shareFile("${safeName(doc.title)}.pdf")
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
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
