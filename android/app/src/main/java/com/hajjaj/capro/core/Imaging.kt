package com.hajjaj.capro.core

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.hajjaj.capro.data.PageFilter
import com.hajjaj.capro.data.ScanPage
import com.hajjaj.capro.data.StampSpot
import com.hajjaj.capro.data.Storage
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// معالجة الصور، تُستدعى من
object Imaging {
    // الأجهزة الضعيفة تشتغل بحجم
    var maxSide = 2200

    fun decode(file: File, maxSide: Int = this.maxSide): Bitmap =
        if (Build.VERSION.SDK_INT >= 28) {
            modern(ImageDecoder.createSource(file), maxSide)
        } else {
            legacy({ file.inputStream() }, maxSide)
        }

    fun decode(resolver: ContentResolver, uri: Uri, maxSide: Int = this.maxSide): Bitmap =
        if (Build.VERSION.SDK_INT >= 28) {
            modern(ImageDecoder.createSource(resolver, uri), maxSide)
        } else {
            legacy({ resolver.openInputStream(uri) ?: error("تعذر فتح الصورة") }, maxSide)
        }

    // أندرويد 9 وطالع
    private fun modern(source: ImageDecoder.Source, maxSide: Int): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
            val w = info.size.width
            val h = info.size.height
            val s = min(1f, maxSide.toFloat() / max(w, h))
            if (s < 1f) decoder.setTargetSize((w * s).roundToInt(), (h * s).roundToInt())
        }

    // أندرويد 7 و 8:
    private fun legacy(open: () -> InputStream, maxSide: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inMutable = true
        }
        var bmp = open().use { BitmapFactory.decodeStream(it, null, opts) } ?: error("صورة غير صالحة")

        val side = max(bmp.width, bmp.height)
        if (side > maxSide) {
            val s = maxSide.toFloat() / side
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * s).roundToInt(), (bmp.height * s).roundToInt(), true)
        }

        val degrees = runCatching { open().use { ExifInterface(it).rotationDegrees } }.getOrDefault(0)
        return if (degrees == 0) bmp else {
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
        }
    }

    // يرجّع مسار الناتج الجديد
    fun render(storage: Storage, page: ScanPage, docId: String): String =
        storage.writeJpeg(bitmap(storage, page), docId)

    // الصفحة بعد التدوير والفلتر
    fun bitmap(storage: Storage, page: ScanPage): Bitmap {
        var bmp = decode(storage.file(page.original))

        val turns = page.turns % 4
        if (turns != 0) {
            val m = Matrix().apply { postRotate(90f * turns) }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }

        bmp = apply(page.filter, bmp)

        if (page.stamps.isNotEmpty()) {
            if (!bmp.isMutable) bmp = bmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            for (s in page.stamps) {
                val mark = runCatching { decode(storage.file(s.file), 1400) }.getOrNull() ?: continue
                val (cx, cy) = center(s, bmp.width, bmp.height, mark)
                val w = bmp.width * s.scale
                val k = w / mark.width
                val m = Matrix().apply {
                    setScale(k, k)
                    postTranslate(-w / 2, -mark.height * k / 2)
                    postRotate(s.rotation)
                    postTranslate(cx, cy)
                }
                canvas.drawBitmap(mark, m, paint)
            }
        }

        return bmp
    }

    // مركز التوقيع بالبكسل، والتواقيع
    fun center(s: com.hajjaj.capro.data.Stamp, pw: Int, ph: Int, mark: Bitmap): Pair<Float, Float> {
        if (s.cx >= 0f) return s.cx * pw to s.cy * ph
        val w = pw * s.scale
        val h = w * mark.height / max(mark.width, 1)
        val margin = pw * 0.05f
        val y = ph - h - margin * 1.4f
        val x = when (s.spot) {
            StampSpot.BottomRight -> pw - w - margin
            StampSpot.BottomCenter -> (pw - w) / 2
            StampSpot.BottomLeft -> margin
        }
        return x + w / 2 to y + h / 2
    }


    // الفلاتر
    private fun apply(filter: PageFilter, src: Bitmap): Bitmap = when (filter) {
        PageFilter.Original -> src
        PageFilter.Enhanced -> flatten(src, gray = false, mono = false)
        PageFilter.Gray -> flatten(src, gray = true, mono = false)
        PageFilter.Mono -> flatten(src, gray = true, mono = true)
        PageFilter.Vivid -> matrix(src, saturation = 1.45f, contrast = 1.18f)
    }

    // إزالة الظلال: الورق أفتح من الحبر
    private fun flatten(src: Bitmap, gray: Boolean, mono: Boolean): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val paper = paperLayer(src, w, h)

        val r = IntArray(px.size)
        val g = IntArray(px.size)
        val b = IntArray(px.size)
        for (i in px.indices) {
            val c = px[i]
            val p = paper[i]
            r[i] = lift(Color.red(c), Color.red(p))
            g[i] = lift(Color.green(c), Color.green(p))
            b[i] = lift(Color.blue(c), Color.blue(p))
        }

        if (gray || mono) {
            for (i in px.indices) {
                val y = (r[i] * 299 + g[i] * 587 + b[i] * 114) / 1000
                r[i] = y; g[i] = y; b[i] = y
            }
        }
        if (mono) {
            val t = Crop.otsu(r)
            for (i in px.indices) {
                val v = if (r[i] < t) 0 else 255
                r[i] = v; g[i] = v; b[i] = v
            }
        }

        for (i in px.indices) px[i] = Color.rgb(r[i], g[i], b[i])
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    // لون الورق المحلي: أفتح قيمة حول كل نقطة، فيتجاهل الحروف
    private fun paperLayer(src: Bitmap, w: Int, h: Int): IntArray {
        val sw = max(1, w / 24)
        val sh = max(1, h / 24)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val sp = IntArray(sw * sh)
        small.getPixels(sp, 0, sw, 0, 0, sw, sh)
        val mx = IntArray(sw * sh)
        for (y in 0 until sh) for (x in 0 until sw) {
            var br = 0; var bg = 0; var bb = 0
            for (dy in -2..2) for (dx in -2..2) {
                val xx = x + dx; val yy = y + dy
                if (xx !in 0 until sw || yy !in 0 until sh) continue
                val c = sp[yy * sw + xx]
                br = max(br, Color.red(c)); bg = max(bg, Color.green(c)); bb = max(bb, Color.blue(c))
            }
            mx[y * sw + x] = Color.rgb(br, bg, bb)
        }
        val low = Bitmap.createBitmap(mx, sw, sh, Bitmap.Config.ARGB_8888)
        val full = Bitmap.createScaledBitmap(low, w, h, true)
        val out = IntArray(w * h)
        full.getPixels(out, 0, w, 0, 0, w, h)
        return out
    }

    // نرفع اللون نحو الأبيض
    private fun lift(v: Int, bg: Int): Int {
        val n = v * 255f / max(bg, 40)
        val contrasted = (n - 128f) * 1.25f + 128f
        return contrasted.roundToInt().coerceIn(0, 255)
    }

    private fun matrix(src: Bitmap, saturation: Float, contrast: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val t = (1f - contrast) * 128f
        val cm = ColorMatrix().apply {
            setSaturation(saturation)
            postConcat(ColorMatrix(floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }
}
