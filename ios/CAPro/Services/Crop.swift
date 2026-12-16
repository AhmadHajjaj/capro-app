import UIKit

// القص بأربع زوايا وكشف الورقة، بنفس خوارزمية Android
enum Crop {
    // زوايا افتراضية بنسب من الصورة
    static func inset() -> [CGPoint] {
        [CGPoint(x: 0.06, y: 0.06), CGPoint(x: 0.94, y: 0.06), CGPoint(x: 0.94, y: 0.94), CGPoint(x: 0.06, y: 0.94)]
    }

    static func full() -> [CGPoint] {
        [CGPoint(x: 0, y: 0), CGPoint(x: 1, y: 0), CGPoint(x: 1, y: 1), CGPoint(x: 0, y: 1)]
    }

    // قص تلقائي لصورة الكاميرا، يرجع الصورة نفسها عند الفشل
    static func autoCrop(_ image: UIImage) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        let upright = UIGraphicsImageRenderer(size: image.size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: image.size))
        }
        guard let cg = upright.cgImage,
              let data = apply(cg, corners: detect(cg)),
              let out = UIImage(data: data) else { return image }
        return out
    }

    // كشف حواف الورقة تلقائياً
    static func detect(_ image: CGImage) -> [CGPoint] {
        let scale = 320 / CGFloat(max(image.width, image.height))
        let w = max(1, Int((CGFloat(image.width) * scale).rounded()))
        let h = max(1, Int((CGFloat(image.height) * scale).rounded()))
        let px = pixels(image, w, h)

        var luma = [Int](repeating: 0, count: w * h)
        for i in 0..<(w * h) {
            let r = Int(px[i * 4]), g = Int(px[i * 4 + 1]), b = Int(px[i * 4 + 2])
            luma[i] = (r * 299 + g * 587 + b * 114) / 1000
        }
        let smooth = blur(blur(luma, w, h), w, h)

        // الورقة أفتح، بعدة عتبات حول أوتسو
        let t = otsu(smooth)
        for shift in [0, 25, -25] {
            let th = min(max(t + shift, 0), 255)
            let bright = smooth.map { $0 > th }
            if let q = quad(largest(bright, w, h), w, h, minArea: 0.15) { return q }
        }

        // منطقة تحيطها الحواف
        if let q = quad(largest(enclosed(smooth, w, h), w, h), w, h, minArea: 0.3) { return q }
        return inset()
    }

    // أكبر رباعي داخل الغلاف
    private static func quad(_ region: [Int]?, _ w: Int, _ h: Int, minArea: Double) -> [CGPoint]? {
        guard let region else { return nil }
        let area = Double(region.count) / Double(w * h)
        if area < minArea || area > 0.985 { return nil }

        var left = [Int](repeating: Int.max, count: h)
        var right = [Int](repeating: -1, count: h)
        for i in region {
            let x = i % w, y = i / w
            if x < left[y] { left[y] = x }
            if x > right[y] { right[y] = x }
        }
        var pts: [CGPoint] = []
        for y in 0..<h where right[y] >= 0 {
            pts.append(CGPoint(x: left[y], y: y))
            pts.append(CGPoint(x: right[y], y: y))
        }

        let hl = hull(pts)
        if hl.count < 4 { return nil }
        let step = max(1, hl.count / 60)
        let hp = hl.enumerated().filter { $0.offset % step == 0 }.map { $0.element }
        let n = hp.count
        if n < 4 { return nil }

        // أكبر مساحة بأربع نقاط
        var best: CGFloat = 0
        var bi = 0, bj = 1, bk = 2, bl = 3
        for a in 0..<n where a + 2 < n {
            for c in (a + 2)..<n {
                var m1 = -1
                var area1: CGFloat = 0
                for b in (a + 1)..<c {
                    let t = tri(hp[a], hp[b], hp[c])
                    if t > area1 { area1 = t; m1 = b }
                }
                var m2 = -1
                var area2: CGFloat = 0
                for d in (c + 1)..<(n + a) {
                    let dd = d % n
                    let t = tri(hp[a], hp[c], hp[dd])
                    if t > area2 { area2 = t; m2 = dd }
                }
                if m1 >= 0 && m2 >= 0 && area1 + area2 > best {
                    best = area1 + area2
                    bi = a; bj = m1; bk = c; bl = m2
                }
            }
        }

        // ورقة حقيقية تملأ أغلب
        let hullArea = polyArea(hl)
        if hullArea <= 0 || best / hullArea < 0.8 { return nil }

        let corners = [hp[bi], hp[bj], hp[bk], hp[bl]].map {
            CGPoint(x: ($0.x + 0.5) / CGFloat(w), y: ($0.y + 0.5) / CGFloat(h))
        }
        return order(corners)
    }

    // الترتيب: أعلى يسار، أعلى يمين، أسفل يمين، أسفل يسار
    private static func order(_ p: [CGPoint]) -> [CGPoint] {
        guard let tlI = p.indices.min(by: { p[$0].x + p[$0].y < p[$1].x + p[$1].y }),
              let brI = p.indices.max(by: { p[$0].x + p[$0].y < p[$1].x + p[$1].y }),
              tlI != brI else { return p }
        let rest = p.indices.filter { $0 != tlI && $0 != brI }.map { p[$0] }
        guard rest.count == 2 else { return p }
        let tr = rest.max(by: { $0.x - $0.y < $1.x - $1.y })!
        let bl = rest.min(by: { $0.x - $0.y < $1.x - $1.y })!
        return [p[tlI], tr, p[brI], bl]
    }

    private static func tri(_ a: CGPoint, _ b: CGPoint, _ c: CGPoint) -> CGFloat {
        abs((b.x - a.x) * (c.y - a.y) - (c.x - a.x) * (b.y - a.y)) / 2
    }

    private static func polyArea(_ p: [CGPoint]) -> CGFloat {
        var s: CGFloat = 0
        for i in p.indices {
            let a = p[i], b = p[(i + 1) % p.count]
            s += a.x * b.y - b.x * a.y
        }
        return abs(s) / 2
    }

    // الغلاف المحدب
    private static func hull(_ points: [CGPoint]) -> [CGPoint] {
        let p = points.sorted { $0.x != $1.x ? $0.x < $1.x : $0.y < $1.y }
        if p.count < 3 { return p }
        func cross(_ o: CGPoint, _ a: CGPoint, _ b: CGPoint) -> CGFloat {
            (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        }
        var lower: [CGPoint] = []
        for pt in p {
            while lower.count >= 2 && cross(lower[lower.count - 2], lower[lower.count - 1], pt) <= 0 { lower.removeLast() }
            lower.append(pt)
        }
        var upper: [CGPoint] = []
        for pt in p.reversed() {
            while upper.count >= 2 && cross(upper[upper.count - 2], upper[upper.count - 1], pt) <= 0 { upper.removeLast() }
            upper.append(pt)
        }
        return Array(lower.dropLast()) + Array(upper.dropLast())
    }

    // أكبر منطقة متصلة
    private static func largest(_ mask: [Bool], _ w: Int, _ h: Int) -> [Int]? {
        var seen = [Bool](repeating: false, count: mask.count)
        var queue = [Int](repeating: 0, count: mask.count)
        var best: [Int]?
        for start in mask.indices {
            if !mask[start] || seen[start] { continue }
            var head = 0, tail = 0
            queue[tail] = start; tail += 1; seen[start] = true
            while head < tail {
                let i = queue[head]; head += 1
                let x = i % w, y = i / w
                if x > 0 && mask[i - 1] && !seen[i - 1] { seen[i - 1] = true; queue[tail] = i - 1; tail += 1 }
                if x < w - 1 && mask[i + 1] && !seen[i + 1] { seen[i + 1] = true; queue[tail] = i + 1; tail += 1 }
                if y > 0 && mask[i - w] && !seen[i - w] { seen[i - w] = true; queue[tail] = i - w; tail += 1 }
                if y < h - 1 && mask[i + w] && !seen[i + w] { seen[i + w] = true; queue[tail] = i + w; tail += 1 }
            }
            if tail > (best?.count ?? 0) { best = Array(queue[0..<tail]) }
        }
        return best
    }

    // ما داخل الحواف القوية
    private static func enclosed(_ l: [Int], _ w: Int, _ h: Int) -> [Bool] {
        var mag = [Int](repeating: 0, count: l.count)
        if w > 2 && h > 2 {
            for y in 1..<(h - 1) {
                for x in 1..<(w - 1) {
                    let i = y * w + x
                    let gx = -l[i - w - 1] - 2 * l[i - 1] - l[i + w - 1] + l[i - w + 1] + 2 * l[i + 1] + l[i + w + 1]
                    let gy = -l[i - w - 1] - 2 * l[i - w] - l[i - w + 1] + l[i + w - 1] + 2 * l[i + w] + l[i + w + 1]
                    mag[i] = abs(gx) + abs(gy)
                }
            }
        }
        let sorted = mag.sorted()
        let t = max(40, sorted[Int(Double(sorted.count) * 0.88)])
        var edge = [Bool](repeating: false, count: l.count)
        for i in mag.indices where mag[i] >= t { edge[i] = true }

        // تسميك الحواف حتى تتصل
        var thick = [Bool](repeating: false, count: l.count)
        for y in 0..<h {
            for x in 0..<w where edge[y * w + x] {
                for dy in -2...2 {
                    for dx in -2...2 {
                        let xx = x + dx, yy = y + dy
                        if xx >= 0 && xx < w && yy >= 0 && yy < h { thick[yy * w + xx] = true }
                    }
                }
            }
        }

        // كل ما يصل إلى الإطار من الخارج
        var outside = [Bool](repeating: false, count: l.count)
        var queue = [Int]()
        queue.reserveCapacity(l.count)
        var head = 0
        func push(_ i: Int) {
            if !thick[i] && !outside[i] { outside[i] = true; queue.append(i) }
        }
        for x in 0..<w { push(x); push((h - 1) * w + x) }
        for y in 0..<h { push(y * w); push(y * w + w - 1) }
        while head < queue.count {
            let i = queue[head]; head += 1
            let x = i % w, y = i / w
            if x > 0 { push(i - 1) }
            if x < w - 1 { push(i + 1) }
            if y > 0 { push(i - w) }
            if y < h - 1 { push(i + w) }
        }
        return outside.map { !$0 }
    }

    // عتبة Otsu لفصل الورقة
    static func otsu(_ values: [Int]) -> Int {
        var hist = [Int](repeating: 0, count: 256)
        for v in values { hist[min(max(v, 0), 255)] += 1 }
        let total = values.count
        var sum = 0.0
        for i in 0..<256 { sum += Double(i) * Double(hist[i]) }
        var sumB = 0.0
        var wB = 0
        var best = 0.0
        var threshold = 128
        for i in 0..<256 {
            wB += hist[i]
            if wB == 0 { continue }
            let wF = total - wB
            if wF == 0 { break }
            sumB += Double(i) * Double(hist[i])
            let mB = sumB / Double(wB)
            let mF = (sum - sumB) / Double(wF)
            let between = Double(wB) * Double(wF) * (mB - mF) * (mB - mF)
            if between > best { best = between; threshold = i }
        }
        return threshold
    }

    private static func blur(_ src: [Int], _ w: Int, _ h: Int) -> [Int] {
        var out = [Int](repeating: 0, count: src.count)
        for y in 0..<h {
            for x in 0..<w {
                var s = 0, c = 0
                for dy in -1...1 {
                    for dx in -1...1 {
                        let xx = x + dx, yy = y + dy
                        if xx >= 0 && xx < w && yy >= 0 && yy < h { s += src[yy * w + xx]; c += 1 }
                    }
                }
                out[y * w + x] = s / c
            }
        }
        return out
    }

    // يقص ويعدّل المنظور، ويرجع JPEG
    static func apply(_ image: CGImage, corners: [CGPoint]) -> Data? {
        let p = corners.map { CGPoint(x: $0.x * CGFloat(image.width), y: $0.y * CGFloat(image.height)) }
        var w = max(dist(p[0], p[1]), dist(p[3], p[2]))
        var h = max(dist(p[0], p[3]), dist(p[1], p[2]))

        // أبعاد قريبة من الورق القياسي تُضبط
        let ratio = h / w
        let known: [CGFloat] = [1.4142, 1.2941, 1 / 1.4142, 1 / 1.2941, 1 / 1.5858, 1.5858]
        var k = known[0]
        for c in known where abs(c - ratio) < abs(k - ratio) { k = c }
        if abs(k - ratio) / k < 0.05 { h = w * k }

        let outW = max(1, Int(w.rounded()))
        let outH = max(1, Int(h.rounded()))

        // من إحداثيات الإخراج إلى المصدر
        let dst = [CGPoint(x: 0, y: 0), CGPoint(x: CGFloat(outW), y: 0), CGPoint(x: CGFloat(outW), y: CGFloat(outH)), CGPoint(x: 0, y: CGFloat(outH))]
        guard let H = homography(from: dst, to: p) else { return nil }

        let srcPx = pixels(image, image.width, image.height)
        let sw = image.width, sh = image.height
        var out = [UInt8](repeating: 255, count: outW * outH * 4)
        for y in 0..<outH {
            for x in 0..<outW {
                let qx = CGFloat(x) + 0.5, qy = CGFloat(y) + 0.5
                let d = H[6] * qx + H[7] * qy + 1
                let sx = (H[0] * qx + H[1] * qy + H[2]) / d
                let sy = (H[3] * qx + H[4] * qy + H[5]) / d
                if sx < 0 || sy < 0 || sx > CGFloat(sw - 1) || sy > CGFloat(sh - 1) { continue }
                let x0 = Int(sx), y0 = Int(sy)
                let x1 = min(x0 + 1, sw - 1), y1 = min(y0 + 1, sh - 1)
                let fx = sx - CGFloat(x0), fy = sy - CGFloat(y0)
                for c in 0..<3 {
                    let a = CGFloat(srcPx[(y0 * sw + x0) * 4 + c]), b = CGFloat(srcPx[(y0 * sw + x1) * 4 + c])
                    let e = CGFloat(srcPx[(y1 * sw + x0) * 4 + c]), f = CGFloat(srcPx[(y1 * sw + x1) * 4 + c])
                    let top = a + (b - a) * fx, bottom = e + (f - e) * fx
                    out[(y * outW + x) * 4 + c] = UInt8(min(255, max(0, top + (bottom - top) * fy)))
                }
                out[(y * outW + x) * 4 + 3] = 255
            }
        }

        guard let result = makeImage(fromRGBA: out, outW, outH) else { return nil }
        return UIImage(cgImage: result).jpegData(compressionQuality: 0.92)
    }

    // تحويل q → p بمعادلة 8×8 (DLT)
    private static func homography(from q: [CGPoint], to p: [CGPoint]) -> [CGFloat]? {
        var a = [[CGFloat]](repeating: [CGFloat](repeating: 0, count: 9), count: 8)
        for i in 0..<4 {
            let x = q[i].x, y = q[i].y, u = p[i].x, v = p[i].y
            a[2 * i] = [x, y, 1, 0, 0, 0, -u * x, -u * y, u]
            a[2 * i + 1] = [0, 0, 0, x, y, 1, -v * x, -v * y, v]
        }
        for col in 0..<8 {
            guard let pivot = (col..<8).max(by: { abs(a[$0][col]) < abs(a[$1][col]) }), abs(a[pivot][col]) > 1e-12 else { return nil }
            a.swapAt(col, pivot)
            for row in 0..<8 where row != col {
                let f = a[row][col] / a[col][col]
                for k in col..<9 { a[row][k] -= f * a[col][k] }
            }
        }
        return (0..<8).map { a[$0][8] / a[$0][$0] }
    }

    private static func dist(_ a: CGPoint, _ b: CGPoint) -> CGFloat {
        hypot(a.x - b.x, a.y - b.y)
    }

    // بكسلات RGBA من صورة بحجم محدد
    static func pixels(_ image: CGImage, _ w: Int, _ h: Int) -> [UInt8] {
        var buffer = [UInt8](repeating: 0, count: w * h * 4)
        let space = CGColorSpaceCreateDeviceRGB()
        buffer.withUnsafeMutableBytes { raw in
            guard let ctx = CGContext(
                data: raw.baseAddress, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4,
                space: space, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            ) else { return }
            ctx.interpolationQuality = .high
            ctx.draw(image, in: CGRect(x: 0, y: 0, width: w, height: h))
        }
        return buffer
    }

    static func makeImage(fromRGBA data: [UInt8], _ w: Int, _ h: Int) -> CGImage? {
        guard let provider = CGDataProvider(data: Data(data) as CFData) else { return nil }
        return CGImage(
            width: w, height: h, bitsPerComponent: 8, bitsPerPixel: 32, bytesPerRow: w * 4,
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedLast.rawValue),
            provider: provider, decode: nil, shouldInterpolate: false, intent: .defaultIntent
        )
    }
}
