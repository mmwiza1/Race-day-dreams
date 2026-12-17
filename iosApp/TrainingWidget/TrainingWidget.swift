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
    let entry: TrainingEntry

    private var medium: Bool { family == .systemMedium }
    private var dark: Bool { scheme == .dark }
    private var surface: Color { dark ? Color(red: 0.11, green: 0.09, blue: 0.15) : Color(red: 0.97, green: 0.96, blue: 1) }
    private var tile: Color { dark ? Color.white.opacity(0.07) : Color.white.opacity(0.9) }

    var body: some View {
        if #available(iOS 17.0, *) {
            content.containerBackground(for: .widget) { surface }
        } else {
            content.padding(10).background(surface)
        }
    }

    private var content: some View {
        let day = entry.displayDay
        let cards = Array(day.cards.prefix(medium ? 2 : 1))
        return VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 4) {
                Image(systemName: "flag.checkered").widgetAccentable().accessibilityHidden(true)
                Text("Race Day Dreams").lineLimit(1)
                if medium { Spacer(minLength: 4) }
                if medium && ["REST", "COMPLETE"].contains(day.status) {
                    Text(day.title).lineLimit(1)
                }
            }
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.secondary)
            if !medium && ["REST", "COMPLETE"].contains(day.status) && !cards.isEmpty {
                Text(day.title).font(.caption2.weight(.semibold)).lineLimit(1)
            }
            if cards.isEmpty {
                VStack(alignment: .leading, spacing: 4) {
                    Text(day.title).font(.headline)
                    Text(day.detail).font(.caption2).foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                .padding(8)
                .accessibilityElement(children: .combine)
            } else if medium {
                HStack(spacing: 6) {
                    ForEach(cards, id: \.id) { card in
                        Link(destination: WidgetContract.link(card)) {
                            cardContent(card, wide: cards.count == 1)
                                .padding(8)
                                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                                .background(tile, in: RoundedRectangle(cornerRadius: 12))
                        }
                    }
                }
            } else if let card = cards.first {
                cardContent(card, wide: false)
                    .padding(6)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .widgetURL(WidgetContract.link(medium ? nil : cards.first))
    }

    private func cardContent(_ card: WidgetCard, wide: Bool) -> some View {
        let strength = card.discipline == "STRENGTH"
        let accent = strength ? (dark ? Color(red: 0.82, green: 0.74, blue: 1) : Color(red: 0.35, green: 0.27, blue: 0.58))
            : (dark ? Color(red: 0.51, green: 0.89, blue: 0.82) : Color(red: 0, green: 0.37, blue: 0.34))
        let detail = strength && !wide ? (card.detail.components(separatedBy: " · ").first ?? "") : card.detail
        return VStack(alignment: .leading, spacing: 2) {
            Label("\(card.disciplineLabel) · \(card.day)", systemImage: strength ? "dumbbell" : "figure.run")
                .font(.caption2.weight(.semibold))
                .foregroundStyle(accent)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .widgetAccentable()
            Text(card.title).font(.headline).lineLimit(card.signature == nil ? 2 : 1)
                .minimumScaleFactor(0.8)
            if let signature = card.signature {
                Text("Signature exercise").font(.caption2).foregroundStyle(.secondary)
                Text(signature).font(.caption.weight(.semibold)).lineLimit(2).minimumScaleFactor(0.85)
            }
            if !card.principal.isEmpty {
                Text(card.principal).font(.caption.weight(.semibold)).lineLimit(1).minimumScaleFactor(0.85)
            }
            if !detail.isEmpty {
                Text(detail).font(.caption2).foregroundStyle(.secondary).lineLimit(1)
            }
        }
        .foregroundStyle(.primary)
        .accessibilityElement(children: .combine)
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
