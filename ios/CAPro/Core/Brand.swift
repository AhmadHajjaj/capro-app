import SwiftUI
import UIKit

// ألوان الهوية، بقيم Android نفسها للوضعين الداكن والفاتح
extension Color {
    static func dyn(dark: UInt32, light: UInt32) -> Color {
        Color(UIColor { trait in
            let hex = trait.userInterfaceStyle == .dark ? dark : light
            return UIColor(
                red: CGFloat((hex >> 16) & 0xFF) / 255,
                green: CGFloat((hex >> 8) & 0xFF) / 255,
                blue: CGFloat(hex & 0xFF) / 255,
                alpha: 1
            )
        })
    }

    static let bg = dyn(dark: 0x0D1015, light: 0xE8EBF0)
    static let surface = dyn(dark: 0x151A22, light: 0xF3F5F8)
    static let raised = dyn(dark: 0x1D2430, light: 0xDDE2E9)
    static let line = dyn(dark: 0x262E3A, light: 0xCCD3DD)
    static let accent = dyn(dark: 0x4BA6D6, light: 0x2B6E9E)
    static let onAccent = dyn(dark: 0x0A1219, light: 0xFFFFFF)
    static let lens = dyn(dark: 0x38BDF8, light: 0x2B79AE)
    static let teal = dyn(dark: 0x45B8A9, light: 0x2A8A7E)
    static let text = dyn(dark: 0xE6EAF0, light: 0x1A2130)
    static let muted = dyn(dark: 0x939DAE, light: 0x586274)
    static let danger = dyn(dark: 0xEF7069, light: 0xBF3A30)
    static let ink = Color(red: 0x0F / 255, green: 0x11 / 255, blue: 0x15 / 255)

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
