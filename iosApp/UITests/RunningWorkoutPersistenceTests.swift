import CoreLocation
import XCTest

final class RunningWorkoutPersistenceTests: XCTestCase {
    override func setUpWithError() throws {
        continueAfterFailure = false
        dismissLeftoverLocationPrompt()
    }

    /// A system location prompt that appears late on a loaded simulator can outlive the test that
    /// asked for it and cover the next test's taps. Answer any such leftover prompt first.
    private func dismissLeftoverLocationPrompt() {
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        for answer in ["Allow While Using App", "Don't Allow"] {
            let button = springboard.buttons[answer]
            if button.waitForExistence(timeout: 1) {
                button.tap()
                return
            }
        }
    }

    /// Each test runs against its own empty database (named through the launch environment, see
    /// `RaceDayRoot`), so no test depends on data or an interrupted recording left by another, and
    /// tests can run alone or in any order. Tests that ask for location reset that permission
    /// first so the app's own permission action and the system prompt always appear.
    private func freshApp(resettingLocation: Bool = false) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchEnvironment["RDD_UI_TEST_DATABASE"] = "uitest-\(UUID().uuidString).sqlite"
        if resettingLocation { app.resetAuthorizationStatus(for: .location) }
        app.launch()
        // A fresh database opens on the first-run choice once startup has finished loading;
        // wait for it so the first tap does not land while the app is still starting.
        XCTAssertTrue(
            control("Make today yours", in: app).waitForExistence(timeout: 30),
            "The fresh app did not reach the first-run choice."
        )
        return app
    }

    func testAppleHealthRequiresAnExplicitReadChoice() {
        let app = freshApp()
        // A fresh install opens on the first-run choice, which has no Settings action; any tab
        // leaves it, after which Settings is in the top bar.
        selectTab("Progress", in: app)
        XCTAssertTrue(
            control("No runs yet", in: app).waitForExistence(timeout: 15),
            "Tapping Progress did not open Progress: \(app.debugDescription)"
        )
        tapBarButton("Settings", in: app)
        // Settings groups its controls; Apple Health lives under Health and connected data.
        tap("Health and connected data", in: app)
        tap("Weight", in: app)

        let request = control("Request access and import", in: app)
        XCTAssertTrue(request.waitForExistence(timeout: 15))
        XCTAssertTrue(request.isEnabled)

        app.swipeDown()
        tap("Weight", in: app)
        XCTAssertTrue(request.exists)
        XCTAssertFalse(request.isEnabled)
    }

    func testGymNowExposesSharedRestAndWarmupControls() {
        let app = freshApp()
        selectTab("Strength", in: app)
        // The Strength tab opens the shared dashboard; Gym Now is its primary action at the top.
        // iOS exposes only on-screen Compose elements, so wait for the first visible control.
        XCTAssertTrue(control("Gym now", in: app).waitForExistence(timeout: 15))
        attachScreenshot("ios-strength-dashboard", app)
        app.swipeUp()
        settle()
        attachScreenshot("ios-strength-dashboard-scrolled", app)
        app.swipeDown()
        app.swipeDown()
        settle()
        tap("Gym now", in: app)
        tap("Start open workout", in: app)
        tap("Add exercise", in: app)

        tap("Bench Press", in: app)

        tap("Timer settings ▾", in: app)
        XCTAssertTrue(reveal("Default rest when the workout sets none", in: app))
        // UX26-001 restored preparation, so the heading may also name the suggestion count
        // ("Optional warm-up · 3 suggested ▾").
        tap("Optional warm-up", in: app, prefix: true)
        XCTAssertTrue(reveal("Enter my own warm-up", in: app))

        tap("Discard unfinished workout", in: app)
        tap("Discard workout", in: app)
        XCTAssertTrue(control("Workout discarded", in: app).waitForExistence(timeout: 15))
    }

    func testHistoricalStrengthWorkoutFeedsRecordsAndCanBeEditedAndDeleted() {
        let app = freshApp()
        selectTab("Strength", in: app)
        tap("Log a past workout", in: app)
        // The form has the same title as the button, so wait for something only the form shows.
        XCTAssertTrue(control("Change exercise", in: app).waitForExistence(timeout: 15))
        tap("Change exercise", in: app)
        tap("Search exercises by name or alias", in: app)
        XCTAssertTrue(app.keyboards.firstMatch.waitForExistence(timeout: 10))
        app.typeText("Bench Press")
        // Wait for the results to reflect the typed query. The search field also reads
        // "Bench Press" after entry, so select the button, which goes on to say muscle and equipment.
        let benchPressResult = app.buttons.matching(
            NSPredicate(format: "label BEGINSWITH %@", "Bench Press\n")).firstMatch
        XCTAssertTrue(
            benchPressResult.waitForExistence(timeout: 15),
            "Bench Press did not appear in the exercise results: \(app.debugDescription)"
        )
        benchPressResult.tap()

        func enterNumber(_ value: String, inField label: String) {
            tap(label, in: app)
            let keyboard = app.keyboards.firstMatch
            XCTAssertTrue(keyboard.waitForExistence(timeout: 10))
            // Load opens a decimal pad, while repetitions use the standard iOS keyboard.
            let firstDigit = keyboard.keys[String(value.prefix(1))]
            if !firstDigit.exists {
                let numbers = keyboard.keys["more"]
                XCTAssertTrue(numbers.waitForExistence(timeout: 5))
                numbers.tap()
            }
            XCTAssertTrue(firstDigit.waitForExistence(timeout: 5))
            for digit in value { keyboard.keys[String(digit)].tap() }
            tapBarButton("Hide keyboard", in: app)
        }

        func addBenchSet(_ load: String) {
            enterNumber(load, inField: "Weight (kg)")
            enterNumber("5", inField: "Reps")
            tap("Add set", in: app)
            XCTAssertTrue(
                control("Set 1 options", in: app).waitForExistence(timeout: 10),
                "The added set should appear in the table: \(app.debugDescription)"
            )
        }

        addBenchSet("40")
        attachScreenshot("ios-024-historical-log", app)
        tap("Save exercise", in: app)
        tap("Finish workout", in: app)

        // A newly exposed Compose label can be reported as hittable while it is still
        // under the native tab bar. Scroll the row into the clear part of the viewport.
        let recordsLink = control("PBs & progression", in: app)
        for _ in 0..<8 {
            if recordsLink.waitForExistence(timeout: 2), recordsLink.isHittable,
               recordsLink.frame.midY < app.frame.maxY - 96 { break }
            scrollOn(app)
            settle()
        }
        XCTAssertTrue(recordsLink.isHittable && recordsLink.frame.midY < app.frame.maxY - 96,
                      "Strength records link was not clear of the tab bar: \(app.debugDescription)")
        recordsLink.tap()
        XCTAssertTrue(reveal("Personal bests", in: app),
                      "Strength records did not open: \(app.debugDescription)")
        XCTAssertTrue(reveal("Bench Press", in: app))
        attachScreenshot("ios-024-strength-records", app)
        tap("View supporting workout", in: app)
        tap("Edit or delete workout", in: app)
        // The workout opens on its first exercise. Removing a set is in that set's own menu.
        tap("Set 1 options", in: app)
        tap("Remove set 1", in: app)
        addBenchSet("42")
        tap("Save exercise", in: app)
        tap("Finish workout", in: app)
        // 0.41: a finished workout shows its sets in the same table as the live one.
        XCTAssertTrue(reveal("Load (kg) 42 total", in: app))
        XCTAssertTrue(control("Reps 5", in: app).exists)
        tap("Edit or delete workout", in: app)
        tap("Delete workout", in: app)
        let alert = app.alerts["Delete this workout?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 15))
        attachScreenshot("ios-024-historical-delete", app)
        alert.buttons["Keep"].tap()
        tap("Delete workout", in: app)
        XCTAssertTrue(alert.waitForExistence(timeout: 15))
        alert.buttons["Delete"].tap()
        XCTAssertTrue(
            control("Strength records", in: app).waitForExistence(timeout: 15),
            "Deleting a workout should return to the strength records: \(app.debugDescription)"
        )
        XCTAssertTrue(reveal("No recorded working-set records yet.", in: app))
        attachScreenshot("ios-024-historical-deleted", app)
    }

    func testSharedNavigationOpensTrainingProgress() {
        let app = freshApp()
        selectTab("Progress", in: app)

        // A fresh install has no runs: Progress says what will appear instead of an empty chart.
        // The populated chart is checked after a real recording in the favourite-workout test.
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        attachScreenshot("ios-progress-empty", app)
        XCTAssertTrue(reveal("Running PBs", in: app))
        tap("Running PBs", in: app)
        XCTAssertTrue(control("Record a result", in: app).waitForExistence(timeout: 15))

        selectTab("Progress", in: app)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        // The tab root keeps the native Record and Settings bar buttons.
        XCTAssertTrue(app.navigationBars.buttons["Record"].isHittable)
        XCTAssertTrue(app.navigationBars.buttons["Settings"].isHittable)
    }

    func testFavouriteSurvivesRelaunchWithoutLocationPermission() {
        let app = freshApp(resettingLocation: true)
        tap("Record my runs", in: app)
        tap("Create custom workout", in: app)
        XCTAssertFalse(control("Start custom workout", in: app).exists)
        tap("Add new group", in: app)
        tap("Save step", in: app)
        tap("Save favourite workout", in: app)

        XCTAssertTrue(control("Create custom workout", in: app).waitForExistence(timeout: 15))
        app.terminate()
        app.launch()

        tapBarButton("Record", in: app)
        tap("Favourite workouts", in: app)
        tap("Edit My workout", in: app)
        XCTAssertTrue(control("Edit step 1 · run", in: app).waitForExistence(timeout: 15))
        XCTAssertFalse(control("Start custom workout", in: app).exists)

        tap("Close editor", in: app)
        app.swipeDown()
        app.swipeDown()
        tap("Allow location access", in: app)
        let permission = XCUIApplication(bundleIdentifier: "com.apple.springboard")
            .buttons["Allow While Using App"]
        // The system prompt can take well over 20 seconds to appear on a loaded CI simulator.
        XCTAssertTrue(permission.waitForExistence(timeout: 60))
        permission.tap()
        tap("Start My workout · 1 steps", in: app)
        tap("Pause", in: app)
        tap("Resume", in: app)
        XCTAssertTrue(control("Pause", in: app).waitForExistence(timeout: 15))

        // Do not fabricate a route just to make an interrupted run saveable.
        app.terminate()
        app.launch()
        tapBarButton("Record", in: app)
        XCTAssertTrue(control("Interrupted recording", in: app).waitForExistence(timeout: 20))
        tap("Discard interrupted recording", in: app)
        tap("Discard", in: app)
        XCTAssertTrue(control("Create custom workout", in: app).waitForExistence(timeout: 15))

        verifySavedRoute(in: app)

        // The saved run now fills the chart-first Progress dashboard.
        selectTab("Progress", in: app)
        XCTAssertTrue(control("Distance this week", in: app).waitForExistence(timeout: 15))
        // Chart-first Progress: the selected week's runs follow the chart.
        XCTAssertTrue(reveal("Runs this week", in: app))
        attachScreenshot("ios-progress-dashboard", app)
        app.swipeUp()
        settle()
        attachScreenshot("ios-progress-dashboard-scrolled", app)
        XCTAssertTrue(app.navigationBars.buttons["Record"].isHittable)
    }

    func testLiveCoachAdvancesATimedRecoveryWithoutGPSDistance() {
        let app = freshApp(resettingLocation: true)
        tap("Record my runs", in: app)

        tap("Allow location access", in: app)
        let allow = XCUIApplication(bundleIdentifier: "com.apple.springboard")
            .buttons["Allow While Using App"]
        XCTAssertTrue(allow.waitForExistence(timeout: 60))
        allow.tap()
        tap("Create custom workout", in: app)
        tap("Add new group", in: app)
        tap("Save step", in: app)
        tap("Add step to group", in: app)
        tap("Recovery", in: app)
        // Compose opens the decimal keypad but does not expose native text-field focus to XCTest.
        tap("Time (seconds)", in: app)
        let keypad = app.keyboards.firstMatch
        let three = keypad.keys["3"]
        let zero = keypad.keys["0"]
        guard three.waitForExistence(timeout: 15), zero.exists else {
            XCTFail("The recovery time field did not open the numeric keypad.")
            return
        }
        three.tap()
        zero.tap()
        tap("Save step", in: app)
        tap("Add step to group", in: app)
        tap("Save step", in: app)
        tap("Start custom workout", in: app)
        XCTAssertTrue(control("Step 1 of 3", in: app).waitForExistence(timeout: 20))
        tap("Workout details / controls", in: app)
        tap("Complete open step", in: app)
        let recoveryStep = control("Step 2 of 3", in: app)
        // The step heading is at the top of the scrollable panel, above the expanded controls.
        for _ in 0..<4 where !recoveryStep.exists {
            app.swipeDown()
        }
        XCTAssertTrue(recoveryStep.waitForExistence(timeout: 15), app.debugDescription)
        // With no simulated movement, advancing to the third step requires the active-time target.
        XCTAssertTrue(control("Step 3 of 3", in: app).waitForExistence(timeout: 60), app.debugDescription)
        tap("Pause", in: app)
        XCTAssertTrue(control("Resume", in: app).waitForExistence(timeout: 15))
        app.terminate()
        app.launch()
        tapBarButton("Record", in: app)
        XCTAssertTrue(control("Interrupted recording", in: app).waitForExistence(timeout: 20))
        tap("Discard interrupted recording", in: app)
        tap("Discard", in: app)
        XCTAssertTrue(control("Create custom workout", in: app).waitForExistence(timeout: 15))
    }

    private func verifySavedRoute(in app: XCUIApplication) {
        tap("Start recording", in: app)
        XCTAssertTrue(control("Pause", in: app).waitForExistence(timeout: 20))
        app.swipeDown()
        app.swipeDown()

        addTeardownBlock { XCUIDevice.shared.location = nil }
        // A loaded CI simulator can drop or delay the first simulated fix, for example when it is
        // set before location updates have started. "GPS ready" is also transient: the shared
        // RunMetricsEngine shows "GPS signal weak" once no usable fix has arrived for 5 seconds,
        // and a fix stamped before recording started is rejected as stale, so a fix cannot be
        // primed before Start. Main job 137696416489 saw "GPS ready" after one fix, then
        // re-waited 4 seconds later with no new fix and timed out on "GPS signal weak". Keep
        // fresh fixes arriving well inside that window (at most 45 fixes, about 2 minutes) while
        // waiting, and give one more fresh fix right before the unchanged readiness assertion.
        //
        // Each waiting fix is a distinct position about 0.1 m north of the last: setting the
        // simulator to the position it already reports is not guaranteed to deliver a new update,
        // which leaves the run without fresh fixes until it reports "GPS temporarily lost"
        // (main job 137696416489 and PR run 46434004534). 45 such steps total about 5 m, far below the
        // 0.1 km the walk below must reach, so no distance is invented.
        let gpsReady = control("GPS ready", in: app)
        var fixes = 0
        repeat {
            setSimulatedLocation(latitude: 51.5000 + Double(fixes) * 0.000001)
            fixes += 1
        } while !gpsReady.waitForExistence(timeout: 2) && fixes < 45
        setSimulatedLocation(latitude: 51.5000 + Double(fixes) * 0.000001)
        XCTAssertTrue(gpsReady.waitForExistence(timeout: 20))
        let measuredDistance = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", "0.1 km")).firstMatch
        // The fixture walks about 11 metres every two seconds until the recorded distance shows
        // 0.1 km. A loaded CI simulator can deliver location updates late, so the walk continues
        // (up to 30 steps) instead of assuming exactly seven updates are enough.
        var index = 1
        while !measuredDistance.exists && index <= 30 {
            Thread.sleep(forTimeInterval: 2)
            setSimulatedLocation(latitude: 51.5000 + Double(index) * 0.0001)
            index += 1
        }
        XCTAssertTrue(measuredDistance.waitForExistence(timeout: 20))
        tap("Finish & save", in: app)
        tap("Save recorded run", in: app)
        // D-4: the shared run analysis card is on the iOS run detail (an unplanned run).
        XCTAssertTrue(reveal("Run Analysis", in: app))
        tap("Route", in: app)
        XCTAssertTrue(control("Your recorded route", in: app).waitForExistence(timeout: 20))
        attachScreenshot("ios-recorded-route-synthetic", app)
        // The header sits just above the tab bar on the 17 Pro. Capture the canvas too.
        scrollOn(app)
        settle()
        attachScreenshot("ios-recorded-route-canvas", app)
        tap("Export recorded route (GPX)", in: app)
        guard waitForFilesSave(in: app) != nil else { return }
        let cancel = control("Cancel", in: app)
        if cancel.exists && cancel.frame.width > 1 && cancel.isHittable {
            cancel.tap()
            // The picker can ignore the first tap as well (PR run 52792735656). Tap again only while
            // it is still open; the cancelled message below is still required.
            let cancelled = control("GPX export cancelled.", in: app)
            var retries = 0
            while !cancelled.waitForExistence(timeout: 20) && retries < 2 {
                guard cancel.exists && cancel.isHittable else { break }
                cancel.tap()
                retries += 1
            }
        } else {
            // Files can open directly in On My iPhone, with Save but no Cancel.
            let sheetHeader = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.09))
            let belowSheet = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.84))
            sheetHeader.press(forDuration: 0.05, thenDragTo: belowSheet)
            // A loaded CI simulator can ignore the drag and leave the picker open (PR run 51823608168).
            // Drag again only while it is still open; the cancelled message itself is still required.
            let cancelled = control("GPX export cancelled.", in: app)
            var retries = 0
            while !cancelled.waitForExistence(timeout: 20) && retries < 2 {
                guard control("Save", in: app).exists else { break }
                sheetHeader.press(forDuration: 0.05, thenDragTo: belowSheet)
                retries += 1
            }
        }
        XCTAssertTrue(control("GPX export cancelled.", in: app).waitForExistence(timeout: 20))

        tap("Export recorded route (GPX)", in: app)
        guard let save = waitForFilesSave(in: app) else { return }
        save.tap()
        // On a loaded CI runner the Files picker can still be settling when Save is tapped, so the
        // tap is ignored and the picker stays open. Tap Save again only while it is still present;
        // the saved confirmation itself is still required.
        let saved = control("GPX file saved.", in: app)
        var retries = 0
        while !saved.waitForExistence(timeout: 20) && retries < 2 {
            guard save.exists && save.frame.width > 1 && save.isHittable else { break }
            save.tap()
            retries += 1
        }
        XCTAssertTrue(saved.waitForExistence(timeout: 20))
    }

    private func waitForFilesSave(in app: XCUIApplication) -> XCUIElement? {
        // Wait for a real Files control after the provider has populated the picker.
        let action = control("Save", in: app)
        let ready = XCTNSPredicateExpectation(
            predicate: NSPredicate { _, _ in
                action.exists && action.frame.width > 1 && action.isHittable
            },
            object: nil
        )
        // The system Files picker can take well over a minute to populate on a loaded CI runner.
        guard XCTWaiter.wait(for: [ready], timeout: 120) == .completed else {
            XCTFail("The native Files picker did not expose an actionable Save control.")
            return nil
        }
        return action
    }

    private func setSimulatedLocation(latitude: CLLocationDegrees) {
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(
            coordinate: CLLocationCoordinate2D(latitude: latitude, longitude: -0.1246),
            altitude: 12,
            horizontalAccuracy: 3,
            verticalAccuracy: 5,
            timestamp: Date()
        ))
    }

    /// Review evidence for the shared dashboards; synthetic simulator data only.
    private func attachScreenshot(_ name: String, _ app: XCUIApplication) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    /// Scrolls towards later content and stops there. A flick leaves the page gliding, and Compose
    /// uses the next tap only to stop the glide: in run 50964812626 all seven lost taps were the
    /// first tap after a flick, and none of the 369 other taps was lost. An open keyboard covers the
    /// usual starting point, so the drag then starts above it, in the margin beside the fields.
    private func scrollOn(_ app: XCUIApplication) {
        var start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.68))
        var finish = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.26))
        let keyboard = app.keyboards.firstMatch
        if keyboard.exists, keyboard.frame.minY < app.frame.maxY {
            let top = Double(keyboard.frame.minY / app.frame.height)
            start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.97, dy: top - 0.04))
            finish = app.coordinate(withNormalizedOffset: CGVector(dx: 0.97, dy: 0.26))
        }
        start.press(forDuration: 0.05, thenDragTo: finish, withVelocity: 500, thenHoldForDuration: 0.2)
    }

    /// Expanded content can open below the visible area, and iOS exposes only on-screen Compose
    /// elements, so scroll gently until the control appears.
    private func reveal(_ label: String, in app: XCUIApplication) -> Bool {
        let element = control(label, in: app)
        if element.waitForExistence(timeout: 15) { return true }
        for _ in 0..<8 {
            scrollOn(app)
            settle()
            if element.waitForExistence(timeout: 3) { return true }
        }
        return false
    }

    /// A tap during a Compose scroll fling only stops the fling, so let a swipe finish first.
    private func settle() {
        Thread.sleep(forTimeInterval: 1.0)
    }

    /// The native tab bar (Part 6B): select a tab by its button, never by matching content text.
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

    /// A native navigation-bar button (Settings, Record, Done, Back, Minimise recording).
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

    private func control(
        _ label: String,
        in app: XCUIApplication,
        prefix: Bool = false
    ) -> XCUIElement {
        let predicate =
            prefix
            ? NSPredicate(format: "label BEGINSWITH %@", label)
            : NSPredicate(format: "label == %@", label)
        return app.descendants(matching: .any).matching(predicate).firstMatch
    }

    private func tap(
        _ label: String,
        in app: XCUIApplication,
        prefix: Bool = false,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let element = control(label, in: app, prefix: prefix)
        for attempt in 0..<14 {
            // On a loaded CI simulator the screen opened by the previous tap can take several
            // seconds to appear. Scrolling before it does swipes the old screen, or scrolls the
            // new screen's control out of view, so allow the first look to wait for the transition.
            if element.waitForExistence(timeout: attempt == 0 ? 10 : 2), element.isHittable {
                element.tap()
                return
            }
            scrollOn(app)
            settle()
        }
        // Evidence for the job log: what the screen offered instead.
        print("RDD-UNREACHED \(label)\n\(app.debugDescription.prefix(20000))")
        XCTFail("Could not reach \(label)", file: file, line: line)
    }
}
