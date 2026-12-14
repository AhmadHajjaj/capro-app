import Foundation

// الفلاتر
enum PageFilter: String, Codable, CaseIterable, Identifiable {
    case original, enhanced, gray, mono, vivid

    var id: Self { self }

    var label: String {
        switch self {
        case .original: "الأصلي"
        case .enhanced: "محسّن"
        case .gray: "رمادي"
        case .mono: "أبيض وأسود"
        case .vivid: "ألوان زاهية"
        }
    }
}

// موضع التوقيع أو الختم
enum StampSpot: String, Codable, CaseIterable, Identifiable {
    case bottomRight, bottomCenter, bottomLeft

    var id: Self { self }

    var label: String {
        switch self {
        case .bottomRight: "أسفل يمين"
        case .bottomCenter: "أسفل الوسط"
        case .bottomLeft: "أسفل يسار"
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
    case document, idCard, passport, merged, template
}

struct ScanDoc: Codable, Hashable, Identifiable {
    let id: UUID
    var title: String
    let createdAt: Date
    var pages: [ScanPage]
    var kind: DocKind = .document
    var text: String?

    var cover: String? { pages.first?.output }
}

// أوضاع المسح
enum ScanMode: String, CaseIterable, Identifiable {
    case document, idCard, passport, text

    var id: Self { self }

    var label: String {
        switch self {
        case .document: "مستند"
        case .idCard: "بطاقة مدنية"
        case .passport: "جواز سفر"
        case .text: "قراءة نص"
        }
    }

    var hint: String {
        switch self {
        case .document: "صفحة أو أكثر مع قص تلقائي"
        case .idCard: "الوجهين في صفحة وحدة"
        case .passport: "صفحة البيانات بحجم A4"
        case .text: "صوّر ثم انسخ النص"
        }
    }

    var symbol: String {
        switch self {
        case .document: "doc.viewfinder"
        case .idCard: "person.text.rectangle"
        case .passport: "book.closed"
        case .text: "text.viewfinder"
        }
    }

    var maxPages: Int {
        switch self {
        case .document: 50
        case .idCard: 2
        case .passport, .text: 1
        }
    }

    var onA4: Bool { self == .idCard || self == .passport }
}
