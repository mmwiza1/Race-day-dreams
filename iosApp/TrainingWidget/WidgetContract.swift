import Foundation

/// The snapshot the app writes for the widgets. The names match `WidgetSnapshotJson.kt`; both sides
/// are tested against `widget-snapshot-v2.json`. The extension words and counts nothing about
/// training itself: it only chooses a page and draws it.
enum WidgetContract {
    /// Kept from 0.23 so that a widget already on the Home Screen stays.
    static let kind = "RaceDayDreamsTraining"
    static let appGroup = group(Bundle.main.infoDictionary?["ALTAppGroups"] as? [String])
    static let fileName = "training-widget.json"
    static let maxBytes = 48 * 1024
    static let version = 2

    /// Group names belong to one Apple team. Signing tools such as AltStore register their own and
    /// record it in the Info.plist of both the app and the extension.
    static func group(_ signed: [String]?) -> String {
        let own = "group.org.racedaydreams.ios.training"
        return signed?.first { $0.hasPrefix(own) } ?? own
    }

    static var fileURL: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: appGroup)?
            .appendingPathComponent(fileName)
    }

    static func readBounded(_ url: URL) -> Data? {
        guard let handle = try? FileHandle(forReadingFrom: url) else { return nil }
        defer { try? handle.close() }
        guard let data = try? handle.read(upToCount: maxBytes + 1), data.count <= maxBytes else { return nil }
        return data
    }

    /// Opens a screen, never starts or changes training.
    static func link(_ discipline: String?, _ id: String? = nil) -> URL {
        var parts = URLComponents()
        parts.scheme = "racedaydreams"
        parts.host = "training-widget"
        if let discipline {
            parts.queryItems = [.init(name: "discipline", value: discipline)]
            if let id { parts.queryItems?.append(.init(name: "activity", value: id)) }
        }
        return parts.url ?? URL(string: "racedaydreams://training-widget")!
    }
}

enum WidgetSport: String, Decodable {
    case run = "RUN", gym = "GYM", climb = "CLIMB", race = "RACE", idle = "IDLE"

    var label: String {
        switch self {
        case .run: return "Run"
        case .gym: return "Strength"
        case .climb: return "Bouldering"
        case .race: return "Race"
        case .idle: return "Rest"
        }
    }

    var short: String { self == .climb ? "Climb" : label }
}

enum WidgetMark: String, Decodable {
    case planned = "PLANNED", done = "DONE", partly = "PARTLY", eased = "EASED"

    var label: String {
        switch self {
        case .planned: return ""
        case .done: return "Done"
        case .partly: return "Partly done"
        case .eased: return "Eased"
        }
    }

    var finished: Bool { self == .done || self == .partly }
}

enum WidgetPage: String {
    case day = "DAY", run = "RUN", strength = "STRENGTH", climb = "CLIMB", runWeek = "RUN_WEEK"
    case strengthWeek = "STRENGTH_WEEK", race = "RACE", climbProgress = "CLIMB_PROGRESS", weekPlan = "WEEK_PLAN"
    case hyrox = "HYROX", hyroxWeek = "HYROX_WEEK"
}

private extension KeyedDecodingContainer {
    func text(_ key: Key) throws -> String { try decodeIfPresent(String.self, forKey: key) ?? "" }
    func flag(_ key: Key) throws -> Bool { try decodeIfPresent(Bool.self, forKey: key) ?? false }
}

/// Dates are days since 1 January 1970, so "today" is right at midnight without the app running.
enum WidgetDates {
    private static let months = "Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec".split(separator: " ")
    private static let weekdays = "Sun Mon Tue Wed Thu Fri Sat".split(separator: " ")

    static func day(_ date: Date, zone: TimeZone) -> Int {
        Int(floor((date.timeIntervalSince1970 + Double(zone.secondsFromGMT(for: date))) / 86_400))
    }

    static func weekday(_ day: Int) -> String { String(weekdays[((day + 4) % 7 + 7) % 7]) }

    static func text(_ day: Int) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0)!
        let parts = calendar.dateComponents([.day, .month], from: Date(timeIntervalSince1970: Double(day) * 86_400))
        return "\(weekday(day)) \(parts.day ?? 0) \(months[(parts.month ?? 1) - 1])"
    }
}

struct WidgetItem: Decodable {
    let sport: WidgetSport
    let title: String
    let date: Int
    let dateText: String
    let figure: String
    let detail: String
    let context: String
    let mark: WidgetMark
    let id: String?

