import Combine
import UIKit

// تدفق المسح وحالة الانتظار المشتركة بين الشاشات
@MainActor
final class Flow: ObservableObject {
    @Published var scanning: ScanMode?
    @Published var importing = false
    @Published var busy: String?
    @Published var message: String?
    @Published var opened: ScanDoc?
    @Published var reading: ScanDoc?

    func scan(_ mode: ScanMode) {
        scanning = mode
    }

    func run(_ label: String, _ work: @escaping () async throws -> Void) async {
        busy = label
        defer { busy = nil }
        do {
            try await work()
        } catch {
            Sounds.play(.error)
            message = "حدث خطأ يرجى المحاولة مرة أخرى"
        }
    }

    // بعد الكاميرا أو الاستيراد
    // استيراد: كل ملف مستند مستقل
    func importFiles(_ urls: [URL], library: Library) async {
        guard !urls.isEmpty else { return }
        var count = 0
        await run("جار الاستيراد") {
            for url in urls {
                if try library.importFile(url) != nil { count += 1 }
            }
        }
        if count > 0 { Sounds.play(.success) }
    }

    func finish(_ sources: [PageSource], mode: ScanMode, library: Library, settings: Settings) async {
        guard !sources.isEmpty else { return }

        var created: ScanDoc?
        await run("جار تجهيز المستند") {
            created = try await library.create(sources, mode: mode, filter: settings.filter)
        }
        guard let doc = created else { return }
        Sounds.play(.success)

        if mode == .text {
            await run("جار قراءة النص") {
                let text = try await TextReader.read(Storage.shared.url(doc.pages[0].output))
                library.setText(text, for: doc.id)
            }
            reading = library.doc(doc.id)
        } else {
            opened = doc
        }
    }
}
