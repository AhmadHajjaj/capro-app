import SwiftUI

// رمز CAPro: حرف C يحضن «ك»
struct CaproMark: View {
    var size: CGFloat = 40
    var tile = true

    var body: some View {
        let mark = ZStack {
            CArc()
                .stroke(Color.text, style: StrokeStyle(lineWidth: size * 0.094 * (tile ? 0.72 : 1), lineCap: .round))
            Text("ك")
                .font(.system(size: size * (tile ? 0.29 : 0.4), weight: .bold))
                .foregroundStyle(Color.gold)
                .offset(x: size * 0.02)
        }
        .frame(width: size * (tile ? 0.72 : 1), height: size * (tile ? 0.72 : 1))

        if tile {
            mark
                .frame(width: size, height: size)
                .background(Color.ink, in: RoundedRectangle(cornerRadius: size * 0.26, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: size * 0.26, style: .continuous).stroke(Color.line))
                .accessibilityLabel("CAPro")
        } else {
            mark.accessibilityLabel("CAPro")
        }
    }
}

// قوس مفتوح من اليمين، مثل الرسم الأصلي
private struct CArc: Shape {
    func path(in rect: CGRect) -> Path {
        let u = rect.width / 48
        let start = atan2(-10.0, 9.8)
        var p = Path()
        p.addArc(
            center: CGPoint(x: 25.2 * u, y: 24 * u),
            radius: 14 * u,
            startAngle: .radians(start),
            endAngle: .radians(-start),
            clockwise: true
        )
        return p
    }
}

struct CaproWordmark: View {
    var size: CGFloat = 24

    var body: some View {
        (Text("CA").foregroundStyle(Color.text).fontWeight(.bold)
            + Text("Pro").foregroundStyle(Color.gold).fontWeight(.medium))
            .font(.system(size: size))
            .environment(\.layoutDirection, .leftToRight)
    }
}
