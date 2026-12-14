package com.hajjaj.capro

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hajjaj.capro.core.PdfWriter
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

// ملفات للفحص بأدوات خارجية: عادي ومقفل
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PdfTest {
    @Test
    fun writes() {
        val b = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.WHITE)
        c.drawRect(50f, 50f, 550f, 150f, Paint().apply { color = Color.rgb(242, 181, 68) })
        val dir = File("build/pdftest").apply { mkdirs() }
        for ((name, pw) in listOf("plain" to null, "locked" to "Kw2026")) {
            File(dir, "$name.pdf").outputStream().use { out ->
                val w = PdfWriter(out, pw)
                repeat(2) { w.page(PdfWriter.jpeg(b, 80), 600, 800, 595f, 842f, 20f, 30f, 555f, 740f) }
                w.finish()
            }
        }
    }
}
