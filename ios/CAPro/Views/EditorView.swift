import PhotosUI
import SwiftUI

// تعديل المستند
struct EditorView: View {
    let docID: UUID

    @EnvironmentObject private var library: Library
    @EnvironmentObject private var settings: Settings
    @EnvironmentObject private var flow: Flow
    @Environment(\.horizontalSizeClass) private var size
    @Environment(\.dismiss) private var dismiss

    @State private var index = 0
    @State private var panel = true
    @State private var signing = false
    @State private var pickingSeal = false
    @State private var watermarking = false
    @State private var sharing = false
    @State private var cropping = false
    @State private var sealItem: PhotosPickerItem?
    @State private var placing: PlacingMark?
    @State private var showPages = false
    @State private var showText = false
    @State private var adding = false
    @State private var addScanning = false
    @State private var addImporting = false
    @State private var renaming = false
    @State private var newName = ""
    @State private var deletingPage = false

    // توقيع أو ختم ينتظر موضعه في المحرر
    struct PlacingMark: Identifiable {
        let id = UUID()
        let file: String
        let scale: Double
        let allPages: Bool
    }

    var body: some View {
        if let doc = library.doc(docID), !doc.pages.isEmpty {
            content(doc)
        } else {
            EmptyState(title: "المستند غير موجود")
        }
    }

