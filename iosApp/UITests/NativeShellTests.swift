import XCTest

/// Part 6B: the native iOS shell. A UIKit tab bar with one navigation stack per tab, a Settings
/// page sheet and a full-screen recording that can be minimised, all coordinated from Kotlin.
/// These tests drive only the native controls (tab bar, navigation bars, the return banner) and
/// read the shell's UI-test diagnostics (sessions opened, live screen hosts, memory footprint).
/// Part 6C adds the native interactions: UIDatePicker sheets for date fields, UIAlertController
/// destructive confirmations and the keyboard's Done control.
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

        // Switching tabs keeps Progress where it was. Calendar must really open first: a lost tap
        // would turn the next one into a reselect, which scrolls to the top by design.
        selectTab("Calendar", in: app)
        let calendarOpen = expectation(
            for: NSPredicate(format: "isSelected == true"), evaluatedWith: app.tabBars.buttons["Calendar"])
        wait(for: [calendarOpen], timeout: 10)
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
        // The native bar is the only "Settings" title: the screen no longer repeats it (N23-23).
        XCTAssertTrue(control("Grouped by what you are changing. Open a section to edit it.", in: app)
            .waitForExistence(timeout: 15))
        let titles = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Settings"))
        for index in 0..<titles.count {
            let title = titles.element(boundBy: index)
            XCTAssertLessThanOrEqual(
                title.frame.minY, settingsBar.frame.maxY,
                "A second Settings heading is shown below the native bar: \(title.debugDescription)"
            )
        }
        // The tab bar is not offered under the sheet's own stack.
        // Body measurements lives in the Health and connected data group, as on Android.
        tap("Health and connected data", in: app)
        tap("Body measurements and protein", in: app)
        let bodyBar = app.navigationBars["Body measurements"]
        XCTAssertTrue(bodyBar.waitForExistence(timeout: 15))

        // Back from a Settings subpage returns to Settings, not to the tab (N23-01).
        bodyBar.buttons.element(boundBy: 0).tap()
        XCTAssertTrue(settingsBar.waitForExistence(timeout: 15))
        // It is where it was left: the group is open and the row that was pressed is in view.
        XCTAssertTrue(control("Body measurements and protein", in: app).waitForExistence(timeout: 15))

        // A downward drag inside Settings scrolls; it never dismisses the sheet.
        app.swipeDown()
        settle()
        XCTAssertTrue(settingsBar.exists)

        settingsBar.buttons["Done"].tap()
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        XCTAssertTrue(app.tabBars.buttons["Progress"].isSelected)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    /// 0.31: the training words open over Settings and close back to it.
    func testTrainingWordsOpenFromSettings() {
        let app = freshApp()
        // The first-run choice has no Settings action; any tab leaves it.
        selectTab("Progress", in: app)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        tapBarButton("Settings", in: app)
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 15))
        tap("Training words", in: app)
        XCTAssertTrue(control("Close", in: app).waitForExistence(timeout: 15))
        let entry = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", "Relaxed running at a pace")).firstMatch
        XCTAssertTrue(entry.waitForExistence(timeout: 15))
        attachScreenshot("training-words", app)
        control("Close", in: app).tap()
        XCTAssertTrue(waitForAbsence(entry))
        XCTAssertTrue(app.navigationBars["Settings"].exists)
    }

    /// 0.43: the Exercise Wiki from Settings, in light, dark and by a wish, with its article.
    func testExerciseWikiFromSettingsLight() { exerciseWiki(appearance: "light") }

    func testExerciseWikiFromSettingsDark() { exerciseWiki(appearance: "dark") }

    private func exerciseWiki(appearance: String) {
        let app = freshApp(appearance: appearance)
        selectTab("Progress", in: app)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        tapBarButton("Settings", in: app)
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 15))
        let entry = labelled("Exercise Wiki", in: app)
        XCTAssertTrue(entry.waitForExistence(timeout: 15))
        XCTAssertTrue(tapVisible(entry, in: app))
        XCTAssertTrue(control("What would you like to improve?", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-wiki-home-\(appearance)", app)
        tap("Improve my balance", in: app)
        XCTAssertTrue(labelled("Exercises mainly for this come first", in: app).waitForExistence(timeout: 15))
        settle()
        attachScreenshot("ios-wiki-capability-\(appearance)", app)
        let row = labelled("Bird Dog", in: app)
        XCTAssertTrue(row.waitForExistence(timeout: 15))
        XCTAssertTrue(tapVisible(row, in: app))
        XCTAssertTrue(control("What it is for", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-wiki-article-\(appearance)", app)
        for (heading, name) in [
            ("Muscles worked", "muscles"), ("Step by step", "technique"),
            ("Mistakes and how to put them right", "mistakes"), ("Easier and harder", "related"),
        ] {
            let part = control(heading, in: app)
            for _ in 0..<10 where !(isVisible(part, in: app) && part.frame.minY < app.frame.height * 0.45) {
                scrollOn(app)
                settle()
            }
            XCTAssertTrue(part.exists, "No \(heading)")
            attachScreenshot("ios-wiki-\(name)-\(appearance)", app)
        }
        // One article leads to another; Back returns to the first, and then to the same answers.
        let harder = labelled("Harder: ", in: app)
        XCTAssertTrue(harder.waitForExistence(timeout: 10))
        XCTAssertTrue(tapVisible(harder, in: app))
        settle()
        attachScreenshot("ios-wiki-linked-\(appearance)", app)
        app.navigationBars["Exercise"].buttons.element(boundBy: 0).tap()
        settle()
        XCTAssertTrue(control("Easier and harder", in: app).waitForExistence(timeout: 15))
        app.navigationBars["Exercise"].buttons.element(boundBy: 0).tap()
        XCTAssertTrue(labelled("Exercises mainly for this come first", in: app).waitForExistence(timeout: 15))
    }

    /// 0.44: a virtual journey from the choice of a course to its finish, over saved runs.
    func testAVirtualJourneyOverRealRunsLight() { virtualJourney(appearance: "light") }

    func testAVirtualJourneyOverRealRunsDark() { virtualJourney(appearance: "dark") }

    private func openJourneysFromProgress(in app: XCUIApplication) {
        selectTab("Progress", in: app)
        openRow(labelled("Cover a marathon course", in: app), in: app)
        XCTAssertTrue(app.navigationBars["Virtual journeys"].waitForExistence(timeout: 15))
    }

    /// Over Plan: Progress has the same row, and stays in the tree under the Settings sheet.
    private func openJourneysFromSettings(in app: XCUIApplication) {
        selectTab("Plan", in: app)
        settle()
        tapBarButton("Settings", in: app)
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 15))
        let entry = labelled("Cover a marathon course", in: app)
        if !entry.waitForExistence(timeout: 3) {
            openRow(labelled("Goals, training preferences", in: app), in: app)
        }
        openRow(entry, in: app)
        XCTAssertTrue(app.navigationBars["Virtual journeys"].waitForExistence(timeout: 15))
    }

    /// Scrolls down to a row, however far, and taps it. One step is shorter than the page.
    private func openRow(_ row: XCUIElement, in app: XCUIApplication, line: UInt = #line) {
        XCTAssertTrue(row.waitForExistence(timeout: 20), "No row", line: line)
        for _ in 0..<20 where !isVisible(row, in: app) {
            scrollOn(app)
            settle()
        }
        XCTAssertTrue(tapVisible(row, in: app, line: line), line: line)
    }

    private func virtualJourney(appearance: String) {
        let app = freshApp(appearance: appearance, runs: true)
        openJourneysFromProgress(in: app)
        let course = labelled("London Marathon", in: app)
        XCTAssertTrue(course.waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-journey-routes-\(appearance)", app)
        XCTAssertTrue(tapVisible(course, in: app))
        XCTAssertTrue(labelled("Map of the", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-journey-course-\(appearance)", app)
        tap("Start this journey", in: app)
        XCTAssertTrue(app.navigationBars["Journey"].waitForExistence(timeout: 20))
        XCTAssertTrue(labelled("New runs count by themselves", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-journey-active-\(appearance)", app)
        // Three of the five runs of 9 km, then the rest, which passes the finish.
        tap("Add earlier runs", in: app)
        for total in ["9.00 km of", "18.00 km of", "27.00 km of"] {
            addARun(in: app)
            XCTAssertTrue(labelled(total, in: app).waitForExistence(timeout: 20), "Not at \(total)")
        }
        settle()
        attachScreenshot("ios-journey-add-runs-\(appearance)", app)
        scrollToTop(app)
        attachScreenshot("ios-journey-partial-\(appearance)", app)
        addARun(in: app)
        XCTAssertTrue(labelled("36.00 km of", in: app).waitForExistence(timeout: 20))
        addARun(in: app)
        XCTAssertTrue(control("Course completed", in: app).waitForExistence(timeout: 20))
        scrollToTop(app)
        attachScreenshot("ios-journey-completed-\(appearance)", app)
        app.navigationBars["Journey"].buttons.element(boundBy: 0).tap()
        XCTAssertTrue(control("Completed", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-journey-history-\(appearance)", app)
    }

    private func addARun(in app: XCUIApplication) {
        let button = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label BEGINSWITH %@", "Add the run of")).firstMatch
        XCTAssertTrue(button.waitForExistence(timeout: 20), "No run to add")
        for _ in 0..<8 where !isVisible(button, in: app) {
            scrollOn(app)
            settle()
        }
        XCTAssertTrue(tapVisible(button, in: app))
        settle()
    }

    private func scrollToTop(_ app: XCUIApplication) {
        for _ in 0..<6 { app.swipeDown(velocity: .fast) }
        settle()
        settle()
    }

    /// OUT-02: the Dream Route card of one run on the iPhone.
    func testTheDreamRouteCardOfARun() {
        let app = freshApp(runs: true)
        selectTab("Progress", in: app)
        // A run of this week, or on a Monday the longest run: both are buttons to one run.
        let run = app.buttons.matching(NSPredicate(format: "label CONTAINS %@", "\n9.0 km")).firstMatch
        openRow(run, in: app)
        // The only card of a run without detail, so it is on the page itself and has no tab.
        let card = labelled("Dream Route ·", in: app)
        XCTAssertTrue(card.waitForExistence(timeout: 20), "No card: \(app.debugDescription.prefix(6000))")
        for _ in 0..<10 where !isVisible(card, in: app) {
            scrollOn(app)
            settle()
        }
        scrollOn(app)
        settle()
        attachScreenshot("ios-dream-route-card", app)
        scrollOn(app)
        settle()
        attachScreenshot("ios-dream-route-card-lower", app)
    }

    func testJourneysInLargeText() {
        let app = freshApp(runs: true, largeText: true)
        openJourneysFromSettings(in: app)
        settle()
        attachScreenshot("ios-journey-routes-large", app)
        openRow(labelled("London Marathon", in: app), in: app)
        XCTAssertTrue(labelled("Map of the", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-journey-course-large", app)
        tap("Start this journey", in: app)
        XCTAssertTrue(app.navigationBars["Journey"].waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-journey-active-large", app)
        // OUT-11: the Exercise Wiki in the same large text, while the app is open anyway.
        app.navigationBars["Journey"].buttons.element(boundBy: 0).tap()
        app.navigationBars["Virtual journeys"].buttons.element(boundBy: 0).tap()
        openRow(labelled("Exercise Wiki", in: app), in: app)
        XCTAssertTrue(control("What would you like to improve?", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-wiki-home-large", app)
    }

    /// OUT-08: an imported gym workout on the iPhone, from the history to its page.
    func testAnImportedWorkoutIsListedAndOpens() {
        let app = freshApp(importing: true)
        selectTab("Strength", in: app)
        tap("Workout history", in: app)
        let row = labelled("Circuit training", in: app)
        XCTAssertTrue(row.waitForExistence(timeout: 30), "Not listed: \(app.debugDescription.prefix(6000))")
        settle()
        attachScreenshot("ios-imported-history", app)
        XCTAssertTrue(tapVisible(row, in: app))
        XCTAssertTrue(control("Total calories", in: app).waitForExistence(timeout: 20))
        settle()
        attachScreenshot("ios-imported-workout", app)
        scrollOn(app)
        settle()
        attachScreenshot("ios-imported-workout-lower", app)
    }

    private func labelled(_ part: String, in app: XCUIApplication) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", part)).firstMatch
    }

    func testRecordingMinimisesAndReturnsToTheSameRunLight() {
        minimiseAndReturn(appearance: "light")
    }

    func testRecordingMinimisesAndReturnsToTheSameRunDark() {
        minimiseAndReturn(appearance: "dark")
    }

    /// 6D: a reminder tap delivered while the app is still launching (simulated activation through
    /// the same router the notification delegate uses, not operating-system delivery) for a
    /// workout that is not in the plan opens Home with a short explanation and nothing else.
    func testColdStartReminderForAMissingWorkoutOpensHomeWithANotice() {
        let app = freshApp(reminder: "workout-that-is-gone")
        let alert = app.alerts["Workout unavailable"]
        XCTAssertTrue(alert.waitForExistence(timeout: 30), "No unavailable notice")
        attachScreenshot("ios-reminder-unavailable-light", app)
        alert.buttons["OK"].tap()
        XCTAssertTrue(waitForAbsence(alert))
        XCTAssertTrue(app.tabBars.buttons["Home"].isSelected)
        XCTAssertFalse(app.navigationBars["Planned workout"].exists)
        let values = diagnostics(app)
        XCTAssertEqual(values["sessions"], 1)
        XCTAssertEqual(values["notices"], 1, "The notice was shown more than once")
    }

    /// 6D: a tap for a workout in the current plan opens that workout on Home, above what Home
    /// showed, once; it starts nothing.
    func testReminderOpensThePlannedWorkoutOnHome() {
        let app = freshApp(reminder: "@first")
        openRaceGoal(in: app)
        // Approach, week and review keep their suggestions.
        for _ in 0..<3 { tap("Continue", in: app) }
        tap("Create my programme", in: app)
        let workout = app.navigationBars["Planned workout"]
        XCTAssertTrue(workout.waitForExistence(timeout: 30), "The reminder did not open the workout")
        XCTAssertTrue(app.tabBars.buttons["Home"].isSelected)
        settle()
        attachScreenshot("ios-reminder-workout-light", app)
        XCTAssertFalse(control("Pause", in: app).exists, "A reminder tap started a recording")
        // N23-28: the page has the native Back, so no in-page "Back to calendar" control.
        XCTAssertFalse(control("Back to calendar", in: app).exists, "The workout page offered Back to calendar")
        // Back returns to Home; the tap is consumed and does not reopen the workout.
        workout.buttons.element(boundBy: 0).tap()
        XCTAssertTrue(waitForAbsence(workout))
        selectTab("Plan", in: app)
        selectTab("Home", in: app)
        XCTAssertFalse(app.navigationBars["Planned workout"].exists)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    func testCalendarReselectScrollsTheWeekToTop() {
        let app = freshApp()
        selectTab("Calendar", in: app)
        tap("Week", in: app)
        let top = control("Week at a glance", in: app)
        XCTAssertTrue(top.waitForExistence(timeout: 15))
        for _ in 0..<4 where isVisible(top, in: app) {
            app.swipeUp()
            settle()
        }
        XCTAssertFalse(isVisible(top, in: app), "The Calendar week did not scroll away from its top")
        selectTab("Calendar", in: app)
        var returned = false
        for _ in 0..<10 where !returned {
            settle()
            returned = isVisible(top, in: app)
        }
        XCTAssertTrue(returned, "Reselecting Calendar did not scroll the week back to the top")
    }

    // MARK: - Part 6C: native interactions

    /// The race date (optional) opens a native date picker sheet. Cancel keeps the value; Done
    /// sets exactly the chosen calendar day.
    func testRaceDateUsesTheNativePickerAndCancelKeepsTheValue() {
        let app = freshApp()
        openRaceGoal(in: app)
        tap("I have a specific race in mind", in: app)
        let unset = control("Race date, Not set", in: app)
        XCTAssertTrue(reveal("Race date, Not set", in: app))
        unset.tap()
        let picker = app.datePickers.firstMatch
        XCTAssertTrue(picker.waitForExistence(timeout: 15), "No native date picker")
        let sheet = app.navigationBars["Race date"]
        XCTAssertTrue(sheet.buttons["Cancel"].isHittable)
        XCTAssertTrue(sheet.buttons["Done"].isHittable)
        // Changing the day and then cancelling leaves the field unchanged.
        chooseDay(15, monthsAhead: 1, in: picker)
        sheet.buttons["Cancel"].tap()
        XCTAssertTrue(waitForAbsence(picker), "Cancel did not close the date picker")
        XCTAssertTrue(unset.waitForExistence(timeout: 10), "Cancel changed the race date")

        unset.tap()
        XCTAssertTrue(picker.waitForExistence(timeout: 15))
        let chosen = chooseDay(15, monthsAhead: 1, in: picker)
        sheet.buttons["Done"].tap()
        XCTAssertTrue(waitForAbsence(picker))
        XCTAssertTrue(
            control("Race date, \(chosen)", in: app).waitForExistence(timeout: 10),
            "Done did not set the chosen day \(chosen)"
        )
        let values = diagnostics(app)
        XCTAssertEqual(values["datePickers"], 2, "Each tap presents exactly one picker")
        XCTAssertEqual(values["sessions"], 1)
    }

    /// The result date on a pushed screen defaults to today; cancelling keeps it and Done
    /// changes it to exactly the chosen day.
    func testResultDateUsesTheNativePickerOnAPushedScreen() {
        let app = freshApp()
        selectTab("Progress", in: app)
        XCTAssertTrue(reveal("Running PBs", in: app))
        tap("Running PBs", in: app)
        tap("Record a result", in: app)
        let today = Self.dayLabel(Calendar.current.dateComponents([.year, .month, .day], from: Date()))
        let field = control("Result date, \(today)", in: app)
        XCTAssertTrue(reveal("Result date, \(today)", in: app), "The result date does not default to today")
        field.tap()
        let picker = app.datePickers.firstMatch
        XCTAssertTrue(picker.waitForExistence(timeout: 15))
        let sheet = app.navigationBars["Result date"]
        chooseDay(Calendar.current.component(.day, from: Date()) == 1 ? 2 : 1, monthsAhead: 0, in: picker)
        sheet.buttons["Cancel"].tap()
        XCTAssertTrue(waitForAbsence(picker))
        XCTAssertTrue(field.waitForExistence(timeout: 10), "Cancel changed the result date")

        field.tap()
        XCTAssertTrue(picker.waitForExistence(timeout: 15))
        let chosen = chooseDay(Calendar.current.component(.day, from: Date()) == 1 ? 2 : 1, monthsAhead: 0, in: picker)
        sheet.buttons["Done"].tap()
        XCTAssertTrue(waitForAbsence(picker))
        XCTAssertTrue(control("Result date, \(chosen)", in: app).waitForExistence(timeout: 10))
        // Back still leaves the pushed screen normally after the sheet.
        app.navigationBars.firstMatch.buttons.element(boundBy: 0).tap()
        XCTAssertTrue(control("Running PBs", in: app).waitForExistence(timeout: 15))
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    /// The number pad has no Return key: the Done control hides it, keeps the typed value and
    /// never saves on its own. A destructive "New workout" is confirmed by a native alert whose
    /// Cancel keeps the draft; confirming clears it, once.
    func testKeyboardDoneAndNativeConfirmationInTheWorkoutBuilder() {
        let app = freshApp()
        openWorkoutBuilderExercise(in: app)
        tap("Minimum repetitions", in: app)
        let keypad = app.keyboards.firstMatch
        XCTAssertTrue(keypad.waitForExistence(timeout: 15), "The repetitions field did not open the number pad")
        keypad.keys["8"].tap()
        let hide = control("Hide keyboard", in: app)
        XCTAssertTrue(hide.waitForExistence(timeout: 10) && hide.isHittable, "No keyboard Done control")
        hide.tap()
        XCTAssertTrue(waitForAbsence(keypad), "Done did not hide the keyboard")
        // The value is kept and nothing was submitted: the editor is still open.
        XCTAssertTrue(hasValue("8", in: app), "The typed repetitions were lost")
        enterMaximumRepetitions("10", in: app)
        let saveExercise = app.buttons["Save exercise"].firstMatch
        guard tapVisible(saveExercise, in: app) else { return }
        XCTAssertTrue(waitForAbsence(saveExercise), "The exercise editor stayed open")
        let preview = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label BEGINSWITH %@", "Bench Press ·")).firstMatch
        XCTAssertTrue(preview.waitForExistence(timeout: 15), "The exercise was not added")

        tap("New workout", in: app)
        let alert = app.alerts["Start a new workout draft?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "No native confirmation")
        XCTAssertTrue(alert.buttons["Keep editing"].exists)
        alert.buttons["Keep editing"].tap()
        XCTAssertTrue(waitForAbsence(alert))
        XCTAssertTrue(preview.waitForExistence(timeout: 10), "Cancel changed the draft")
        XCTAssertEqual(diagnostics(app)["alerts"], 1)

        tap("New workout", in: app)
        XCTAssertTrue(alert.waitForExistence(timeout: 10))
        alert.buttons["New draft"].tap()
        XCTAssertTrue(waitForAbsence(alert))
        XCTAssertTrue(control("Add at least one exercise to preview and save.", in: app).waitForExistence(timeout: 15))
        XCTAssertFalse(alert.exists, "The confirmation was presented again")
        let values = diagnostics(app)
        XCTAssertEqual(values["alerts"], 2, "Each tap presents exactly one confirmation")
        XCTAssertEqual(values["sessions"], 1)
    }

    /// The running step editor: Done hides the decimal keypad, keeps the time and leaves Save
    /// step reachable. The Done control is a native bar item that exists only while editing.
    func testKeyboardDoneKeepsTheStepAndSaveStepReachable() {
        let app = freshApp()
        tap("Record my runs", in: app)
        tap("Create custom workout", in: app)
        tap("Add new group", in: app)
        tap("Save step", in: app)
        tap("Add step to group", in: app)
        tap("Recovery", in: app)
        tap("Time (seconds)", in: app)
        let keypad = app.keyboards.firstMatch
        XCTAssertTrue(keypad.waitForExistence(timeout: 15))
        keypad.keys["4"].tap()
        keypad.keys["5"].tap()
        let done = app.navigationBars.buttons["Hide keyboard"]
        XCTAssertTrue(done.waitForExistence(timeout: 10), "No native Done bar item while editing")
        done.tap()
        XCTAssertTrue(waitForAbsence(keypad), "Done did not hide the keyboard")
        XCTAssertTrue(waitForAbsence(done), "The Done bar item outlived the editing")
        XCTAssertTrue(hasValue("45", in: app), "The typed time was lost")
        XCTAssertTrue(control("Save step", in: app).exists, "Done saved or closed the step")
        tap("Save step", in: app)
        XCTAssertTrue(control("Add step to group", in: app).waitForExistence(timeout: 15))
    }

    func testInteractionTourLight() {
        interactionTour(appearance: "light")
    }

    func testInteractionTourDark() {
        interactionTour(appearance: "dark")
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

    /// 6D: below iOS 26 (or when a test asks for it) the shared banner is the return control.
    func testRecordingReturnBannerFallback() {
        minimiseAndReturn(appearance: "light", returnControl: "banner")
    }

    private func minimiseAndReturn(appearance: String, returnControl: String? = nil) {
        let suffix = returnControl.map { "\($0)-\(appearance)" } ?? appearance
        let app = freshApp(resettingLocation: true, appearance: appearance, returnControl: returnControl)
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
        attachScreenshot("ios-shell-recording-\(suffix)", app)

        tapBarButton("Minimise recording", in: app)
        // iOS 26: the tab bar's native bottom accessory; earlier systems: the 6B banner.
        let banner = app.buttons["Return to recording"]
        XCTAssertTrue(banner.waitForExistence(timeout: 15))
        XCTAssertTrue(banner.isHittable)
        XCTAssertEqual(diagnostics(app)["minimised"], 1)
        let expected = returnControl ?? (ProcessInfo.processInfo.operatingSystemVersion.majorVersion >= 26
            ? "native" : "banner")
        XCTAssertTrue(diagnosticsText(app).contains("returnControl=\(expected)"), diagnosticsText(app))
        if expected == "native" {
            // The recorder's published elapsed time (H:MM:SS); no distance before any is recorded.
            let value = banner.value as? String ?? ""
            XCTAssertTrue(value.hasPrefix("Recording, 0:0"), "Accessory value: \(value)")
        }
        // The rest of the app is usable while the run keeps recording: all five tabs and Settings.
        for tab in Self.tabs {
            selectTab(tab, in: app)
            XCTAssertTrue(banner.isHittable, "Return control hidden on \(tab)")
        }
        selectTab("Plan", in: app)
        attachScreenshot("ios-shell-recording-minimised-\(suffix)", app)
        tapBarButton("Settings", in: app)
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 15))
        app.navigationBars["Settings"].buttons["Done"].tap()
        XCTAssertTrue(banner.waitForExistence(timeout: 15))
        XCTAssertEqual(diagnostics(app)["sessions"], 1)

        // Repeated minimise and return reuse the one recording screen: nothing accumulates. The
        // baseline is taken after one cycle so the dismissed Settings sheet's host, which is
        // released asynchronously, is not counted in it.
        banner.tap()
        XCTAssertTrue(pause.waitForExistence(timeout: 15))
        tapBarButton("Minimise recording", in: app)
        XCTAssertTrue(banner.waitForExistence(timeout: 15))
        let hostsWhileMinimised = diagnostics(app)["hosts"] ?? 0
        for _ in 0..<5 {
            banner.tap()
            XCTAssertTrue(pause.waitForExistence(timeout: 15))
            tapBarButton("Minimise recording", in: app)
            XCTAssertTrue(banner.waitForExistence(timeout: 15))
        }
        let cycled = diagnostics(app)
        XCTAssertLessThanOrEqual(cycled["hosts"] ?? Int.max, hostsWhileMinimised, diagnosticsText(app))
        XCTAssertEqual(cycled["sessions"], 1)
        print("RDD-LIFECYCLE recording-minimise-cycles: \(diagnosticsText(app))")

        banner.tap()
        // The same run, still recording: no new start screen.
        XCTAssertTrue(pause.waitForExistence(timeout: 15))
        XCTAssertFalse(control("Start recording", in: app).exists)
        tap("Pause", in: app)
        XCTAssertTrue(control("Resume", in: app).waitForExistence(timeout: 15))
        // Minimised while paused: the return control says so.
        tapBarButton("Minimise recording", in: app)
        XCTAssertTrue(banner.waitForExistence(timeout: 15))
        if expected == "native" {
            let value = banner.value as? String ?? ""
            XCTAssertTrue(value.hasPrefix("Recording paused"), "Accessory value: \(value)")
        }
        attachScreenshot("ios-shell-recording-paused-minimised-\(suffix)", app)
        banner.tap()
        tap("Resume", in: app)
        XCTAssertTrue(pause.waitForExistence(timeout: 15))

        // Finish: no simulated GPS here, so the run is kept as time only. The session saves it
        // and the saved run opens; the recording and its return control are gone.
        tap("Finish & save", in: app)
        tap("Save recorded run", in: app)
        tap("Save as time-only run", in: app)
        XCTAssertTrue(waitForAbsence(pause, timeout: 30), "The recording did not close after saving")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 15))
        XCTAssertFalse(banner.exists, "The return control outlived the recording")
        settle()
        attachScreenshot("ios-shell-recording-saved-\(suffix)", app)
        let values = diagnosticsText(app)
        print("RDD-LIFECYCLE recording-saved: \(values)")
        XCTAssertTrue(values.contains("returnControl=none"), values)
        // The session's finish job ended and its result was consumed by the saved-run screen.
        XCTAssertTrue(values.contains("finalisation=idle"), values)
        XCTAssertTrue(values.contains("hrSources=0"), "No monitor was chosen, so none was created")
        XCTAssertTrue(values.contains("minimised=false"), values)
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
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

    /// Review screenshots for Part 6C: native date pickers, the keyboard Done control, the
    /// workout builder, a destructive alert and strength logging.
    private func interactionTour(appearance: String) {
        let app = freshApp(appearance: appearance)
        openRaceGoal(in: app)
        tap("I have a specific race in mind", in: app)
        XCTAssertTrue(reveal("Race date, Not set", in: app))
        tap("Race date, Not set", in: app)
        let picker = app.datePickers.firstMatch
        XCTAssertTrue(picker.waitForExistence(timeout: 15))
        settle()
        attachScreenshot("ios-shell-date-race-\(appearance)", app)
        app.navigationBars["Race date"].buttons["Cancel"].tap()
        XCTAssertTrue(waitForAbsence(picker))

        selectTab("Progress", in: app)
        XCTAssertTrue(reveal("Running PBs", in: app))
        tap("Running PBs", in: app)
        tap("Record a result", in: app)
        let today = Self.dayLabel(Calendar.current.dateComponents([.year, .month, .day], from: Date()))
        let result = app.buttons["Result date, \(today)"].firstMatch
        guard tapVisible(result, in: app) else { return }
        XCTAssertTrue(picker.waitForExistence(timeout: 15), "The result date sheet did not open")
        settle()
        attachScreenshot("ios-shell-date-result-\(appearance)", app)
        app.navigationBars["Result date"].buttons["Cancel"].tap()
        XCTAssertTrue(waitForAbsence(picker))

        openWorkoutBuilderExercise(in: app)
        settle()
        attachScreenshot("ios-shell-workout-builder-\(appearance)", app)
        tap("Minimum repetitions", in: app)
        let keypad = app.keyboards.firstMatch
        XCTAssertTrue(keypad.waitForExistence(timeout: 15))
        keypad.keys["8"].tap()
        settle()
        attachScreenshot("ios-shell-keyboard-done-\(appearance)", app)
        tap("Hide keyboard", in: app)
        XCTAssertTrue(waitForAbsence(keypad))
        enterMaximumRepetitions("10", in: app)
        guard tapVisible(app.buttons["Save exercise"].firstMatch, in: app) else { return }
        tap("New workout", in: app)
        let alert = app.alerts["Start a new workout draft?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10))
        settle()
        attachScreenshot("ios-shell-alert-\(appearance)", app)
        alert.buttons["Keep editing"].tap()
        XCTAssertTrue(waitForAbsence(alert))

        // Strength logging (the iOS equivalent of Android's historical strength form).
        selectTab("Strength", in: app)
        selectTab("Strength", in: app)
        tap("Gym now", in: app)
        tap("Start open workout", in: app)
        tap("Add exercise", in: app)
        tap("Bench Press", in: app)
        settle()
        attachScreenshot("ios-shell-strength-logging-\(appearance)", app)
        tap("Discard unfinished workout", in: app)
        let discard = app.alerts["Discard this unfinished workout?"]
        XCTAssertTrue(discard.waitForExistence(timeout: 10))
        discard.buttons["Discard workout"].tap()
        XCTAssertTrue(control("Workout discarded", in: app).waitForExistence(timeout: 15))
        XCTAssertEqual(diagnostics(app)["sessions"], 1)
    }

    /// UX26-034: unfinished goal answers come back after Back and after the app ends, at the form that
    /// was left. Saving clears them, so the next launch opens Home and no second goal is offered.
    func testGoalAnswersSurviveEndingTheAppUntilTheyAreSaved() {
        let app = freshApp()
        let restored = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", "Your unsaved answers are back.")).firstMatch
        tap("Train for a race", in: app)
        tap("10K (10 km)", in: app)
        XCTAssertFalse(restored.exists)
        tap("I have a specific race in mind", in: app)
        tap("Race name (optional)", in: app)
        XCTAssertTrue(app.keyboards.firstMatch.waitForExistence(timeout: 10))
        app.typeText("Spring run")
        tapBarButton("Hide keyboard", in: app)
        settle()

        app.terminate()
        app.launch()
        XCTAssertTrue(restored.waitForExistence(timeout: 30), "The goal form did not reopen: \(app.debugDescription)")
        XCTAssertTrue(hasValue("Spring run", in: app))
        attachScreenshot("ios-029-goal-answers-restored", app)
        // The last control can lie under the tab bar, where a tap selects a tab instead.
        guard tapVisible(app.buttons["Finish later"].firstMatch, in: app) else { return }
        guard tapVisible(app.buttons["Set my goal"].firstMatch, in: app) else { return }
        XCTAssertTrue(restored.waitForExistence(timeout: 15), "Leaving the form lost the answers")

        app.terminate()
        app.launch()
        XCTAssertTrue(restored.waitForExistence(timeout: 30))
        // A named race needs a date, so finish without the race.
        tap("General Fitness / Zone 2", in: app)
        for _ in 0..<3 {
            guard tapVisible(app.buttons["Continue"].firstMatch, in: app) else { return }
            settle()
        }
        let create = app.buttons["Create my programme"].firstMatch
        guard tapVisible(create, in: app) else { return }
        XCTAssertTrue(waitForAbsence(create, timeout: 30), "The goal was not saved")

        app.terminate()
        app.launch()
        XCTAssertTrue(app.tabBars.buttons["Home"].waitForExistence(timeout: 30))
        settle()
        XCTAssertTrue(app.tabBars.buttons["Home"].isSelected, "A saved goal reopened the form")
        selectTab("Plan", in: app)
        settle()
        XCTAssertFalse(restored.exists)
        XCTAssertFalse(control("Set my goal", in: app).exists, "The saved goal was offered again")
    }

    /// PRIV-01: deleting explains itself, Cancel changes nothing, and confirming leaves a new app.
    func testDeletingAllAppDataStartsTheAppAgain() {
        let app = freshApp()
        tap("Focus on strength", in: app)
        // 0.36: a strength-only athlete starts on Home and can make a programme, as on Android.
        XCTAssertTrue(control("Create gym programme", in: app).waitForExistence(timeout: 30))
        selectTab("Progress", in: app)
        tapBarButton("Settings", in: app)
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 15))
        tap("Data and storage", in: app)
        tap("Delete all app data", in: app)
        let confirm = control("Delete everything", in: app)
        XCTAssertTrue(confirm.waitForExistence(timeout: 15))
        attachScreenshot("ios-0351-delete-explanation", app)
        control("Cancel", in: app).tap()
        XCTAssertTrue(waitForAbsence(confirm))
        XCTAssertEqual(diagnostics(app)["sessions"], 1, "Cancel changed something")

        tap("Delete all app data", in: app)
        XCTAssertTrue(confirm.waitForExistence(timeout: 15))
        confirm.tap()
        let done = app.alerts["All app data deleted"]
        XCTAssertTrue(done.waitForExistence(timeout: 30), "No result: \(app.debugDescription)")
        done.buttons["OK"].tap()
        XCTAssertTrue(waitForAbsence(done))
        XCTAssertTrue(control("Make today yours", in: app).waitForExistence(timeout: 15))
        let values = diagnostics(app)
        XCTAssertEqual(values["sessions"], 2)
        XCTAssertEqual(values["closed"], 1)

        app.terminate()
        app.launch()
        XCTAssertTrue(control("Make today yours", in: app).waitForExistence(timeout: 30), "Data came back")
    }

    /// UX26-022: a restore says what is on the device now, stays until OK, and runs once.
    func testASuccessfulRestoreIsConfirmedUntilDismissed() {
        let app = freshApp(backup: "valid")
        restoreBackup(in: app)
        let alert = app.alerts["Backup restored"]
        XCTAssertTrue(alert.waitForExistence(timeout: 30), "No confirmation: \(app.debugDescription)")
        XCTAssertTrue(
            alert.staticTexts.matching(NSPredicate(format: "label CONTAINS %@", "This device now has 0 runs"))
                .firstMatch.exists)
        attachScreenshot("ios-029-backup-restored", app)
        Thread.sleep(forTimeInterval: 5)
        XCTAssertTrue(alert.exists, "The confirmation closed by itself")
        alert.buttons["OK"].tap()
        XCTAssertTrue(waitForAbsence(alert))
        settle()
        XCTAssertFalse(alert.exists)
        let values = diagnostics(app)
        XCTAssertEqual(values["closed"], 1, "Dismissing the confirmation restored again")
        XCTAssertEqual(values["notices"], 1)
    }

    /// A changed file is refused with the reason, and the open data is not replaced.
    func testADamagedBackupIsExplainedAndNothingIsReplaced() {
        let app = freshApp(backup: "damaged")
        restoreBackup(in: app, expectingReview: false)
        let alert = app.alerts["Backup not restored"]
        XCTAssertTrue(alert.waitForExistence(timeout: 30), "No explanation: \(app.debugDescription)")
        for part in ["changed or damaged", "Nothing was replaced"] {
            XCTAssertTrue(
                alert.staticTexts.matching(NSPredicate(format: "label CONTAINS %@", part)).firstMatch.exists,
                "The alert does not say: \(part)")
        }
        attachScreenshot("ios-029-backup-not-restored", app)
        alert.buttons["OK"].tap()
        XCTAssertTrue(waitForAbsence(alert))
        XCTAssertTrue(app.navigationBars["Settings"].exists)
        app.navigationBars["Settings"].buttons["Done"].tap()
        let values = diagnostics(app)
        XCTAssertEqual(values["sessions"], 1)
        XCTAssertEqual(values["closed"], 0)
    }

    private func restoreBackup(in app: XCUIApplication, expectingReview: Bool = true) {
        selectTab("Progress", in: app)
        XCTAssertTrue(control("No runs yet", in: app).waitForExistence(timeout: 15))
        tapBarButton("Settings", in: app)
        tap("Data and storage", in: app)
        tap("Choose backup to restore", in: app)
        guard expectingReview else { return }
        let confirm = app.alerts["Replace app data?"]
        XCTAssertTrue(confirm.waitForExistence(timeout: 20))
        confirm.buttons["Replace app data"].tap()
    }

    private func openRaceGoal(in app: XCUIApplication) {
        tap("Train for a race", in: app)
        tap("5K (5 km)", in: app)
    }

    /// Strength › Gym now › Build a workout › Add exercise › Bench Press.
    private func openWorkoutBuilderExercise(in app: XCUIApplication) {
        selectTab("Strength", in: app)
        XCTAssertTrue(control("Gym now", in: app).waitForExistence(timeout: 15))
        tap("Gym now", in: app)
        tap("Build my own workout", in: app)
        tap("Add exercise", in: app)
        tap("Bench Press", in: app)
    }

    /// Picks [day] in the inline calendar, [monthsAhead] months after the one it opened on, and
    /// returns the day as the app shows it ("7 Dec 2026").
    @discardableResult
    private func chooseDay(_ day: Int, monthsAhead: Int, in picker: XCUIElement) -> String {
        for _ in 0..<monthsAhead {
            let next = picker.buttons["Next Month"]
            XCTAssertTrue(next.waitForExistence(timeout: 10), picker.debugDescription)
            next.tap()
            settle()
        }
        let button = picker.buttons
            .matching(NSPredicate(format: "label MATCHES %@", ".*[^0-9]\(day)([^0-9].*)?")).firstMatch
        XCTAssertTrue(button.waitForExistence(timeout: 10), "No day \(day): \(picker.debugDescription)")
        button.tap()
        let month = Calendar.current.date(byAdding: .month, value: monthsAhead, to: Date())!
        var parts = Calendar.current.dateComponents([.year, .month], from: month)
        parts.day = day
        return Self.dayLabel(parts)
    }

    /// A calendar day as the app's date fields show it: "7 Dec 2026", with
    /// no time-zone conversion.
    private static func dayLabel(_ parts: DateComponents) -> String {
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC")!
        var noon = parts
        noon.hour = 12
        let formatter = DateFormatter()
        formatter.calendar = utc
        formatter.timeZone = utc.timeZone
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "d MMM yyyy"
        return formatter.string(from: utc.date(from: noon)!)
    }

    private func waitForAbsence(_ element: XCUIElement, timeout: TimeInterval = 10) -> Bool {
        let gone = XCTNSPredicateExpectation(predicate: NSPredicate(format: "exists == false"), object: element)
        return XCTWaiter.wait(for: [gone], timeout: timeout) == .completed
    }

    private func hasValue(_ value: String, in app: XCUIApplication) -> Bool {
        // Compose exposes a text field's text as its accessibility label.
        app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@ OR value == %@", value, value)).firstMatch
            .waitForExistence(timeout: 10)
    }

    // MARK: - Helpers

    private func freshApp(
        resettingLocation: Bool = false,
        appearance: String = "light",
        reminder: String? = nil,
        returnControl: String? = nil,
        backup: String? = nil,
        importing: Bool = false,
        runs: Bool = false,
        largeText: Bool = false
    ) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchEnvironment["RDD_UI_TEST_DATABASE"] = "uitest-\(UUID().uuidString).sqlite"
        app.launchEnvironment["RDD_UI_TEST_APPEARANCE"] = appearance
        if let reminder { app.launchEnvironment["RDD_UI_TEST_REMINDER"] = reminder }
        if let returnControl { app.launchEnvironment["RDD_UI_TEST_RETURN_CONTROL"] = returnControl }
        if let backup { app.launchEnvironment["RDD_UI_TEST_BACKUP"] = backup }
        if importing { app.launchEnvironment["RDD_UI_TEST_IMPORT"] = "1" }
        if runs { app.launchEnvironment["RDD_UI_TEST_RUNS"] = "1" }
        if largeText {
            app.launchArguments += [
                "-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL",
            ]
        }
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
        for attempt in 0..<14 {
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

    /// Some Compose controls report hittable while partly clipped. Drag slowly enough to bring
    /// the control's centre into view without a flick moving it past the tappable area.
    private func tapVisible(
        _ button: XCUIElement,
        in app: XCUIApplication,
        file: StaticString = #filePath,
        line: UInt = #line
    ) -> Bool {
        let start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.68))
        let finish = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.46))
        for attempt in 0..<6 {
            if isVisible(button, in: app), button.isHittable {
                button.tap()
                return true
            }
            if attempt < 5 {
                start.press(forDuration: 0.05, thenDragTo: finish, withVelocity: 190, thenHoldForDuration: 0.2)
            }
        }
        XCTFail("Could not reach button \(button)\n\(app.debugDescription.prefix(12000))", file: file, line: line)
        return false
    }

    /// A repetition target needs both bounds, so the builder tests also type a maximum after the
    /// minimum they exercise, using the same dialog Done control.
    private func enterMaximumRepetitions(_ digits: String, in app: XCUIApplication) {
        tap("Maximum repetitions", in: app)
        let keypad = app.keyboards.firstMatch
        XCTAssertTrue(keypad.waitForExistence(timeout: 15), "The maximum field did not open the number pad")
        for digit in digits { keypad.keys[String(digit)].tap() }
        tap("Hide keyboard", in: app)
        XCTAssertTrue(waitForAbsence(keypad), "Done did not hide the keyboard")
        XCTAssertTrue(hasValue(digits, in: app), "The maximum repetitions were lost")
    }
}
