import LocalAuthentication

// قفل الوجه والبصمة
enum AppLock {
    static var available: Bool {
        LAContext().canEvaluatePolicy(.deviceOwnerAuthentication, error: nil)
    }

    static func unlock() async -> Bool {
        do {
            return try await LAContext().evaluatePolicy(
                .deviceOwnerAuthentication,
                localizedReason: "افتح CAPro للوصول إلى مستنداتك"
            )
        } catch {
            return false
        }
    }
}
