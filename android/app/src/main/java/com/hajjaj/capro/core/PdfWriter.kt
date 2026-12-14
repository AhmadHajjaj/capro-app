package com.hajjaj.capro.core

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

// كاتب PDF صغير: صفحات صور JPEG، مع قفل بكلمة سر AES-128 اختياري
class PdfWriter(private val out: OutputStream, password: String?) {
    private class Counting(val target: OutputStream) : OutputStream() {
        var count = 0L
        override fun write(b: Int) { target.write(b); count++ }
        override fun write(b: ByteArray, off: Int, len: Int) { target.write(b, off, len); count += len }
    }

    private val sink = Counting(out)
    private val offsets = HashMap<Int, Long>()
    private val pageIds = ArrayList<Int>()
    private var next = 3 // 1 الفهرس، 2 الصفحات
    private val random = SecureRandom()
    private val fileId = ByteArray(16).also { random.nextBytes(it) }
    private val crypt = password?.let { Crypt(it, fileId, random) }

    init {
        write("%PDF-1.6\n%âãÏÓ\n".toByteArray(Charsets.ISO_8859_1))
    }

    private fun write(b: ByteArray) = sink.write(b)
    private fun write(s: String) = write(s.toByteArray(Charsets.ISO_8859_1))

    private fun begin(id: Int) {
        offsets[id] = sink.count
        write("$id 0 obj\n")
    }

    private fun stream(id: Int, dict: String, data: ByteArray) {
        val body = crypt?.encrypt(id, data) ?: data
        begin(id)
        write("<< $dict /Length ${body.size} >>\nstream\n")
        write(body)
        write("\nendstream\nendobj\n")
    }

    // صفحة بمقاس النقاط، والصورة في المستطيل المحدد
    fun page(jpeg: ByteArray, px: Int, py: Int, pageW: Float, pageH: Float, x: Float, y: Float, w: Float, h: Float) {
        val image = next++
        val content = next++
        val page = next++
        stream(image, "/Type /XObject /Subtype /Image /Width $px /Height $py /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode", jpeg)
        val draw = "q ${f(w)} 0 0 ${f(h)} ${f(x)} ${f(y)} cm /Im0 Do Q".toByteArray(Charsets.ISO_8859_1)
        stream(content, "", draw)
        begin(page)
        write("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${f(pageW)} ${f(pageH)}] /Resources << /XObject << /Im0 $image 0 R >> >> /Contents $content 0 R >>\nendobj\n")
        pageIds += page
    }

    fun finish() {
        begin(1)
        write("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        begin(2)
        write("<< /Type /Pages /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] /Count ${pageIds.size} >>\nendobj\n")
        var encryptRef = ""
        crypt?.let { c ->
            val id = next++
            begin(id)
            write("<< /Filter /Standard /V 4 /R 4 /Length 128 /CF << /StdCF << /AuthEvent /DocOpen /CFM /AESV2 /Length 16 >> >> /StmF /StdCF /StrF /StdCF /O <${hex(c.o)}> /U <${hex(c.u)}> /P ${Crypt.P} >>\nendobj\n")
            encryptRef = " /Encrypt $id 0 R"
        }
        val xref = sink.count
        val size = next
        val sb = StringBuilder("xref\n0 $size\n0000000000 65535 f \n")
        for (i in 1 until size) sb.append(String.format(java.util.Locale.ROOT, "%010d 00000 n \n", offsets[i] ?: 0L))
        val id = hex(fileId)
        sb.append("trailer\n<< /Size $size /Root 1 0 R$encryptRef /ID [<$id> <$id>] >>\nstartxref\n$xref\n%%EOF\n")
        write(sb.toString())
        sink.flush()
    }

    private fun f(v: Float) = String.format(java.util.Locale.ROOT, "%.2f", v)

    // معيار التشفير القياسي في PDF، المراجعة 4 مع AES
    private class Crypt(password: String, id: ByteArray, random: SecureRandom) {
        val o: ByteArray
        val u: ByteArray
        private val key: ByteArray
        private val rnd = random

        init {
            val user = pad(password)
            val owner = pad(ByteArray(16).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) })
            // مفتاح المالك
            var h = md5(owner)
            repeat(50) { h = md5(h) }
            var ov = rc4(h, user)
            for (i in 1..19) ov = rc4(ByteArray(16) { (h[it].toInt() xor i).toByte() }, ov)
            o = ov
            // مفتاح الملف
            val p = P
            var k = md5(user + o + byteArrayOf(p.toByte(), (p shr 8).toByte(), (p shr 16).toByte(), (p shr 24).toByte()) + id)
            repeat(50) { k = md5(k.copyOf(16)) }
            key = k.copyOf(16)
            // قيمة المستخدم
            var uv = rc4(key, md5(PAD + id))
            for (i in 1..19) uv = rc4(ByteArray(16) { (key[it].toInt() xor i).toByte() }, uv)
            u = uv + ByteArray(16)
        }

        fun encrypt(obj: Int, data: ByteArray): ByteArray {
            val salt = byteArrayOf(obj.toByte(), (obj shr 8).toByte(), (obj shr 16).toByte(), 0, 0) + "sAlT".toByteArray()
            val objKey = md5(key + salt).copyOf(16)
            val iv = ByteArray(16).also { rnd.nextBytes(it) }
            val c = Cipher.getInstance("AES/CBC/PKCS5Padding")
            c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(objKey, "AES"), IvParameterSpec(iv))
            return iv + c.doFinal(data)
        }

        companion object {
            // كل الصلاحيات مسموحة بعد فتح الملف
            const val P = -4
            val PAD = intArrayOf(
                0x28, 0xBF, 0x4E, 0x5E, 0x4E, 0x75, 0x8A, 0x41, 0x64, 0x00, 0x4E, 0x56, 0xFF, 0xFA, 0x01, 0x08,
                0x2E, 0x2E, 0x00, 0xB6, 0xD0, 0x68, 0x3E, 0x80, 0x2F, 0x0C, 0xA9, 0xFE, 0x64, 0x53, 0x69, 0x7A,
            ).map { it.toByte() }.toByteArray()

            // كلمة السر بترميز لاتيني، والأحرف العربية تتحول UTF-8 أولاً
            fun pad(pw: String): ByteArray = (pw.toByteArray(Charsets.UTF_8).take(32).toByteArray() + PAD).copyOf(32)

            fun md5(b: ByteArray): ByteArray = MessageDigest.getInstance("MD5").digest(b)

            fun rc4(key: ByteArray, data: ByteArray): ByteArray {
                val s = IntArray(256) { it }
                var j = 0
                for (i in 0 until 256) {
                    j = (j + s[i] + (key[i % key.size].toInt() and 0xFF)) and 0xFF
                    val t = s[i]; s[i] = s[j]; s[j] = t
                }
                var i = 0
                j = 0
                return ByteArray(data.size) { n ->
                    i = (i + 1) and 0xFF
                    j = (j + s[i]) and 0xFF
                    val t = s[i]; s[i] = s[j]; s[j] = t
                    (data[n].toInt() xor s[(s[i] + s[j]) and 0xFF]).toByte()
                }
            }
        }
    }

    companion object {
        fun hex(b: ByteArray) = b.joinToString("") { "%02X".format(it) }

        fun jpeg(bmp: android.graphics.Bitmap, quality: Int): ByteArray =
            ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
    }
}
