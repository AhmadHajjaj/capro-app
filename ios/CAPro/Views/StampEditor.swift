import SwiftUI
import UIKit

// علامة واحدة قابلة للتحريك والتكبير والتدوير
struct StampMark: Identifiable {
    let id = UUID()
    var file: String
    var image: UIImage
    var cx: Double
    var cy: Double
    var scale: Double
    var rotation: Double
}

// محرر الأختام والتواقيع: الصفحة تتحرك تحت الأصابع، بنفس Android
struct StampEditor: View {
    let page: ScanPage
    let newFile: String?
    let newScale: Double
    var onCancel: () -> Void
    var onDone: ([Stamp]) -> Void

    @State private var base: UIImage?
    @State private var marks: [StampMark] = []
    @State private var selected = -1
    @State private var lastZoom: CGFloat = 1
    @State private var lastAngle: Angle = .zero
    @State private var lastDrag: CGSize = .zero

    var body: some View {
        VStack(spacing: 0) {
            Text("تحريك وتكبير وتدوير بالأصابع")
                .font(.footnote)
                .foregroundStyle(Color.muted)
                .padding(.top, 12)

            GeometryReader { geo in
                if let base {
                    canvas(base, geo.size)
                } else {
                    ProgressView()
                        .tint(Color.accent)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .padding(16)

            HStack(spacing: 8) {
                Button("إلغاء") { onCancel() }
                    .foregroundStyle(Color.text)
                Button("حذف المحدد") { deleteSelected() }
                    .foregroundStyle(Color.danger)
                    .disabled(!marks.indices.contains(selected))
                Spacer()
                Button {
                    onDone(marks.map { Stamp(file: $0.file, scale: $0.scale, cx: $0.cx, cy: $0.cy, rotation: $0.rotation) })
                } label: {
                    Text("تم").fontWeight(.bold)
                        .foregroundStyle(Color.onAccent)
                        .padding(.horizontal, 22)
                        .frame(height: 48)
                        .background(Color.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .disabled(base == nil)
            }
            .padding(16)
        }
        .background(Color.black.ignoresSafeArea())
        .task { await load() }
    }

    private func load() async {
        let current = page
        let newPath = newFile
        let scale = newScale
        let loaded = await Task.detached(priority: .userInitiated) { () -> (UIImage, [StampMark])? in
            var clean = current
            clean.stamps = []
            guard let bg = try? Imaging.process(clean) else { return nil }
            let pw = bg.size.width, ph = bg.size.height
            var list: [StampMark] = []
            for s in current.stamps {
                guard let img = UIImage(contentsOfFile: Storage.shared.url(s.file).path) else { continue }
                let c = Imaging.center(s, pw: pw, ph: ph, markSize: img.size)
                list.append(StampMark(file: s.file, image: img, cx: Double(c.x / pw), cy: Double(c.y / ph), scale: s.scale, rotation: s.rotation))
            }
            if let newPath, let img = UIImage(contentsOfFile: Storage.shared.url(newPath).path) {
                list.append(StampMark(file: newPath, image: img, cx: 0.5, cy: 0.75, scale: scale, rotation: 0))
            }
            return (bg, list)
        }.value

        if let loaded {
            base = loaded.0
            marks = loaded.1
            selected = marks.count - 1
        }
    }

    private func canvas(_ bg: UIImage, _ size: CGSize) -> some View {
        let s = min(size.width / bg.size.width, size.height / bg.size.height)
        let w = bg.size.width * s, h = bg.size.height * s
        let left = (size.width - w) / 2, top = (size.height - h) / 2

        return ZStack {
            Image(uiImage: bg)
                .resizable()
                .frame(width: w, height: h)
                .position(x: left + w / 2, y: top + h / 2)

            ForEach(marks.indices, id: \.self) { i in
                let m = marks[i]
                let mw = CGFloat(m.scale) * w
                let mh = mw * m.image.size.height / max(m.image.size.width, 1)
                Image(uiImage: m.image)
                    .resizable()
                    .frame(width: mw, height: mh)
                    .overlay(
                        RoundedRectangle(cornerRadius: 4)
                            .stroke(Color.accent, lineWidth: i == selected ? 1.5 : 0)
                    )
                    .rotationEffect(.degrees(m.rotation))
                    .position(x: left + CGFloat(m.cx) * w, y: top + CGFloat(m.cy) * h)
            }
        }
        .frame(width: size.width, height: size.height)
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    guard marks.indices.contains(selected) else { return }
                    let dx = value.translation.width - lastDrag.width
                    let dy = value.translation.height - lastDrag.height
                    lastDrag = value.translation
                    marks[selected].cx = min(max(marks[selected].cx + Double(dx / w), 0), 1)
                    marks[selected].cy = min(max(marks[selected].cy + Double(dy / h), 0), 1)
                }
                .onEnded { value in
                    // اللمسة بدون سحب تحدد العلامة
                    if abs(value.translation.width) < 6 && abs(value.translation.height) < 6 {
                        selected = hitTest(value.startLocation, w: w, h: h, left: left, top: top) ?? -1
                    }
                    lastDrag = .zero
                }
        )
        .simultaneousGesture(
            MagnificationGesture()
                .onChanged { value in
                    guard marks.indices.contains(selected) else { return }
                    let ratio = value / lastZoom
                    lastZoom = value
                    marks[selected].scale = min(max(marks[selected].scale * Double(ratio), 0.05), 1.2)
                }
                .onEnded { _ in lastZoom = 1 }
        )
        .simultaneousGesture(
            RotationGesture()
                .onChanged { value in
                    guard marks.indices.contains(selected) else { return }
                    let delta = (value - lastAngle).degrees
                    lastAngle = value
                    marks[selected].rotation += delta
                }
                .onEnded { _ in lastAngle = .zero }
        )
    }

    // أعلى علامة تحت اللمسة، مع هامش 24
    private func hitTest(_ at: CGPoint, w: CGFloat, h: CGFloat, left: CGFloat, top: CGFloat) -> Int? {
        marks.indices.reversed().first { i in
            let m = marks[i]
            let mw = CGFloat(m.scale) * w
            let mh = mw * m.image.size.height / max(m.image.size.width, 1)
            let dx = at.x - (left + CGFloat(m.cx) * w)
            let dy = at.y - (top + CGFloat(m.cy) * h)
            let r = -m.rotation * .pi / 180
            let lx = dx * cos(r) - dy * sin(r)
            let ly = dx * sin(r) + dy * cos(r)
            return abs(lx) <= mw / 2 + 24 && abs(ly) <= mh / 2 + 24
        }
    }

    private func deleteSelected() {
        guard marks.indices.contains(selected) else { return }
        marks.remove(at: selected)
        selected = marks.count - 1
    }
}
