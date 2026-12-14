// CAPro – كابرو
// الماسح الذكي للمستندات العربية
// Ahmed A A Hajjaj

import SwiftUI

@main
struct CAProApp: App {
    @StateObject private var library = Library()
    @StateObject private var settings = Settings()
    @StateObject private var flow = Flow()

    var body: some Scene {
        WindowGroup {
            LockGate {
                RootView()
            }
            .environmentObject(library)
            .environmentObject(settings)
            .environmentObject(flow)
            .environment(\.layoutDirection, .rightToLeft)
            .environment(\.locale, Locale(identifier: "ar"))
            .tint(.gold)
            .preferredColorScheme(.dark)
        }
    }
}

// القفل عند الرجوع بعد غياب
struct LockGate<Content: View>: View {
    @ViewBuilder var content: Content

    @EnvironmentObject private var settings: Settings
    @Environment(\.scenePhase) private var phase

    @State private var locked: Bool?
    @State private var leftAt: Date?

    // الكاميرا والملفات تخرجنا مؤقتاً، فلا نقفل إلا بعد غياب فعلي
    private let grace: TimeInterval = 45

    var body: some View {
        Group {
            switch locked {
            case .none: Color.ink.ignoresSafeArea()
            case .some(true): LockView { locked = false }
            case .some(false): content
            }
        }
        .task { if locked == nil { locked = settings.lock } }
        .onChange(of: phase) { now in
            switch now {
            case .background:
                leftAt = .now
            case .active:
                if settings.lock, let leftAt, Date.now.timeIntervalSince(leftAt) > grace {
                    locked = true
                }
                leftAt = nil
            default:
                break
            }
        }
    }
}
