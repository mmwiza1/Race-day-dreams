import Foundation

/// Which page a widget shows: the same order as `WidgetRules.kt`, checked by shared test cases.
enum WidgetRules {
    struct Hold {
        let page: WidgetPage
        let at: Int
        let day: Int
    }

    struct Shown {
        let page: WidgetPage
        let scene: WidgetScene
        let index: Int
        let pages: [WidgetPage]
        let reason: String

        func step(_ by: Int) -> WidgetPage { pages[((index + by) % pages.count + pages.count) % pages.count] }
    }

    static let holdSeconds = 2 * 3600

    static let unavailable = WidgetDayScene(message: "Training unavailable", hint: "Open Race Day Dreams to refresh.")

    static func race(_ snapshot: WidgetSnapshot, _ day: WidgetSnapshot.Day, _ setup: WidgetSetup) -> WidgetRaceScene? {
        switch setup.race {
        case "NEXT": return snapshot.raceScenes.first { $0.date >= day.date }
        case "ONE": return snapshot.raceScenes.first { $0.id == setup.raceId && $0.date >= day.date }
        default: return snapshot.raceScenes.first { $0.id == day.mainRace }
        }
    }

    static func scene(_ snapshot: WidgetSnapshot, _ day: WidgetSnapshot.Day, _ setup: WidgetSetup,
                      _ page: WidgetPage) -> WidgetScene? {
        page == .race ? race(snapshot, day, setup).map(WidgetScene.race) : snapshot.scene(day, page)
    }

    private static func smart(_ snapshot: WidgetSnapshot, _ day: WidgetSnapshot.Day, _ setup: WidgetSetup,
                              _ ready: [WidgetPage]) -> (WidgetPage, String) {
        let race = race(snapshot, day, setup)
        let days = race?.days(day.date)
        if days == 0, ready.contains(.race) { return (.race, "It is race day.") }
        func first(_ names: [String]) -> WidgetPage? {
            names.compactMap(WidgetPage.init(rawValue:)).first(where: ready.contains)
        }
        if let page = first(day.left) {
            return (page, day.started ? "You have more to do today." : "This is next today.")
        }
        if let race, let days, days >= 1, days <= race.window, ready.contains(.race) {
            return (.race, "Your race is close.")
        }
        if day.left.isEmpty, let page = first(day.after) {
            return (page, day.started ? "Today's training is done." : "Today is a rest day.")
        }
        return (ready[0], "It is first in your list.")
    }

    static func show(_ snapshot: WidgetSnapshot, _ day: WidgetSnapshot.Day, _ setup: WidgetSetup, wide: Bool,
                     seconds: Int, minute: Int, hold: Hold? = nil, pinned: WidgetPage? = nil) -> Shown {
        if setup.mode == "FIXED" {
            let page = setup.pages[0]
            let found = wide || page != .weekPlan ? scene(snapshot, day, setup, page) : nil
            return Shown(page: page, scene: found ?? empty(snapshot, day, setup, page, wide: wide),
                         index: 0, pages: [page], reason: "")
        }
        let ready = setup.pages.filter { (wide || $0 != .weekPlan) && scene(snapshot, day, setup, $0) != nil }
        guard !ready.isEmpty else {
            return Shown(page: .day, scene: snapshot.idle(day), index: 0, pages: [.day], reason: "")
        }
        let choice: (WidgetPage, String)
        if let pinned, ready.contains(pinned) {
            choice = (pinned, "You chose to keep this page.")
        } else if let hold, held(hold, seconds: seconds, today: day.date), ready.contains(hold.page) {
            choice = (hold.page, "You chose this page.")
        } else if setup.mode == "ROTATING" {
            choice = (ready[(minute / setup.minutes) % ready.count], "It is this page's turn.")
        } else {
            choice = smart(snapshot, day, setup, ready)
        }
        return Shown(page: choice.0, scene: scene(snapshot, day, setup, choice.0) ?? snapshot.idle(day),
                     index: ready.firstIndex(of: choice.0) ?? 0, pages: ready,
                     reason: "Showing this because: \(choice.1)")
    }

