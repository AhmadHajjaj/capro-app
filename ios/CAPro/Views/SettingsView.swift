import SwiftUI

// الإعدادات بنفس أقسام Android
struct SettingsView: View {
    @EnvironmentObject private var settings: Settings
    @EnvironmentObject private var flow: Flow

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                sectionLabel("الخصوصية")
                row(icon: "lock") {
                    Text("تفعيل البصمة").fontWeight(.semibold)
                    Spacer()
                    Toggle("", isOn: Binding(get: { settings.lock }, set: setLock))
                        .labelsHidden()
                        .tint(Color.accent)
                }

                sectionLabel("المظهر")
                HStack(spacing: 8) {
                    ForEach(AppTheme.allCases) { t in
                        let on = settings.theme == t
                        Button {
                            Sounds.play(.tick)
                            settings.theme = t
                        } label: {
                            Text(t.label)
                                .fontWeight(.semibold)
                                .foregroundStyle(on ? Color.onAccent : Color.text)
                                .frame(maxWidth: .infinity, minHeight: 44)
                                .background(on ? Color.accent : Color.raised, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(12)
                .card()

                sectionLabel("البحث")
                row(icon: "text.magnifyingglass") {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("قراءة النص تلقائيا").fontWeight(.semibold)
                        Text("للبحث داخل محتوى المستندات").font(.footnote).foregroundStyle(Color.muted)
                    }
                    Spacer()
                    Toggle("", isOn: $settings.autoRead).labelsHidden().tint(Color.accent)
                }

                sectionLabel("الصوت")
                row(icon: "speaker.wave.2") {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("أصوات التطبيق").fontWeight(.semibold)
                        Text("تتوقف في الوضع الصامت").font(.footnote).foregroundStyle(Color.muted)
                    }
                    Spacer()
                    Toggle("", isOn: Binding(get: { settings.sounds }, set: { on in
                        settings.sounds = on
                        if on { Sounds.play(.success) }
                    }))
                    .labelsHidden()
                    .tint(Color.accent)
                }

                sectionLabel("عن التطبيق")
                VStack(spacing: 8) {
                    CaproMark(size: 64)
                    CaproWordmark(size: 26)
                    Text("كابرو الماسح الذكي للمستندات العربية").foregroundStyle(Color.muted)
                    Text("الإصدار 1.0.0").font(.footnote).foregroundStyle(Color.muted)
                }
                .frame(maxWidth: .infinity)
                .padding(20)
                .card()
            }
            .padding(16)
            .frame(maxWidth: 680)
            .frame(maxWidth: .infinity)
        }
        .background(Color.bg.ignoresSafeArea())
        .navigationTitle("الإعدادات")
    }

    private func sectionLabel(_ text: String) -> some View {
        Text(text)
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(Color.muted)
            .padding(.top, 14)
            .padding(.horizontal, 4)
    }

    private func row<Content: View>(icon: String, @ViewBuilder content: () -> Content) -> some View {
        HStack(spacing: 14) {
            Image(systemName: icon)
                .foregroundStyle(Color.accent)
                .frame(width: 24)
            content()
        }
        .padding(16)
        .card()
    }

    // نتأكد من صاحب الجهاز قبل تفعيل القفل
    private func setLock(_ on: Bool) {
        guard on else {
            settings.lock = false
            return
        }
        guard AppLock.available else {
            flow.message = "الجهاز لا يدعم القفل"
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
