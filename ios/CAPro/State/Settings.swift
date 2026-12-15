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
        let soundsOn = defaults.object(forKey: "sounds") as? Bool ?? true
        sounds = soundsOn
        Sounds.enabled = soundsOn
        filter = PageFilter(rawValue: defaults.string(forKey: "filter") ?? "") ?? .enhanced
        captureQuality = CaptureQuality(rawValue: defaults.string(forKey: "captureQuality") ?? "") ?? .standard
    }
}