    private enum Keys: String, CodingKey { case sport, title, date, dateText, figure, detail, context, mark, id }

    init(from decoder: Decoder) throws {
        let row = try decoder.container(keyedBy: Keys.self)
        sport = try row.decode(WidgetSport.self, forKey: .sport)
        title = try row.text(.title)
        date = try row.decode(Int.self, forKey: .date)
        dateText = try row.text(.dateText)
        figure = try row.text(.figure)
        detail = try row.text(.detail)
        context = try row.text(.context)
        mark = try row.decodeIfPresent(WidgetMark.self, forKey: .mark) ?? .planned
        id = try row.decodeIfPresent(String.self, forKey: .id)
    }

    func day(_ today: Int) -> String {
        switch date - today {
        case 0: return "Today"
        case 1: return "Tomorrow"
        default: return dateText
        }
    }

    func dayName(_ today: Int) -> String { date == today ? "Today" : String(dateText.prefix { $0 != " " }) }

    func brief(_ today: Int) -> String {
        "\(day(today)): " + (sport == .race ? title : title.prefix(1).lowercased() + title.dropFirst())
            + (figure.isEmpty ? "" : ", \(figure)")
    }

    var short: String {
        if !figure.isEmpty { return figure }
        return sport == .climb || detail.isEmpty ? "Planned" : detail
    }

    var said: String { mark.finished ? mark.label : joined(mark.label, short) }

    func spoken(_ today: Int) -> String {
        var parts: [String] = []
        for part in [sport.label, day(today), mark.label, title, figure, detail, context]
        where !part.isEmpty && !parts.contains(part) { parts.append(part) }
        return parts.joined(separator: ". ")
    }

    var url: URL {
        switch sport {
        case .run: return WidgetContract.link("RUNNING", id)
        case .gym: return WidgetContract.link("STRENGTH", id)
        case .climb: return WidgetContract.link("BOULDERING")
        case .race: return WidgetContract.link("RACE")
        case .idle: return WidgetContract.link(nil)
        }
    }
}

func joined(_ parts: String...) -> String { parts.filter { !$0.isEmpty }.joined(separator: " · ") }

struct WidgetDayScene: Decodable {
    let items: [WidgetItem]
    let next: WidgetItem?
    let message: String
    let hint: String
    let rest: Bool

    private enum Keys: String, CodingKey { case items, next, message, hint, rest }

    init(items: [WidgetItem] = [], next: WidgetItem? = nil, message: String = "", hint: String = "") {
        self.items = items
        self.next = next
        self.message = message
        self.hint = hint
        rest = false
    }

    init(from decoder: Decoder) throws {
        let row = try decoder.container(keyedBy: Keys.self)
        items = try row.decode([WidgetItem].self, forKey: .items)
        next = try row.decodeIfPresent(WidgetItem.self, forKey: .next)
        message = try row.text(.message)
        hint = try row.text(.hint)
        rest = try row.flag(.rest)
    }

    var left: [WidgetItem] { items.filter { !$0.mark.finished } }

    var headline: String {
        if !message.isEmpty { return message }
        if rest { return "Rest day" }
        return items.contains { $0.mark == .partly } ? "Partly done today" : "All done today"
    }

    func follow(_ today: Int) -> String { next?.brief(today) ?? hint }
}

struct WidgetRaceScene: Decodable {
    let id: String
    let name: String
    let date: Int
    let dateText: String
    let distance: String
    let priority: String
    let window: Int
    let programmeStart: Int
    let programmeWeeks: Int

    func days(_ today: Int) -> Int { max(0, date - today) }

    func week(_ today: Int) -> String {
        guard programmeWeeks > 0, today >= programmeStart else { return "" }
        let week = (today - programmeStart) / 7 + 1
        return week <= programmeWeeks ? "Week \(week) of \(programmeWeeks)" : ""
    }
}

struct WidgetWeekScene: Decodable {
    let sport: WidgetSport
    let done: String
    let unit: String
    let target: String
    let brief: String
    let value: Double
    let of: Double
    let sessions: String
    let next: String
    /// 0.35: a week of one kind of session has its own name.
    let title: String

    private enum Keys: String, CodingKey { case sport, done, unit, target, brief, value, of, sessions, next, title }

