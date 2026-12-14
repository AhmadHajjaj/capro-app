import Combine
import UIKit
import VisionKit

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
        if VNDocumentCameraViewController.isSupported {
            scanning = mode
        } else {
            // المحاكي ما فيه كاميرا
            importing = true
        }
    }

    func run(_ label: String, _ work: @escaping () async throws -> Void) async {
        busy = label
        defer { busy = nil }
        do {
            try await work()
        } catch {
            message = "صار خطأ، حاول مرة ثانية"
        }
    }

    // بعد الكاميرا أو الاستيراد
    func finish(_ sources: [PageSource], mode: ScanMode, library: Library, settings: Settings) async {
        guard !sources.isEmpty else { return }

        if mode == .idCard, sources.count < 2 {
            message = "صوّرنا وجه واحد فقط، تقدر تضيف الثاني لاحقاً"
        }

        var created: ScanDoc?
        await run("نجهّز المستند…") {
            created = try await library.create(sources, mode: mode, filter: settings.filter)
        }
        guard let doc = created else { return }

        if mode == .text {
            await run("نقرأ النص…") {
                let text = try await TextReader.read(Storage.shared.url(doc.pages[0].output))
                library.setText(text, for: doc.id)
            }
            reading = library.doc(doc.id)
        } else {
            opened = doc
        }
    }
}
