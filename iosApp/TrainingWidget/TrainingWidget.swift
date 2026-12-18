import SwiftUI
import WidgetKit

struct TrainingEntry: TimelineEntry {
    let date: Date
    let day: WidgetDay
    var zone: TimeZone? = nil

    var displayDay: WidgetDay {
        guard let zone else { return day }
        return zone == .current ? day : .unavailable
    }

    static func sample(_ status: String = "UPCOMING", strengthOnly: Bool = false) -> Self {
        let run = WidgetCard(discipline: "RUNNING", id: "sample-run", date: 0,
                             day: status == "REST" ? "Tomorrow" : "Today",
                             title: "Intervals", principal: "6 × 800 m", detail: "4:15–4:25 /km",
                             signature: nil)
        let strength = WidgetCard(discipline: "STRENGTH", id: "sample-gym", date: 0,
                                  day: "Today", title: "Full body", principal: "3 × 35 s / side",
                                  detail: "6 exercises · ~43 min", signature: "Single-arm kettlebell suitcase hold")
        let cards = status == "NO_UPCOMING" ? [] : strengthOnly ? [strength] : status == "REST" ? [run] : [run, strength]
        return Self(date: .now, day: WidgetDay(date: 0, status: status, cards: cards))
    }
}

struct TrainingTimeline: TimelineProvider {
    func placeholder(in context: Context) -> TrainingEntry { .sample() }

    func getSnapshot(in context: Context, completion: @escaping (TrainingEntry) -> Void) {
        if context.isPreview { completion(.sample()); return }
        let instant = Date()
        let zone = TimeZone.current
        completion(TrainingEntry(date: instant,
                                 day: WidgetSnapshot.read()?.day(at: instant, zone: zone) ?? .unavailable,
                                 zone: zone))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<TrainingEntry>) -> Void) {
        let snapshot = WidgetSnapshot.read()
        let now = Date()
        let zone = TimeZone.current
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = zone
        let midnight = calendar.startOfDay(for: now)
        let dates = [now] + (1...3).compactMap { calendar.date(byAdding: .day, value: $0, to: midnight) }
        let entries = dates.map { date in
            TrainingEntry(date: date, day: snapshot?.day(at: date, zone: zone) ?? .unavailable, zone: zone)
        }
        // Committed changes ask WidgetCenter to reload. The timeline handles local midnight
        // independently, including DST. Its final entry discards expired cached content.
        completion(Timeline(entries: entries, policy: .never))
    }
}

