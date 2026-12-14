import PencilKit
import SwiftUI

// لوحة التوقيع، بالإصبع أو قلم أبل
struct SignView: View {
    var onDone: (UIImage) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var canvas = PKCanvasView()

    var body: some View {
        VStack(spacing: 14) {
            SignatureCanvas(canvas: canvas)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .environment(\.layoutDirection, .leftToRight)

            Text("التوقيع يُحفظ على جهازك فقط")
                .font(.footnote)
                .foregroundStyle(Color.muted)

            Button("اعتماد التوقيع", action: done)
                .buttonStyle(GoldButtonStyle())
        }
        .padding()
        .background(Color.ink)
        .navigationTitle("وقّع هنا")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("إلغاء") { dismiss() }
            }
            ToolbarItem(placement: .primaryAction) {
                Button("مسح") { canvas.drawing = PKDrawing() }
            }
        }
    }

    private func done() {
        let drawing = canvas.drawing
        guard !drawing.bounds.isEmpty else { return }

        // نرسمه بالوضع الفاتح حتى ما تنقلب ألوان الحبر
        var image = UIImage()
        UITraitCollection(userInterfaceStyle: .light).performAsCurrent {
            image = drawing.image(from: drawing.bounds.insetBy(dx: -8, dy: -8), scale: 3)
        }
        onDone(image)
        dismiss()
    }
}

private struct SignatureCanvas: UIViewRepresentable {
    let canvas: PKCanvasView

    func makeUIView(context: Context) -> PKCanvasView {
        canvas.drawingPolicy = .anyInput
        canvas.tool = PKInkingTool(.pen, color: UIColor(red: 0.07, green: 0.15, blue: 0.30, alpha: 1), width: 4)
        canvas.backgroundColor = .white
        canvas.overrideUserInterfaceStyle = .light
        return canvas
    }

    func updateUIView(_ view: PKCanvasView, context: Context) {}
}
