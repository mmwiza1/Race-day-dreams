import SwiftUI

/// The three approved styles in SwiftUI: the same pages, sizes and order of what is dropped as
/// Android's `StrideWidget.kt`, `ClearWidget.kt` and `AgendaWidget.kt`. The app's Settings preview
/// and the widget extension both draw with this file.
struct WidgetPageView: View {
    /// Wraps an arrow in what the host can do: a button intent on iOS 17, or nothing in a preview.
    typealias Arrow = (_ step: Int, _ label: AnyView) -> AnyView

    let shown: WidgetRules.Shown
    let setup: WidgetSetup
    let accents: [String: String]
    let today: Int
    var arrow: Arrow?
    /// Tinted Home Screens and StandBy replace the colours, so only shape and weight may carry meaning.
    var plain = false
    @Environment(\.colorScheme) private var scheme
    @ScaledMetric(relativeTo: .body) private var scale: CGFloat = 1

    private var pager: Bool { arrow != nil && setup.arrows && setup.mode != "FIXED" && shown.pages.count > 1 }

    var body: some View {
        GeometryReader { space in
            let wide = space.size.width >= 244
            if pager && wide {
                HStack(spacing: 0) {
                    page(space.size.width - 48, space.size.height, rail: true)
                    rail(space.size.height)
                }
            } else {
                ZStack(alignment: .topTrailing) {
                    page(space.size.width, space.size.height, corner: pager)
                    if pager { corner(space.size.width) }
                }
            }
        }
    }

    private var look: WidgetLook {
        let dark = setup.appearance == "DARK" || (setup.appearance != "LIGHT" && scheme == .dark)
        return WidgetLook(accents: accents, appColours: setup.appColours, dark: dark, plain: plain)
    }

    private func page(_ width: CGFloat, _ height: CGFloat, corner: Bool = false, rail: Bool = false) -> some View {
        func at(_ level: Int, grow: CGFloat = 1) -> WidgetPageBody {
            WidgetPageBody(scene: shown.scene, style: setup.style, today: today, look: look, width: width,
                           height: height, level: level, simple: setup.simple, scale: scale, corner: corner, rail: rail,
                           grow: min(grow, scale))
        }
        // The first step whose whole content fits the height is used; the spoken text is always complete.
        // A large text setting is a request to read, so secondary words go before letters shrink.
        return Group {
            if scale > 1.35 {
                ViewThatFits(in: .vertical) {
                    at(1, grow: 2)
                    at(1, grow: 1.7)
                    at(1, grow: 1.5)
                    at(1)
                    at(2)
                    at(3)
                    at(4)
                    at(5)
                    at(6)
                }
            } else {
                ViewThatFits(in: .vertical) {
                    at(0)
                    at(1)
                    at(2)
                    at(3)
                    at(4)
                    at(5)
                    at(6)
                }
            }
        }
        .frame(width: width, height: height)
        .clipped()
        .accessibilityElement(children: WidgetPageBody.separate(shown.scene, setup.style, width) ? .contain : .ignore)
        .accessibilityLabel(shown.scene.spoken(today))
    }

    private var position: String { "\(shown.index + 1) of \(shown.pages.count)" }

    private func chevron(_ name: String, _ colour: Color, _ spoken: String) -> AnyView {
        AnyView(Image(systemName: name)
            .font(.system(size: 17, weight: .bold))
            .foregroundColor(colour)
            .frame(width: 48, height: 48)
            .contentShape(Rectangle())
            .accessibilityLabel("\(spoken), \(position)"))
    }

