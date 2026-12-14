import SwiftUI

enum AppSection: String, CaseIterable, Identifiable {
    case docs, templates, merge, settings

    var id: Self { self }

    var title: String {
        switch self {
        case .docs: "المستندات"
        case .templates: "القوالب"
        case .merge: "دمج PDF"
        case .settings: "الإعدادات"
        }
    }

    var symbol: String {
        switch self {
        case .docs: "folder"
        case .templates: "square.grid.2x2"
        case .merge: "doc.on.doc"
        case .settings: "gearshape"
        }
    }
}

// الهيكل: تبويبات للآيفون وشريط جانبي للآيباد
struct RootView: View {
    @Environment(\.horizontalSizeClass) private var size
    @Environment(Library.self) private var library
    @Environment(Settings.self) private var settings
    @Environment(Flow.self) private var flow

    @State private var section: AppSection = .docs

    var body: some View {
        @Bindable var flow = flow

        Group {
            if size == .regular {
                NavigationSplitView {
                    List(AppSection.allCases, selection: Binding($section)) { s in
                        Label(s.title, systemImage: s.symbol).tag(s)
                    }
                    .navigationTitle("CAPro")
                    .safeAreaInset(edge: .bottom) {
                        Button { flow.scan(.document) } label: {
                            Label("مسح جديد", systemImage: "doc.viewfinder")
                        }
                        .buttonStyle(GoldButtonStyle())
                        .padding()
                    }
                } detail: {
                    NavigationStack { screen(section) }
                }
            } else {
                TabView(selection: $section) {
                    ForEach(AppSection.allCases) { s in
                        NavigationStack { screen(s) }
                            .tabItem { Label(s.title, systemImage: s.symbol) }
                            .tag(s)
                    }
                }
            }
        }
        .fullScreenCover(item: $flow.scanning) { mode in
            DocumentScanner { images in
                flow.scanning = nil
                Task { await flow.finish(images.map(PageSource.image), mode: mode, library: library, settings: settings) }
            }
            .ignoresSafeArea()
        }
        .fileImporter(isPresented: $flow.importing, allowedContentTypes: [.pdf, .image], allowsMultipleSelection: true) { result in
            guard case .success(let urls) = result else { return }
            Task { await flow.finish(urls.map(PageSource.file), mode: .document, library: library, settings: settings) }
        }
        .sheet(item: $flow.opened) { doc in
            NavigationStack {
                EditorView(docID: doc.id)
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button("تم") { flow.opened = nil }
                        }
                    }
            }
        }
        .sheet(item: $flow.reading) { doc in
            NavigationStack { TextResultView(docID: doc.id) }
        }
        .overlay {
            if let label = flow.busy { BusyOverlay(label: label) }
        }
        .alert(flow.message ?? "", isPresented: Binding(get: { flow.message != nil }, set: { if !$0 { flow.message = nil } })) {
            Button("حسناً", role: .cancel) {}
        }
    }

    @ViewBuilder
    private func screen(_ s: AppSection) -> some View {
        switch s {
        case .docs: HomeView()
        case .templates: TemplatesView()
        case .merge: MergeView()
        case .settings: SettingsView()
        }
    }
}

// قائمة المسح
struct ScanMenu<Label: View>: View {
    @Environment(Flow.self) private var flow
    @ViewBuilder var label: Label

    var body: some View {
        Menu {
            ForEach(ScanMode.allCases) { mode in
                Button { flow.scan(mode) } label: {
                    SwiftUI.Label(mode.label, systemImage: mode.symbol)
                }
            }
            Divider()
            Button { flow.importing = true } label: {
                SwiftUI.Label("استيراد صور أو PDF", systemImage: "square.and.arrow.down")
            }
        } label: {
            label
        }
    }
}
