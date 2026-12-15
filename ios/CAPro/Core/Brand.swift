import SwiftUI

// ألوان الهوية
extension Color {
    static let bg = Color(hex: 0x0D1015)
    static let surface = Color(hex: 0x151A22)
    static let raised = Color(hex: 0x1D2430)
    static let line = Color(hex: 0x262E3A)
    static let accent = Color(hex: 0x4BA6D6)
    static let onAccent = Color(hex: 0x0A1219)
    static let lens = Color(hex: 0x38BDF8)
    static let ink = Color(hex: 0x0F1115)
    static let teal = Color(hex: 0x45B8A9)
    static let text = Color(hex: 0xE6EAF0)
    static let muted = Color(hex: 0x939DAE)
    static let danger = Color(hex: 0xEF7069)

    init(hex: UInt32) {
        self.init(
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255
        )
    }
}

// بطاقة بحدود خفيفة
struct CardStyle: ViewModifier {
    var radius: CGFloat = 20

    func body(content: Content) -> some View {
        content
            .background(Color.surface, in: RoundedRectangle(cornerRadius: radius, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: radius, style: .continuous).stroke(Color.line))
    }
}

extension View {
    func card(radius: CGFloat = 20) -> some View { modifier(CardStyle(radius: radius)) }
}

// زر الأساسي
struct AccentButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(Color.onAccent)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(Color.accent.opacity(configuration.isPressed ? 0.8 : 1), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}
