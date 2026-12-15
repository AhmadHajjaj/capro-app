import SwiftUI

// صورة مصغّرة تتحمّل بالخلفية
struct Thumb: View {
    let url: URL?
    var side: CGFloat = 480
    var fill = true

    @State private var image: UIImage?

    init(rel: String?, side: CGFloat = 480, fill: Bool = true) {
        self.url = rel.map(Storage.shared.url)
        self.side = side
        self.fill = fill
    }

    init(url: URL?, side: CGFloat = 480) {
        self.url = url
        self.side = side
    }

    var body: some View {
        ZStack {
            if fill { Color.raised }
            if let image {
                Image(uiImage: image).resizable().aspectRatio(contentMode: fill ? .fill : .fit)
            } else {
                Image(systemName: "doc").foregroundStyle(Color.muted)
            }
        }
        .clipped()
        .task(id: url) {
            guard let url else { return }
            let side = side
            image = await Task.detached { UIImage.thumbnail(at: url, side: side) }.value
        }
    }
}

// نافذة الانتظار
struct BusyOverlay: View {
    let label: String

    var body: some View {
        ZStack {
            Color.black.opacity(0.45).ignoresSafeArea()
            HStack(spacing: 14) {
                ProgressView().tint(.accent)
                Text(label).font(.headline)
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 20)
            .card()
        }
        .transition(.opacity)
    }
}

// حالة فاضية
struct EmptyState: View {
    let title: String
    var symbol = "doc"
    var message: String?

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: symbol).font(.system(size: 40)).foregroundStyle(Color.muted)
            Text(title).font(.title3.bold())
            if let message {
                Text(message).foregroundStyle(Color.muted).multilineTextAlignment(.center)
            }
        }
        .padding(32)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

// شريحة اختيار
struct Chip: View {
    let title: String
    var symbol: String?
    var selected = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 6) {
                if let symbol { Image(systemName: symbol).foregroundStyle(selected ? Color.bg : Color.accent) }
                Text(title).fontWeight(.semibold)
            }
            .font(.subheadline)
            .foregroundStyle(selected ? Color.bg : Color.text)
            .padding(.horizontal, 14)
            .frame(minHeight: 40)
            .background(selected ? Color.accent : Color.surface, in: Capsule())
            .overlay(Capsule().stroke(selected ? Color.clear : Color.line))
        }
        .buttonStyle(.plain)
    }
}
