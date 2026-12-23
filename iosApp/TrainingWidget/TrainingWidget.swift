import AppIntents
import SwiftUI
import WidgetKit

/// The widgets in the iPhone's gallery. Each is the same widget with a different starting setup.
enum TrainingKind: String {
    case training, today, race, week, plan, climb

    /// "Training" keeps the 0.23 identifier.
    var id: String { self == .training ? WidgetContract.kind : "\(WidgetContract.kind).\(rawValue)" }

    var name: String {
        switch self {
        case .training: return "Training"
        case .today: return "Today"
        case .race: return "Race countdown"
        case .week: return "This week"
        case .plan: return "Week plan"
        case .climb: return "Bouldering"
        }
    }

    var about: String {
        switch self {
        case .training: return "Several pages in one widget. Choose a setup you made in the app."
        case .today: return "Today's sessions, what is done and what comes next."
        case .race: return "Days to your next race or main goal."
        case .week: return "Running or strength done this week, beside what is planned."
        case .plan: return "Every session this week, Monday to Sunday."
        case .climb: return "Your last climb, the next one and your open projects."
        }
    }

    var families: [WidgetFamily] {
        self == .plan ? [.systemMedium, .systemLarge] : [.systemSmall, .systemMedium, .systemLarge]
    }

    func setup(_ snapshot: WidgetSnapshot, _ day: WidgetSnapshot.Day?, named: String?) -> WidgetSetup {
        switch self {
        case .training: return snapshot.named.first { $0.id == named }?.setup ?? snapshot.standard
        case .today: return snapshot.standard.fixed(.day)
        case .race: return snapshot.standard.fixed(.race)
        case .week:
            let strength = day.map { $0.pages["RUN_WEEK"] == nil && $0.pages["STRENGTH_WEEK"] != nil } ?? false
            return snapshot.standard.fixed(strength ? .strengthWeek : .runWeek)
        case .plan: return snapshot.standard.fixed(.weekPlan)
        case .climb: return snapshot.standard.fixed(.climbProgress)
        }
    }
}

/// A page chosen with an arrow. iOS gives a widget no identity of its own, so two widgets of the
/// same size that use the same setup turn together. It stays on this device.
enum WidgetHolds {
    private static var store: UserDefaults? { UserDefaults(suiteName: WidgetContract.appGroup) }

    static func save(_ key: String, _ page: WidgetPage, at date: Date, zone: TimeZone) {
        store?.set("\(page.rawValue)|\(Int(date.timeIntervalSince1970))|\(WidgetDates.day(date, zone: zone))",
                   forKey: "hold.\(key)")
    }

    static func read(_ key: String) -> WidgetRules.Hold? {
        guard let parts = store?.string(forKey: "hold.\(key)")?.split(separator: "|"), parts.count == 3,
              let page = WidgetPage(rawValue: String(parts[0])), let at = Int(parts[1]), let day = Int(parts[2])
        else { return nil }
        return WidgetRules.Hold(page: page, at: at, day: day)
    }
}

struct TrainingEntry: TimelineEntry {
    let date: Date
    let shown: WidgetRules.Shown
    let setup: WidgetSetup
    let accents: [String: String]
    let today: Int
    let key: String
}

enum TrainingTimeline {
    static func entry(_ snapshot: WidgetSnapshot?, _ kind: TrainingKind, named: String?, family: WidgetFamily,
                      at date: Date, zone: TimeZone, hold: Bool = true) -> TrainingEntry {
        let today = WidgetDates.day(date, zone: zone)
        let key = "\(kind.rawValue).\(named ?? "standard").\(family.rawValue)"
        guard let snapshot, let day = snapshot.day(today, zone: zone.identifier) else {
            let shown = WidgetRules.Shown(page: .day, scene: .day(WidgetRules.unavailable), index: 0, pages: [.day],
                                          reason: "")
            return TrainingEntry(date: date, shown: shown, setup: snapshot?.standard ?? WidgetSetup(),
                                 accents: snapshot?.accents ?? [:], today: today, key: key)
        }
        let setup = kind.setup(snapshot, day, named: named)
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = zone
        let time = calendar.dateComponents([.hour, .minute], from: date)
        let shown = WidgetRules.show(snapshot, day, setup, wide: family != .systemSmall,
                                     seconds: Int(date.timeIntervalSince1970),
                                     minute: (time.hour ?? 0) * 60 + (time.minute ?? 0),
                                     hold: hold ? WidgetHolds.read(key) : nil)
        return TrainingEntry(date: date, shown: shown, setup: setup, accents: snapshot.accents, today: today, key: key)
    }