    init(from decoder: Decoder) throws {
        let row = try decoder.container(keyedBy: Keys.self)
        sport = try row.decode(WidgetSport.self, forKey: .sport)
        done = try row.text(.done)
        unit = try row.text(.unit)
        target = try row.text(.target)
        brief = try row.text(.brief)
        value = try row.decode(Double.self, forKey: .value)
        of = try row.decode(Double.self, forKey: .of)
        sessions = try row.text(.sessions)
        next = try row.text(.next)
        title = try row.text(.title)
    }

    var name: String { !title.isEmpty ? title : sport == .gym ? "Strength this week" : "Running this week" }
}

struct WidgetPlanScene: Decodable {
    struct Mark: Decodable {
        let sport: WidgetSport
        let mark: WidgetMark
    }

    struct Cell: Decodable {
        let date: Int
        let letter: String
        let number: Int
        let marks: [Mark]

        /// A planned session that has passed is left out, never marked as missed.
        func shown(_ today: Int) -> [Mark] { marks.filter { date >= today || $0.mark.finished } }
    }

    let title: String
    let cells: [Cell]
    let items: [WidgetItem]

    func ahead(_ today: Int) -> [WidgetItem] { items.filter { $0.date >= today } }

    func summary(_ today: Int) -> String {
        let marks = cells.filter { $0.date >= today }.flatMap { $0.marks }.filter { !$0.mark.finished }
        let races = marks.filter { $0.sport == .race }.count
        let sessions = marks.count - races
        var parts: [String] = []
        if sessions > 0 { parts.append("\(sessions) \(sessions == 1 ? "session" : "sessions")") }
        if races > 0 { parts.append(races == 1 ? "a race" : "\(races) races") }
        return parts.isEmpty ? "" : parts.joined(separator: " and ") + " left"
    }
}

struct WidgetClimbScene: Decodable {
    struct Project: Decodable {
        let id: String
        let name: String
        let attempts: String
    }

    let last: String
    let sends: Int
    let detail: String
    let next: String
    let projects: [Project]

    private enum Keys: String, CodingKey { case last, sends, detail, next, projects }

    init(from decoder: Decoder) throws {
        let row = try decoder.container(keyedBy: Keys.self)
        last = try row.text(.last)
        sends = try row.decode(Int.self, forKey: .sends)
        detail = try row.text(.detail)
        next = try row.text(.next)
        projects = try row.decode([Project].self, forKey: .projects)
    }

    var sendText: String { sends == 1 ? "1 send" : "\(sends) sends" }
    var lastText: String { last.isEmpty ? "No climbs yet" : last }

    /// Before the first recorded climb the page leads with the plan or project instead.
    var lead: String {
        if !last.isEmpty { return sendText }
        return next.isEmpty ? projects.first?.name ?? lastText : "Next: \(next)"
    }
}

enum WidgetScene: Decodable {
    case day(WidgetDayScene)
    case race(WidgetRaceScene)
    case week(WidgetWeekScene)
    case plan(WidgetPlanScene)
    case climb(WidgetClimbScene)

    private enum Keys: String, CodingKey { case kind }

    init(from decoder: Decoder) throws {
        let row = try decoder.container(keyedBy: Keys.self)
        switch try row.decode(String.self, forKey: .kind) {
        case "day": self = .day(try WidgetDayScene(from: decoder))
        case "race": self = .race(try WidgetRaceScene(from: decoder))
        case "week": self = .week(try WidgetWeekScene(from: decoder))
        case "plan": self = .plan(try WidgetPlanScene(from: decoder))
        case "climb": self = .climb(try WidgetClimbScene(from: decoder))
        case let other:
            throw DecodingError.dataCorruptedError(forKey: .kind, in: row, debugDescription: "Unknown page \(other)")
        }
    }

    /// The one sport a page is about; its next unfinished session decides.
    var sport: WidgetSport {
        switch self {
        case .day(let day): return day.left.first?.sport ?? .idle
        case .race: return .race
        case .week(let week): return week.sport
        case .plan: return .idle
        case .climb: return .climb
        }
    }

    var url: URL {
        switch self {
        case .day(let day): return day.items.count == 1 ? day.items[0].url : WidgetContract.link(nil)
        case .race: return WidgetContract.link("RACE")
        case .week(let week): return WidgetContract.link(week.sport == .gym ? "STRENGTH" : "RUNNING")
        case .plan: return WidgetContract.link("CALENDAR")
        case .climb: return WidgetContract.link("BOULDERING")
        }
    }

