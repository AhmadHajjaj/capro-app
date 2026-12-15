import SwiftUI

// الإعدادات
struct SettingsView: View {
    @EnvironmentObject private var settings: Settings
    @EnvironmentObject private var flow: Flow

    var body: some View {
        Form {
            Section {
                Toggle(isOn: Binding(get: { settings.lock }, set: setLock)) {
                    Label("تفعيل البصمة", systemImage: "faceid")
                }
            } header: {
                Text("الخصوصية")
            }

            Section {
                Toggle(isOn: $settings.sounds) {
                    Label("أصوات التطبيق", systemImage: "speaker.wave.2")
                }
            }

            Section("الفلتر الافتراضي") {
                Picker("الفلتر", selection: $settings.filter) {
                    ForEach(PageFilter.allCases) { Text($0.label).tag($0) }
                }
            }

            if !TextReader.supportsArabic {
                Section {
                    Label("قراءة النص العربي تتطلب تحديث نظام الجهاز", systemImage: "exclamationmark.triangle")
                        .foregroundStyle(Color.accent)
                }
            }

            Section("عن التطبيق") {
                VStack(spacing: 10) {
                    CaproMark(size: 64)
                    CaproWordmark(size: 26)
                    Text("كابرو الماسح الذكي للمستندات العربية").foregroundStyle(Color.muted)
                    Text("الإصدار \(Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0")")
                        .font(.footnote)
                        .foregroundStyle(Color.muted)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 10)
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color.bg)
        .navigationTitle("الإعدادات")
    }

    // نتأكد من صاحب الجهاز قبل تفعيل القفل
    private func setLock(_ on: Bool) {
        guard on else {
            settings.lock = false
            return
        }
        guard AppLock.available else {
            flow.message = "هذا الجهاز لا يدعم القفل"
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
            .buttonStyle(AccentButtonStyle())
            .frame(maxWidth: 240)
            .padding(.top, 20)
            .disabled(trying)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.bg)
        .task { await unlock() }
    }

    private func unlock() async {
        guard !trying else { return }
        trying = true
        defer { trying = false }
        if await AppLock.unlock() { onUnlock() }
    }
}