    /// Every change is prepared here, so a rotating widget needs no background refresh to turn. A
    /// saved change in the app replaces the timeline.
    static func build(_ kind: TrainingKind, named: String?, family: WidgetFamily, now: Date = Date(),
                      zone: TimeZone = .current) -> Timeline<TrainingEntry> {
        let snapshot = WidgetSnapshot.read()
        let first = entry(snapshot, kind, named: named, family: family, at: now, zone: zone)
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = zone
        let midnight = calendar.startOfDay(for: now)
        var dates = Set((1...8).compactMap { calendar.date(byAdding: .day, value: $0, to: midnight) })
        if let hold = WidgetHolds.read(first.key) {
            let end = Date(timeIntervalSince1970: Double(hold.at + WidgetRules.holdSeconds))
            if end > now { dates.insert(end) }
        }
        let rotating = first.setup.mode == "ROTATING"
        let turnsEnd = calendar.date(byAdding: .day, value: 2, to: midnight) ?? now
        if rotating {
            var turn = midnight
            while turn < turnsEnd {
                if turn > now { dates.insert(turn) }
                turn = turn.addingTimeInterval(Double(first.setup.minutes * 60))
            }
        }
        let later = dates.sorted().map { entry(snapshot, kind, named: named, family: family, at: $0, zone: zone) }
        return Timeline(entries: [first] + later, policy: rotating ? .after(turnsEnd) : .never)
    }
}

struct TrainingWidgetView: View {
    @Environment(\.widgetRenderingMode) private var mode
    let entry: TrainingEntry

    var body: some View {
        let page = WidgetPageView(shown: entry.shown, setup: entry.setup, accents: entry.accents, today: entry.today,
                                  arrow: arrow, plain: mode != .fullColor)
            .widgetURL(entry.shown.scene.url)
        if #available(iOS 17.0, *) {
            page.containerBackground(for: .widget) { Color.clear }
        } else {
            page
        }
    }

    /// Buttons inside widgets need iOS 17; earlier systems still rotate and follow the day.
    private var arrow: WidgetPageView.Arrow? {
        guard #available(iOS 17.0, *) else { return nil }
        return { step, label in
            AnyView(Button(intent: TurnPageIntent(key: entry.key, page: entry.shown.step(step).rawValue)) { label }
                .buttonStyle(.plain))
        }
    }
}

struct FixedProvider: TimelineProvider {
    let kind: TrainingKind

    func placeholder(in context: Context) -> TrainingEntry { sample(context) }

    func getSnapshot(in context: Context, completion: @escaping (TrainingEntry) -> Void) { completion(sample(context)) }

    func getTimeline(in context: Context, completion: @escaping (Timeline<TrainingEntry>) -> Void) {
        completion(TrainingTimeline.build(kind, named: nil, family: context.family))
    }

    private func sample(_ context: Context) -> TrainingEntry {
        TrainingTimeline.entry(WidgetSnapshot.read(), kind, named: nil, family: context.family, at: Date(), zone: .current)
    }
}

private func fixed(_ kind: TrainingKind) -> some WidgetConfiguration {
    StaticConfiguration(kind: kind.id, provider: FixedProvider(kind: kind)) { TrainingWidgetView(entry: $0) }
        .configurationDisplayName(kind.name)
        .description(kind.about)
        .supportedFamilies(kind.families)
        .contentMarginsDisabled()
}

