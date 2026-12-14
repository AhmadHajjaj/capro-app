import CoreTransferable
import PDFKit
import UIKit
import UniformTypeIdentifiers

// ملفات PDF نظيفة بدون أي شعار أو علامة مائية
enum PDFMaker {
    private static let a4 = CGRect(x: 0, y: 0, width: 595.2, height: 841.8)

    static func make(_ doc: ScanDoc) throws -> URL {
        let format = UIGraphicsPDFRendererFormat()
        format.documentInfo = [
            kCGPDFContextTitle as String: doc.title,
            kCGPDFContextCreator as String: "CAPro",
        ]

        let data = UIGraphicsPDFRenderer(bounds: a4, format: format).pdfData { ctx in
            for page in doc.pages {
                ctx.beginPage()
                guard let image = UIImage(contentsOfFile: Storage.shared.url(page.output).path) else { continue }
                image.draw(in: fit(image.size, in: a4))
            }
        }

        let url = Storage.shared.temp("\(safeName(doc.title)).pdf")
        try data.write(to: url, options: .atomic)
        return url
    }

    // صفحات PDF خارجي كصور، عشان ندمجها
    static func images(from url: URL) -> [UIImage] {
        guard let pdf = PDFDocument(url: url) else { return [] }
        return (0..<pdf.pageCount).compactMap { i in
            guard let page = pdf.page(at: i) else { return nil }
            let box = page.bounds(for: .mediaBox).size
            let scale = 2200 / max(box.width, box.height)
            return page.thumbnail(of: CGSize(width: box.width * scale, height: box.height * scale), for: .mediaBox)
        }
    }

    private static func fit(_ size: CGSize, in rect: CGRect) -> CGRect {
        let s = min(rect.width / size.width, rect.height / size.height)
        let w = size.width * s, h = size.height * s
        return CGRect(x: (rect.width - w) / 2, y: (rect.height - h) / 2, width: w, height: h)
    }

    private static func safeName(_ title: String) -> String {
        let bad = CharacterSet(charactersIn: "/\\:*?\"<>|")
        let name = title.components(separatedBy: bad).joined(separator: "-").trimmingCharacters(in: .whitespaces)
        return name.isEmpty ? "CAPro" : name
    }
}

// المشاركة: الملف يتجهز وقت الضغط فقط
struct PDFExport: Transferable {
    let doc: ScanDoc

    static var transferRepresentation: some TransferRepresentation {
        FileRepresentation(exportedContentType: .pdf) { export in
            SentTransferredFile(try PDFMaker.make(export.doc))
        }
    }
}
