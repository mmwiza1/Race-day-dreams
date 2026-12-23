import SwiftUI
import XCTest

/// The widget's own files are compiled into this bundle, so its rules and drawing are tested on
/// the simulator without a Home Screen. This proves nothing about signing or App Group access.
@MainActor
final class TrainingWidgetTests: XCTestCase {
    private struct Shared: Decodable {
        struct Case: Decodable {
            let setup: String
            let date: Int
            let wide: Bool
            let seconds: Int
            let minute: Int
            let hold: String?
            let held: Int?
            let pin: String?
            let page: String
            let index: Int
            let pages: String
            let reason: String
            let spoken: String
        }

        let snapshot: WidgetSnapshot
        let cases: [Case]
        let palette: [String: [UInt32]]
    }

    private func shared() throws -> Shared {
        let url = try XCTUnwrap(Bundle(for: Self.self).url(forResource: "widget-snapshot-v2", withExtension: "json"))
        return try JSONDecoder().decode(Shared.self, from: Data(contentsOf: url))
    }

    func testPageRulesAndSpokenTextMatchTheApp() throws {
        let shared = try shared()
        XCTAssertGreaterThan(shared.cases.count, 80)
        for item in shared.cases {
            let setup = item.setup.isEmpty ? shared.snapshot.standard
                : try XCTUnwrap(shared.snapshot.named.first { $0.id == item.setup }).setup
            let day = try XCTUnwrap(shared.snapshot.day(item.date, zone: "Europe/London"))
            let hold = item.hold.flatMap(WidgetPage.init(rawValue:)).map {
                WidgetRules.Hold(page: $0, at: item.held ?? 0, day: item.date)
            }
            let shown = WidgetRules.show(shared.snapshot, day, setup, wide: item.wide, seconds: item.seconds,
                                         minute: item.minute, hold: hold, pinned: item.pin.flatMap(WidgetPage.init(rawValue:)))
            let label = "\(item.setup) \(item.date) \(item.wide) \(item.hold ?? "") \(item.pin ?? "")"
            XCTAssertEqual(shown.page.rawValue, item.page, label)
            XCTAssertEqual(shown.index, item.index, label)
            XCTAssertEqual(shown.pages.map(\.rawValue).joined(separator: ","), item.pages, label)
            XCTAssertEqual(shown.reason, item.reason, label)
            XCTAssertEqual(shown.scene.spoken(item.date), item.spoken, label)
        }
        XCTAssertNil(shared.snapshot.day(shared.cases[0].date, zone: "Asia/Tokyo"))
    }

    func testColoursMatchTheApp() throws {
        for (name, values) in try shared().palette {
            let parts = name.split(separator: ".")
            let tones = WidgetPalette.tones(String(parts[0]), dark: parts.count == 2)
            XCTAssertEqual([tones.main, tones.soft, tones.ink, tones.full, tones.full2], values, name)
        }
    }

    func testSharedGroupFollowsTheSigningTool() {
        XCTAssertEqual(WidgetContract.group(nil), "group.org.racedaydreams.ios.training")
        XCTAssertEqual(WidgetContract.group(["group.other", "group.org.racedaydreams.ios.training.TEAM"]),
                       "group.org.racedaydreams.ios.training.TEAM")
    }

    func testLinksOnlyOpenScreens() throws {
        let shared = try shared()
        for scene in shared.snapshot.scenes + shared.snapshot.races {
            let link = try XCTUnwrap(URLComponents(url: scene.url, resolvingAgainstBaseURL: false))
            XCTAssertEqual(link.scheme, "racedaydreams")
            XCTAssertEqual(link.host, "training-widget")
            XCTAssertTrue((link.queryItems ?? []).allSatisfy { ["discipline", "activity"].contains($0.name) })
        }
    }

    func testDatesFollowTheLocalDayAcrossClockChanges() throws {
        let zone = try XCTUnwrap(TimeZone(identifier: "Europe/London"))
        let summer = Date(timeIntervalSince1970: 1_774_744_200) // 29 March 2026, 00:30 GMT, before the change
        XCTAssertEqual(WidgetDates.text(WidgetDates.day(summer, zone: zone)), "Sun 29 Mar")
        XCTAssertEqual(WidgetDates.text(WidgetDates.day(summer.addingTimeInterval(23 * 3600), zone: zone)), "Mon 30 Mar")
    }

