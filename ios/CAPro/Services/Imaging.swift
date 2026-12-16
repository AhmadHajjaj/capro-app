import CoreImage
import CoreImage.CIFilterBuiltins
import UIKit

enum ImagingError: Error { case unreadable }

// معالجة الصور بعيداً عن الواجهة
enum Imaging {
    private static let context = CIContext(options: [.cacheIntermediates: false])
    private static let maxSide: CGFloat = 2200

    // يرجّع مسار الناتج الجديد
    static func render(_ page: ScanPage, in doc: UUID) async throws -> String {
        try await Task.detached(priority: .userInitiated) {
            try renderNow(page, in: doc)
        }.value
    }

    private static func renderNow(_ page: ScanPage, in doc: UUID) throws -> String {
        let store = Storage.shared
        guard var image = CIImage(contentsOf: store.url(page.original), options: [.applyOrientationProperty: true]) else {
            throw ImagingError.unreadable
        }

        let side = max(image.extent.width, image.extent.height)
        if side > maxSide {
            let s = maxSide / side
            image = image.transformed(by: CGAffineTransform(scaleX: s, y: s))
        }

        switch page.turns % 4 {
        case 1: image = image.oriented(.right)
        case 2: image = image.oriented(.down)
        case 3: image = image.oriented(.left)
        default: break
        }

        guard let rotated = context.createCGImage(image, from: image.extent),
              let cg = filtered(rotated, page.filter) else { throw ImagingError.unreadable }
        var result = UIImage(cgImage: cg)

        if !page.stamps.isEmpty {
            result = stamp(result, with: page.stamps)
        }

        guard let data = result.jpegData(compressionQuality: 0.9) else { throw ImagingError.unreadable }
        return try store.write(data, in: doc)
    }

    private static func stamp(_ base: UIImage, with stamps: [Stamp]) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let size = base.size

        return UIGraphicsImageRenderer(size: size, format: format).image { _ in
            base.draw(at: .zero)
            for s in stamps {
                guard let mark = UIImage(contentsOfFile: Storage.shared.url(s.file).path) else { continue }
                let w = size.width * s.scale
                let h = w * mark.size.height / max(mark.size.width, 1)
                let margin = size.width * 0.05
                let y = size.height - h - margin * 1.4
                let x: CGFloat = switch s.spot {
                case .bottomRight: size.width - w - margin
                case .bottomCenter: (size.width - w) / 2
                case .bottomLeft: margin
                }
                mark.draw(in: CGRect(x: x, y: y, width: w, height: h))
            }
        }
    }
}

extension UIImage {
    func rotated90() -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let out = CGSize(width: size.height, height: size.width)
        return UIGraphicsImageRenderer(size: out, format: format).image { ctx in
            ctx.cgContext.translateBy(x: out.width / 2, y: out.height / 2)
            ctx.cgContext.rotate(by: .pi / 2)
            draw(in: CGRect(x: -size.width / 2, y: -size.height / 2, width: size.width, height: size.height))
        }
    }

    // صورة مصغّرة سريعة للقوائم
    static func thumbnail(at url: URL, side: CGFloat) -> UIImage? {
        guard let source = CGImageSourceCreateWithURL(url as CFURL, nil) else { return nil }
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: side,
        ]
        guard let cg = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary) else { return nil }
        return UIImage(cgImage: cg)
    }
}
