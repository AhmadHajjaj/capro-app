import Foundation

// الفلاتر
enum PageFilter: String, Codable, CaseIterable, Identifiable {
    case original, enhanced, gray, mono, vivid

    var id: Self { self }

    var label: String {
        switch self {
        case .original: return "الأصلي"
        case .enhanced: return "محسّن"
        case .gray: return "رمادي"
        case .mono: return "أبيض وأسود"
        case .vivid: return "ألوان زاهية"
        }
    }
}

// موضع التوقيع أو الختم
enum StampSpot: String, Codable, CaseIterable, Identifiable {
    case bottomRight, bottomCenter, bottomLeft

    var id: Self { self }

    var label: String {
        switch self {
        case .bottomRight: return "أسفل يمين"
        case .bottomCenter: return "أسفل الوسط"
        case .bottomLeft: return "أسفل يسار"
        }
    }
}

struct Stamp: Codable, Hashable {
    var file: String
    var spot: StampSpot = .bottomLeft
    var scale: Double = 0.28
    // موضع حر بنسبة من الصفحة، والدوران بالدرجات
    var cx: Double = -1
    var cy: Double = -1
    var rotation: Double = 0

    init(file: String, spot: StampSpot = .bottomLeft, scale: Double = 0.28, cx: Double = -1, cy: Double = -1, rotation: Double = 0) {
        self.file = file
        self.spot = spot
        self.scale = scale
        self.cx = cx
        self.cy = cy
        self.rotation = rotation
    }

    // الأختام القديمة بلا موضع حر تبقى صالحة
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: Keys.self)
        file = try c.decode(String.self, forKey: .file)
        spot = try c.decodeIfPresent(StampSpot.self, forKey: .spot) ?? .bottomLeft
        scale = try c.decodeIfPresent(Double.self, forKey: .scale) ?? 0.28
        cx = try c.decodeIfPresent(Double.self, forKey: .cx) ?? -1
        cy = try c.decodeIfPresent(Double.self, forKey: .cy) ?? -1
        rotation = try c.decodeIfPresent(Double.self, forKey: .rotation) ?? 0
    }

    private enum Keys: String, CodingKey { case file, spot, scale, cx, cy, rotation }
}

// الأصل يبقى كما هو، والتعديلات تُطبّق فوقه
struct ScanPage: Codable, Hashable, Identifiable {
    var id = UUID()
    var original: String
    var output: String
    var filter: PageFilter = .enhanced
    var turns = 0
    var stamps: [Stamp] = []
}

enum DocKind: String, Codable {
    case document, merged, image
}

// المجلدات: صور مستوردة وملفات PDF
enum DocFolder: String, Codable, CaseIterable, Identifiable {
    case images, pdf

    var id: Self { self }

    var label: String {
        switch self {
        case .images: return "صوري"
        case .pdf: return "ملفات PDF"
        }
    }

    var symbol: String {
        switch self {
        case .images: return "ic_image"
        case .pdf: return "ic_picture_as_pdf"
        }
    }

    var caption: String {
        switch self {
        case .images: return "مجلد الصور المستوردة"
        case .pdf: return "مجلد المستندات وملفات PDF"
        }
    }
}

struct ScanDoc: Codable, Hashable, Identifiable {
    let id: UUID
    var title: String
    let createdAt: Date
    var pages: [ScanPage]
    var kind: DocKind = .document
    var folder: DocFolder?
    var text: String?

    // المستندات القديمة بلا مجلد تُعد ملفات PDF
    var docFolder: DocFolder { folder ?? .pdf }

    var cover: String? { pages.first?.output }
}

// جودة الالتقاط
enum CaptureQuality: String, CaseIterable, Identifiable {
    case high, standard, fast

    var id: Self { self }

    var label: String {
        switch self {
        case .high: return "عالية"
        case .standard: return "متوسطة"
        case .fast: return "سريعة"
        }
    }

    // أبعاد الالتقاط نفسها في Android
    var width: Int32 {
        switch self {
        case .high: return 2592
        case .standard: return 1600
        case .fast: return 1280
        }
    }

    var height: Int32 {
        switch self {
        case .high: return 1944
        case .standard: return 1200
        case .fast: return 960
        }
    }

    var hint: String {
        switch self {
        case .high: return "أوضح صورة وأثقل"
        case .standard: return "مناسبة لأغلب المستندات"
        case .fast: return "أخف وأسرع"
        }
    }
}

// أوضاع المسح
enum ScanMode: String, CaseIterable, Identifiable {
    case document, text

    var id: Self { self }

    var label: String {
        switch self {
        case .document: return "مستند"
        case .text: return "قراءة نص"
        }
    }

    var hint: String {
        switch self {
        case .document: return "صفحة أو أكثر"
        case .text: return "استخراج النص من الصورة"
        }
    }

    var symbol: String {
        switch self {
        case .document: return "ic_document_scanner"
        case .text: return "ic_description"
        }
    }
}

// جودة ملف PDF، بنفس قيم Android
enum PdfQuality: String, CaseIterable, Identifiable, Codable {
    case high, medium, small

    var id: Self { self }

    var label: String {
        switch self {
        case .high: return "عالية"
        case .medium: return "متوسطة"
        case .small: return "صغيرة"
        }
    }

    var hint: String {
        switch self {
        case .high: return "أوضح صورة"
        case .medium: return "مناسبة للطباعة والبريد"
        case .small: return "للمراسلة والمواقع الحكومية"
        }
    }

    var maxSide: CGFloat {
        switch self {
        case .high: return 2200
        case .medium: return 1600
        case .small: return 1100
        }
    }

    var jpeg: CGFloat {
        switch self {
        case .high: return 0.90
        case .medium: return 0.80
        case .small: return 0.62
        }
    }
}
