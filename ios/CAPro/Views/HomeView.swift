import SwiftUI

// المستندات
struct HomeView: View {
    @EnvironmentObject private var library: Library
    @EnvironmentObject private var flow: Flow

    @State private var query = ""
    @State private var renaming: ScanDoc?
    @State private var newName = ""
    @State private var deleting: ScanDoc?
    @State private var sharing: ScanDoc?

    private var results: [ScanDoc] {
        let q = query.trimmingCharacters(in: .whitespaces)
        guard !q.isEmpty else { return library.docs }
        return library.docs.filter { $0.title.localizedStandardContains(q) || ($0.text?.localizedStandardContains(q) ?? false) }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(ScanMode.allCases) { mode in
                            Chip(title: mode.label, symbol: mode.symbol) { flow.scan(mode) }
                        }
                        Chip(title: "استيراد", symbol: "ic_save_alt") { flow.importing = true }
                    }
                    .padding(.horizontal, 20)
                }
                .padding(.horizontal, -20)

                if query.isEmpty {
                    HStack(spacing: 12) {
                        NavigationLink { FolderView(folder: .images) } label: {
                            FolderCard(folder: .images, count: library.docs.filter { $0.docFolder == .images }.count)
                        }
                        .buttonStyle(.plain)
                        NavigationLink { FolderView(folder: .pdf) } label: {
                            FolderCard(folder: .pdf, count: library.docs.filter { $0.docFolder == .pdf }.count)
                        }
                        .buttonStyle(.plain)
                    }

                    Button { flow.importing = true } label: {
                        Label("استيراد صور أو PDF", image: "ic_upload_file")
                            .font(.custom("Alexandria", size: 16).weight(.semibold))
                            .foregroundStyle(Color.text)
                            .frame(maxWidth: .infinity, minHeight: 50)
                            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Color.line))
                    }
                    .buttonStyle(.plain)

                    if !library.docs.isEmpty {
                        Text("آخر المستندات")
                            .font(.custom("Alexandria", size: 15).weight(.semibold))
                            .foregroundStyle(Color.muted)
                    }
                }

                if results.isEmpty {
                    empty
                } else {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 158, maximum: 240), spacing: 14)], spacing: 14) {
                        ForEach(results) { doc in
                            NavigationLink(value: doc.id) {
                                DocCard(doc: doc)
                            }
                            .buttonStyle(.plain)
                            .contextMenu { menu(for: doc) }
                        }
                    }
                }
            }
            .padding(20)
        }
        .background(Color.bg)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarLeading) {
                HStack(spacing: 10) {
                    CaproMark(size: 32)
                    CaproWordmark(size: 20)
                }
            }
            ToolbarItem(placement: .navigationBarTrailing) {
                ScanMenu {
                    Image("ic_document_scanner").font(.title3)
                }
                .accessibilityLabel("مسح جديد")
            }
        }
        .searchable(text: $query, prompt: "ابحث في العناوين والنصوص")
        .navigationDestination(for: UUID.self) { EditorView(docID: $0) }
        .sheet(item: $sharing) { PDFShareSheet(doc: $0) }
        .alert("اسم المستند", isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })) {
            TextField("الاسم", text: $newName)
            Button("حفظ") { if let doc = renaming { library.rename(doc.id, to: newName) } }
            Button("إلغاء", role: .cancel) {}
        }
        .confirmationDialog(
            "حذف \(deleting?.title ?? "")",
            isPresented: Binding(get: { deleting != nil }, set: { if !$0 { deleting = nil } }),
            titleVisibility: .visible
        ) {
            Button("حذف", role: .destructive) {
                if let doc = deleting { library.delete(doc.id); Sounds.play(.delete) }
            }
        } message: {
            Text("لا يمكن استعادته بعد الحذف")
        }
    }

    @ViewBuilder
    private func menu(for doc: ScanDoc) -> some View {
        if doc.docFolder == .images {
            // الصور تُشارك كصور كما في Android
            ShareLink(items: doc.pages.map { Storage.shared.url($0.output) }) {
                Label("مشاركة", image: "ic_ios_share")
            }
        } else {
            Button { sharing = doc } label: {
                Label("مشاركة PDF", image: "ic_ios_share")
            }
        }
        Button {
            newName = doc.title
            renaming = doc
        } label: {
            Label("إعادة تسمية", image: "ic_drive_file_rename_outline")
        }
        Button(role: .destructive) { deleting = doc } label: {
            Label("حذف", image: "ic_delete")
        }
    }

    private var empty: some View {
        VStack(spacing: 14) {
            CaproMark(size: 72)
            Text(query.isEmpty ? "لا توجد مستندات بعد" : "لا توجد نتائج").font(.title3.bold())
            Text(query.isEmpty ? "اضغط على زر المسح لتصوير مستندك الأول" : "جرب كلمة بحث أخرى")
                .foregroundStyle(Color.muted)
                .multilineTextAlignment(.center)
            if query.isEmpty {
                ScanMenu {
                    Label("مسح جديد", image: "ic_document_scanner")
                        .font(.headline)
                        .foregroundStyle(Color.onAccent)
                        .padding(.horizontal, 28)
                        .frame(minHeight: 52)
                        .background(Color.accent, in: Capsule())
                }
                .padding(.top, 8)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.top, 80)
    }
}

// بطاقة مجلد: أيقونة واسم وعدد الملفات
struct FolderCard: View {
    let folder: DocFolder
    let count: Int

    var body: some View {
        HStack(spacing: 12) {
            Image(folder.symbol)
                .foregroundStyle(Color.accent)
                .frame(width: 42, height: 42)
                .background(Color.raised, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            VStack(alignment: .leading, spacing: 2) {
                Text(folder.label)
                    .font(.custom("Alexandria", size: 15).weight(.semibold))
                    .foregroundStyle(Color.text)
                    .lineLimit(1)
                Text("\(count) \(count == 1 ? "ملف" : "ملفات")")
                    .font(.footnote)
                    .foregroundStyle(Color.muted)
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .card(radius: 18)
    }
}

struct DocCard: View {
    let doc: ScanDoc

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Color.raised
                .aspectRatio(3 / 4, contentMode: .fit)
                .overlay(Thumb(rel: doc.cover).clipShape(RoundedRectangle(cornerRadius: 8)).padding(10))
            VStack(alignment: .leading, spacing: 2) {
                Text(doc.title).font(.subheadline.weight(.semibold)).lineLimit(1)
                Text("\(doc.pages.count) \(doc.pages.count == 1 ? "صفحة" : "صفحات")")
                    .font(.caption)
                    .foregroundStyle(Color.muted)
            }
            .padding(12)
        }
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .card()
        .contentShape(Rectangle())
    }
}
