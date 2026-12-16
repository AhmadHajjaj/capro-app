import SwiftUI
import Combine
import Foundation

// الإعدادات
final class Settings: ObservableObject {
    @Published var lock: Bool {
        didSet { UserDefaults.standard.set(lock, forKey: "lock") }
    }

    @Published var filter: PageFilter {
        didSet { UserDefaults.standard.set(filter.rawValue, forKey: "filter") }
    }

    @Published var theme: AppTheme {
        didSet { UserDefaults.standard.set(theme.rawValue, forKey: "theme") }
    }

    @Published var pdfQuality: PdfQuality {
        didSet { UserDefaults.standard.set(pdfQuality.rawValue, forKey: "pdfQuality") }
    }

    @Published var welcomed: Bool {
        didSet { UserDefaults.standard.set(welcomed, forKey: "welcomed") }
    }

    @Published var autoRead: Bool {
        didSet { UserDefaults.standard.set(autoRead, forKey: "autoRead") }
    }

    @Published var captureQuality: CaptureQuality {
        didSet { UserDefaults.standard.set(captureQuality.rawValue, forKey: "captureQuality") }
    }

    @Published var sounds: Bool {
        didSet {
            UserDefaults.standard.set(sounds, forKey: "sounds")
            Sounds.enabled = sounds
        }
    }

    init() {
        let defaults = UserDefaults.standard
        lock = defaults.bool(forKey: "lock")
        theme = AppTheme(rawValue: defaults.string(forKey: "theme") ?? "") ?? .dark
        pdfQuality = PdfQuality(rawValue: defaults.string(forKey: "pdfQuality") ?? "") ?? .medium
        welcomed = defaults.bool(forKey: "welcomed")
        autoRead = defaults.object(forKey: "autoRead") as? Bool ?? true
        let soundsOn = defaults.object(forKey: "sounds") as? Bool ?? true
        sounds = soundsOn
        Sounds.enabled = soundsOn
        filter = PageFilter(rawValue: defaults.string(forKey: "filter") ?? "") ?? .enhanced
        captureQuality = CaptureQuality(rawValue: defaults.string(forKey: "captureQuality") ?? "") ?? .standard
    }
}

// المظهر
enum AppTheme: String, CaseIterable, Identifiable {
    case dark, light

    var id: Self { self }

    var label: String {
        switch self {
        case .dark: return "داكن"
        case .light: return "فاتح"
        }
    }

    var scheme: ColorScheme {
        self == .dark ? .dark : .light
    }
}

extension Settings {
    func finishWelcome() {
        welcomed = true
    }
}