    /// Everything the page holds, including what did not fit.
    func spoken(_ today: Int) -> String {
        func say(_ parts: [String]) -> String { parts.filter { !$0.isEmpty }.joined(separator: ". ") }
        switch self {
        case .day(let day):
            return day.left.isEmpty ? say([day.headline, day.follow(today)])
                : day.items.map { $0.spoken(today) }.joined(separator: ". ")
        case .race(let race):
            let days = race.days(today)
            let count = days == 0 ? "Race day" : days == 1 ? "1 day to go" : "\(days) days to go"
            return say([race.name, count, race.distance, race.dateText, race.priority, race.week(today)])
        case .week(let week):
            return say([week.name, "\(week.done) \(week.unit) \(week.target)".trimmingCharacters(in: .whitespaces),
                        week.sessions, week.next])
        case .plan(let plan):
            return say(["Week plan \(plan.title)", plan.summary(today)] + plan.ahead(today).map { $0.spoken(today) })
        case .climb(let climb):
            return say(["Bouldering",
                        climb.last.isEmpty ? "No climbs recorded" : "Last climb \(climb.last). \(climb.sends) sends",
                        climb.detail, climb.next.isEmpty ? "" : "Next climb \(climb.next)"]
                        + climb.projects.map { "\($0.name), \($0.attempts)" })
        }
    }
}

struct WidgetSetup: Decodable {
    var mode = "SMART"
    var pages: [WidgetPage] = [.day, .run, .strength, .runWeek, .strengthWeek, .race]
    var minutes = 60
    var style = "STRIDE"
    var appColours = false
    var appearance = "PHONE"
    var simple = false
    var arrows = true
    var marks = true
    var race = "MAIN"
    var raceId = ""

    private enum Keys: String, CodingKey {
        case mode, pages, minutes, style, appColours, appearance, simple, arrows, marks, race, raceId
    }

    init() {}

    init(from decoder: Decoder) throws {
        let row = try decoder.container(keyedBy: Keys.self)
        mode = try row.decode(String.self, forKey: .mode)
        pages = try row.decode([String].self, forKey: .pages).compactMap(WidgetPage.init(rawValue:))
        minutes = max(1, try row.decode(Int.self, forKey: .minutes))
        style = try row.decode(String.self, forKey: .style)
        appColours = try row.flag(.appColours)
        appearance = try row.text(.appearance)
        simple = try row.flag(.simple)
        arrows = try row.flag(.arrows)
        marks = try row.flag(.marks)
        race = try row.text(.race)
        raceId = try row.text(.raceId)
        if pages.isEmpty { throw DecodingError.dataCorruptedError(forKey: .pages, in: row, debugDescription: "No page") }
    }

    /// A dedicated widget: one page with the standard look.
    func fixed(_ page: WidgetPage) -> WidgetSetup {
        var setup = self
        setup.mode = "FIXED"
        setup.pages = [page]
        return setup
    }
}

struct WidgetSnapshot: Decodable {
    struct Day: Decodable {
        let date: Int
        let pages: [String: Int]
        let idle: WidgetDayScene?
        let left: [String]
        let after: [String]
        let started: Bool
        let mainRace: String?
    }

    struct Named: Decodable {
        let id: String
        let name: String
        let setup: WidgetSetup
    }

    let version: Int
    let zone: String
    let days: [Day]
    let scenes: [WidgetScene]
    let races: [WidgetScene]
    let standard: WidgetSetup
    let named: [Named]
    let accents: [String: String]

    static func decode(_ data: Data) -> WidgetSnapshot? {
        guard let snapshot = try? JSONDecoder().decode(WidgetSnapshot.self, from: data),
              snapshot.version == WidgetContract.version else { return nil }
        return snapshot
    }

    static func read() -> WidgetSnapshot? {
        WidgetContract.fileURL.flatMap(WidgetContract.readBounded).flatMap(decode)
    }

    /// A snapshot from another time zone or too long ago is never shown as current training.
    func day(_ date: Int, zone current: String) -> Day? {
        zone == current ? days.first { $0.date == date } : nil
    }

    var raceScenes: [WidgetRaceScene] {
        races.compactMap { if case .race(let race) = $0 { return race } else { return nil } }
    }

    func scene(_ day: Day, _ page: WidgetPage) -> WidgetScene? {
        day.pages[page.rawValue].flatMap { scenes.indices.contains($0) ? scenes[$0] : nil }
    }

    func idle(_ day: Day) -> WidgetScene {
        if let page = scene(day, .day) { return page }
        return .day(day.idle ?? WidgetRules.unavailable)
    }
}
