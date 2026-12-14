import Foundation

// التخزين على الجهاز فقط
// المسارات نسبية لأن مجلد التطبيق يتغير مع التحديثات
final class Storage {
    static let shared = Storage()

    let root: URL
    private let fm = FileManager.default

    private init() {
        let base = fm.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        root = base.appending(path: "CAPro", directoryHint: .isDirectory)
        try? fm.createDirectory(at: root, withIntermediateDirectories: true)
    }

    private var index: URL { root.appending(path: "index.json") }

    func url(_ rel: String) -> URL { root.appending(path: rel) }

    func folder(_ doc: UUID) -> URL {
        root.appending(path: "docs/\(doc.uuidString)", directoryHint: .isDirectory)
    }

    func newPath(in doc: UUID, ext: String = "jpg") throws -> String {
        try fm.createDirectory(at: folder(doc), withIntermediateDirectories: true)
        return "docs/\(doc.uuidString)/\(UUID().uuidString).\(ext)"
    }

    func write(_ data: Data, in doc: UUID, ext: String = "jpg") throws -> String {
        let rel = try newPath(in: doc, ext: ext)
        try data.write(to: url(rel), options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
        return rel
    }

    func copy(_ source: URL, into doc: UUID) throws -> String {
        let ext = source.pathExtension.isEmpty ? "jpg" : source.pathExtension.lowercased()
        let rel = try newPath(in: doc, ext: ext)
        try fm.copyItem(at: source, to: url(rel))
        return rel
    }

    func remove(_ rel: String) {
        try? fm.removeItem(at: url(rel))
    }

    func removeFolder(_ doc: UUID) {
        try? fm.removeItem(at: folder(doc))
    }

    // يحذف مجلدات ما لها مستند (مسودات القوالب مثلاً)
    func cleanOrphans(keeping ids: Set<UUID>) {
        let docsDir = root.appending(path: "docs", directoryHint: .isDirectory)
        let folders = (try? fm.contentsOfDirectory(at: docsDir, includingPropertiesForKeys: nil)) ?? []
        for folder in folders where UUID(uuidString: folder.lastPathComponent).map({ !ids.contains($0) }) ?? true {
            try? fm.removeItem(at: folder)
        }
    }

    func temp(_ name: String) -> URL {
        let dir = fm.temporaryDirectory.appending(path: "CAPro", directoryHint: .isDirectory)
        try? fm.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir.appending(path: name)
    }

    func loadDocs() -> [ScanDoc] {
        guard let data = try? Data(contentsOf: index) else { return [] }
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        return (try? decoder.decode([ScanDoc].self, from: data)) ?? []
    }

    func save(_ docs: [ScanDoc]) {
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        guard let data = try? encoder.encode(docs) else { return }
        try? data.write(to: index, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
    }
}
