import SwiftUI

// محتوى المجلد: الصور المستوردة أو ملفات PDF
struct FolderView: View {
    let folder: DocFolder

    @EnvironmentObject private var library: Library

    private var docs: [ScanDoc] {
        library.docs.filter { $0.docFolder == folder }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                Text(folder.caption)
                    .font(.footnote)
                    .foregroundStyle(Color.muted)

                if docs.isEmpty {
                    Text("لا توجد ملفات في هذا المجلد")
                        .foregroundStyle(Color.muted)
                        .frame(maxWidth: .infinity)
                        .padding(.top, 60)
                } else {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 158, maximum: 240), spacing: 14)], spacing: 14) {
                        ForEach(docs) { doc in
                            NavigationLink(value: doc.id) {
                                DocCard(doc: doc)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            .padding(20)
        }
        .background(Color.bg.ignoresSafeArea())
        .navigationTitle(folder.label)
        .navigationBarTitleDisplayMode(.inline)
    }
}
