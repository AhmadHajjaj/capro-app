import CoreGraphics

// الفلاتر بنفس خوارزمية Android: إزالة الظلال والتدرج والأبيض والأسود والنابض
extension Imaging {
    static func filtered(_ cg: CGImage, _ filter: PageFilter) -> CGImage? {
        switch filter {
        case .original: return cg
        case .enhanced: return flatten(cg, gray: false, mono: false)
        case .gray: return flatten(cg, gray: true, mono: false)
        case .mono: return flatten(cg, gray: true, mono: true)
        case .vivid: return colorMatrix(cg, saturation: 1.45, contrast: 1.18)
        }
    }

    // إزالة الظلال: قسمة الصفحة على لون الورق المحلي
    private static func flatten(_ cg: CGImage, gray: Bool, mono: Bool) -> CGImage? {
        let w = cg.width, h = cg.height
        let px = Crop.pixels(cg, w, h)
        let paper = paperLayer(cg, w, h)

        var r = [Int](repeating: 0, count: w * h)
        var g = r, b = r
        for i in 0..<(w * h) {
            let c = i * 4
            r[i] = lift(Int(px[c]), Int(paper[c]))
            g[i] = lift(Int(px[c + 1]), Int(paper[c + 1]))
            b[i] = lift(Int(px[c + 2]), Int(paper[c + 2]))
        }

        if gray || mono {
            for i in 0..<(w * h) {
                let y = (r[i] * 299 + g[i] * 587 + b[i] * 114) / 1000
                r[i] = y; g[i] = y; b[i] = y
            }
        }
        if mono {
            let t = Crop.otsu(r)
            for i in 0..<(w * h) {
                let v = r[i] < t ? 0 : 255
                r[i] = v; g[i] = v; b[i] = v
            }
        }

        var out = [UInt8](repeating: 255, count: w * h * 4)
        for i in 0..<(w * h) {
            out[i * 4] = UInt8(r[i])
            out[i * 4 + 1] = UInt8(g[i])
            out[i * 4 + 2] = UInt8(b[i])
        }
        return Crop.makeImage(fromRGBA: out, w, h)
    }

    // لون الورق: أقصى لون في كل نافذة صغيرة ثم تكبير ناعم
    private static func paperLayer(_ cg: CGImage, _ w: Int, _ h: Int) -> [UInt8] {
        let sw = max(1, w / 24), sh = max(1, h / 24)
        let sp = Crop.pixels(cg, sw, sh)
        var mx = [UInt8](repeating: 255, count: sw * sh * 4)
        for y in 0..<sh {
            for x in 0..<sw {
                var br: UInt8 = 0, bg: UInt8 = 0, bb: UInt8 = 0
                for dy in -2...2 {
                    for dx in -2...2 {
                        let xx = x + dx, yy = y + dy
                        if xx < 0 || yy < 0 || xx >= sw || yy >= sh { continue }
                        let c = (yy * sw + xx) * 4
                        br = max(br, sp[c]); bg = max(bg, sp[c + 1]); bb = max(bb, sp[c + 2])
                    }
                }
                let o = (y * sw + x) * 4
                mx[o] = br; mx[o + 1] = bg; mx[o + 2] = bb
            }
        }
        guard let low = Crop.makeImage(fromRGBA: mx, sw, sh) else { return [UInt8](repeating: 255, count: w * h * 4) }
        return Crop.pixels(low, w, h)
    }

    // نرفع اللون نحو الأبيض
    private static func lift(_ v: Int, _ bg: Int) -> Int {
        let n = Float(v) * 255 / Float(max(bg, 40))
        let contrasted = (n - 128) * 1.25 + 128
        return Int(min(max(contrasted.rounded(), 0), 255))
    }

    // تشبع وتباين بمصفوفة الألوان نفسها في Android
    private static func colorMatrix(_ cg: CGImage, saturation: Float, contrast: Float) -> CGImage? {
        let w = cg.width, h = cg.height
        var px = Crop.pixels(cg, w, h)

        let invSat = 1 - saturation
        let rw: Float = 0.213, gw: Float = 0.715, bw: Float = 0.072
        let R = invSat * rw, G = invSat * gw, B = invSat * bw
        let sat: [[Float]] = [
            [R + saturation, G, B, 0, 0],
            [R, G + saturation, B, 0, 0],
            [R, G, B + saturation, 0, 0],
            [0, 0, 0, 1, 0],
            [0, 0, 0, 0, 1],
        ]
        let t = (1 - contrast) * 128
        let con: [[Float]] = [
            [contrast, 0, 0, 0, t],
            [0, contrast, 0, 0, t],
            [0, 0, contrast, 0, t],
            [0, 0, 0, 1, 0],
            [0, 0, 0, 0, 1],
        ]
        // أولاً التشبع ثم التباين
        var m = [[Float]](repeating: [Float](repeating: 0, count: 5), count: 5)
        for i in 0..<5 { for j in 0..<5 { for k in 0..<5 { m[i][j] += con[i][k] * sat[k][j] } } }

        for i in 0..<(w * h) {
            let c = i * 4
            let input: [Float] = [Float(px[c]), Float(px[c + 1]), Float(px[c + 2]), 255, 1]
            for row in 0..<3 {
                var v: Float = 0
                for j in 0..<5 { v += m[row][j] * input[j] }
                px[c + row] = UInt8(min(max(v.rounded(), 0), 255))
            }
            px[c + 3] = 255
        }
        return Crop.makeImage(fromRGBA: px, w, h)
    }
}
