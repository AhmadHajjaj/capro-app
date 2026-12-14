import CoreImage
import CoreImage.CIFilterBuiltins
import UIKit

enum ImagingError: Error { case unreadable }

// معالجة الصور بعيداً عن الواجهة
enum Imaging {
    private static let context = CIContext(options: [.cacheIntermediates: false])
    private static let maxSide: CGFloat = 2400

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

        image = apply(page.filter, to: image)

        guard let cg = context.createCGImage(image, from: image.extent) else { throw ImagingError.unreadable }
        var result = UIImage(cgImage: cg)

        if !page.stamps.isEmpty {
            result = stamp(result, with: page.stamps)
        }

        guard let data = result.jpegData(compressionQuality: 0.9) else { throw ImagingError.unreadable }
        return try store.write(data, in: doc)
    }

    // الفلاتر
    private static func apply(_ filter: PageFilter, to input: CIImage) -> CIImage {
        switch filter {
        case .original:
            return input

        case .enhanced:
            return enhance(input)

        case .gray:
            let f = CIFilter.colorControls()
            f.inputImage = enhance(input)
            f.saturation = 0
            f.contrast = 1.12
            return f.outputImage ?? input

        case .mono:
            let gray = apply(.gray, to: input)
            let t = CIFilter.colorThreshold()
            t.inputImage = gray
            t.threshold = 0.62
            return t.outputImage ?? gray

        case .vivid:
            let f = CIFilter.colorControls()
            f.inputImage = input
            f.saturation = 1.45
            f.contrast = 1.18
            f.brightness = 0.02
            return f.outputImage ?? input
        }
    }

    // يشيل الظلال ويبيّض الخلفية
    private static func enhance(_ input: CIImage) -> CIImage {
        let f = CIFilter.documentEnhancer()
        f.inputImage = input
        f.amount = 1
        return f.outputImage ?? input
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

    // البطاقة أو الجواز على صفحة A4
    static func composeA4(_ sides: [String], in doc: UUID) async throws -> String {
        try await Task.detached(priority: .userInitiated) {
            let page = CGSize(width: 1654, height: 2339)
            let format = UIGraphicsImageRendererFormat()
            format.scale = 1
            format.opaque = true

            let cardWidth: CGFloat = sides.count > 1 ? 1100 : 1300
            let image = UIGraphicsImageRenderer(size: page, format: format).image { ctx in
                UIColor.white.setFill()
                ctx.fill(CGRect(origin: .zero, size: page))

                var top: CGFloat = 180
                for rel in sides {
                    guard var side = UIImage(contentsOfFile: Storage.shared.url(rel).path) else { continue }
                    // البطاقة دائماً أفقية
                    if sides.count > 1, side.size.height > side.size.width {
                        side = side.rotated90()
                    }
                    let h = cardWidth * side.size.height / max(side.size.width, 1)
                    side.draw(in: CGRect(x: (page.width - cardWidth) / 2, y: top, width: cardWidth, height: h))
                    top += h + 140
                }
            }

            guard let data = image.jpegData(compressionQuality: 0.92) else { throw ImagingError.unreadable }
            return try Storage.shared.write(data, in: doc)
        }.value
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
