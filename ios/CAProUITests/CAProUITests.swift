import XCTest

// جولة على الشاشات والقوائم
final class CAProUITests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = true
        app = XCUIApplication()
        app.launch()
    }

    private func pause(_ seconds: TimeInterval) {
        Thread.sleep(forTimeInterval: seconds)
    }

    // فتح زر أو نص بالاسم
    private func open(_ label: String) {
        let button = app.buttons[label].firstMatch
        if button.waitForExistence(timeout: 3) {
            button.tap()
            return
        }
        let text = app.staticTexts[label].firstMatch
        if text.waitForExistence(timeout: 2) {
            text.tap()
        }
    }

    // إغلاق الشاشة الحالية
    private func close() {
        let x = app.buttons["xmark"].firstMatch
        if x.waitForExistence(timeout: 2) {
            x.tap()
        }
    }

    func testTour() throws {
        pause(4)

        open("الإعدادات")
        pause(4)

        open("دمج PDF")
        pause(4)

        open("المستندات")
        pause(3)

        open("مستند")
        pause(4)
        close()
        pause(2)

        open("قراءة نص")
        pause(4)
        close()
        pause(2)

        open("المستندات")
        pause(3)
    }
}
