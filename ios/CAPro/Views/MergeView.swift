import SwiftUI

// دمج PDF
struct MergeView: View {
    @Environment(Library.self) private var library
    @Environment(Flow.self) private var flow

    @State private var items: [Item] = []
    @State private var title = "ملف مدمج"
    @State private var pickingDocs = false
    @State private var importing = false

    struct Item: Identifiable {
        let id = UUID()
        let url: URL
        let label: String
    }

    var body: some View {
        List {
            Section {
                HStack(spacing: 10) {
                    Button { pickingDocs = true } label: {
                        Label("من مستنداتي", systemImage: "folder").frame(maxWidth: .infinity, minHeight: 44)
                    }
                    .buttonStyle(.bordered)
                    Button { importing = true } label: {
                        Label("من الملفات", systemImage: "square.and.arrow.down").frame(maxWidth: .infinity, minHeight: 44)
                    }
                    .buttonStyle(.bordered)
                }
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets())
            }

            if items.isEmpty {
                Text("اختر مستندات أو ملفات PDF، رتّبها بالسحب، وادمجها في ملف واحد")
                    .foregroundStyle(Color.muted)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .listRowBackground(Color.clear)
            } else {
                Section("\(items.count) صفحة") {
                    ForEach(Array(items.enumerated()), id: \.element.id) { i, item in
                        HStack(spacing: 14) {
                            Thumb(url: item.url, side: 160)
                                .frame(width: 40, height: 52)
                                .clipShape(RoundedRectangle(cornerRadius: 6))
                            VStack(alignment: .leading) {
                                Text(item.label).lineLimit(1)
                                Text("صفحة \(i + 1)").font(.caption).foregroundStyle(Color.muted)
                            }
                        }
                    }
                    .onMove { items.move(fromOffsets: $0, toOffset: $1) }
                    .onDelete { items.remove(atOffsets: $0) }
                }

                Section {
                    TextField("اسم الملف", text: $title)
                    Button("دمج \(items.count) صفحة", action: merge)
                        .buttonStyle(GoldButtonStyle())
                        .listRowBackground(Color.clear)
                        .listRowInsets(EdgeInsets())
                }
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.ink)
        .environment(\.editMode, .constant(items.isEmpty ? .inactive : .active))
        .navigationTitle("دمج PDF")
        .sheet(isPresented: $pickingDocs) {
            DocPicker { docs in
                for doc in docs {
                    for (i, page) in doc.pages.enumerated() {
                        items.append(Item(url: Storage.shared.url(page.output), label: "\(doc.title) · \(i + 1)"))
                    }
                }
            }
        }
        .fileImporter(isPresented: $importing, allowedContentTypes: [.pdf, .image], allowsMultipleSelection: true) { result in
            guard case .success(let urls) = result else { return }
            Task { await load(urls) }
        }
    }

    // الملفات الخارجية تتحول صفحات مؤقتة
    private func load(_ urls: [URL]) async {
        await flow.run("نقرأ الملفات…") {
            var added: [Item] = []
            for url in urls {
                let scoped = url.startAccessingSecurityScopedResource()
                defer { if scoped { url.stopAccessingSecurityScopedResource() } }

                let name = url.deletingPathExtension().lastPathComponent
                let images = url.pathExtension.lowercased() == "pdf"
                    ? PDFMaker.images(from: url)
                    : [UIImage(contentsOfFile: url.path)].compactMap { $0 }

                for (i, image) in images.enumerated() {
                    guard let data = image.jpegData(compressionQuality: 0.9) else { continue }
                    let file = Storage.shared.temp("\(UUID().uuidString).jpg")
                    try data.write(to: file)
                    added.append(Item(url: file, label: images.count > 1 ? "\(name) · \(i + 1)" : name))
                }
            }
            items += added
        }
    }

    private func merge() {
        let name = title.trimmingCharacters(in: .whitespaces).isEmpty ? "ملف مدمج" : title
        Task {
            await flow.run("ندمج الصفحات…") {
                let doc = try library.merge(items.map(\.url), title: name)
                items.removeAll()
                flow.opened = doc
            }
        }
    }
}

// اختيار مستندات من المكتبة
private struct DocPicker: View {
    var onPick: ([ScanDoc]) -> Void

    @Environment(Library.self) private var library
    @Environment(\.dismiss) private var dismiss
    @State private var chosen = Set<UUID>()

    var body: some View {
        NavigationStack {
            List(library.docs, selection: $chosen) { doc in
                VStack(alignment: .leading) {
                    Text(doc.title).lineLimit(1)
                    Text("\(doc.pages.count) صفحة").font(.caption).foregroundStyle(Color.muted)
                }
            }
            .environment(\.editMode, .constant(.active))
            .overlay {
                if library.docs.isEmpty {
                    ContentUnavailableView("ما عندك مستندات بعد", systemImage: "folder")
                }
            }
            .navigationTitle("اختر المستندات")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("إلغاء") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("إضافة (\(chosen.count))") {
                        onPick(library.docs.filter { chosen.contains($0.id) })
                        dismiss()
                    }
                    .disabled(chosen.isEmpty)
                }
            }
        }
    }
}
