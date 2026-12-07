import XCTest

/// Part 6B: the native iOS shell. A UIKit tab bar with one navigation stack per tab, a Settings
/// page sheet and a full-screen recording that can be minimised, all coordinated from Kotlin.
/// These tests drive only the native controls (tab bar, navigation bars, the return banner) and
/// read the shell's UI-test diagnostics (sessions opened, live screen hosts, memory footprint).
final class NativeShellTests: XCTestCase {
    private static let tabs = ["Home", "Plan", "Calendar", "Progress", "Strength"]

    override func setUpWithError() throws {
        continueAfterFailure = false
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        for answer in ["Allow While Using App", "Don't Allow"] {
            let button = springboard.buttons[answer]
            if button.waitForExistence(timeout: 1) {
                button.tap()
                break
            }
        }
    }

    func testTabsAreNativeAndKeepTheirOwnStacks() {
        let app = freshApp()
        // Five native tab buttons with their labels; nothing else in the tab bar.
        XCTAssertEqual(app.tabBars.buttons.count, Self.tabs.count, app.debugDescription)
        for tab in Self.tabs {
            XCTAssertTrue(app.tabBars.buttons[tab].isHittable, "\(tab) tab is not hittable")
        }
        XCTAssertTrue(app.tabBars.buttons["Home"].isSelected)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)

        // Push a detail on Progress, switch away and back: the detail is still there.
        selectTab("Progress", in: app)
        XCTAssertTrue(app.tabBars.buttons["Progress"].isSelected)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        XCTAssertTrue(reveal("Running PBs", in: app))
        tap("Running PBs", in: app)
        XCTAssertTrue(control("Record a result", in: app).waitForExistence(timeout: 15))
        selectTab("Plan", in: app)
        selectTab("Progress", in: app)
        XCTAssertTrue(control("Record a result", in: app).waitForExistence(timeout: 15))
        XCTAssertFalse(control("No runs yet", in: app).exists)

