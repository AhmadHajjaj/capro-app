import SwiftUI

// ألوان الهوية
extension Color {
    static let ink = Color(hex: 0x0B0E14)
    static let surface = Color(hex: 0x121722)
    static let raised = Color(hex: 0x1A2030)
    static let line = Color(hex: 0x222936)
    static let gold = Color(hex: 0xF2B544)
    static let teal = Color(hex: 0x3CC9B8)
    static let text = Color(hex: 0xF3F5F9)
    static let muted = Color(hex: 0xAEB6C6)
    static let danger = Color(hex: 0xFF6B6B)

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

// زر الذهبي الأساسي
struct GoldButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(Color.ink)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(Color.gold.opacity(configuration.isPressed ? 0.8 : 1), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}
