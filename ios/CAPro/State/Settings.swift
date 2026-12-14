import Foundation
import Observation

// الإعدادات
@Observable
final class Settings {
    private let defaults = UserDefaults.standard

    var lock: Bool {
        didSet { defaults.set(lock, forKey: "lock") }
    }

    var filter: PageFilter {
        didSet { defaults.set(filter.rawValue, forKey: "filter") }
    }

    init() {
        lock = defaults.bool(forKey: "lock")
        filter = PageFilter(rawValue: defaults.string(forKey: "filter") ?? "") ?? .enhanced
    }
}