        // Reselecting the tab pops to its first screen.
        selectTab("Progress", in: app)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))

        // Native Back returns one level, and the tab root has no Back button.
        tap("Running PBs", in: app)
        XCTAssertTrue(control("Record a result", in: app).waitForExistence(timeout: 15))
        let bar = app.navigationBars.firstMatch
        let back = bar.buttons.element(boundBy: 0)
        XCTAssertTrue(back.waitForExistence(timeout: 10))
        back.tap()
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        XCTAssertTrue(app.navigationBars.buttons["Settings"].isHittable)
        XCTAssertTrue(app.navigationBars.buttons["Record"].isHittable)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    func testSwipeBackAndACancelledSwipeBack() {
        let app = freshApp()
        selectTab("Progress", in: app)
        XCTAssertTrue(reveal("Running PBs", in: app))
        tap("Running PBs", in: app)
        let detail = control("Record a result", in: app)
        XCTAssertTrue(detail.waitForExistence(timeout: 15))
        let before = diagnostics(app)

        // A short edge drag that is released early cancels: the detail stays, nothing is popped.
        edgeSwipe(in: app, to: 0.15, releaseSlowly: true)
        settle()
        XCTAssertTrue(detail.waitForExistence(timeout: 10))
        XCTAssertEqual(diagnostics(app)["onStacks"], before["onStacks"])

        // A full edge swipe goes back.
        edgeSwipe(in: app, to: 0.85)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        XCTAssertEqual(diagnostics(app)["onStacks"], (before["onStacks"] ?? 0) - 1)
    }

    func testReselectScrollsTheRootToTopAndSwitchingKeepsTheScrollPosition() {
        let app = freshApp()
        selectTab("Progress", in: app)
        let top = control("No runs yet", in: app)
        XCTAssertTrue(top.waitForExistence(timeout: 15))
        XCTAssertTrue(reveal("Running PBs", in: app))
        for _ in 0..<3 where isVisible(top, in: app) {
            app.swipeUp()
            settle()
        }
        XCTAssertFalse(isVisible(top, in: app), "Progress did not scroll away from its top")

        // Switching tabs keeps Progress where it was.
        selectTab("Calendar", in: app)
        selectTab("Progress", in: app)
        settle()
        XCTAssertFalse(isVisible(top, in: app), "Switching tabs lost the Progress scroll position")

        // Reselecting the tab at its root scrolls back to the top.
        selectTab("Progress", in: app)
        var returned = false
        for _ in 0..<10 where !returned {
            settle()
            returned = isVisible(top, in: app)
        }
        XCTAssertTrue(returned, "Reselecting Progress did not scroll it back to the top")
    }

    func testSettingsSheetKeepsItsOwnStackAndCloses() {
        let app = freshApp()
        selectTab("Progress", in: app)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        tapBarButton("Settings", in: app)
        let settingsBar = app.navigationBars["Settings"]
        XCTAssertTrue(settingsBar.waitForExistence(timeout: 15))
        XCTAssertTrue(settingsBar.buttons["Done"].isHittable)
        // The tab bar is not offered under the sheet's own stack.
        // Body measurements lives in the Health and connected data group, as on Android.
        tap("Health and connected data", in: app)
        tap("Body measurements and protein", in: app)
        let bodyBar = app.navigationBars["Body measurements"]
        XCTAssertTrue(bodyBar.waitForExistence(timeout: 15))

        // Back from a Settings subpage returns to Settings, not to the tab (N23-01).
        bodyBar.buttons.element(boundBy: 0).tap()
        XCTAssertTrue(settingsBar.waitForExistence(timeout: 15))
        XCTAssertTrue(control("Health and connected data", in: app).waitForExistence(timeout: 15))

        // A downward drag inside Settings scrolls; it never dismisses the sheet.
        app.swipeDown()
        settle()
        XCTAssertTrue(settingsBar.exists)

        settingsBar.buttons["Done"].tap()
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        XCTAssertTrue(app.tabBars.buttons["Progress"].isSelected)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    func testRecordingMinimisesAndReturnsToTheSameRunLight() {
        minimiseAndReturn(appearance: "light")
    }

    func testRecordingMinimisesAndReturnsToTheSameRunDark() {
        minimiseAndReturn(appearance: "dark")
    }

    func testScreenshotTourLight() {
        screenshotTour(appearance: "light")
    }

    func testScreenshotTourDark() {
        screenshotTour(appearance: "dark")
    }

    /// Memory and lifecycle checkpoints. Live hosts must come back down after screens are popped
    /// or dismissed (released controllers), and the session is opened exactly once throughout.
    /// Footprints are logged for the report; they are evidence, not a leak proof.
    func testLifecycleCheckpoints() {
        let app = freshApp()
        var log: [String] = []
        func checkpoint(_ name: String) -> [String: Int] {
            let values = diagnostics(app)
            log.append("\(name): \(diagnosticsText(app))")
            print("RDD-LIFECYCLE \(name): \(diagnosticsText(app))")
            XCTAssertEqual(values["sessions"], 1, "\(name): the session was reopened")
            return values
        }
        _ = checkpoint("created")
        for tab in Self.tabs.dropFirst() + ["Home"] {
            selectTab(tab, in: app)
            settle()
        }
        let visited = checkpoint("all-tabs-visited")
        for round in 0..<20 {
            selectTab(Self.tabs[round % Self.tabs.count], in: app)
        }
        settle()
        let switched = checkpoint("after-20-tab-switches")
        // Tab switches create nothing once every root exists.
        XCTAssertEqual(switched["hosts"], visited["hosts"])

        selectTab("Progress", in: app)
        XCTAssertTrue(reveal("Running PBs", in: app))
        for _ in 0..<10 {
            tap("Running PBs", in: app)
            XCTAssertTrue(control("Record a result", in: app).waitForExistence(timeout: 15))
            app.navigationBars.firstMatch.buttons.element(boundBy: 0).tap()
            XCTAssertTrue(control("Running PBs", in: app).waitForExistence(timeout: 15))
        }
        let popped = waitForHosts(atMost: (visited["hosts"] ?? 0) + 1, in: app)
        log.append("after-10-push-pop: \(diagnosticsText(app))")
        print("RDD-LIFECYCLE after-10-push-pop: \(diagnosticsText(app))")
        XCTAssertTrue(popped, "Popped screens were not released: \(diagnosticsText(app))")

        for _ in 0..<5 {
            tapBarButton("Settings", in: app)
            let done = app.navigationBars["Settings"].buttons["Done"]
            XCTAssertTrue(done.waitForExistence(timeout: 15))
            done.tap()
            XCTAssertTrue(app.tabBars.buttons["Progress"].waitForExistence(timeout: 15))
        }
        let dismissed = waitForHosts(atMost: (visited["hosts"] ?? 0) + 1, in: app)
        log.append("after-5-settings: \(diagnosticsText(app))")
        print("RDD-LIFECYCLE after-5-settings: \(diagnosticsText(app))")
        XCTAssertTrue(dismissed, "Dismissed Settings screens were not released: \(diagnosticsText(app))")

        for _ in 0..<3 {
            tapBarButton("Record", in: app)
            tapBarButton("Close", in: app)
            XCTAssertTrue(app.tabBars.buttons["Progress"].waitForExistence(timeout: 15))
        }
        let closed = waitForHosts(atMost: (visited["hosts"] ?? 0) + 1, in: app)
        log.append("after-3-recording-close: \(diagnosticsText(app))")
        print("RDD-LIFECYCLE after-3-recording-close: \(diagnosticsText(app))")
        XCTAssertTrue(closed, "Closed recording screens were not released: \(diagnosticsText(app))")
        _ = checkpoint("end")

        let attachment = XCTAttachment(string: log.joined(separator: "\n"))
        attachment.name = "ios-shell-lifecycle"
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    // MARK: - Flows

    private func minimiseAndReturn(appearance: String) {
        let app = freshApp(resettingLocation: true, appearance: appearance)
        tap("Record my runs", in: app)
        tap("Allow location access", in: app)
        let allow = XCUIApplication(bundleIdentifier: "com.apple.springboard")
            .buttons["Allow While Using App"]
        XCTAssertTrue(allow.waitForExistence(timeout: 60))
        allow.tap()
        tap("Start recording", in: app)
        let pause = control("Pause", in: app)
        XCTAssertTrue(pause.waitForExistence(timeout: 20))
        // Full screen: no tab bar while recording.
        XCTAssertFalse(app.tabBars.firstMatch.isHittable)
        attachScreenshot("ios-shell-recording-\(appearance)", app)

        tapBarButton("Minimise recording", in: app)
        let banner = app.buttons["Return to recording"]
        XCTAssertTrue(banner.waitForExistence(timeout: 15))
        XCTAssertTrue(banner.isHittable)
        XCTAssertEqual(diagnostics(app)["minimised"], 1)
        // The rest of the app is usable while the run keeps recording.
        selectTab("Plan", in: app)
        XCTAssertTrue(banner.isHittable)
        attachScreenshot("ios-shell-recording-minimised-\(appearance)", app)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)

        banner.tap()
        // The same run, still recording: no new start screen.
        XCTAssertTrue(pause.waitForExistence(timeout: 15))
        XCTAssertFalse(control("Start recording", in: app).exists)
        tap("Pause", in: app)
        XCTAssertTrue(control("Resume", in: app).waitForExistence(timeout: 15))
        tap("Resume", in: app)
        XCTAssertTrue(pause.waitForExistence(timeout: 15))
    }

    private func screenshotTour(appearance: String) {
        let app = freshApp(appearance: appearance)
        // Leave the first-run choice through recording, then close the idle recorder.
        tap("Record my runs", in: app)
        XCTAssertTrue(control("Create custom workout", in: app).waitForExistence(timeout: 15))
        tapBarButton("Close", in: app)
        XCTAssertTrue(app.tabBars.buttons["Home"].waitForExistence(timeout: 15))
        XCTAssertTrue(app.navigationBars.buttons["Settings"].waitForExistence(timeout: 15))
        settle()
        for tab in Self.tabs {
            selectTab(tab, in: app)
            settle()
            attachScreenshot("ios-shell-\(tab.lowercased())-\(appearance)", app)
        }
        selectTab("Progress", in: app)
        XCTAssertTrue(reveal("Running PBs", in: app))
        tap("Running PBs", in: app)
        XCTAssertTrue(control("Record a result", in: app).waitForExistence(timeout: 15))
        settle()
        attachScreenshot("ios-shell-pushed-detail-\(appearance)", app)
        selectTab("Progress", in: app)

        tapBarButton("Settings", in: app)
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 15))
        settle()
        attachScreenshot("ios-shell-settings-\(appearance)", app)
        // Body measurements lives in the Health and connected data group, as on Android.
        tap("Health and connected data", in: app)
        tap("Body measurements and protein", in: app)
        XCTAssertTrue(app.navigationBars["Body measurements"].waitForExistence(timeout: 15))
        settle()
        attachScreenshot("ios-shell-settings-subpage-\(appearance)", app)
        app.navigationBars["Body measurements"].buttons.element(boundBy: 0).tap()
        app.navigationBars["Settings"].buttons["Done"].tap()

        tapBarButton("Record", in: app)
        XCTAssertTrue(control("Create custom workout", in: app).waitForExistence(timeout: 15))
        settle()
        attachScreenshot("ios-shell-recording-idle-\(appearance)", app)
        tapBarButton("Close", in: app)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    // MARK: - Helpers

    private func freshApp(resettingLocation: Bool = false, appearance: String = "light") -> XCUIApplication {
        let app = XCUIApplication()
        app.launchEnvironment["RDD_UI_TEST_DATABASE"] = "uitest-\(UUID().uuidString).sqlite"
        app.launchEnvironment["RDD_UI_TEST_APPEARANCE"] = appearance
        if resettingLocation { app.resetAuthorizationStatus(for: .location) }
        app.launch()
        XCTAssertTrue(
            control("Make today yours", in: app).waitForExistence(timeout: 30),
            "The fresh app did not reach the first-run choice."
        )
        return app
    }

    /// The shell's UI-test diagnostics label, for example
    /// `rdd sessions=1 closed=0 hosts=5 onStacks=5 compositions=5 footprintMB=212 minimised=false`.
    private func diagnosticsText(_ app: XCUIApplication) -> String {
        let label = app.descendants(matching: .any)["rdd-shell-diagnostics"]
        guard label.waitForExistence(timeout: 10) else { return "unavailable" }
        // Refreshed every three seconds and after each navigation; released screens are counted
        // after a garbage collection the app requests every twelve seconds.
        Thread.sleep(forTimeInterval: 3.5)
        return label.label
    }

    private func diagnostics(_ app: XCUIApplication) -> [String: Int] {
        var values: [String: Int] = [:]
        for pair in diagnosticsText(app).split(separator: " ") {
            let parts = pair.split(separator: "=", maxSplits: 1)
            guard parts.count == 2 else { continue }
            let value = String(parts[1])
            values[String(parts[0])] = Int(value) ?? (value == "true" ? 1 : value == "false" ? 0 : nil)
        }
        return values
    }

    private func waitForHosts(atMost limit: Int, in app: XCUIApplication) -> Bool {
        for _ in 0..<12 {
            if let hosts = diagnostics(app)["hosts"], hosts <= limit { return true }
        }
        return false
    }

    private func edgeSwipe(in app: XCUIApplication, to end: CGFloat, releaseSlowly: Bool = false) {
        let start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.005, dy: 0.5))
        let finish = app.coordinate(withNormalizedOffset: CGVector(dx: end, dy: 0.5))
        if releaseSlowly {
            // A release at the default drag speed is a flick, which UIKit completes however short
            // the drag. A user who changes their mind slows down and holds before letting go.
            start.press(forDuration: 0.05, thenDragTo: finish, withVelocity: 80, thenHoldForDuration: 0.6)
        } else {
            start.press(forDuration: 0.05, thenDragTo: finish)
        }
    }

    private func selectTab(
        _ label: String,
        in app: XCUIApplication,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let button = app.tabBars.buttons[label]
        XCTAssertTrue(button.waitForExistence(timeout: 15), "No \(label) tab", file: file, line: line)
        button.tap()
    }

    private func tapBarButton(
        _ label: String,
        in app: XCUIApplication,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let button = app.navigationBars.buttons[label].firstMatch
        XCTAssertTrue(button.waitForExistence(timeout: 15), "No \(label) bar button", file: file, line: line)
        button.tap()
    }

    /// Review evidence for the native shell; synthetic simulator data only.
    private func attachScreenshot(_ name: String, _ app: XCUIApplication) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    private func reveal(_ label: String, in app: XCUIApplication) -> Bool {
        let element = control(label, in: app)
        if element.waitForExistence(timeout: 15) { return true }
        for _ in 0..<4 {
            app.swipeUp()
            settle()
            if element.waitForExistence(timeout: 3) { return true }
        }
        return false
    }

    /// On screen between the bars. Compose keeps off-screen rows of a plain scrolling column in the
    /// accessibility tree, so `exists` alone does not show whether a row was scrolled away.
    private func isVisible(_ element: XCUIElement, in app: XCUIApplication) -> Bool {
        guard element.exists else { return false }
        let frame = element.frame
        let top = app.navigationBars.firstMatch.frame.maxY
        let bottom = app.tabBars.firstMatch.exists ? app.tabBars.firstMatch.frame.minY : app.frame.maxY
        return !frame.isEmpty && frame.midY > top && frame.midY < bottom
    }

    private func settle() {
        Thread.sleep(forTimeInterval: 1.0)
    }

    private func control(_ label: String, in app: XCUIApplication) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
    }

    private func tap(
        _ label: String,
        in app: XCUIApplication,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let element = control(label, in: app)
        for attempt in 0..<8 {
            if element.waitForExistence(timeout: attempt == 0 ? 10 : 2), element.isHittable {
                element.tap()
                return
            }
            app.swipeUp()
            settle()
        }
        // Evidence for the job log: what the screen offered instead.
        print("RDD-UNREACHED \(label)\n\(app.debugDescription.prefix(20000))")
        XCTFail("Could not reach \(label)", file: file, line: line)
    }
}
