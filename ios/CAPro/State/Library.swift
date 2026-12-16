import Combine
import UIKit

// مصدر الصفحات: صورة من الكاميرا أو ملف من الجهاز
enum PageSource {
    case image(UIImage)
    case file(URL)
}

// مكتبة المستندات
@MainActor
final class Library: ObservableObject {
    @Published private(set) var docs: [ScanDoc]
    private let store = Storage.shared

    init() {
        docs = Storage.shared.loadDocs().sorted { $0.createdAt > $1.createdAt }
        Storage.shared.cleanOrphans(keeping: Set(docs.map(\.id)))
    }

    func doc(_ id: UUID) -> ScanDoc? { docs.first { $0.id == id } }

    private func index(of id: UUID) -> Int? { docs.firstIndex { $0.id == id } }

    private func commit() { store.save(docs) }

    // مستند جديد
    @discardableResult
    func create(_ sources: [PageSource], mode: ScanMode, filter: PageFilter, title: String? = nil) async throws -> ScanDoc {
        let id = UUID()
        let originals = try expand(sources, into: id)

        var pages: [ScanPage] = []
        for rel in originals {
            var page = ScanPage(original: rel, output: rel, filter: filter)
            page.output = try await Imaging.render(page, in: id)
            pages.append(page)
        }

        let doc = ScanDoc(id: id, title: title ?? Self.title(for: mode), createdAt: .now, pages: pages, kind: .document)
        docs.insert(doc, at: 0)
        commit()
        return doc
    }

    func addPages(_ sources: [PageSource], to id: UUID, filter: PageFilter) async throws {
        var added: [ScanPage] = []
        for rel in try expand(sources, into: id) {
            var page = ScanPage(original: rel, output: rel, filter: filter)
            page.output = try await Imaging.render(page, in: id)
            added.append(page)
        }
        guard let i = index(of: id) else { return }
        docs[i].pages += added
        commit()
    }

    // كل تعديل يعيد رسم الصفحة من الأصل
    func update(_ page: ScanPage, in id: UUID) async throws {
        var page = page
        let old = page.output
        page.output = try await Imaging.render(page, in: id)

        guard let i = index(of: id), let p = docs[i].pages.firstIndex(where: { $0.id == page.id }) else { return }
        docs[i].pages[p] = page
        if old != page.original { store.remove(old) }
        commit()
    }

    func removePage(_ pageID: UUID, from id: UUID) {
        guard let i = index(of: id), let p = docs[i].pages.firstIndex(where: { $0.id == pageID }) else { return }
        let page = docs[i].pages.remove(at: p)
        store.remove(page.original)
        if page.output != page.original { store.remove(page.output) }
        commit()
    }

    func movePages(in id: UUID, from: IndexSet, to: Int) {
        guard let i = index(of: id) else { return }
        docs[i].pages.move(fromOffsets: from, toOffset: to)
        commit()
    }

    func rename(_ id: UUID, to title: String) {
        let clean = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty, let i = index(of: id) else { return }
        docs[i].title = clean
        commit()
    }

    func setText(_ text: String, for id: UUID) {
        guard let i = index(of: id) else { return }
        docs[i].text = text
        commit()
    }

    func delete(_ id: UUID) {
        docs.removeAll { $0.id == id }
        store.removeFolder(id)
        commit()
    }

    func saveStamp(_ image: UIImage, in id: UUID) throws -> String {
        guard let data = image.pngData() else { throw ImagingError.unreadable }
        return try store.write(data, in: id, ext: "png")
    }

    // الدمج: صفحات جاهزة في مستند جديد
    @discardableResult
    func merge(_ files: [URL], title: String, kind: DocKind = .merged) throws -> ScanDoc {
        let id = UUID()
        let pages = try files.map { url -> ScanPage in
            let rel = try store.copy(url, into: id)
            return ScanPage(original: rel, output: rel, filter: .original)
        }
        let doc = ScanDoc(id: id, title: title, createdAt: .now, pages: pages, kind: kind)
        docs.insert(doc, at: 0)
        commit()
        return doc
    }

    // القص يستبدل الأصل، ثم تُعاد المعالجة كما في Android
    func replaceOriginal(_ page: ScanPage, in id: UUID, data: Data) async throws {
        let rel = try store.write(data, in: id)
        var copy = page
        copy.original = rel
        copy.turns = 0
        try await update(copy, in: id)
    }

    // كل ملف يصير مستنداً مستقلاً، بلا فلتر، مثل Android
    func importFile(_ url: URL) throws -> ScanDoc? {
        let id = UUID()
        let isPDF = url.pathExtension.lowercased() == "pdf"
        let rels = try expand([.file(url)], into: id)
        guard !rels.isEmpty else { return nil }

        let pages = rels.map { ScanPage(original: $0, output: $0, filter: .original) }
        let doc = ScanDoc(
            id: id,
            title: url.deletingPathExtension().lastPathComponent,
            createdAt: .now,
            pages: pages,
            kind: isPDF ? .document : .image,
            folder: isPDF ? .pdf : .images
        )
        docs.insert(doc, at: 0)
        commit()
        return doc
    }

    // صور وملفات PDF إلى صفحات محفوظة
    func expand(_ sources: [PageSource], into id: UUID) throws -> [String] {
        var out: [String] = []
        for source in sources {
            switch source {
            case .image(let image):
                if let data = image.jpegData(compressionQuality: 0.92) {
                    out.append(try store.write(data, in: id))
                }
            case .file(let url):
                let scoped = url.startAccessingSecurityScopedResource()
                defer { if scoped { url.stopAccessingSecurityScopedResource() } }

                if url.pathExtension.lowercased() == "pdf" {
                    for image in PDFMaker.images(from: url) {
                        if let data = image.jpegData(compressionQuality: 0.9) {
                            out.append(try store.write(data, in: id))
                        }
                    }
                } else if let image = UIImage(contentsOfFile: url.path), let data = image.jpegData(compressionQuality: 0.92) {
                    // نحوّل كل الصيغ (حتى HEIC) إلى JPEG
                    out.append(try store.write(data, in: id))
                }
            }
        }
        return out
    }

    static func stamp() -> String {
        Date.now.formatted(.dateTime.year().month(.twoDigits).day(.twoDigits).hour().minute().locale(Locale(identifier: "en_GB")))
    }

    static func title(for mode: ScanMode) -> String { "\(mode.label) \(stamp())" }
}
