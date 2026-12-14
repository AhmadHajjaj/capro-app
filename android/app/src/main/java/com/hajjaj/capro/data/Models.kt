package com.hajjaj.capro.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

// الفلاتر
enum class PageFilter(val label: String) {
    Original("الأصلي"),
    Enhanced("محسّن"),
    Gray("رمادي"),
    Mono("أبيض وأسود"),
    Vivid("ألوان زاهية"),
}

// موضع التوقيع أو الختم
enum class StampSpot(val label: String) {
    BottomRight("أسفل يمين"),
    BottomCenter("أسفل الوسط"),
    BottomLeft("أسفل يسار"),
}

// الموضع حر: المركز بنسبة من الصفحة، والعرض نسبة من عرضها، والميلان بالدرجات
data class Stamp(
    val file: String,
    val spot: StampSpot = StampSpot.BottomLeft,
    val scale: Float = 0.28f,
    val cx: Float = -1f,
    val cy: Float = -1f,
    val rotation: Float = 0f,
)

// الأصل يبقى كما هو، والتعديلات تُطبّق فوقه
data class ScanPage(
    val id: String = UUID.randomUUID().toString(),
    val original: String,
    val output: String,
    val filter: PageFilter = PageFilter.Enhanced,
    val turns: Int = 0,
    val stamps: List<Stamp> = emptyList(),
)

enum class DocKind { Document, IdCard, Passport, Merged, Template, Image }

// المجلدات: كل ملف حسب نوعه
enum class DocFolder(val label: String) {
    Images("صوري"),
    Pdf("ملفات PDF"),
}

data class ScanDoc(
    val id: String,
    val title: String,
    val createdAt: Long,
    val pages: List<ScanPage>,
    val kind: DocKind = DocKind.Document,
    val text: String? = null,
    val folder: DocFolder = DocFolder.Pdf,
) {
    val cover: String? get() = pages.firstOrNull()?.output
}

// أوضاع المسح
enum class ScanMode(val label: String, val hint: String, val maxPages: Int) {
    Document("مستند", "صفحة أو أكثر مع ضبط تلقائي", 50),
    IdCard("هوية", "الوجهان في صفحة واحدة", 2),
    Text("قراءة نص", "استخراج النص من الصورة", 1);

    val onA4: Boolean get() = this == IdCard
}

// JSON
fun ScanDoc.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("createdAt", createdAt)
    .put("kind", kind.name)
    .put("folder", folder.name)
    .put("text", text ?: JSONObject.NULL)
    .put("pages", JSONArray(pages.map { it.toJson() }))

fun ScanPage.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("original", original)
    .put("output", output)
    .put("filter", filter.name)
    .put("turns", turns)
    .put("stamps", JSONArray(stamps.map {
        JSONObject().put("file", it.file).put("spot", it.spot.name).put("scale", it.scale.toDouble())
            .put("cx", it.cx.toDouble()).put("cy", it.cy.toDouble()).put("rotation", it.rotation.toDouble())
    }))

fun JSONObject.toDoc(): ScanDoc = ScanDoc(
    id = getString("id"),
    title = getString("title"),
    createdAt = getLong("createdAt"),
    kind = enumOr(optString("kind"), DocKind.Document),
    folder = enumOr(optString("folder"), DocFolder.Pdf),
    text = if (isNull("text")) null else optString("text"),
    pages = getJSONArray("pages").objects().map { it.toPage() },
)

private fun JSONObject.toPage(): ScanPage = ScanPage(
    id = getString("id"),
    original = getString("original"),
    output = getString("output"),
    filter = enumOr(optString("filter"), PageFilter.Enhanced),
    turns = optInt("turns"),
    stamps = optJSONArray("stamps")?.objects()?.map {
        Stamp(
            it.getString("file"),
            enumOr(it.optString("spot"), StampSpot.BottomLeft),
            it.optDouble("scale", 0.28).toFloat(),
            it.optDouble("cx", -1.0).toFloat(),
            it.optDouble("cy", -1.0).toFloat(),
            it.optDouble("rotation", 0.0).toFloat(),
        )
    }.orEmpty(),
)

fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: fallback
