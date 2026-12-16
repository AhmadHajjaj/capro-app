import SwiftUI

// التعريف: يظهر مرة وحدة
struct WelcomeView: View {
    var onDone: () -> Void

    private struct Intro: Identifiable {
        let id: Int
        let symbol: String
        let title: String
        let body: String
    }

    private let intro: [Intro] = [
        Intro(id: 0, symbol: "doc.viewfinder", title: "مسح ذكي", body: "ضبط الحواف والأبعاد تلقائيا"),
        Intro(id: 1, symbol: "signature", title: "توقيع وختم وعلامة مائية", body: "وقّع وختم مستنداتك بسهولة"),
        Intro(id: 2, symbol: "lock", title: "خصوصية تامة", body: "كل المعالجة تتم على جهازك"),
    ]

    @State private var page = 0

    private var last: Bool { page == intro.count - 1 }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                CaproWordmark(size: 22)
                Spacer()
                if !last {
                    Button("تخطي") { onDone() }
                        .foregroundStyle(Color.muted)
                }
            }
            .padding(.bottom, 8)

            TabView(selection: $page) {
                ForEach(intro) { item in
                    VStack(spacing: 36) {
                        ZStack {
                            Circle()
                                .fill(Color.accent.opacity(0.14))
                                .frame(width: 132, height: 132)
                            Circle()
                                .fill(Color.accent)
                                .frame(width: 92, height: 92)
                            Image(systemName: item.symbol)
                                .font(.system(size: 40, weight: .medium))
                                .foregroundStyle(Color.onAccent)
                        }
                        VStack(spacing: 12) {
                            Text(item.title)
                                .font(.custom("Alexandria", size: 26).weight(.bold))
                                .foregroundStyle(Color.text)
                            Text(item.body)
                                .font(.system(size: 16))
                                .foregroundStyle(Color.muted)
                                .multilineTextAlignment(.center)
                                .lineSpacing(6)
                                .frame(maxWidth: 320)
                        }
                    }
                    .tag(item.id)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))

            HStack(spacing: 8) {
                ForEach(intro) { item in
                    Capsule()
                        .fill(item.id == page ? Color.accent : Color.line)
                        .frame(width: item.id == page ? 26 : 8, height: 8)
                }
            }
            .animation(.easeInOut(duration: 0.2), value: page)
            .padding(.vertical, 24)

            Button {
                if last {
                    Sounds.play(.success)
                    onDone()
                } else {
                    Sounds.play(.tick)
                    withAnimation { page += 1 }
                }
            } label: {
                HStack(spacing: 8) {
                    if last { Image(systemName: "sparkles") }
                    Text(last ? "ابدأ الآن" : "التالي")
                        .font(.custom("Alexandria", size: 17).weight(.semibold))
                }
                .frame(maxWidth: 420)
                .frame(height: 56)
                .frame(maxWidth: .infinity)
                .foregroundStyle(Color.onAccent)
                .background(Color.accent, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            }
        }
        .padding(24)
        .background(Color.bg.ignoresSafeArea())
    }
}