struct TrainingWidgetView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.colorScheme) private var scheme
    @Environment(\.dynamicTypeSize) private var typeSize
    let entry: TrainingEntry

    private var medium: Bool { family == .systemMedium }
    private var dark: Bool { scheme == .dark }
    private var surface: Color { dark ? Color(red: 0.086, green: 0.090, blue: 0.165)
                                        : Color(red: 0.914, green: 0.918, blue: 0.957) }

    var body: some View {
        if #available(iOS 17.0, *) {
            content.containerBackground(for: .widget) { surface }
        } else {
            content.padding(8).background(surface)
        }
    }

    private var content: some View {
        let day = entry.displayDay
        let cards = Array(day.cards.prefix(medium ? 2 : 1))
        let status = cards.isEmpty ? nil : (day.status == "REST" || day.status == "COMPLETE" ? day.title : nil)
        return VStack(alignment: .leading, spacing: 5) {
            if cards.isEmpty {
                emptyTile(day)
            } else {
                if let status {
                    Text(status)
                        .font(.title2.weight(.bold))
                        .lineLimit(2)
                        .accessibilityHidden(true)
                }
                if medium {
                    HStack(alignment: .top, spacing: 5) {
                        ForEach(cards, id: \.id) { card in
                            Link(destination: WidgetContract.link(card)) {
                                sessionTile(card, status: status, wide: cards.count == 1)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                } else if let card = cards.first {
                    sessionTile(card, status: status, wide: false)
                }
            }
            Group {
                if !medium && typeSize.isAccessibilitySize {
                    Label("Race Day Dreams", systemImage: "flag.checkered").labelStyle(.iconOnly)
                } else {
                    Label("Race Day Dreams", systemImage: "flag.checkered")
                }
            }
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.secondary)
            .lineLimit(1)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .widgetURL(WidgetContract.link(medium ? nil : cards.first))
    }

    private func sessionTile(_ card: WidgetCard, status: String?, wide: Bool) -> some View {
        let discipline = TileDiscipline(rawValue: card.discipline) ?? .idle
        let colours = discipline.colours(dark: dark)
        let followUp = status != nil
        let heading = followUp ? "\(card.day) · \(card.disciplineLabel)" : "\(card.disciplineLabel) · \(card.day)"
        return VStack(alignment: .leading, spacing: 4) {
            Label(heading, systemImage: discipline.symbol)
                .font(.caption2.weight(.semibold))
                .foregroundStyle(colours.accent)
                .lineLimit(2, reservesSpace: medium && !wide)
                .widgetAccentable()
            if wide {
                HStack(spacing: 10) {
                    VStack(alignment: .leading, spacing: 4) {
                        workoutTitle(card, prominent: !followUp)
                        signature(card, accent: colours.accent)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    prescription(card, accent: colours.accent, wide: true, followUp: followUp)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(maxHeight: .infinity, alignment: .center)
            } else {
                workoutTitle(card, prominent: false)
                prescription(card, accent: colours.accent, wide: false, followUp: followUp)
                    .layoutPriority(1)
                signature(card, accent: colours.accent)
            }
        }
        .foregroundStyle(colours.ink)
        .padding(9)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background { tileBackground(discipline, colours: colours) }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(([status, card.disciplineLabel, card.day, card.title,
                              card.signature.map { "Signature exercise, \($0)" },
                              card.principal, card.detail].compactMap { $0 }
                                .filter { !$0.isEmpty }).joined(separator: ". "))
    }

    private func workoutTitle(_ card: WidgetCard, prominent: Bool) -> some View {
        Text(card.title)
            .font(prominent ? .headline : .subheadline.weight(.semibold))
            .lineLimit(2)
    }

    @ViewBuilder
    private func signature(_ card: WidgetCard, accent: Color) -> some View {
        if let signature = card.signature {
            VStack(alignment: .leading, spacing: 2) {
                Text("Signature exercise")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(accent)
                    .lineLimit(2)
                Text(signature)
                    .font(.footnote.weight(.semibold))
                    .lineLimit(4)
            }
        }
    }

    private func prescription(_ card: WidgetCard, accent: Color, wide: Bool, followUp: Bool) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            if !card.principal.isEmpty {
                Text(card.principal)
                    .font((followUp ? Font.subheadline : .title2).weight(.bold).monospacedDigit())
                    .foregroundStyle(accent)
                    .lineLimit(wide ? 3 : 2)
                    .minimumScaleFactor(0.8)
                    .widgetAccentable()
            }
            if !card.detail.isEmpty && !typeSize.isAccessibilitySize && (wide || (!followUp && card.signature == nil)) {
                Text(card.detail).font(.caption2).lineLimit(1)
            }
        }
    }

    private func emptyTile(_ day: WidgetDay) -> some View {
        let colours = TileDiscipline.idle.colours(dark: dark)
        return VStack(alignment: .leading, spacing: 4) {
            Image(systemName: TileDiscipline.idle.symbol)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(colours.accent)
                .accessibilityHidden(true)
            Text(day.title).font(.headline).lineLimit(2)
            Text(day.detail).font(.caption2).lineLimit(3)
        }
        .foregroundStyle(colours.ink)
        .padding(10)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .background { tileBackground(.idle, colours: colours) }
        .accessibilityElement(children: .combine)
    }

    private func tileBackground(_ discipline: TileDiscipline, colours: TileColours) -> some View {
        ZStack(alignment: .topTrailing) {
            LinearGradient(colors: [colours.start, colours.end],
                           startPoint: .bottomLeading, endPoint: .topTrailing)
            TileTrace(discipline: discipline)
                .stroke(colours.accent.opacity(dark ? 0.13 : 0.15), lineWidth: 1.25)
                .frame(width: 92, height: 92)
                .accessibilityHidden(true)
        }
        .clipShape(RoundedRectangle(cornerRadius: 13))
    }
}

private struct TileColours {
    let start: Color
    let end: Color
    let accent: Color
    let ink: Color
}

private enum TileDiscipline: String {
    case run = "RUNNING"
    case gym = "STRENGTH"
    case idle

    var symbol: String {
        switch self {
        case .run: return "figure.run"
        case .gym: return "dumbbell"
        case .idle: return "waveform.path"
        }
    }

    func colours(dark: Bool) -> TileColours {
        func colour(_ rgb: UInt32) -> Color {
            Color(red: Double((rgb >> 16) & 255) / 255,
                  green: Double((rgb >> 8) & 255) / 255,
                  blue: Double(rgb & 255) / 255)
        }
        let values: (UInt32, UInt32, UInt32, UInt32)
        switch self {
        case .run: values = dark ? (0x102F33, 0x154143, 0x91F1D1, 0xF1FFF9)
                                  : (0xD9F9EF, 0xA6E5D5, 0x075447, 0x12382F)
        case .gym: values = dark ? (0x231936, 0x493264, 0xE0C1FF, 0xFFF7FF)
                                  : (0xF2E9FF, 0xD9C6FF, 0x4B2D81, 0x2D184F)
        case .idle: values = dark ? (0x22223F, 0x393C5E, 0xD4C7FF, 0xF8F5FF)
                                   : (0xF4F2FF, 0xD9DDF7, 0x484578, 0x272643)
        }
        return TileColours(start: colour(values.0), end: colour(values.1),
                           accent: colour(values.2), ink: colour(values.3))
    }
}

private struct TileTrace: Shape {
    let discipline: TileDiscipline

    func path(in rect: CGRect) -> Path {
        func point(_ x: CGFloat, _ y: CGFloat) -> CGPoint {
            CGPoint(x: x * rect.width, y: y * rect.height)
        }
        var path = Path()
        switch discipline {
        case .run:
            for offset in [0.0, 0.13, 0.26] as [CGFloat] {
                path.move(to: point(0.35 + offset, 0))
                path.addCurve(to: point(0.52 + offset, 0.79),
                              control1: point(1.0 + offset, 0.04),
                              control2: point(1.07 + offset, 0.84))
                path.addQuadCurve(to: point(0.15 + offset, 1), control: point(0.24 + offset, 0.75))
            }
        case .gym:
            for scale in [1.0, 0.68] as [CGFloat] {
                let vertices: [(CGFloat, CGFloat)] = [(0, -0.29), (0.25, -0.15), (0.25, 0.15),
                                                        (0, 0.29), (-0.25, 0.15), (-0.25, -0.15)]
                path.addLines(vertices.map { point(0.68 + $0.0 * scale, 0.33 + $0.1 * scale) })
                path.closeSubpath()
            }
        case .idle:
            for offset in [0.0, 0.12, 0.24] as [CGFloat] {
                path.move(to: point(0, 0.58 + offset))
                path.addCurve(to: point(1, 0.58 + offset),
                              control1: point(0.36, 0.86 + offset),
                              control2: point(0.64, 0.25 + offset))
            }
        }
        return path
    }
}

@main
struct RaceDayTrainingWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetContract.kind, provider: TrainingTimeline()) {
            TrainingWidgetView(entry: $0)
        }
        .configurationDisplayName("Training ahead")
        .description("See what’s next in your running and strength programmes.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}

struct TrainingWidgetPreviews: PreviewProvider {
    static var previews: some View {
        Group {
            TrainingWidgetView(entry: .sample()).previewContext(WidgetPreviewContext(family: .systemSmall))
            TrainingWidgetView(entry: .sample(strengthOnly: true))
                .environment(\.colorScheme, .dark).previewContext(WidgetPreviewContext(family: .systemSmall))
            TrainingWidgetView(entry: .sample("REST")).previewContext(WidgetPreviewContext(family: .systemSmall))
            TrainingWidgetView(entry: .sample()).previewContext(WidgetPreviewContext(family: .systemMedium))
            TrainingWidgetView(entry: .sample("NO_UPCOMING")).previewContext(WidgetPreviewContext(family: .systemMedium))
        }
    }
}
