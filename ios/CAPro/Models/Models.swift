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
    var spot: StampSpot
    var scale: Double = 0.28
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
