package com.hajjaj.capro

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hajjaj.capro.core.Crop
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot
import kotlin.random.Random

// اختبار الضبط التلقائي على صور مصنوعة بزوايا وميلان مختلف
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class CropTest {
    private fun page(): Bitmap {
        val w = 1240; val h = 1754
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.rgb(246, 244, 238))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(60, 60, 70) }
        val r = Random(4)
        var y = 140f
        while (y < h - 140) {
            val len = 700 + r.nextInt(300)
            c.drawRect(w - 120f - len, y, w - 120f, y + 16, p)
            y += 48
        }
        return b
    }

    // صورة مثل صورة الجوال: خلفية وورقة مايلة بمنظور
    private fun photo(bg: Int, dst: FloatArray): Pair<Bitmap, FloatArray> {
        val pg = page()
        val W = 1500; val H = 2000
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(bg)
        val noise = Paint().apply { color = Color.argb(30, 0, 0, 0) }
        val r = Random(9)
        repeat(400) { c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, 3f + r.nextFloat() * 8, noise) }
        val m = Matrix()
        m.setPolyToPoly(floatArrayOf(0f, 0f, pg.width.toFloat(), 0f, pg.width.toFloat(), pg.height.toFloat(), 0f, pg.height.toFloat()), 0, dst, 0, 4)
        c.drawBitmap(pg, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out to FloatArray(8) { if (it % 2 == 0) dst[it] / W else dst[it] / H }
    }

    private fun check(name: String, bg: Int, dst: FloatArray) {
        val (img, truth) = photo(bg, dst)
        val found = Crop.detect(img)
        var worst = 0f
        found.forEachIndexed { i, p -> worst = maxOf(worst, hypot(p.x - truth[i * 2], p.y - truth[i * 2 + 1])) }
        val dir = File("../../docs/crop").apply { mkdirs() }
        File(dir, "$name-before.jpg").outputStream().use { img.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        Crop.apply(img, found, File(dir, "$name-after.jpg"))
        println("$name worst=$worst")
        assertTrue("$name corners off by $worst", worst < 0.03f)
    }

    @Test fun darkTable() = check("dark", Color.rgb(70, 55, 45), floatArrayOf(260f, 300f, 1250f, 220f, 1330f, 1700f, 150f, 1780f))
    @Test fun tilted() = check("tilted", Color.rgb(40, 45, 55), floatArrayOf(420f, 150f, 1380f, 420f, 1080f, 1850f, 120f, 1560f))
    @Test fun lightBackground() = check("light", Color.rgb(200, 200, 205), floatArrayOf(200f, 260f, 1300f, 300f, 1260f, 1760f, 240f, 1720f))
    @Test fun perspective() = check("perspective", Color.rgb(90, 80, 70), floatArrayOf(380f, 420f, 1120f, 420f, 1400f, 1880f, 100f, 1880f))
}
