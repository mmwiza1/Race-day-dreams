import Foundation

enum WidgetContract {
    static let kind = "RaceDayDreamsTraining"
    static let appGroup = "group.org.racedaydreams.ios.training"
    static let fileName = "training-widget.json"
    static let maxBytes = 24 * 1024

    static var fileURL: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: appGroup)?
            .appendingPathComponent(fileName)
    }

    static func readBounded(_ url: URL) -> Data? {
        guard let handle = try? FileHandle(forReadingFrom: url) else { return nil }
        defer { try? handle.close() }
        guard let data = try? handle.read(upToCount: maxBytes + 1),
              data.count <= maxBytes else { return nil }
        return data
    }

    static func link(_ card: WidgetCard? = nil) -> URL {
        var components = URLComponents()
        components.scheme = "racedaydreams"
        components.host = "training-widget"
        if let card {
            components.queryItems = [
                .init(name: "discipline", value: card.discipline),
                .init(name: "activity", value: card.id)
            ]
        }
        return components.url ?? URL(string: "racedaydreams://training-widget")!
    }
}

struct WidgetCard: Decodable {
    let discipline: String
    let id: String
    let date: Int
    let day: String
    let title: String
    let principal: String
    let detail: String
    let signature: String?

    var disciplineLabel: String { discipline.lowercased().capitalized }
}

struct WidgetDay: Decodable {
    let date: Int
    let status: String
    let cards: [WidgetCard]

    static let unavailable = Self(date: 0, status: "UNAVAILABLE", cards: [])

    var title: String {
        switch status {
        case "REST": "Rest day"
        case "COMPLETE": "Training complete"
        case "PARTIAL": "Training partly done"
        case "ONBOARDING": "Set up your training"
        case "NO_PLAN": "No active programme"
        case "NO_UPCOMING": "No upcoming training"
        default: "Training unavailable"
        }
    }

    var detail: String {
        switch status {
        case "REST": "Your schedule is clear today."
        case "COMPLETE": "Today's scheduled training is done."
        case "PARTIAL": "Today's workout was finished early."
        case "ONBOARDING": "Open Race Day Dreams to get started."
        case "NO_PLAN": "Open Race Day Dreams to plan your training."
        case "NO_UPCOMING": "Review your schedule in Race Day Dreams."
        default: "Open Race Day Dreams to refresh."
        }
    }
}

struct WidgetSnapshot: Decodable {
    let version: Int
    let zone: String
    let days: [WidgetDay]

    static func read() -> Self? {
        guard let url = WidgetContract.fileURL,
              let data = WidgetContract.readBounded(url),
              let decoded = try? JSONDecoder().decode(Self.self, from: data),
              decoded.version == 1,
              decoded.days.count == 3,
              zip(decoded.days, decoded.days.dropFirst()).allSatisfy({ pair in
                  let (expected, overflow) = pair.0.date.addingReportingOverflow(1)
                  return !overflow && pair.1.date == expected
              }),
              decoded.days.allSatisfy({ day in
                  ["UPCOMING", "REST", "COMPLETE", "PARTIAL", "NO_PLAN", "NO_UPCOMING", "ONBOARDING",
                   "UNAVAILABLE"].contains(day.status) &&
                  day.cards.count <= 2 &&
                  day.cards.allSatisfy { card in
                      ["RUNNING", "STRENGTH", "BOULDERING"].contains(card.discipline) &&
                      card.date >= day.date && !card.id.isEmpty && card.id.count <= 256
                  }
              })
        else { return nil }
        return decoded
    }

    func day(at instant: Date, zone localZone: TimeZone) -> WidgetDay {
        guard zone == localZone.identifier else { return .unavailable }
        var local = Calendar(identifier: .gregorian)
        local.timeZone = localZone
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(secondsFromGMT: 0)!
        let components = local.dateComponents([.year, .month, .day], from: instant)
        guard let utcDay = utc.date(from: components) else { return .unavailable }
        let epochDay = Int(floor(utcDay.timeIntervalSince1970 / 86_400))
        return days.first { $0.date == epochDay } ?? .unavailable
    }
}
