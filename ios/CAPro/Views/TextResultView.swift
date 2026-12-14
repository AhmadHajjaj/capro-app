import SwiftUI

// النص المستخرج، قابل للتعديل
struct TextResultView: View {
    let docID: UUID

    @EnvironmentObject private var library: Library
    @Environment(\.dismiss) private var dismiss

    @State private var text = ""
    @State private var loaded = false
    @State private var copied = false

    var body: some View {
        Group {
            if loaded && text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && (library.doc(docID)?.text ?? "").isEmpty {
                EmptyState(
                    title: "لم يتم العثور على نص واضح",
                    symbol: "text.magnifyingglass",
                    message: "جرب فلتر أبيض وأسود مع إضاءة أفضل"
                )
            } else {
                TextEditor(text: $text)
                    .font(.body)
                    .lineSpacing(6)
                    .scrollContentBackground(.hidden)
                    .padding(12)
                    .card(radius: 18)
                    .padding()
                    .frame(maxWidth: 820)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.ink)
        .navigationTitle("النص المستخرج")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("تم") { dismiss() }
            }
            ToolbarItemGroup(placement: .primaryAction) {
                Button {
                    UIPasteboard.general.string = text
                    copied = true
                } label: {
                    Image(systemName: copied ? "checkmark" : "doc.on.doc")
                }
                .accessibilityLabel("نسخ")
                ShareLink(item: text) { Image(systemName: "square.and.arrow.up") }
                    .accessibilityLabel("مشاركة")
            }
        }
        .onAppear {
            guard !loaded else { return }
            text = library.doc(docID)?.text ?? ""
            loaded = true
        }
        // نحفظ أي تعديل عند الخروج
        .onDisappear {
            if text != (library.doc(docID)?.text ?? "") { library.setText(text, for: docID) }
        }
    }
}