    /// A page chosen by hand stays for two hours or until midnight, whichever is first.
    static func held(_ hold: Hold, seconds: Int, today: Int) -> Bool {
        hold.day == today && (0..<holdSeconds).contains(seconds - hold.at)
    }

    private static func empty(_ snapshot: WidgetSnapshot, _ day: WidgetSnapshot.Day, _ setup: WidgetSetup,
                              _ page: WidgetPage, wide: Bool) -> WidgetScene {
        func message(_ title: String, _ hint: String) -> WidgetScene {
            .day(WidgetDayScene(message: title, hint: hint))
        }
        switch page {
        case .day: return snapshot.idle(day)
        case .run, .runWeek: return message("No run planned", "Open your running plan")
        case .strength, .strengthWeek: return message("No strength planned", "Open Strength")
        case .hyrox, .hyroxWeek: return message("No HYROX planned", "Open Strength")
        case .climb, .climbProgress: return message("No climbs yet", "Open Bouldering")
        case .race:
            return setup.race == "ONE" ? message("Choose another race", "Hold this widget to edit it")
                : message("No race ahead", "Add one in the app")
        case .weekPlan:
            return wide ? message("Nothing scheduled", "Open your training plan")
                : message("Make this wider", "The week plan needs more room")
        }
    }
}

/// The approved colours; the same values as `WidgetPalette.kt`.
enum WidgetPalette {
    struct Tones: Equatable {
        let main: UInt32
        let soft: UInt32
        let ink: UInt32
        let full: UInt32
        let full2: UInt32

        init(_ main: UInt32, _ soft: UInt32, _ ink: UInt32, _ full: UInt32, _ full2: UInt32) {
            self.main = main
            self.soft = soft
            self.ink = ink
            self.full = full
            self.full2 = full2
        }
    }

    static func accent(_ sport: WidgetSport, _ chosen: [String: String], appColours: Bool) -> String? {
        let pair: (String, String)
        switch sport {
        case .run, .race: pair = ("RUNNING", "TEAL")
        case .gym: pair = ("STRENGTH", "VIOLET")
        case .climb: pair = ("BOULDERING", "PLUM")
        case .idle: return nil
        }
        return appColours ? chosen[pair.0] ?? pair.1 : pair.1
    }

    static func tones(_ accent: String?, dark: Bool) -> Tones {
        switch accent {
        case "TEAL": return dark ? Tones(0x72D7C9, 0x0C4640, 0xDFFFF8, 0x073E39, 0x0B5D54)
            : Tones(0x006A60, 0xBFEFE5, 0x00302B, 0x00695F, 0x007A6E)
        case "VIOLET": return dark ? Tones(0xD0BCFF, 0x3D2D70, 0xF3EBFF, 0x2F2163, 0x4A378C)
            : Tones(0x594695, 0xE6DBFF, 0x24105C, 0x4F3B8F, 0x7257C2)
        case "PLUM": return dark ? Tones(0xF3B2E8, 0x572453, 0xFFE9F9, 0x45183F, 0x6B3066)
            : Tones(0x783B72, 0xFBD9F2, 0x3A0A37, 0x6B3066, 0x94508C)
        case "GREEN": return dark ? Tones(0xA4D49B, 0x234A22, 0xE6FFE0, 0x1B3F1B, 0x2C5F2C)
            : Tones(0x356534, 0xCDEFC5, 0x0E2A0E, 0x2C5A2C, 0x397438)
        case "BLUE": return dark ? Tones(0xAAC7FF, 0x16447F, 0xEAF1FF, 0x0F305E, 0x1F4E8C)
            : Tones(0x2259A7, 0xD7E3FF, 0x001B3F, 0x1D4F96, 0x2E68BC)
        case "AMBER": return dark ? Tones(0xF5C768, 0x584000, 0xFFF1D6, 0x453200, 0x644900)
            : Tones(0x755600, 0xFFE1A5, 0x261A00, 0x6B4E00, 0x856200)
        default: return dark ? Tones(0xCFC9F5, 0x33345A, 0xF4F2FF, 0x25264A, 0x3B3C69)
            : Tones(0x484578, 0xE3E2F6, 0x272643, 0x3D3B69, 0x5A5791)
        }
    }
}
