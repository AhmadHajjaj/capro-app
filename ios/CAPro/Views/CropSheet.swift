import SwiftUI
import UIKit

// شاشة القص: أربع زوايا تُسحب، بنفس أزرار Android
struct CropSheet: View {
    let url: URL
    let turns: Int
    var autoDetect = true
    var onCancel: () -> Void
    var onDone: (Data) -> Void

    @State private var image: CGImage?
    @State private var corners: [CGPoint] = []
    @State private var dragging: Int?
    @State private var lastMove: CGSize = .zero
    @State private var saving = false

    var body: some View {
        VStack(spacing: 0) {
            GeometryReader { geo in
                if let image, corners.count == 4 {
                    cropArea(image, geo.size)
                } else {
                    ProgressView().tint(Color.accent)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .padding(20)

            HStack(spacing: 10) {
                Button("إعادة التصوير") { onCancel() }
                    .foregroundStyle(Color.text)
                Button("الكل") { corners = Crop.full() }
                    .foregroundStyle(Color.text)
                Button("تلقائي") { detect() }
                    .foregroundStyle(Color.text)
                    .disabled(image == nil)
                Spacer()
                Button {
                    finish()
                } label: {
                    Text("تم").fontWeight(.bold)
                        .foregroundStyle(Color.onAccent)
                        .padding(.horizontal, 22)
                        .frame(height: 48)
                        .background(Color.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .disabled(saving || image == nil)
            }
            .padding(16)
        }
        .background(Color.black.ignoresSafeArea())
        .task { await load() }
    }

    // الصورة بنفس تدويرها
    private func load() async {
        let path = url.path
        let degrees = turns % 4
        let auto = autoDetect
        let result = await Task.detached(priority: .userInitiated) { () -> (CGImage, [CGPoint])? in
            guard let ui = UIImage(contentsOfFile: path) else { return nil }
            let upright = CropSheet.normalized(ui)
            guard let cg = upright.cgImage else { return nil }
            let orientations: [UIImage.Orientation] = [.up, .right, .down, .left]
            let rotated = UIImage(cgImage: cg, scale: 1, orientation: orientations[degrees])
            guard let final = CropSheet.normalized(rotated).cgImage else { return nil }
            return (final, auto ? Crop.detect(final) : Crop.full())
        }.value
        image = result?.0
        corners = result?.1 ?? Crop.full()
    }

    private func detect() {
        guard let image else { return }
        Task {
            let found = await Task.detached(priority: .userInitiated) { Crop.detect(image) }.value
            corners = found
        }
    }

    private func finish() {
        guard let image else { return }
        saving = true
        let current = corners
        Task {
            let data = await Task.detached(priority: .userInitiated) { Crop.apply(image, corners: current) }.value
            saving = false
            if let data { onDone(data) }
        }
    }

    // الشكل المنتصب مع حجم بكسل ثابت
    static func normalized(_ image: UIImage) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        return UIGraphicsImageRenderer(size: image.size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: image.size))
        }
    }

    private func cropArea(_ image: CGImage, _ size: CGSize) -> some View {
        let iw = CGFloat(image.width), ih = CGFloat(image.height)
        let s = min(size.width / iw, size.height / ih)
        let w = iw * s, h = ih * s
        let left = (size.width - w) / 2, top = (size.height - h) / 2

        return ZStack(alignment: .topLeading) {
            Image(decorative: image, scale: 1)
                .resizable()
                .frame(width: w, height: h)
                .offset(x: left, y: top)

            Canvas { ctx, _ in
                let pts = corners.map { CGPoint(x: left + $0.x * w, y: top + $0.y * h) }
                var path = Path()
                path.move(to: pts[0])
                for p in pts.dropFirst() { path.addLine(to: p) }
                path.closeSubpath()
                ctx.fill(path, with: .color(Color.accent.opacity(0.12)))
                ctx.stroke(path, with: .color(Color.accent), lineWidth: 2)
                for (i, p) in pts.enumerated() {
                    let outer: CGFloat = dragging == i ? 16 : 12
                    let inner: CGFloat = dragging == i ? 12 : 8
                    ctx.fill(Path(ellipseIn: CGRect(x: p.x - outer, y: p.y - outer, width: outer * 2, height: outer * 2)), with: .color(.white))
                    ctx.fill(Path(ellipseIn: CGRect(x: p.x - inner, y: p.y - inner, width: inner * 2, height: inner * 2)), with: .color(Color.accent))
                }
            }
            .frame(width: size.width, height: size.height)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        if dragging == nil {
                            dragging = nearestCorner(to: value.startLocation, left: left, top: top, w: w, h: h)
                            lastMove = .zero
                        }
                        guard let i = dragging else { return }
                        let dx = value.translation.width - lastMove.width
                        let dy = value.translation.height - lastMove.height
                        lastMove = value.translation
                        corners[i] = CGPoint(
                            x: min(max(corners[i].x + dx / w, 0), 1),
                            y: min(max(corners[i].y + dy / h, 0), 1)
                        )
                    }
                    .onEnded { _ in dragging = nil }
            )
        }
        .frame(width: size.width, height: size.height)
    }

    // أقرب زاوية للإصبع
    private func nearestCorner(to at: CGPoint, left: CGFloat, top: CGFloat, w: CGFloat, h: CGFloat) -> Int? {
        corners.indices.min { a, b in
            let pa = CGPoint(x: left + corners[a].x * w, y: top + corners[a].y * h)
            let pb = CGPoint(x: left + corners[b].x * w, y: top + corners[b].y * h)
            return hypot(pa.x - at.x, pa.y - at.y) < hypot(pb.x - at.x, pb.y - at.y)
        }
    }
}
