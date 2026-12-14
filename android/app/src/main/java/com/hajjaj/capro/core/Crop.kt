package com.hajjaj.capro.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import java.io.File
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

// القص بأربع زوايا مع تعديل المنظور
object Crop {
    // زوايا افتراضية بنسب من الصورة: فوق يسار، فوق يمين، تحت يمين، تحت يسار
    fun inset(): List<PointF> = listOf(PointF(0.06f, 0.06f), PointF(0.94f, 0.06f), PointF(0.94f, 0.94f), PointF(0.06f, 0.94f))

    fun full(): List<PointF> = listOf(PointF(0f, 0f), PointF(1f, 0f), PointF(1f, 1f), PointF(0f, 1f))

    // كشف حواف الورقة تلقائياً
    // الخطوات: تصغير، ثم منطقة الورقة، ثم الغلاف المحدب، ثم أكبر رباعي داخله
    fun detect(src: Bitmap): List<PointF> {
        val scale = 320f / max(src.width, src.height)
        val w = max(1, (src.width * scale).roundToInt())
        val h = max(1, (src.height * scale).roundToInt())
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)

        val luma = IntArray(px.size) {
            val c = px[it]
            (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
        }
        val smooth = blur(blur(luma, w, h), w, h)

        // المحاولة الأولى: الورقة أفتح من الخلفية
        val t = otsu(smooth)
        val bright = BooleanArray(smooth.size) { smooth[it] > t }
        quad(largest(bright, w, h), w, h)?.let { return it }

        // المحاولة الثانية: منطقة تحيطها حواف واضحة، ولازم تكون كبيرة حتى ما نمسك جدول داخل الورقة
        quad(largest(enclosed(smooth, w, h), w, h), w, h, minArea = 0.3f)?.let { return it }

        return inset()
    }

    // أكبر رباعي داخل الغلاف المحدب للمنطقة
    private fun quad(region: IntArray?, w: Int, h: Int, minArea: Float = 0.15f): List<PointF>? {
        if (region == null) return null
        val area = region.size.toFloat() / (w * h)
        if (area < minArea || area > 0.985f) return null

        // نكتفي بنقاط الحافة لكل صف حتى يكون الحساب خفيف
        val left = IntArray(h) { Int.MAX_VALUE }
        val right = IntArray(h) { -1 }
        for (i in region) {
            val x = i % w
            val y = i / w
            if (x < left[y]) left[y] = x
            if (x > right[y]) right[y] = x
        }
        val pts = ArrayList<PointF>()
        for (y in 0 until h) if (right[y] >= 0) {
            pts += PointF(left[y].toFloat(), y.toFloat())
            pts += PointF(right[y].toFloat(), y.toFloat())
        }

        val hull = hull(pts)
        if (hull.size < 4) return null
        val step = max(1, hull.size / 60)
        val hp = hull.filterIndexed { i, _ -> i % step == 0 }
        val n = hp.size
        if (n < 4) return null

        // أكبر مساحة بأربع نقاط مرتبة على الغلاف
        var best = 0f
        var bi = 0; var bj = 1; var bk = 2; var bl = 3
        for (a in 0 until n) for (c in a + 2 until n) {
            var m1 = -1; var area1 = 0f
            for (b in a + 1 until c) {
                val t = tri(hp[a], hp[b], hp[c])
                if (t > area1) { area1 = t; m1 = b }
            }
            var m2 = -1; var area2 = 0f
            for (d in c + 1 until n + a) {
                val t = tri(hp[a], hp[c], hp[d % n])
                if (t > area2) { area2 = t; m2 = d % n }
            }
            if (m1 >= 0 && m2 >= 0 && area1 + area2 > best) {
                best = area1 + area2
                bi = a; bj = m1; bk = c; bl = m2
            }
        }

        // ورقة حقيقية تملأ أغلب الغلاف
        val hullArea = polyArea(hull)
        if (hullArea <= 0f || best / hullArea < 0.8f) return null

        val corners = listOf(hp[bi], hp[bj], hp[bk], hp[bl]).map { PointF((it.x + 0.5f) / w, (it.y + 0.5f) / h) }
        return order(corners)
    }

