import UIKit
import SwiftyTesseract

// قراءة النص بمحرك Tesseract نفسه كما في Android
enum TextReader {
    static func read(_ url: URL) async throws -> String {
        try await Task.detached(priority: .userInitiated) {
            guard let image = UIImage(contentsOfFile: url.path) else { return "" }
            let tesseract = Tesseract(languages: [.arabic, .english], dataSource: Bundle.main, engineMode: .tesseractOnly) {
                set(Tesseract.Variable("preserve_interword_spaces"), value: "1")
                set(Tesseract.Variable("tessedit_pageseg_mode"), value: "3")
            }
            let raw = try tesseract.performOCR(on: image).get()
            return clean(raw)
        }.value
    }

    private static func clean(_ raw: String) -> String {
        raw
            .replacingOccurrences(of: "\r", with: "")
            .replacingOccurrences(of: "[ \\t]+\\n", with: "\n", options: .regularExpression)
            .replacingOccurrences(of: "\\n{3,}", with: "\n\n", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)
    }

    // اللغات مرفقة مع التطبيق
    static var supportsArabic: Bool { true }
}
