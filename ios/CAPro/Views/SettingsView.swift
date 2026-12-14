import SwiftUI

// الإعدادات
struct SettingsView: View {
    @Environment(Settings.self) private var settings
    @Environment(Flow.self) private var flow

    var body: some View {
        @Bindable var settings = settings

        Form {
            Section {
                Toggle(isOn: Binding(get: { settings.lock }, set: setLock)) {
                    Label("قفل التطبيق", systemImage: "lock")
                }
            } header: {
                Text("الخصوصية")
            } footer: {
                Text("كل المعالجة على جهازك، ولا نرفع أي مستند لأي خادم.")
            }

            Section("الفلتر الافتراضي") {
                Picker("الفلتر", selection: $settings.filter) {
                    ForEach(PageFilter.allCases) { Text($0.label).tag($0) }
                }
            }

            if !TextReader.supportsArabic {
                Section {
                    Label("قراءة النص العربي تحتاج تحديث نظام جهازك", systemImage: "exclamationmark.triangle")
                        .foregroundStyle(Color.gold)
                }
            }

            Section("عن التطبيق") {
                VStack(spacing: 10) {
                    CaproMark(size: 64)
                    CaproWordmark(size: 26)
                    Text("كابرو · الماسح الذكي للمستندات العربية").foregroundStyle(Color.muted)
                    Text("الإصدار \(Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0")")
                        .font(.footnote)
                        .foregroundStyle(Color.muted)
                    Text("تطوير Ahmed A A Hajjaj").fontWeight(.semibold)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 10)
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.ink)
        .navigationTitle("الإعدادات")
    }

    // نتأكد من صاحب الجهاز قبل تفعيل القفل
    private func setLock(_ on: Bool) {
        guard on else {
            settings.lock = false
            return
        }
        guard AppLock.available else {
            flow.message = "جهازك ما يدعم القفل"
            return
        }
        Task { if await AppLock.unlock() { settings.lock = true } }
    }
}

struct LockView: View {
    var onUnlock: () -> Void

    @State private var trying = false

    var body: some View {
        VStack(spacing: 16) {
            CaproMark(size: 96)
            CaproWordmark(size: 30)
            Text("مستنداتك مقفلة").foregroundStyle(Color.muted)
            Button {
                Task { await unlock() }
            } label: {
                Label("فتح", systemImage: "faceid")
            }
            .buttonStyle(GoldButtonStyle())
            .frame(maxWidth: 240)
            .padding(.top, 20)
            .disabled(trying)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.ink)
        .task { await unlock() }
    }

    private func unlock() async {
        guard !trying else { return }
        trying = true
        defer { trying = false }
        if await AppLock.unlock() { onUnlock() }
    }
}
