import SwiftUI
import UIKit

// ألوان العلامة المائية
private let inks: [(color: UIColor, name: String)] = [
    (UIColor(hex: 0x8A919E), "رمادي"),
    (UIColor(hex: 0xC62828), "أحمر"),
    (UIColor(hex: 0x1565C0), "أزرق"),
    (UIColor(hex: 0x111111), "أسود"),
]

// العلامة المائية: نص يكتبه المستخدم بلون وشفافية
struct WatermarkSheet: View {
    var pageCount: Int
    var onDone: (UIImage, Bool) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var text = ""
    @State private var ink = 0
    @State private var level = 35
    @State private var all = false

    private var opacity: Double { Double(level) / 100 }
    private var color: UIColor { inks[ink].color }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    TextField("مثل نسخة للاطلاع فقط", text: $text)
                        .padding(14)
                        .background(Color.surface, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(Color.line))
                        .onChange(of: text) { value in
                            if value.count > 60 { text = String(value.prefix(60)) }
                        }

                    // معاينة على خلفية بيضاء
                    Text(text.isEmpty ? "معاينة" : text)
                        .font(.custom("Alexandria", size: 22).weight(.bold))
                        .foregroundStyle(Color(color).opacity(opacity))
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, minHeight: 64)
                        .background(Color.white, in: RoundedRectangle(cornerRadius: 12, style: .continuous))

                    HStack(spacing: 12) {
                        Text("اللون").foregroundStyle(Color.muted)
                        ForEach(inks.indices, id: \.self) { i in
                            Circle()
                                .fill(Color(inks[i].color))
                                .frame(width: 32, height: 32)
                                .overlay(Circle().stroke(i == ink ? Color.accent : .clear, lineWidth: 3))
                                .onTapGesture { ink = i }
                                .accessibilityLabel(inks[i].name)
                        }
                        Spacer()
                    }

                    VStack(spacing: 8) {
                        Text("درجة الظهور").font(.footnote).foregroundStyle(Color.muted)
                        HStack(spacing: 12) {
                            StepButton(label: "−") { level = max(1, level - 1) }
                            Text("\(level)")
                                .font(.custom("Alexandria", size: 34).weight(.bold))
                                .foregroundStyle(Color.text)
                                .frame(minWidth: 86)
                            StepButton(label: "+") { level = min(100, level + 1) }
                        }
                        Slider(value: Binding(get: { Double(level) }, set: { level = Int($0.rounded()) }), in: 1...100, step: 1)
                            .tint(Color.accent)
                        HStack {
                            Text("1").font(.footnote).foregroundStyle(Color.muted)
                            Spacer()
                            Text("100").font(.footnote).foregroundStyle(Color.muted)
                        }
                    }
                    .padding(12)
                    .frame(maxWidth: .infinity)
                    .background(Color.raised, in: RoundedRectangle(cornerRadius: 16, style: .continuous))

                    if pageCount > 1 {
                        Toggle(isOn: $all) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("تطبيق على كل الصفحات").fontWeight(.semibold)
                                Text("\(pageCount) صفحات بنفس المكان والحجم").font(.footnote).foregroundStyle(Color.muted)
                            }
                        }
                        .tint(Color.accent)
                        .padding(14)
                        .card()
                    }
                }
                .padding(16)
            }
            .background(Color.bg.ignoresSafeArea())
            .navigationTitle("علامة مائية")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("إلغاء") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("إضافة") {
                        let clean = text.trimmingCharacters(in: .whitespacesAndNewlines)
                        onDone(WatermarkSheet.render(clean, color: color.withAlphaComponent(opacity)), all)
                        dismiss()
                    }
                    .disabled(text.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }

    // النص يُرسم بصورة شفافة بحجم Android نفسه
    static func render(_ text: String, color: UIColor) -> UIImage {
        let font = UIFont(
            descriptor: UIFontDescriptor(fontAttributes: [
                .family: "Alexandria",
                .traits: [UIFontDescriptor.TraitKey.weight: UIFont.Weight.bold],
            ]),
            size: 160
        )
        let attrs: [NSAttributedString.Key: Any] = [.font: font, .foregroundColor: color]
        let string = NSAttributedString(string: text, attributes: attrs)
        let pad: CGFloat = 24
        let textSize = string.size()
        let size = CGSize(width: ceil(textSize.width + pad * 2), height: ceil(textSize.height + pad * 2))
        let format = UIGraphicsImageRendererFormat()
        format.opaque = false
        format.scale = 3
        return UIGraphicsImageRenderer(size: size, format: format).image { _ in
            string.draw(at: CGPoint(x: pad, y: pad))
        }
    }
}

// زر يكرر الخطوة طالما الإصبع ضاغط
private struct StepButton: View {
    let label: String
    let action: () -> Void

    @State private var holding: Task<Void, Never>?

    var body: some View {
        Text(label)
            .font(.system(size: 22, weight: .bold))
            .foregroundStyle(Color.accent)
            .frame(width: 44, height: 44)
            .background(Color.surface, in: Circle())
            .overlay(Circle().stroke(Color.line))
            .contentShape(Circle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { _ in
                        guard holding == nil else { return }
                        action()
                        holding = Task {
                            try? await Task.sleep(for: .milliseconds(400))
                            while !Task.isCancelled {
                                action()
                                try? await Task.sleep(for: .milliseconds(60))
                            }
                        }
                    }
                    .onEnded { _ in
                        holding?.cancel()
                        holding = nil
                    }
            )
    }
}

extension UIColor {
    convenience init(hex: UInt32) {
        self.init(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: 1
        )
    }
}