    @ViewBuilder
    private func corner(_ width: CGFloat) -> some View {
        let white = setup.style == "STRIDE" && shown.page != .weekPlan
        let colour = white ? look.white : look.ink
        if setup.marks {
            HStack(spacing: 4) {
                ForEach(0..<shown.pages.count, id: \.self) { index in
                    Capsule().fill(colour.opacity(index == shown.index ? 1 : 0.35)).frame(height: 3)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .frame(width: width)
            .accessibilityHidden(true)
        }
        if let arrow { arrow(1, chevron("chevron.right", colour, "Next page")).padding(.top, 5) }
    }

    @ViewBuilder
    private func rail(_ height: CGFloat) -> some View {
        VStack(spacing: 0) {
            if let arrow { arrow(-1, chevron("chevron.left", look.ink, "Previous page")) }
            Spacer(minLength: 0)
            if setup.marks {
                VStack(spacing: 3) {
                    ForEach(0..<shown.pages.count, id: \.self) { index in
                        if index == shown.index {
                            Circle().fill(look.ink).frame(width: 7, height: 7)
                        } else {
                            Circle().strokeBorder(look.muted, lineWidth: 1.5).frame(width: 7, height: 7)
                        }
                    }
                }
                .accessibilityHidden(true)
            }
            Spacer(minLength: 0)
            if let arrow { arrow(1, chevron("chevron.right", look.ink, "Next page")) }
        }
        .frame(width: 48, height: height)
        .background(look.strip)
    }
}

struct WidgetLook {
    let accents: [String: String]
    let appColours: Bool
    let dark: Bool
    let plain: Bool

    private func colour(_ rgb: UInt32) -> Color {
        Color(red: Double((rgb >> 16) & 255) / 255, green: Double((rgb >> 8) & 255) / 255, blue: Double(rgb & 255) / 255)
    }

    private func tones(_ sport: WidgetSport) -> WidgetPalette.Tones {
        WidgetPalette.tones(WidgetPalette.accent(sport, accents, appColours: appColours), dark: dark)
    }

    func main(_ sport: WidgetSport) -> Color { plain ? .primary : colour(tones(sport).main) }
    func soft(_ sport: WidgetSport) -> Color { plain ? .primary.opacity(0.15) : colour(tones(sport).soft) }
    func on(_ sport: WidgetSport) -> Color { plain ? .primary : colour(tones(sport).ink) }

    func full(_ sport: WidgetSport) -> LinearGradient {
        let tone = tones(sport)
        return LinearGradient(colors: plain ? [.primary.opacity(0.12), .primary.opacity(0.2)]
                              : [colour(tone.full2), colour(tone.full)],
                              startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    var white: Color { plain ? .primary : .white }
    var dim: Color { plain ? .primary : colour(0xE9F1F2) }
    var surface: Color { plain ? .clear : colour(dark ? 0x15162A : 0xFAFAFF) }
    var ink: Color { plain ? .primary : colour(dark ? 0xF4F2FF : 0x1D1D33) }
    var muted: Color { plain ? .secondary : colour(dark ? 0xBDBCD6 : 0x545670) }
    var line: Color { plain ? .primary.opacity(0.25) : colour(dark ? 0x383A58 : 0xD6D8E6) }
    var strip: Color { plain ? .primary.opacity(0.1) : colour(dark ? 0x23253E : 0xECEDF6) }
    /// A mark on a filled circle: the surface colour, or a hole when the system recolours everything.
    var tick: Color { plain ? .black : surface }
}

enum WidgetFace { case body, medium, bold, tight }

/// One page at one fitting step.
struct WidgetPageBody: View {
    let scene: WidgetScene
    let style: String
    let today: Int
    let look: WidgetLook
    let width: CGFloat
    let height: CGFloat
    let level: Int
    let simple: Bool
    let scale: CGFloat
    let corner: Bool
    let rail: Bool
    /// How far small text may grow past its usual cap, for a large text setting.
    var grow: CGFloat = 1

    private var detail: Bool { level < 1 && !simple }
    private var also: Bool { level < 2 }
    private var header: Bool { level < 3 }
    private var shrink: CGFloat { [1, 1, 1, 1, 0.85, 0.72, 0.62][min(level, 6)] }
    private var large: Bool { scale >= 1.5 }
    private var wide: Bool { width >= 244 }
    private var tall: Bool { height >= 280 }
    private var short: Bool { height < 140 }

    static func separate(_ scene: WidgetScene, _ style: String, _ width: CGFloat) -> Bool {
        guard style == "STRIDE", width >= 244, case .day(let day) = scene else { return false }
        return day.items.count > 1 && !day.left.isEmpty
    }

    var body: some View {
        content.frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    @ViewBuilder
    private var content: some View {
        switch style {
        case "CLEAR": clear
        case "AGENDA": agenda
        default: stride
        }
    }

    // MARK: Parts

    /// `cap` limits growth in points: a widget cannot scroll.
    @ViewBuilder
    private func text(_ value: String, _ size: CGFloat, _ colour: Color, _ face: WidgetFace = .body, cap: CGFloat? = nil,
                      wraps: Bool = false, centre: Bool = false) -> some View {
        if !value.isEmpty {
            // Numbers are already large, so only words grow by the full amount.
            let usual = cap ?? size * 1.35
            let most = size > 20 ? usual : max(usual, min(size * grow, 28))
            let points = max(11, min(size * scale, most) * shrink)
            let weight: Font.Weight = face == .body ? .regular : face == .medium ? .medium : .bold
            Text(value)
                .font(face == .tight ? .system(size: points, weight: weight).width(.condensed)
                    : .system(size: points, weight: weight))
                .foregroundColor(colour)
                .lineLimit(wraps ? nil : 1)
                .minimumScaleFactor(wraps ? 1 : 0.6)
                .multilineTextAlignment(centre ? .center : .leading)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private func icon(_ name: String, _ size: CGFloat, _ colour: Color, filled: Color? = nil, ring: Color? = nil,
                      pad: CGFloat = 0) -> some View {
        ZStack {
            if let filled { Circle().fill(filled) }
            if let ring { Circle().strokeBorder(ring, lineWidth: 2) }
            Image(systemName: name).resizable().scaledToFit().foregroundColor(colour).padding(pad)
        }
        .frame(width: size, height: size)
    }

    private func symbol(_ sport: WidgetSport) -> String {
        switch sport {
        case .run: return "figure.run"
        case .gym: return "dumbbell.fill"
        case .climb: return "mountain.2.fill"
        case .race: return "flag.fill"
        case .idle: return "moon.fill"
        }
    }

    private func symbol(_ mark: WidgetMark) -> String { mark == .partly ? "circle.lefthalf.filled" : "checkmark" }

    private func symbol(_ day: WidgetDayScene) -> String {
        !day.items.isEmpty ? "checkmark" : day.message.isEmpty ? "moon.fill" : "flag.fill"
    }

    @ViewBuilder
    private func bar(_ value: Double, _ of: Double, _ colour: Color, _ track: Color) -> some View {
        if of > 0 {
            GeometryReader { space in
                ZStack(alignment: .leading) {
                    Capsule().fill(track)
                    Capsule().fill(colour).frame(width: space.size.width * min(1, max(0, value / of)))
                }
            }
            .frame(height: 8)
        }
    }

    private var gap: some View { Spacer(minLength: 0) }

    private func count(_ days: Int) -> String { days == 0 ? "Race day" : days == 1 ? "1 day" : "\(days) days" }

    private func inset(_ points: CGFloat) -> EdgeInsets {
        EdgeInsets(top: corner ? points + 4 : points, leading: points, bottom: points, trailing: points)
    }

    private var rows: Int { detail ? 5 : also ? 4 : 3 }

    /// Filled is done, outlined is planned.
    private func strip(_ cells: [WidgetPlanScene.Cell]) -> some View {
        HStack(alignment: .top, spacing: 0) {
            ForEach(cells, id: \.date) { cell in
                let marks = Array(cell.shown(today).prefix(3))
                let size: CGFloat = short || marks.count > 1 ? 16 : 20
                VStack(spacing: 2) {
                    text(cell.letter, 11, cell.date == today ? look.ink : look.muted, .medium, cap: 13)
                    if detail { text("\(cell.number)", 15, look.ink, .medium, cap: 17) }
                    if marks.isEmpty { icon("moon.fill", 20, look.muted, pad: 5) }
                    ForEach(marks.indices, id: \.self) { index in
                        let mark = marks[index]
                        if mark.mark.finished {
                            icon(symbol(mark.mark), size, look.tick, filled: look.main(mark.sport), pad: 4)
                        } else {
                            icon(symbol(mark.sport), size, look.main(mark.sport), ring: look.main(mark.sport), pad: 4)
                        }
                    }
                }
                .padding(.vertical, short ? 1 : 5)
                .frame(maxWidth: .infinity)
                .background(cell.date == today ? look.strip : .clear, in: RoundedRectangle(cornerRadius: 14))
            }
        }
    }

    private func planHead(_ plan: WidgetPlanScene, bold: Bool) -> some View {
        HStack {
            text(plan.title, bold ? 16 : 14, look.ink, bold ? .bold : .medium, cap: bold ? 18 : 17)
            Spacer(minLength: 4)
            if header || !bold { text(plan.summary(today), 12, look.muted, cap: 15) }
        }
    }

    // MARK: Stride

    @ViewBuilder
    private var stride: some View {
        switch scene {
        case .day(let day) where Self.separate(scene, style, width): split(day)
        case .plan(let plan): stridePlan(plan)
        default:
            VStack(alignment: .leading, spacing: 0) {
                switch scene {
                case .day(let day): strideDay(day)
                case .race(let race): strideRace(race)
                case .week(let week): strideWeek(week)
                case .climb(let climb): strideClimb(climb)
                case .plan: EmptyView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            .padding(inset(short ? 11 : 15))
            .background(look.full(scene.sport))
        }
    }

    private func split(_ day: WidgetDayScene) -> some View {
        let items = Array(day.items.prefix(3))
        return HStack(spacing: 0) {
            ForEach(items.indices, id: \.self) { index in
                let item = items[index]
                Link(destination: item.url) {
                    VStack(alignment: .leading, spacing: 0) { strideTile(item, tiny: items.count > 2) }
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                        .padding(.horizontal, 12)
                        .padding(.vertical, short ? 9 : 14)
                        .background {
                            if item.mark.finished { look.soft(item.sport) } else { look.full(item.sport) }
                        }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(item.spoken(today))
                .accessibilityAddTraits(.isLink)
            }
        }
    }

    @ViewBuilder
    private func strideHead(_ image: String, _ label: String, _ on: Color? = nil, more: Int = 0) -> some View {
        if header {
            HStack(spacing: 6) {
                icon(image, 16, on ?? look.white)
                text(more > 0 ? "\(label.components(separatedBy: " ·")[0]) +\(more)" : label, 12, on ?? look.white,
                     .medium, cap: 14)
            }
            .padding(.trailing, corner ? 28 : 0)
        }
    }

    @ViewBuilder
    private func strideTile(_ item: WidgetItem, narrow: Bool = true, tiny: Bool = false, more: Int = 0) -> some View {
        let done = item.mark.finished
        let on = done ? look.on(item.sport) : look.white
        let dim = done ? look.on(item.sport) : look.dim
        strideHead(done ? symbol(item.mark) : symbol(item.sport),
                   item.mark != .planned ? item.mark.label
                       : narrow ? item.sport.short : "\(item.sport.label) · \(item.day(today))", on, more: more)
        gap
        let words = item.sport == .gym || item.sport == .race || item.figure.isEmpty
        if words {
            let climb = item.sport == .climb && !item.detail.isEmpty
            text(climb ? item.detail : item.title, tiny ? 15 : 19, on, .bold, cap: tiny ? 16 : 21, wraps: true)
            text(item.figure, tiny ? 15 : 19, dim, .tight, cap: tiny ? 16 : 22).padding(.top, 4)
        } else {
            let long = item.figure.count > 6
            text(item.title, tiny ? 14 : 16, on, .medium, cap: 18)
            text(item.figure, tiny ? 26 : long ? 30 : 42, on, .tight, cap: tiny ? 26 : long ? 32 : 48)
        }
        if detail && !tiny && !done && (!words || item.sport != .climb) {
            text(item.sport == .gym ? item.context : item.detail, 12, dim, wraps: true).padding(.top, 4)
        }
    }

    @ViewBuilder
    private func strideDay(_ day: WidgetDayScene) -> some View {
        if let lead = day.left.first {
            if wide {
                strideHead(symbol(lead.sport), "\(lead.sport.label) · \(lead.day(today))")
                gap
                if lead.sport == .gym || lead.sport == .race {
                    text(lead.title, 24, look.white, .bold, cap: 27, wraps: true)
                    text(lead.figure, 22, look.dim, .tight, cap: 25).padding(.top, 4)
                } else {
                    text(lead.title, 17, look.white, .medium, cap: 20)
                    text(lead.figure, short ? 38 : 50, look.white, .tight, cap: short ? 38 : 56)
                }
                if detail { text(joined(lead.context, lead.detail), 13, look.dim).padding(.top, 4) }
            } else {
                strideTile(lead, narrow: corner, more: also ? 0 : day.left.count - 1)
                if also, let other = day.items.first(where: { $0.sport != lead.sport || $0.title != lead.title }) {
                    let name = other.sport.label
                    text(day.items.count > 2 ? "+ \(day.items.count - 1) more"
                         : other.mark == .done ? "\(name) done ✓"
                         : other.mark == .partly ? "\(name) partly done" : "+ \(name)", 12, look.white, .medium)
                        .padding(.top, 6)
                }
            }
        } else {
            strideHead(symbol(day), day.message.isEmpty || corner ? "Today" : "Race Day Dreams")
            gap
            text(day.headline.replacingOccurrences(of: " today", with: ""), short ? 20 : 26, look.white, .bold,
                 cap: 30, wraps: true)
            if also { text(day.follow(today), 13, look.dim, cap: 16, wraps: true).padding(.top, 4) }
        }
    }

    @ViewBuilder
    private func strideRace(_ race: WidgetRaceScene) -> some View {
        let days = race.days(today)
        strideHead("flag.fill", wide ? "\(race.distance) · \(race.dateText)" : race.dateText)
        gap
        if days == 0 {
            text("Race day", short ? 28 : 38, look.white, .tight, cap: 42)
            text(race.name, wide ? 19 : 15, look.white, .bold, cap: 21, wraps: true)
        } else if wide {
            HStack(spacing: 12) {
                text("\(days)", 68, look.white, .tight, cap: 74).layoutPriority(1)
                VStack(alignment: .leading, spacing: 0) {
                    text(days == 1 ? "day to" : "days to", 14, look.dim, cap: 16)
                    text(race.name, 19, look.white, .bold, cap: 21, wraps: true)
                }
            }
        } else {
            HStack(alignment: .firstTextBaseline, spacing: 6) {
                text("\(days)", short ? 36 : 54, look.white, .tight, cap: 60)
                text(days == 1 ? "day" : "days", 15, look.dim, .medium, cap: 17)
            }
            text(race.name, 15, look.white, .bold, cap: 17, wraps: true)
        }
    }

    @ViewBuilder
    private func strideWeek(_ week: WidgetWeekScene) -> some View {
        strideHead(symbol(week.sport), wide ? week.name : "This week")
        gap
        HStack(alignment: .firstTextBaseline, spacing: 6) {
            text(week.done, short ? 34 : wide ? 54 : 44, look.white, .tight, cap: short ? 34 : wide ? 58 : 48)
                .layoutPriority(1)
            text(wide ? "\(week.unit) \(week.target)".trimmingCharacters(in: .whitespaces)
                 : detail ? week.unit : week.brief, 15, look.white, .medium, cap: 18)
        }
        bar(week.value, week.of, look.white, look.white.opacity(0.25)).padding(.top, 6)
        if detail {
            text(wide ? joined(week.sessions, week.next) : week.target.isEmpty ? week.sessions : week.target, 13,
                 look.dim).padding(.top, 8)
        }
    }

    private func stridePlan(_ plan: WidgetPlanScene) -> some View {
        VStack(spacing: 0) {
            VStack(spacing: 8) {
                planHead(plan, bold: true)
                if !tall { gap }
                strip(plan.cells)
                if !tall { gap }
            }
            .padding(short ? 10 : 14)
            if tall {
                let items = Array(plan.ahead(today).prefix(rows))
                ForEach(items.indices, id: \.self) { index in
                    let item = items[index]
                    let done = item.mark.finished
                    let on = done ? look.on(item.sport) : look.white
                    HStack(spacing: 10) {
                        icon(done ? symbol(item.mark) : symbol(item.sport), 20, on)
                        text("\(item.dayName(today)) · \(item.title)", 15, on, .bold, cap: 17, wraps: true)
                        Spacer(minLength: 0)
                        text(item.said, 17, on, .tight, cap: 19).layoutPriority(1)
                    }
                    .padding(.horizontal, 15)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background { if done { look.soft(item.sport) } else { look.full(item.sport) } }
                }
                if items.isEmpty { gap }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(look.surface)
    }

    @ViewBuilder
    private func strideClimb(_ climb: WidgetClimbScene) -> some View {
        strideHead("mountain.2.fill", climb.last.isEmpty ? "Bouldering" : wide ? "Last climb · \(climb.last)" : "Last climb")
        gap
        HStack(alignment: .bottom, spacing: 10) {
            VStack(alignment: .leading, spacing: 0) {
                if climb.last.isEmpty {
                    text(climb.lead, 20, look.white, .bold, cap: 24, wraps: true)
                } else {
                    HStack(alignment: .firstTextBaseline, spacing: 6) {
                        text("\(climb.sends)", short ? 38 : 54, look.white, .tight, cap: short ? 38 : 58)
                        text(climb.sends == 1 ? "send" : "sends", 16, look.dim, .medium, cap: 18)
                    }
                }
                if detail { text(climb.detail, 13, look.dim, wraps: true).padding(.top, 2) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if wide && also && (!climb.projects.isEmpty || (!climb.next.isEmpty && !climb.last.isEmpty)) {
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(climb.projects.prefix(short ? 1 : 2), id: \.id) { project in
                        text(project.name, 15, look.white, .bold, cap: 17)
                        text(project.attempts, 13, look.dim, cap: 15).padding(.bottom, 6)
                    }
                    if !climb.next.isEmpty && !climb.last.isEmpty {
                        text("Next: \(climb.next)", 13, look.white, .medium, cap: 15)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    // MARK: Clear

    private var clear: some View {
        VStack(alignment: .leading, spacing: 0) {
            switch scene {
            case .day(let day): clearDay(day)
            case .race(let race): clearRace(race)
            case .week(let week): clearWeek(week)
            case .plan(let plan): clearPlan(plan)
            case .climb(let climb): clearClimb(climb)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .padding(inset(short ? 10 : 14))
        .background(look.surface)
    }

    private func chip(_ image: String, _ sport: WidgetSport, _ size: CGFloat, pad: CGFloat) -> some View {
        icon(image, size, look.main(sport), filled: look.soft(sport), pad: pad)
    }

    @ViewBuilder
    private func clearHead(_ sport: WidgetSport, _ label: String) -> some View {
        if header {
            HStack(spacing: 8) {
                chip(symbol(sport), sport, short ? 20 : 28, pad: short ? 4 : 6)
                text(label, 12, look.muted, .medium, cap: 15)
            }
            .padding(.trailing, corner ? 28 : 0)
        }
    }

    private func clearLine(_ item: WidgetItem, day: Bool = false) -> some View {
        let done = item.mark.finished
        let size: CGFloat = short || day ? 24 : 28
        return HStack(spacing: 10) {
            if done { icon(symbol(item.mark), size, look.tick, filled: look.main(item.sport), pad: 6) }
            else { chip(symbol(item.sport), item.sport, size, pad: 5) }
            text((day ? "\(item.dayName(today)) · " : "") + item.title, day ? 14 : 16, done ? look.muted : look.ink,
                 .medium, cap: 18, wraps: true)
            Spacer(minLength: 0)
            text(item.said, day ? 14 : 17, done ? look.muted : look.main(item.sport), .tight, cap: 19).layoutPriority(1)
        }
        .padding(.vertical, short ? 2 : day ? 4 : 6)
    }

    @ViewBuilder
    private func clearDay(_ day: WidgetDayScene) -> some View {
        if let lead = day.left.first {
            if wide && day.items.count > 1 {
                if day.items.count < 3 && header {
                    text(day.left.count == day.items.count ? "Today" : "Today · \(day.left.count) left", 12, look.muted,
                         .medium, cap: 15)
                }
                gap
                ForEach(Array(day.items.prefix(3).indices), id: \.self) { clearLine(day.items[$0]) }
                gap
            } else {
                let gym = lead.sport == .gym
                clearHead(lead.sport, !wide && lead.mark == .eased ? "Eased today"
                          : corner ? lead.sport.short : "\(lead.sport.label) · \(lead.day(today))")
                gap
                text(lead.title, wide ? 20 : gym ? 18 : 15, look.ink, .medium, cap: wide ? 23 : short ? 16 : 20, wraps: true)
                text(lead.figure, wide ? (gym ? 24 : 38) : gym ? 18 : short ? 26 : 32, look.main(lead.sport), .tight,
                     cap: wide ? (gym ? 27 : 42) : gym ? 21 : 36)
                if detail {
                    text(wide ? joined(lead.context, lead.detail)
                         : gym && !lead.context.isEmpty ? lead.context : lead.detail, wide ? 13 : 12, look.muted, wraps: true)
                        .padding(.top, 3)
                }
                let others = day.items.count - 1
                if !wide && others > 0 && also {
                    text(others > 1 ? "\(others) more today"
                         : day.items.first(where: { $0.sport != lead.sport }).map {
                             $0.sport.label + ($0.mark.finished ? " \($0.mark.label.lowercased())" : " too")
                         } ?? "1 more today", 12, look.muted).padding(.top, 8)
                }
            }
        } else {
            if header { chip(symbol(day), .idle, 28, pad: 6) }
            gap
            text(day.headline, short ? 18 : 22, look.ink, .medium, cap: 25, wraps: true)
            if also { text(day.follow(today), 13, look.muted, cap: 16, wraps: true).padding(.top, 4) }
        }
    }

    @ViewBuilder
    private func clearRace(_ race: WidgetRaceScene) -> some View {
        let days = race.days(today)
        if wide && days > 0 {
            HStack(spacing: 18) {
                VStack(spacing: 0) {
                    text("\(days)", 52, look.main(.race), .tight, cap: 60)
                    text(days == 1 ? "day to go" : "days to go", 13, look.muted, .medium, cap: 15)
                }
                .fixedSize(horizontal: true, vertical: false)
                VStack(alignment: .leading, spacing: 4) {
                    text(race.name, 18, look.ink, .medium, cap: 21, wraps: true)
                    text("\(race.distance) · \(race.dateText)", 13, look.muted, cap: 16, wraps: true)
                    if detail { text(race.week(today), 13, look.muted) }
                }
            }
            .frame(maxHeight: .infinity)
        } else {
            clearHead(.race, race.dateText)
            gap
            text(count(days), short ? 26 : 34, look.main(.race), .tight, cap: 38)
            text(race.name, 15, look.ink, .medium, cap: 18, wraps: true)
        }
    }

    @ViewBuilder
    private func clearWeek(_ week: WidgetWeekScene) -> some View {
        clearHead(week.sport, wide ? week.name : "This week")
        gap
        if wide {
            HStack(alignment: .firstTextBaseline, spacing: 6) {
                text(week.done, 40, look.main(week.sport), .tight, cap: 46).layoutPriority(1)
                text("\(week.unit) \(week.target)".trimmingCharacters(in: .whitespaces), 14, look.ink, .medium, cap: 17)
            }
        } else {
            text("\(week.done) \(week.unit)", 30, look.main(week.sport), .tight, cap: 34)
            text(week.target, 13, look.ink, .medium, cap: 16)
        }
        bar(week.value, week.of, look.main(week.sport), look.soft(week.sport)).padding(.top, 8)
        if detail {
            HStack {
                text(wide && week.sport == .run && week.of > 0 ? "\(week.sessions) done" : week.sessions, wide ? 13 : 12,
                     look.muted)
                Spacer(minLength: 4)
                if wide { text(week.next, 13, look.muted) }
            }
            .padding(.top, 8)
        }
    }

    @ViewBuilder
    private func clearPlan(_ plan: WidgetPlanScene) -> some View {
        planHead(plan, bold: false)
        gap
        strip(plan.cells)
        gap
        if tall {
            Rectangle().fill(look.line).frame(height: 1).padding(.bottom, 6)
            let items = Array(plan.ahead(today).prefix(rows))
            ForEach(items.indices, id: \.self) { clearLine(items[$0], day: true) }
        }
    }

    @ViewBuilder
    private func clearClimb(_ climb: WidgetClimbScene) -> some View {
        clearHead(.climb, wide ? "Bouldering · \(climb.lastText)" : climb.lastText)
        gap
        if wide {
            HStack(spacing: 10) {
                VStack(alignment: .leading, spacing: 2) {
                    if !climb.last.isEmpty { text(climb.sendText, 28, look.main(.climb), .tight, cap: 32) }
                    if detail { text(climb.detail, 12, look.muted) }
                    if !climb.next.isEmpty { text("Next: \(climb.next)", 13, look.ink, .medium, cap: 16).padding(.top, 4) }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if !climb.projects.isEmpty {
                    VStack(alignment: .leading, spacing: 0) {
                        ForEach(climb.projects, id: \.id) { project in
                            text(project.name, 14, look.ink, .medium, cap: 17)
                            text(project.attempts, 12, look.muted, cap: 15).padding(.bottom, 6)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        } else {
            text(climb.lead, 28, look.main(.climb), .tight, cap: 32, wraps: true)
            if detail { text(climb.detail, 12, look.muted, wraps: true).padding(.top, 2) }
        }
        gap
    }

    // MARK: Agenda

    private var isPlan: Bool { if case .plan = scene { return true } else { return false } }

    @ViewBuilder
    private var agenda: some View {
        if wide && !isPlan {
            HStack(spacing: 0) {
                VStack(spacing: 1) {
                    let side = agendaSide
                    text(side.0, 13, look.on(scene.sport), .medium, cap: 15)
                    text(side.1, 38, look.on(scene.sport), .tight, cap: 42)
                    text(side.2, 12, look.on(scene.sport), .medium, cap: 14, wraps: true, centre: true)
                }
                .padding(.horizontal, 8)
                .frame(width: 96)
                .frame(maxHeight: .infinity)
                .background(look.soft(scene.sport))
                VStack(alignment: .leading, spacing: 0) { agendaMain }
                    .padding(.horizontal, 14)
                    .padding(.vertical, short ? 8 : 12)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            }
            .background(look.surface)
        } else {
            VStack(alignment: .leading, spacing: 0) { agendaSmall }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                .padding(inset(short ? 10 : 13))
                .background(look.surface)
        }
    }

    private var agendaSide: (String, String, String) {
        switch scene {
        case .day(let day):
            let date = day.items.first?.date ?? today
            let parts = WidgetDates.text(date).components(separatedBy: " ")
            let done = day.items.count - day.left.count
            return (parts[0], parts[1], day.items.isEmpty || date != today ? parts[2] : "\(done) of \(day.items.count) done")
        case .race(let race):
            let days = race.days(today)
            return days == 0 ? ("", "Go", "Race day") : ("", "\(days)", days == 1 ? "day to go" : "days to go")
        case .week(let week):
            return ("This week", week.done, week.sport == .run ? week.unit
                    : "\(week.unit) \(week.target)".trimmingCharacters(in: .whitespaces))
        case .climb(let climb):
            return climb.last.isEmpty ? ("", "–", "No climbs yet")
                : ("Last climb", "\(climb.sends)", climb.sends == 1 ? "send" : "sends")
        case .plan: return ("", "", "")
        }
    }

    private func entry(_ item: WidgetItem, big: Bool, day: Bool = false) -> some View {
        let done = item.mark.finished
        let colour = look.main(item.sport)
        return HStack(spacing: 9) {
            if header {
                if done { icon(symbol(item.mark), 24, look.tick, filled: colour, pad: 5) }
                else { icon(item.mark == .eased ? "arrow.down" : symbol(item.sport), 24, colour, ring: colour, pad: 5) }
            }
            VStack(alignment: .leading, spacing: 1) {
                text((day ? "\(item.dayName(today)) · " : "") + item.title, big ? 17 : 14, done ? look.muted : look.ink,
                     .medium, cap: big ? 20 : 16, wraps: true)
                text(done ? item.mark.label : item.figure.isEmpty ? item.detail : item.figure, big ? 20 : 14,
                     done ? look.muted : colour, .tight, cap: big ? 24 : 17, wraps: true)
                if big && detail && !item.figure.isEmpty {
                    text(joined(item.context, item.detail), 12, look.muted, wraps: true)
                } else if item.mark == .eased && detail {
                    text("Eased", 12, look.muted)
                }
            }
        }
        .padding(.vertical, short || day ? 3 : 5)
    }

    @ViewBuilder
    private var agendaMain: some View {
        switch scene {
        case .day(let day):
            if day.left.isEmpty {
                text(day.headline, 20, look.ink, .medium, cap: 23, wraps: true)
                text(day.follow(today), 13, look.muted, cap: 16, wraps: true).padding(.top, 4)
            } else {
                let items = Array(day.items.prefix(short ? 2 : 3))
                ForEach(items.indices, id: \.self) { entry(items[$0], big: day.items.count == 1) }
            }
        case .race(let race):
            text(race.name, 18, look.ink, .medium, cap: 20, wraps: true)
            text("\(race.distance) · \(race.dateText)", 13, look.muted, cap: 15, wraps: true).padding(.top, 4)
            if detail { text(joined(race.priority, race.week(today)), 13, look.muted).padding(.top, 2) }
        case .week(let week):
            let run = week.sport == .run && !week.target.isEmpty
            text(run ? week.target : week.sessions, 15, look.ink, .medium, cap: 18)
            bar(week.value, week.of, look.main(week.sport), look.soft(week.sport)).padding(.top, 8)
            if run { text("\(week.sessions) done", 13, look.muted, cap: 16).padding(.top, 8) }
            if detail { text(week.next, 13, look.muted).padding(.top, 3) }
        case .climb(let climb):
            ForEach(climb.projects, id: \.id) { project in
                text(project.name, 14, look.ink, .medium, cap: 17)
                text(project.attempts, 12, look.muted, cap: 15).padding(.bottom, 5)
            }
            if climb.projects.isEmpty { text(joined(climb.last, climb.detail), 14, look.ink, cap: 17, wraps: true) }
            if !climb.next.isEmpty { text("Next: \(climb.next)", 13, look.main(.climb), .medium, cap: 15) }
        case .plan: EmptyView()
        }
    }

    private func date(_ value: String) -> some View { text(value, 12, look.muted, .medium, cap: 14) }

    @ViewBuilder
    private var agendaSmall: some View {
        switch scene {
        case .day(let day):
            if also { date(WidgetDates.text(day.items.first?.date ?? today)) }
            gap
            if let lead = day.left.first {
                if short || large { entry(lead, big: true) } else {
                    let items = Array(day.items.prefix(3))
                    ForEach(items.indices, id: \.self) { entry(items[$0], big: items.count == 1) }
                }
            } else {
                text(day.headline, short ? 18 : 21, look.ink, .medium, cap: 23, wraps: true)
                if also { text(day.follow(today), 13, look.muted, cap: 15, wraps: true).padding(.top, 4) }
            }
            gap
        case .race(let race):
            date(race.dateText)
            gap
            text(count(race.days(today)), short ? 26 : 32, look.main(.race), .tight, cap: 36)
            text(race.name, 15, look.ink, .medium, cap: 17, wraps: true)
        case .week(let week):
            date("This week")
            gap
            text("\(week.done) \(week.unit)", 30, look.main(week.sport), .tight, cap: 34)
            text(week.target.isEmpty ? week.sessions : week.target, 13, look.ink, .medium, cap: 15)
            bar(week.value, week.of, look.main(week.sport), look.soft(week.sport)).padding(.top, 8)
        case .climb(let climb):
            date(climb.lastText)
            gap
            text(climb.lead, 28, look.main(.climb), .tight, cap: 32, wraps: true)
            if detail { text(climb.detail, 12, look.muted, wraps: true) }
        case .plan(let plan):
            planHead(plan, bold: false)
            gap
            strip(plan.cells)
            gap
            if tall {
                Rectangle().fill(look.line).frame(height: 1).padding(.bottom, 6)
                let items = Array(plan.ahead(today).prefix(rows))
                ForEach(items.indices, id: \.self) { entry(items[$0], big: false, day: true) }
            }
        }
    }
}