struct TodayWidget: Widget { var body: some WidgetConfiguration { fixed(.today) } }
struct RaceWidget: Widget { var body: some WidgetConfiguration { fixed(.race) } }
struct WeekWidget: Widget { var body: some WidgetConfiguration { fixed(.week) } }
struct PlanWidget: Widget { var body: some WidgetConfiguration { fixed(.plan) } }
struct ClimbWidget: Widget { var body: some WidgetConfiguration { fixed(.climb) } }

/// iOS 16 has no setups to choose from on the widget, so it follows the standard one.
struct StandardTrainingWidget: Widget { var body: some WidgetConfiguration { fixed(.training) } }

// MARK: iOS 17: named setups and arrows

@available(iOS 17.0, *)
struct SetupEntity: AppEntity {
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Setup"
    static var defaultQuery = SetupQuery()
    let id: String
    let name: String
    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }
}

@available(iOS 17.0, *)
struct SetupQuery: EntityQuery {
    private var all: [SetupEntity] {
        (WidgetSnapshot.read()?.named ?? []).map { SetupEntity(id: $0.id, name: $0.name) }
    }

    func entities(for identifiers: [String]) async throws -> [SetupEntity] { all.filter { identifiers.contains($0.id) } }
    func suggestedEntities() async throws -> [SetupEntity] { all }
}

@available(iOS 17.0, *)
struct TrainingWidgetIntent: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Training"
    static var description = IntentDescription("Choose a setup made in Race Day Dreams, or leave it empty for the standard one.")
    @Parameter(title: "Setup") var setup: SetupEntity?
}

/// Only remembers which page to show. It cannot start, finish or change training.
@available(iOS 17.0, *)
struct TurnPageIntent: AppIntent {
    static var title: LocalizedStringResource = "Turn widget page"
    static var isDiscoverable = false
    @Parameter(title: "Widget") var key: String
    @Parameter(title: "Page") var page: String

    init() {}

    init(key: String, page: String) {
        self.key = key
        self.page = page
    }

    func perform() async throws -> some IntentResult {
        if let page = WidgetPage(rawValue: page) { WidgetHolds.save(key, page, at: Date(), zone: .current) }
        return .result()
    }
}

@available(iOS 17.0, *)
struct SetupProvider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> TrainingEntry {
        TrainingTimeline.entry(WidgetSnapshot.read(), .training, named: nil, family: context.family, at: Date(), zone: .current)
    }

    func snapshot(for configuration: TrainingWidgetIntent, in context: Context) async -> TrainingEntry {
        TrainingTimeline.entry(WidgetSnapshot.read(), .training, named: configuration.setup?.id, family: context.family,
                               at: Date(), zone: .current)
    }

    func timeline(for configuration: TrainingWidgetIntent, in context: Context) async -> Timeline<TrainingEntry> {
        TrainingTimeline.build(.training, named: configuration.setup?.id, family: context.family)
    }
}

@available(iOS 17.0, *)
struct SetupTrainingWidget: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: TrainingKind.training.id, intent: TrainingWidgetIntent.self,
                               provider: SetupProvider()) { TrainingWidgetView(entry: $0) }
            .configurationDisplayName(TrainingKind.training.name)
            .description(TrainingKind.training.about)
            .supportedFamilies(TrainingKind.training.families)
            .contentMarginsDisabled()
    }
}

struct EarlierWidgets: WidgetBundle {
    var body: some Widget {
        StandardTrainingWidget()
        TodayWidget()
        RaceWidget()
        WeekWidget()
        PlanWidget()
        ClimbWidget()
    }
}

@available(iOS 17.0, *)
struct CurrentWidgets: WidgetBundle {
    var body: some Widget {
        SetupTrainingWidget()
        TodayWidget()
        RaceWidget()
        WeekWidget()
        PlanWidget()
        ClimbWidget()
    }
}

@main
enum TrainingWidgets {
    static func main() {
        if #available(iOS 17.0, *) { CurrentWidgets.main() } else { EarlierWidgets.main() }
    }
}
