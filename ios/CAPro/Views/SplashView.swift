import SwiftUI

// شاشة البداية: العدسة تظهر والحلقة ترتسم
struct SplashView: View {
    var onDone: () -> Void

    @State private var glow = 0.0
    @State private var lens = 0.0
    @State private var ring = 0.0
    @State private var flash = 0.0
    @State private var name = 0.0
    @State private var line = 0.0

    var body: some View {
        ZStack {
            Color.ink.ignoresSafeArea()

            RadialGradient(
                colors: [Color.lens.opacity(0.06), .clear],
                center: .init(x: 0.5, y: 0.45),
                startRadius: 0,
                endRadius: 320
            )
            .opacity(glow)
            .ignoresSafeArea()

            VStack(spacing: 28) {
                ZStack {
                    Image("CaproLens")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 240, height: 240)
                        .opacity(lens)
                        .scaleEffect(0.86 + 0.14 * lens)

                    LensRing(progress: ring)
                        .frame(width: 240, height: 240)

                    Image("CaproText")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 151, height: 62)
                        .opacity(name)
                        .scaleEffect(0.9 + 0.1 * name)
                }
                .frame(width: 240, height: 240)

                Text("الماسح الذكي للمستندات العربية")
                    .font(.custom("Alexandria", size: 16).weight(.medium))
                    .foregroundStyle(Color(hex: 0xAEB6C6))
                    .opacity(line)
                    .offset(y: (1 - line) * 16)
            }
        }
        .task { await run() }
    }

    private func run() async {
        withAnimation(.easeOut(duration: 1.4)) { glow = 1 }
        withAnimation(.easeOut(duration: 0.8)) { lens = 1 }
        withAnimation(.easeOut(duration: 1.0).delay(0.3)) { ring = 1 }
        Task { try? await Task.sleep(for: .milliseconds(850)); Sounds.play(.splash) }
        withAnimation(.interpolatingSpring(stiffness: 120, damping: 12).delay(1.25)) { flash = 1 }
        withAnimation(.easeOut(duration: 0.7).delay(1.0)) { name = 1 }
        withAnimation(.easeOut(duration: 0.7).delay(1.8)) { line = 1 }
        try? await Task.sleep(for: .seconds(4))
        onDone()
    }
}

// الحلقة الزرقاء التي ترتسم بالتدرج
struct LensRing: View {
    var progress: Double

    var body: some View {
        ZStack {
            Circle()
                .trim(from: 0, to: progress)
                .stroke(Color.lens.opacity(0.16), style: StrokeStyle(lineWidth: 9, lineCap: .round))
                .rotationEffect(.degrees(-90 - 45))
            Circle()
                .trim(from: 0, to: progress)
                .stroke(
                    AngularGradient(colors: [.lens, Color(hex: 0x0EA5E9), .lens], center: .center),
                    style: StrokeStyle(lineWidth: 5, lineCap: .round)
                )
                .rotationEffect(.degrees(-90 - 45))
        }
        .padding(9)
    }
}
