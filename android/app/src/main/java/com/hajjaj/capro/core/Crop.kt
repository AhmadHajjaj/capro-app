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

    // كشف تلقائي بسيط: الورقة أفتح من الخلفية
    fun detect(src: Bitmap): List<PointF> {
        val scale = 160f / max(src.width, src.height)
        val w = max(1, (src.width * scale).roundToInt())
        val h = max(1, (src.height * scale).roundToInt())
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)

        val luma = IntArray(px.size) {
            val c = px[it]
            (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
        }
        val t = otsu(luma)

        var tl = -1; var tr = -1; var br = -1; var bl = -1
        var minSum = Int.MAX_VALUE; var maxSum = Int.MIN_VALUE
        var minDiff = Int.MAX_VALUE; var maxDiff = Int.MIN_VALUE
        var count = 0
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            if (luma[i] <= t) continue
            count++
            val s = x + y
            val d = x - y
            if (s < minSum) { minSum = s; tl = i }
            if (s > maxSum) { maxSum = s; br = i }
            if (d > maxDiff) { maxDiff = d; tr = i }
            if (d < minDiff) { minDiff = d; bl = i }
        }

        // إذا الورقة صغيرة جداً أو مالية الصورة، نرجع للافتراضي
        val area = count.toFloat() / (w * h)
        if (tl < 0 || area < 0.15f || area > 0.97f) return inset()

        fun pt(i: Int) = PointF((i % w + 0.5f) / w, (i / w + 0.5f) / h)
        return listOf(pt(tl), pt(tr), pt(br), pt(bl))
    }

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

    // يقص ويعدّل المنظور، ويحفظ النتيجة في ملف جديد
    fun apply(src: Bitmap, corners: List<PointF>, out: File): File {
        val p = corners.map { PointF(it.x * src.width, it.y * src.height) }
        val w = max(dist(p[0], p[1]), dist(p[3], p[2])).roundToInt().coerceAtLeast(1)
        val h = max(dist(p[0], p[3]), dist(p[1], p[2])).roundToInt().coerceAtLeast(1)

        val m = Matrix()
        m.setPolyToPoly(
            floatArrayOf(p[0].x, p[0].y, p[1].x, p[1].y, p[2].x, p[2].y, p[3].x, p[3].y), 0,
            floatArrayOf(0f, 0f, w.toFloat(), 0f, w.toFloat(), h.toFloat(), 0f, h.toFloat()), 0,
            4,
        )

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(result).apply {
            drawColor(Color.WHITE)
            drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        out.outputStream().use { result.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return out
    }

    private fun dist(a: PointF, b: PointF) = hypot(a.x - b.x, a.y - b.y)
}