    private func content(_ doc: ScanDoc) -> some View {
        let i = min(index, doc.pages.count - 1)
        let page = doc.pages[i]

        return Group {
            if size == .regular {
                // الآيباد: لوحة جانبية
                HStack(spacing: 0) {
                    pager(doc)
                    if panel {
                        ScrollView { sideTools(page, doc).padding(20) }
                            .frame(width: 320)
                            .background(Color.surface)
                            .overlay(alignment: .leading) { Rectangle().fill(Color.line).frame(width: 1) }
                            .transition(.move(edge: .trailing))
                    }
                }
                .animation(.easeInOut(duration: 0.2), value: panel)
            } else {
                VStack(spacing: 0) {
                    pager(doc)
                    phoneTools(page, doc)
                }
            }
        }
        .background(Color.bg)
        .navigationTitle(doc.title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                if size == .regular {
                    Button { panel.toggle() } label: { Image("ic_view_agenda") }
                        .accessibilityLabel("الأدوات")
                }
                Button {
                    newName = doc.title
                    renaming = true
                } label: { Image("ic_drive_file_rename_outline") }
                    .accessibilityLabel("إعادة تسمية")
                shareControl(doc)
                .accessibilityLabel("مشاركة PDF")
            }
        }
        // التوقيع
        .sheet(isPresented: $sharing) { PDFShareSheet(doc: doc) }
        .fullScreenCover(item: $placing) { mark in
            StampEditor(page: page, newFile: mark.file, newScale: mark.scale) {
                placing = nil
            } onDone: { stamps in
                placing = nil
                applyStamps(stamps, on: page, in: doc, allPages: mark.allPages)
            }
        }
        .fullScreenCover(isPresented: $cropping) {
            CropSheet(url: Storage.shared.url(page.original), turns: page.turns) {
                cropping = false
            } onDone: { data in
                cropping = false
                Task { await flow.run("جار قص الصفحة") { try await library.replaceOriginal(page, in: doc.id, data: data) } }
            }
        }
        // علامة مائية
        .sheet(isPresented: $watermarking) {
            WatermarkSheet(pageCount: doc.pages.count) { image, all in
                beginPlacing(image, scale: 0.6, allPages: all)
            }
        }
        .sheet(isPresented: $signing) {
            NavigationStack { SignView { beginPlacing($0, scale: 0.28) } }
        }
        // الختم
        .photosPicker(isPresented: $pickingSeal, selection: $sealItem, matching: .images)
        .onChange(of: sealItem) { item in
            guard let item else { return }
            Task {
                if let data = try? await item.loadTransferable(type: Data.self), let image = UIImage(data: data) {
                    beginPlacing(image, scale: 0.22)
                }
                sealItem = nil
            }
        }
        .confirmationDialog("إضافة صفحة", isPresented: $adding) {
            Button("من الكاميرا") { addScanning = true }
            Button("من الملفات") { addImporting = true }
        }
        .fullScreenCover(isPresented: $addScanning) {
            CameraView(mode: .document) { images in
                addScanning = false
                if !images.isEmpty { add(images.map(PageSource.image), to: doc) }
            }
        }
        .fileImporter(isPresented: $addImporting, allowedContentTypes: [.pdf, .image], allowsMultipleSelection: true) { result in
            if case .success(let urls) = result { add(urls.map(PageSource.file), to: doc) }
        }
        .alert("اسم المستند", isPresented: $renaming) {
            TextField("الاسم", text: $newName)
            Button("حفظ") { library.rename(doc.id, to: newName) }
            Button("إلغاء", role: .cancel) {}
        }
        .confirmationDialog(doc.pages.count == 1 ? "حذف المستند" : "حذف الصفحة \(i + 1)", isPresented: $deletingPage, titleVisibility: .visible) {
            Button("حذف", role: .destructive) { deletePage(page, in: doc) }
        } message: {
            Text(doc.pages.count == 1 ? "هذه آخر صفحة وسيحذف المستند بالكامل" : "لا يمكن استعادتها بعد الحذف")
        }
    }

    // عرض الصفحات
    private func pager(_ doc: ScanDoc) -> some View {
        TabView(selection: $index) {
            ForEach(Array(doc.pages.enumerated()), id: \.element.id) { i, page in
                Thumb(rel: page.output, side: 2400, fill: false)
                    .shadow(color: .black.opacity(0.45), radius: 20, y: 8)
                    .padding(20)
                    .tag(i)
            }
        }
        .tabViewStyle(.page(indexDisplayMode: .never))
        .overlay(alignment: .bottom) {
            if doc.pages.count > 1 {
                Text("\(min(index, doc.pages.count - 1) + 1) / \(doc.pages.count)")
                    .font(.footnote.weight(.semibold))
                    .padding(.horizontal, 12)
                    .padding(.vertical, 5)
                    .background(Color.bg.opacity(0.85), in: Capsule())
                    .padding(.bottom, 10)
            }
        }
    }

    // مشاركة: الصور كما هي، وغيرها PDF بعد الخيارات
    @ViewBuilder
    private func shareControl(_ doc: ScanDoc) -> some View {
        if doc.docFolder == .images {
            let files: [URL] = doc.pages.map { Storage.shared.url($0.output) }
            ShareLink(items: files) {
                Image("ic_ios_share")
            }
        } else {
            Button {
                sharing = true
            } label: {
                Image("ic_ios_share")
            }
        }
    }

    // الأدوات
    private func tools(_ page: ScanPage, _ doc: ScanDoc) -> [Tool] {
        var list = [
            Tool(symbol: "ic_crop", title: "قص") { cropping = true },
            Tool(symbol: "ic_rotate_right", title: "تدوير") { edit(page, in: doc) { $0.turns = ($0.turns + 1) % 4 } },
            Tool(symbol: "ic_draw", title: "توقيع") { signing = true },
            Tool(symbol: "ic_verified", title: "ختم") { pickingSeal = true },
            Tool(symbol: "ic_branding_watermark", title: "علامة مائية") { watermarking = true },
            Tool(symbol: "ic_text_snippet", title: "قراءة النص") { readText(doc) },
            Tool(symbol: "ic_add_photo_alternate", title: "إضافة صفحة") { adding = true },
            Tool(symbol: "ic_view_agenda", title: "الصفحات") { showPages = true },
        ]
        if !page.stamps.isEmpty {
            list.append(Tool(symbol: "ic_layers_clear", title: "إزالة التوقيع") { edit(page, in: doc) { $0.stamps.removeAll() } })
        }
        list.append(Tool(symbol: "ic_delete", title: "حذف", destructive: true) { deletingPage = true })
        return list
    }

    private func filters(_ page: ScanPage, _ doc: ScanDoc) -> some View {
        ForEach(PageFilter.allCases) { f in
            Chip(title: f.label, selected: page.filter == f) {
                guard page.filter != f else { return }
                edit(page, in: doc) { $0.filter = f }
            }
        }
    }

    // الجوال: شريط سفلي
    private func phoneTools(_ page: ScanPage, _ doc: ScanDoc) -> some View {
        VStack(spacing: 10) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) { filters(page, doc) }.padding(.horizontal, 16)
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 4) {
                    ForEach(tools(page, doc)) { tool in
                        Button(action: tool.action) {
                            VStack(spacing: 6) {
                                Image(tool.symbol).font(.title3)
                                Text(tool.title).font(.caption2).lineLimit(1)
                            }
                            .foregroundStyle(tool.destructive ? Color.danger : Color.text)
                            .frame(width: 74, height: 60)
                        }
                    }
                }
                .padding(.horizontal, 8)
            }
        }
        .padding(.vertical, 12)
        .background(Color.surface)
        .overlay(alignment: .top) { Divider().overlay(Color.line) }
    }

    // الآيباد: لوحة جانبية
    private func sideTools(_ page: ScanPage, _ doc: ScanDoc) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("الفلاتر").font(.subheadline.weight(.semibold)).foregroundStyle(Color.muted)
            FlowLayout(spacing: 8) { filters(page, doc) }
            Text("الأدوات").font(.subheadline.weight(.semibold)).foregroundStyle(Color.muted).padding(.top, 14)
            ForEach(tools(page, doc)) { tool in
                Button(action: tool.action) {
                    Label(tool.title, image: tool.symbol)
                        .foregroundStyle(tool.destructive ? Color.danger : Color.text)
                        .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    // كل تعديل يُطبّق على نسخة ثم يُحفظ
    private func edit(_ page: ScanPage, in doc: ScanDoc, _ change: (inout ScanPage) -> Void) {
        var copy = page
        change(&copy)
        Task { await flow.run("جار تطبيق التعديل") { try await library.update(copy, in: doc.id) } }
    }

    // الصورة تُحفظ أولاً ثم يفتح المحرر لتحديد موضعها
    private func beginPlacing(_ image: UIImage, scale: Double, allPages: Bool = false) {
        do {
            let file = try library.saveStamp(image, in: docID)
            placing = PlacingMark(file: file, scale: scale, allPages: allPages)
        } catch {
            flow.message = "تعذر حفظ التوقيع"
        }
    }

    // الأختام المحددة تُطبق على الصفحة، ولكل الصفحات عند الطلب
    private func applyStamps(_ stamps: [Stamp], on page: ScanPage, in doc: ScanDoc, allPages: Bool) {
        if allPages, let added = stamps.last {
            Task {
                for other in doc.pages where other.id != page.id {
                    var copy = other
                    copy.stamps.append(added)
                    try? await library.update(copy, in: doc.id)
                }
            }
        }
        edit(page, in: doc) { $0.stamps = stamps }
    }

    private func readText(_ doc: ScanDoc) {
        Task {
            await flow.run("جار قراءة النص") {
                var parts: [String] = []
                for page in doc.pages {
                    let text = try await TextReader.read(Storage.shared.url(page.output))
                    if !text.isEmpty { parts.append(text) }
                }
                library.setText(parts.joined(separator: "\n\n— — —\n\n"), for: doc.id)
            }
            showText = true
        }
    }

    private func add(_ sources: [PageSource], to doc: ScanDoc) {
        guard !sources.isEmpty else { return }
        Task { await flow.run("جار إضافة الصفحات") { try await library.addPages(sources, to: doc.id, filter: settings.filter) } }
    }

    private func deletePage(_ page: ScanPage, in doc: ScanDoc) {
        if doc.pages.count == 1 {
            dismiss()
            library.delete(doc.id)
        } else {
            library.removePage(page.id, from: doc.id)
            index = max(0, min(index, doc.pages.count - 2))
        }
    }
}

struct Tool: Identifiable {
    var id: String { title }
    let symbol: String
    let title: String
    var destructive = false
    let action: () -> Void
}

// ترتيب الصفحات بالسحب
struct PagesSheet: View {
    let docID: UUID

    @EnvironmentObject private var library: Library
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                ForEach(Array((library.doc(docID)?.pages ?? []).enumerated()), id: \.element.id) { i, page in
                    HStack(spacing: 14) {
                        Thumb(rel: page.output, side: 160)
                            .frame(width: 44, height: 58)
                            .clipShape(RoundedRectangle(cornerRadius: 6))
                        Text("صفحة \(i + 1)")
                    }
                }
                .onMove { library.movePages(in: docID, from: $0, to: $1) }
            }
            .environment(\.editMode, .constant(.active))
            .navigationTitle("الصفحات")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("تم") { dismiss() } }
        }
        .presentationDetents([.medium, .large])
    }
}

// صف يلتف تلقائياً
struct FlowLayout: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let width = proposal.width ?? .infinity
        var x: CGFloat = 0, y: CGFloat = 0, row: CGFloat = 0
        for view in subviews {
            let s = view.sizeThatFits(.unspecified)
            if x + s.width > width, x > 0 {
                x = 0
                y += row + spacing
                row = 0
            }
            x += s.width + spacing
            row = max(row, s.height)
        }
        return CGSize(width: width == .infinity ? x : width, height: y + row)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX, y = bounds.minY, row: CGFloat = 0
        for view in subviews {
            let s = view.sizeThatFits(.unspecified)
            if x + s.width > bounds.maxX, x > bounds.minX {
                x = bounds.minX
                y += row + spacing
                row = 0
            }
            view.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(s))
            x += s.width + spacing
            row = max(row, s.height)
        }
    }
}
