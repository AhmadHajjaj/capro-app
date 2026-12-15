import XCTest

// جولة على الشاشات والقوائم
final class CAProUITests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = true
        app = XCUIApplication()
        app.launch()
    }

    // لقطة شاشة تُحفظ في نتائج الاختبار
    private func snap(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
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
        snap("01-home")

        open("الإعدادات")
        pause(4)
        snap("02-settings")

        open("دمج PDF")
        pause(4)
        snap("03-merge")

        open("المستندات")
        pause(3)
        open("مستند")
        pause(4)
        snap("04-camera")
        close()
        pause(2)

        open("قراءة نص")
        pause(4)
        snap("05-text-mode")
        close()
        pause(2)

        open("المستندات")
        pause(3)
        snap("06-home-again")
    }
}