    private let sizes: [(String, CGFloat, CGFloat)] = [("small", 158, 158), ("medium", 338, 158), ("large", 338, 354)]

    /// Every page of every style must reach a step at which nothing is cut off.
    func testEveryPageFitsAtEveryTextSize() throws {
        let shared = try shared()
        let today = shared.cases[0].date
        let look = WidgetLook(accents: [:], appColours: false, dark: false, plain: false)
        var problems: [String] = []
        for style in ["STRIDE", "CLEAR", "AGENDA"] {
            for (index, scene) in (shared.snapshot.scenes + shared.snapshot.races).enumerated() {
                for (name, width, height) in sizes {
                    if case .plan = scene, name == "small" { continue }
                    for scale in [1.0, 1.35, 2.0, 3.1] as [CGFloat] {
                        for corner in [false, true] {
                            let paged = corner && width > 244 ? width - 48 : width
                            let fits = (0...6).contains { level in
                                let page = WidgetPageBody(scene: scene, style: style, today: today, look: look,
                                                          width: paged, height: height, level: level, simple: false,
                                                          scale: scale, corner: corner && width < 244, rail: corner && width > 244)
                                    .fixedSize(horizontal: false, vertical: true)
                                    .frame(width: paged)
                                return UIHostingController(rootView: page).sizeThatFits(
                                    in: CGSize(width: paged, height: 2_000)).height <= height + 0.5
                            }
                            if !fits { problems.append("\(style) page \(index) \(name) text x\(scale) arrows \(corner)") }
                        }
                    }
                }
            }
        }
        XCTAssertTrue(problems.isEmpty, "Cut off:\n" + problems.joined(separator: "\n"))
    }

    /// Native drawings of each style for review, kept with the test results.
    func testDrawsEveryStyle() throws {
        let shared = try shared()
        let today = shared.cases[0].date
        for style in ["STRIDE", "CLEAR", "AGENDA"] {
            for scheme in [ColorScheme.light, .dark] {
                for (label, text) in [("standard", DynamicTypeSize.large), ("largest", .accessibility5)] {
                    let sheet = Sheet(scenes: shared.snapshot.scenes + shared.snapshot.races, style: style, today: today)
                        .environment(\.colorScheme, scheme)
                        .environment(\.dynamicTypeSize, text)
                    let renderer = ImageRenderer(content: sheet)
                    renderer.scale = 2
                    let image = try XCTUnwrap(renderer.uiImage)
                    XCTAssertGreaterThan(image.size.height, 1_000)
                    let picture = XCTAttachment(image: image)
                    picture.name = "widget-\(style.lowercased())-\(scheme == .dark ? "dark" : "light")-\(label)"
                    picture.lifetime = .keepAlways
                    add(picture)
                }
            }
        }
    }

    private struct Sheet: View {
        let scenes: [WidgetScene]
        let style: String
        let today: Int

        private func widget(_ scene: WidgetScene, _ width: CGFloat, _ height: CGFloat, paged: Bool) -> some View {
            var setup = WidgetSetup()
            setup.style = style
            let plan: Bool = { if case .plan = scene { return true } else { return false } }()
            let pages: [WidgetPage] = [plan ? .weekPlan : .day, .run, .race]
            return WidgetPageView(shown: .init(page: pages[0], scene: scene, index: 0, pages: pages, reason: ""),
                                  setup: setup, accents: [:], today: today, arrow: paged ? { _, label in label } : nil)
                .frame(width: width, height: height)
                .clipShape(RoundedRectangle(cornerRadius: 24))
        }

        var body: some View {
            VStack(alignment: .leading, spacing: 14) {
                ForEach(scenes.indices, id: \.self) { index in
                    HStack(spacing: 14) {
                        if case .plan = scenes[index] {
                            widget(scenes[index], 338, 158, paged: false)
                            widget(scenes[index], 338, 354, paged: true)
                        } else {
                            widget(scenes[index], 158, 158, paged: false)
                            widget(scenes[index], 158, 158, paged: true)
                            widget(scenes[index], 338, 158, paged: false)
                            widget(scenes[index], 338, 158, paged: true)
                        }
                    }
                }
            }
            .padding(20)
            .background(Color(red: 0.56, green: 0.64, blue: 0.75))
        }
    }
}
