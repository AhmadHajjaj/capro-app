package com.hajjaj.capro

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hajjaj.capro.data.DocFolder
import com.hajjaj.capro.data.DocKind
import com.hajjaj.capro.data.PageFilter
import com.hajjaj.capro.data.ScanDoc
import com.hajjaj.capro.data.ScanPage
import com.hajjaj.capro.data.Storage
import com.hajjaj.capro.ui.AppRoot
import com.hajjaj.capro.ui.CaproTheme
import com.hajjaj.capro.ui.LockScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

// لقطات الشاشات للعرض فقط
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun page(storage: Storage, id: String, seed: Int, card: Boolean = false): String {
        val w = 1240
        val h = 1754
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = Random(seed)
        if (card) {
            p.color = Color.rgb(220, 232, 240)
            c.drawRoundRect(170f, 160f, 1070f, 720f, 40f, 40f, p)
            c.drawRoundRect(170f, 860f, 1070f, 1420f, 40f, 40f, p)
            p.color = Color.rgb(170, 185, 200)
            c.drawRect(230f, 240f, 470f, 540f, p)
            for (i in 0 until 5) c.drawRect(560f, 260f + i * 70, 1000f - r.nextInt(200), 290f + i * 70, p)
            for (i in 0 until 6) c.drawRect(240f, 940f + i * 70, 1000f - r.nextInt(300), 970f + i * 70, p)
        } else {
            p.color = Color.rgb(40, 50, 70)
            c.drawRect(w - 140f - 520, 140f, w - 140f, 190f, p)
            p.color = Color.rgb(150, 158, 172)
            var y = 300f
            while (y < h - 200) {
                val len = 700 + r.nextInt(300)
                c.drawRect(w - 140f - len, y, w - 140f, y + 18, p)
                y += if (r.nextInt(6) == 0) 90 else 46
            }
        }
        return storage.writeJpeg(bmp, id)
    }

    private fun seed(): AppState {
        val ctx = compose.activity
        val storage = Storage(ctx)
        val docs = listOf(
            Triple("عقد إيجار الشقة", 3, false),
            Triple("هوية 2026-12-14 09:20", 1, true),
            Triple("شهادة راتب", 1, false),
            Triple("معاملة حكومية 2026-12-13", 4, false),
            Triple("فاتورة الكهرباء", 2, false),
            Triple("كشف حساب", 2, false),
            Triple("صورة الهوية", 1, true),
            Triple("إيصال", 1, false),
        ).mapIndexed { i, (title, count, card) ->
            val id = "doc$i"
            val pages = (0 until count).map { n ->
                val rel = page(storage, id, i * 10 + n, card)
                ScanPage(original = rel, output = rel, filter = PageFilter.Enhanced)
            }
            ScanDoc(id, title, System.currentTimeMillis() - i * 3_600_000L, pages, if (card) DocKind.IdCard else DocKind.Document,
                folder = if (i >= 6) DocFolder.Images else DocFolder.Pdf,
                text = if (i == 0) "عقد إيجار\n\nإنه في يوم الأحد الموافق ١٤ ديسمبر ٢٠٢٦ تم الاتفاق بين كل من:\nالطرف الأول (المؤجر): ...\nالطرف الثاني (المستأجر): ...\n\nالبند الأول: مدة العقد سنة واحدة تبدأ من تاريخ توقيعه.\nالبند الثاني: قيمة الإيجار الشهري ... دينار كويتي." else null)
        }
        storage.save(docs)
        return AppState(ctx)
    }

    private fun shot(name: String, dark: Boolean = true, setup: (AppState) -> Unit = {}) {
        com.hajjaj.capro.ui.Brand.dark = dark
        val app = seed()
        setup(app)
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { AppRoot() }
            }
        }
        Thread.sleep(800)
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        Thread.sleep(400)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/screens/$name.png")
    }

    @Test fun home() = shot("01-home")
    @Test fun editor() = shot("02-editor") { it.open(Screen.Editor("doc0")) }
    @Test fun idcard() = shot("03-idcard") { it.open(Screen.Editor("doc1")) }
    @Test fun text() = shot("04-text") { it.open(Screen.Text("doc0")) }
    @Test fun camera() = shot("05-camera") { it.open(Screen.Camera()) }
    @Test fun folder() = shot("06-folder-pdf") { it.open(Screen.Folder(DocFolder.Pdf)) }
    @Test fun merge() = shot("07-merge") { it.section = Section.Merge }
    @Test fun settings() = shot("08-settings") { it.section = Section.Settings }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun tabletHome() = shot("09-tablet-home")

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun tabletEditor() = shot("10-tablet-editor") { it.open(Screen.Editor("doc0")) }

    @Test
    fun importReview() {
        val app = seed()
        val dir = java.io.File(compose.activity.cacheDir, "pick").apply { mkdirs() }
        val uris = (0 until 9).map { n ->
            val f = java.io.File(dir, "p$n.jpg")
            val rel = page(app.library.storage, "pick", 100 + n, n % 4 == 1)
            app.library.storage.file(rel).copyTo(f, overwrite = true)
            android.net.Uri.fromFile(f)
        }
        app.open(Screen.Import(uris))
        render(app, "12-import")
    }

    @Test
    fun stampEditor() {
        val app = seed()
        val doc = app.library.doc("doc2")!!
        // توقيع مرسوم
        val sig = Bitmap.createBitmap(600, 240, Bitmap.Config.ARGB_8888)
        val c = Canvas(sig)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(19, 37, 77); style = Paint.Style.STROKE; strokeWidth = 9f; strokeCap = Paint.Cap.ROUND }
        val path = android.graphics.Path().apply { moveTo(30f, 170f); cubicTo(120f, 20f, 180f, 230f, 260f, 110f); cubicTo(320f, 30f, 380f, 210f, 450f, 120f); lineTo(570f, 150f) }
        c.drawPath(path, p)
        val file = app.library.storage.writePng(sig, doc.id)
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { com.hajjaj.capro.ui.StampEditor(doc.pages[0], file to 0.34f, {}, {}) }
            }
        }
        Thread.sleep(1500); compose.waitForIdle(); Thread.sleep(500); compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/screens/13-stamp-editor.png")
    }

    private fun render(app: AppState, name: String) {
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { AppRoot() }
            }
        }
        Thread.sleep(1200); compose.waitForIdle(); Thread.sleep(400); compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/screens/$name.png")
    }

    @Test fun homeLight() = shot("12-home-light", dark = false)
    @Test fun settingsLight() = shot("13-settings-light", dark = false) { it.section = Section.Settings }
    @Test fun editorLight() = shot("14-editor-light", dark = false) { it.open(Screen.Editor("doc0")) }

    @Test
    fun welcome() {
        com.hajjaj.capro.ui.Brand.dark = true
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { com.hajjaj.capro.ui.WelcomeScreen {} }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/screens/15-welcome.png")
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test
    fun shareSheet() {
        com.hajjaj.capro.ui.Brand.dark = true
        val app = seed()
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { AppRoot(); com.hajjaj.capro.ui.ShareSheet(app.library.docs.first()) {} }
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        com.github.takahirom.roborazzi.captureScreenRoboImage("../../docs/screens/16-share.png")
    }

    @Test
    fun watermark() {
        val bmp = com.hajjaj.capro.ui.watermarkBitmap(compose.activity, "نسخة للاطلاع فقط", 0x59C62828)
        java.io.File("../../docs/screens/17-watermark-text.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun splash() {
        var prev = 500
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { com.hajjaj.capro.ui.SplashScreen {} }
            }
        }
        for (t in listOf(500, 1000, 1400, 3600)) {
            compose.mainClock.advanceTimeBy((if (t == 500) 500 else t - prev).toLong())
            prev = t
            compose.onRoot().captureRoboImage("../../docs/screens/00-splash-$t.png")
        }
    }

    @Test
    fun lock() {
        val app = seed()
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalLayoutDirection provides LayoutDirection.Rtl) {
                CaproTheme { LockScreen {} }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/screens/11-lock.png")
    }
}
