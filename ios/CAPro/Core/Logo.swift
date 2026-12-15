import SwiftUI

// شعار CAPro من ملفات Android نفسها
struct CaproMark: View {
    var size: CGFloat = 40
    var tile = true

    var body: some View {
        Image(tile ? "CaproIcon" : "CaproLens")
            .resizable()
            .scaledToFit()
            .frame(width: size, height: size)
            .accessibilityLabel("CAPro")
    }
}

// الاسم: CA بالأبيض وPro باللون الأزرق
struct CaproWordmark: View {
    var size: CGFloat = 24

    var body: some View {
        (Text("CA").foregroundColor(.text).fontWeight(.bold)
            + Text("Pro").foregroundColor(.lens).fontWeight(.semibold))
            .font(.custom("Alexandria", size: size))
            .environment(\.layoutDirection, .leftToRight)
    }
}