    // الترتيب: فوق يسار، فوق يمين، تحت يمين، تحت يسار
    private fun order(p: List<PointF>): List<PointF> {
        val tl = p.minBy { it.x + it.y }
        val br = p.maxBy { it.x + it.y }
        val rest = p.filter { it !== tl && it !== br }
        if (rest.size != 2) return p
        val tr = rest.maxBy { it.x - it.y }
        val bl = rest.minBy { it.x - it.y }
        return listOf(tl, tr, br, bl)
    }

    private fun tri(a: PointF, b: PointF, c: PointF) =
        kotlin.math.abs((b.x - a.x) * (c.y - a.y) - (c.x - a.x) * (b.y - a.y)) / 2f

    private fun polyArea(p: List<PointF>): Float {
        var s = 0f
        for (i in p.indices) {
            val a = p[i]; val b = p[(i + 1) % p.size]
            s += a.x * b.y - b.x * a.y
        }
        return kotlin.math.abs(s) / 2f
    }

    // الغلاف المحدب
    private fun hull(points: List<PointF>): List<PointF> {
        val p = points.sortedWith(compareBy({ it.x }, { it.y }))
        if (p.size < 3) return p
        fun cross(o: PointF, a: PointF, b: PointF) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        val lower = ArrayList<PointF>()
        for (pt in p) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), pt) <= 0) lower.removeAt(lower.lastIndex)
            lower += pt
        }
        val upper = ArrayList<PointF>()
        for (pt in p.asReversed()) {
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), pt) <= 0) upper.removeAt(upper.lastIndex)
            upper += pt
        }
        return lower.dropLast(1) + upper.dropLast(1)
    }

    // أكبر منطقة متصلة
    private fun largest(mask: BooleanArray, w: Int, h: Int): IntArray? {
        val seen = BooleanArray(mask.size)
        val queue = IntArray(mask.size)
        var best: IntArray? = null
        for (start in mask.indices) {
            if (!mask[start] || seen[start]) continue
            var head = 0; var tail = 0
            queue[tail++] = start; seen[start] = true
            while (head < tail) {
                val i = queue[head++]
                val x = i % w; val y = i / w
                if (x > 0 && mask[i - 1] && !seen[i - 1]) { seen[i - 1] = true; queue[tail++] = i - 1 }
                if (x < w - 1 && mask[i + 1] && !seen[i + 1]) { seen[i + 1] = true; queue[tail++] = i + 1 }
                if (y > 0 && mask[i - w] && !seen[i - w]) { seen[i - w] = true; queue[tail++] = i - w }
                if (y < h - 1 && mask[i + w] && !seen[i + w]) { seen[i + w] = true; queue[tail++] = i + w }
            }
            if (tail > (best?.size ?: 0)) best = queue.copyOf(tail)
        }
        return best
    }

    // ما داخل الحواف القوية، بعد استبعاد ما يتصل بإطار الصورة
    private fun enclosed(l: IntArray, w: Int, h: Int): BooleanArray {
        val mag = IntArray(l.size)
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val i = y * w + x
            val gx = -l[i - w - 1] - 2 * l[i - 1] - l[i + w - 1] + l[i - w + 1] + 2 * l[i + 1] + l[i + w + 1]
            val gy = -l[i - w - 1] - 2 * l[i - w] - l[i - w + 1] + l[i + w - 1] + 2 * l[i + w] + l[i + w + 1]
            mag[i] = kotlin.math.abs(gx) + kotlin.math.abs(gy)
        }
        val sorted = mag.sortedArray()
        val t = max(40, sorted[(sorted.size * 0.88).toInt()])
        val edge = BooleanArray(l.size) { mag[it] >= t }

        // تسميك الحواف حتى تتصل
        val thick = BooleanArray(l.size)
        for (y in 0 until h) for (x in 0 until w) if (edge[y * w + x]) {
            for (dy in -2..2) for (dx in -2..2) {
                val xx = x + dx; val yy = y + dy
                if (xx in 0 until w && yy in 0 until h) thick[yy * w + xx] = true
            }
        }

        // كل ما يوصل للإطار يعتبر خلفية
        val outside = BooleanArray(l.size)
        val queue = IntArray(l.size)
        var head = 0; var tail = 0
        fun push(i: Int) { if (!thick[i] && !outside[i]) { outside[i] = true; queue[tail++] = i } }
        for (x in 0 until w) { push(x); push((h - 1) * w + x) }
        for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
        while (head < tail) {
            val i = queue[head++]
            val x = i % w; val y = i / w
            if (x > 0) push(i - 1)
            if (x < w - 1) push(i + 1)
            if (y > 0) push(i - w)
            if (y < h - 1) push(i + w)
        }
        return BooleanArray(l.size) { !outside[it] }
    }

    // عتبة Otsu لفصل الورقة عن الخلفية
    private fun otsu(values: IntArray): Int {
        val hist = IntArray(256)
        values.forEach { hist[it.coerceIn(0, 255)]++ }
        val total = values.size
        var sum = 0.0
        for (i in 0 until 256) sum += i * hist[i].toDouble()
        var sumB = 0.0; var wB = 0; var best = 0.0; var threshold = 128
        for (i in 0 until 256) {
            wB += hist[i]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += i * hist[i].toDouble()
            val mB = sumB / wB
            val mF = (sum - sumB) / wF
            val between = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (between > best) { best = between; threshold = i }
        }
        return threshold
    }

    private fun blur(src: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(src.size)
        for (y in 0 until h) for (x in 0 until w) {
            var s = 0; var c = 0
            for (dy in -1..1) for (dx in -1..1) {
                val xx = x + dx; val yy = y + dy
                if (xx in 0 until w && yy in 0 until h) { s += src[yy * w + xx]; c++ }
            }
            out[y * w + x] = s / c
        }
        return out
    }

    // يقص ويعدّل المنظور، ويحفظ النتيجة في ملف جديد
    fun apply(src: Bitmap, corners: List<PointF>, out: File): File {
        val p = corners.map { PointF(it.x * src.width, it.y * src.height) }
        var w = max(dist(p[0], p[1]), dist(p[3], p[2]))
        var h = max(dist(p[0], p[3]), dist(p[1], p[2]))

        // ضبط الأبعاد: إذا قريبة من مقاس معروف نعتمده بالضبط
        val ratio = h / w
        val known = listOf(1.4142f, 1.2941f, 1f / 1.4142f, 1f / 1.2941f, 1f / 1.5858f, 1.5858f)
        known.minBy { kotlin.math.abs(it - ratio) }.let { k ->
            if (kotlin.math.abs(k - ratio) / k < 0.05f) h = w * k
        }
        val outW = w.roundToInt().coerceAtLeast(1)
        val outH = h.roundToInt().coerceAtLeast(1)
        val w2 = outW
        val h2 = outH

        val m = Matrix()
        m.setPolyToPoly(
            floatArrayOf(p[0].x, p[0].y, p[1].x, p[1].y, p[2].x, p[2].y, p[3].x, p[3].y), 0,
            floatArrayOf(0f, 0f, w2.toFloat(), 0f, w2.toFloat(), h2.toFloat(), 0f, h2.toFloat()), 0,
            4,
        )

        val result = Bitmap.createBitmap(w2, h2, Bitmap.Config.ARGB_8888)
        Canvas(result).apply {
            drawColor(Color.WHITE)
            drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        out.outputStream().use { result.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return out
    }

    // ضبط تلقائي كامل بدون شاشة، للتصوير بالدفعة
    fun auto(file: File): File {
        val bmp = Imaging.decode(file)
        val dir = File(file.parentFile, "crop").apply { mkdirs() }
        return apply(bmp, detect(bmp), File(dir, "${java.util.UUID.randomUUID()}.jpg"))
    }

    private fun dist(a: PointF, b: PointF) = hypot(a.x - b.x, a.y - b.y)
}
