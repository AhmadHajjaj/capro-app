// CAPro – كابرو
// الماسح الذكي للمستندات العربية
// Ahmed A A Hajjaj

import SwiftUI

@main
struct CAProApp: App {
    @StateObject private var library = Library()
    @StateObject private var settings = Settings()
    @StateObject private var flow = Flow()

    init() {
        Sounds.setup()
    }

    @State private var splash = true

    var body: some Scene {
        WindowGroup {
            Group {
                if splash {
                    SplashView { withAnimation(.easeInOut(duration: 0.45)) { splash = false } }
                } else if !settings.welcomed {
                    WelcomeView { settings.finishWelcome() }
                } else {
                    LockGate {
                        RootView()
                    }
                }
            }
            .transition(.opacity)
            .modifier(CaptureShield())
            .environmentObject(library)
            .environmentObject(settings)
            .environmentObject(flow)
            .environment(\.layoutDirection, .rightToLeft)
            .environment(\.locale, Locale(identifier: "ar"))
            .tint(.accent)
            .preferredColorScheme(settings.theme.scheme)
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
            case .none: Color.bg.ignoresSafeArea()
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

// iOS ما يسمح بمنع لقطة الشاشة، فنخفي المحتوى أثناء التسجيل أو العرض على شاشة ثانية
struct CaptureShield: ViewModifier {
    @State private var captured = UIScreen.main.isCaptured

    func body(content: Content) -> some View {
        content
            .overlay {
                if captured {
                    ZStack {
                        Color.bg.ignoresSafeArea()
                        VStack(spacing: 14) {
                            CaproMark(size: 72)
                            Text("المحتوى مخفي أثناء تسجيل الشاشة").foregroundStyle(Color.muted)
                        }
                    }
                }
            }
            .onReceive(NotificationCenter.default.publisher(for: UIScreen.capturedDidChangeNotification)) { _ in
                captured = UIScreen.main.isCaptured
            }
    }
}
