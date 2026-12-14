import SwiftUI

// القوالب
struct TemplatesView: View {
    var body: some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 300), spacing: 14)], spacing: 14) {
                ForEach(DocTemplate.all) { t in
                    NavigationLink(value: t) {
                        VStack(alignment: .leading, spacing: 14) {
                            HStack(spacing: 12) {
                                Image(systemName: "square.grid.2x2")
                                    .foregroundStyle(Color.gold)
                                    .frame(width: 40, height: 40)
                                    .background(Color.raised, in: RoundedRectangle(cornerRadius: 12))
                                Text(t.title).font(.headline)
                            }
                            Text(t.slots.map(\.label).joined(separator: " · "))
                                .font(.footnote)
                                .foregroundStyle(Color.muted)
                                .lineLimit(2)
                                .multilineTextAlignment(.leading)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(18)
                        .card()
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(20)
        }
        .background(Color.ink)
        .navigationTitle("القوالب")
        .navigationDestination(for: DocTemplate.self) { TemplateFillView(template: $0) }
    }
}

// تعبئة قالب معاملة
struct TemplateFillView: View {
    let template: DocTemplate

    @EnvironmentObject private var library: Library
    @EnvironmentObject private var settings: Settings
    @EnvironmentObject private var flow: Flow

    // مسودة مؤقتة، تنحذف بعد الحفظ أو عند التشغيل التالي
    @State private var draft = UUID()
    @State private var filled: [Int: [String]] = [:]
    @State private var choosing: Int?
    @State private var scanning: Slot?
    @State private var importingSlot: Int?
    @State private var confirmPartial = false

    struct Slot: Identifiable { let id: Int }

    private var done: Int { filled.values.filter { !$0.isEmpty }.count }

    var body: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 8) {
                    Text("\(done) من \(template.slots.count)").foregroundStyle(Color.muted)
                    ProgressView(value: Double(done), total: Double(template.slots.count))
                }
                .listRowBackground(Color.clear)
            }

            ForEach(Array(template.slots.enumerated()), id: \.offset) { i, slot in
                let ready = !(filled[i] ?? []).isEmpty
                Button { choosing = i } label: {
                    HStack(spacing: 14) {
                        Group {
                            if ready {
                                Thumb(rel: filled[i]?.first, side: 160)
                            } else {
                                Image(systemName: "plus").foregroundStyle(Color.gold)
                                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                                    .background(Color.raised)
                            }
                        }
                        .frame(width: 40, height: 52)
                        .clipShape(RoundedRectangle(cornerRadius: 6))

                        VStack(alignment: .leading, spacing: 2) {
                            Text(slot.label).fontWeight(.semibold)
                            Text(ready ? "جاهز اضغط للاستبدال" : slot.mode.hint)
                                .font(.footnote)
                                .foregroundStyle(ready ? Color.teal : Color.muted)
                        }
                        Spacer()
                        Image(systemName: ready ? "checkmark.circle.fill" : "chevron.left")
                            .foregroundStyle(ready ? Color.teal : Color.muted)
                    }
                }
                .foregroundStyle(Color.text)
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.ink)
        .safeAreaInset(edge: .bottom) {
            Button("تجميع في ملف واحد") {
                if done < template.slots.count { confirmPartial = true } else { finish() }
            }
            .buttonStyle(GoldButtonStyle())
            .disabled(done == 0)
            .opacity(done == 0 ? 0.5 : 1)
            .padding()
            .background(.bar)
        }
        .navigationTitle(template.title)
        .navigationBarTitleDisplayMode(.inline)
        .confirmationDialog(
            choosing.map { template.slots[$0].label } ?? "",
            isPresented: Binding(get: { choosing != nil }, set: { if !$0 { choosing = nil } }),
            titleVisibility: .visible,
            presenting: choosing
        ) { i in
            Button("تصوير") { scanning = Slot(id: i) }
            Button("من الملفات") { importingSlot = i }
        }
        .fullScreenCover(item: $scanning) { slot in
            DocumentScanner { images in
                scanning = nil
                fill(slot.id, with: images.map(PageSource.image))
            }
            .ignoresSafeArea()
        }
        .fileImporter(
            isPresented: Binding(get: { importingSlot != nil }, set: { if !$0 { importingSlot = nil } }),
            allowedContentTypes: [.pdf, .image],
            allowsMultipleSelection: true
        ) { result in
            guard let i = importingSlot, case .success(let urls) = result else { return }
            fill(i, with: urls.map(PageSource.file))
        }
        .alert("متبقٍ \(template.slots.count - done) من المستندات", isPresented: $confirmPartial) {
            Button("حفظ المتوفر", action: finish)
            Button("رجوع", role: .cancel) {}
        }
    }

    private func fill(_ i: Int, with sources: [PageSource]) {
        guard !sources.isEmpty else { return }
        let slot = template.slots[i]
        let filter = settings.filter

        Task {
            await flow.run("جار تجهيز \(slot.label)") {
                var originals = try library.expand(sources, into: draft)
                if slot.mode.onA4 {
                    originals = [try await Imaging.composeA4(Array(originals.prefix(slot.mode.maxPages)), in: draft)]
                }
                var outputs: [String] = []
                for rel in originals {
                    let page = ScanPage(original: rel, output: rel, filter: filter)
                    outputs.append(try await Imaging.render(page, in: draft))
                }
                filled[i] = outputs
            }
        }
    }

    private func finish() {
        let files = template.slots.indices.flatMap { filled[$0] ?? [] }.map(Storage.shared.url)
        Task {
            await flow.run("جار تجميع الملف") {
                let doc = try library.merge(files, title: "\(template.title) \(Library.stamp())", kind: .template)
                Storage.shared.removeFolder(draft)
                filled = [:]
                draft = UUID()
                flow.opened = doc
            }
        }
    }
}
