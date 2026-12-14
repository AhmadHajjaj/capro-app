import Vision

// قراءة النص العربي والإنجليزي بمحرك Apple على الجهاز
enum TextReader {
    static func read(_ url: URL) async throws -> String {
        try await Task.detached(priority: .userInitiated) {
            let request = VNRecognizeTextRequest()
            request.recognitionLevel = .accurate
            request.usesLanguageCorrection = true
            // العربي إذا كان مدعوماً في نسخة النظام
            let supported = (try? request.supportedRecognitionLanguages()) ?? []
            let wanted = ["ar-SA", "ar", "en-US"].filter(supported.contains)
            request.recognitionLanguages = wanted.isEmpty ? ["en-US"] : wanted

            try VNImageRequestHandler(url: url).perform([request])

            // من فوق لتحت، ومن اليمين لليسار
            let lines = (request.results ?? [])
                .sorted {
                    let a = $0.boundingBox, b = $1.boundingBox
                    if abs(a.midY - b.midY) > 0.012 { return a.midY > b.midY }
                    return a.midX > b.midX
                }
                .compactMap { $0.topCandidates(1).first?.string }

            return lines.joined(separator: "\n")
        }.value
    }

    static var supportsArabic: Bool {
        let langs = (try? VNRecognizeTextRequest().supportedRecognitionLanguages()) ?? []
        return langs.contains { $0.hasPrefix("ar") }
    }
}
