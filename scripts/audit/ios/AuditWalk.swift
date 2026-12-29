import XCTest

/// Audit only. Drives the published simulator app from a text file of steps, by accessibility label,
/// and saves a picture and the accessibility tree of each page. Not part of the app or its tests.
/// The host script (scripts/audit/ios/host.py) owns the folder and changes data, theme and text size.
final class AuditWalk: XCTestCase {
    private let folder = ProcessInfo.processInfo.environment["AUDIT_DIR"] ?? "/tmp/rdd-audit"
    private let app = XCUIApplication(bundleIdentifier: "org.racedaydreams.ios")
    private let board = XCUIApplication(bundleIdentifier: "com.apple.springboard")
    private var audit = false
    private struct Node { let type: UInt; let label, value: String; let frame: CGRect; let on, enabled: Bool }
    private struct Stop: Error { let why: String }

    private func log(_ text: String) {
        let line = text + "\n"
        if let h = FileHandle(forWritingAtPath: folder + "/log.txt") {
            h.seekToEndOfFile(); h.write(Data(line.utf8)); h.closeFile()
        } else { try? line.write(toFile: folder + "/log.txt", atomically: false, encoding: .utf8) }
        print("AUDIT \(text)")
    }

    private func host(_ command: String) throws {
        let done = folder + "/done"
        try? FileManager.default.removeItem(atPath: done)
        try command.write(toFile: folder + "/command", atomically: true, encoding: .utf8)
        for _ in 0..<600 {
            if let r = try? String(contentsOfFile: done, encoding: .utf8) {
                if r.hasPrefix("ok") { return }
                throw Stop(why: "host: " + r)
            }
            usleep(200_000)
        }
        throw Stop(why: "host did not answer")
    }

    private func nodes(_ from: XCUIApplication? = nil) -> [Node] {
        var out: [Node] = []
        func add(_ s: XCUIElementSnapshot) {
            out.append(Node(type: s.elementType.rawValue, label: s.label, value: s.value as? String ?? "",
                            frame: s.frame, on: s.isSelected, enabled: s.isEnabled))
            s.children.forEach(add)
        }
        for _ in 0..<3 {
            if let s = try? (from ?? app).snapshot() { add(s); return out }
            sleep(1)
        }
        return out
    }

    private func matches(_ name: String, exact: Bool, _ all: [Node]) -> [Node] {
        let n = name.lowercased()
        return all.filter { node in
            !node.frame.isEmpty && [node.label, node.value].contains {
                exact ? $0.lowercased() == n : (!$0.isEmpty && $0.lowercased().contains(n))
            }
        }
    }

    private var size: CGSize { app.windows.firstMatch.exists ? app.windows.firstMatch.frame.size : CGSize(width: 393, height: 852) }
    private func at(_ x: CGFloat, _ y: CGFloat) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: x, dy: y))
    }
    private var gone: Bool { app.state == .notRunning }
    private func scroll(down: Bool, by part: CGFloat = 0.45) {
        if gone { return }  // Touching an app that has closed ends every later walk as well.
        let s = size, a = s.height * (down ? 0.72 : 0.72 - part), b = s.height * (down ? 0.72 - part : 0.72)
        at(s.width * 0.5, a).press(forDuration: 0.03, thenDragTo: at(s.width * 0.5, b), withVelocity: 900, thenHoldForDuration: 0.15)
        usleep(500_000)
    }

    /// An exact label first, then a button, then anything that contains the words.
    private func ranked(_ hits: [Node], _ name: String, _ index: Int) -> [Node] {
        if index > 0 { return hits }
        let n = name.lowercased()
        return hits.filter { $0.label.lowercased() == n } + hits.filter { $0.label.lowercased() != n && $0.type == 9 } + hits.filter { $0.label.lowercased() != n && $0.type != 9 }
    }

    /// The first match in reading order that is on the visible page, scrolling when asked.
    private func tap(_ name: String, exact: Bool, index: Int = 0, seek: Bool, hold: Double = 0) throws {
        let s = size; var down = true, last = "", ended = ""
        for _ in 0..<(seek ? 24 : 3) {
            if gone { throw Stop(why: "THE APP CLOSED BY ITSELF") }
            let all = nodes(), now = dump(all)
            if seek, now == last { if !down && ended == now { break }; if !down { ended = now }; down = false }  // The end of the page: look upwards.
            last = now
            // Page content under the navigation bar or the floating tab bar is not pressable. A dialog
            // may cover the tab bar, so the last look of a search accepts anything on the screen.
            let bars = all.filter { $0.type == 21 || $0.type == 22 }.map(\.frame)
            let final = seek ? (!down && now == ended) : true
            func free(_ n: Node) -> Bool {
                n.type == 9 && n.frame.width < 130 && n.frame.height > 20 && bars.contains { $0.contains(n.frame) } || !bars.contains { $0.contains(CGPoint(x: s.width / 2, y: n.frame.midY)) }
            }
            let shown = matches(name, exact: exact, all).filter { n in
                n.frame.midY > 50 && n.frame.midY < s.height - 5 && n.frame.midX > 0 && n.frame.midX < s.width
            }
            let open = shown.filter(free)
            let hits = ranked(open.isEmpty && final ? shown : open, name, index)
            if hits.count > index {
                let f = hits[index].frame
                let c = at(f.midX, f.midY)
                if hold > 0 { c.press(forDuration: hold) } else { c.tap() }
                usleep(1_100_000); return
            }
            if seek { scroll(down: down) } else { sleep(1) }
        }
        throw Stop(why: "not found: \(name)")
    }

    private func dump(_ all: [Node]) -> String {
        all.filter { !$0.label.isEmpty || !$0.value.isEmpty }.map { n in
            let f = n.frame
            return "\(Int(f.minX)),\(Int(f.minY)) \(Int(f.width))x\(Int(f.height)) t\(n.type)\(n.on ? " ON" : "")\(n.enabled ? "" : " OFF") \(n.label.debugDescription)\(n.value.isEmpty ? "" : " = " + n.value.debugDescription)"
        }.joined(separator: "\n")
    }

    private func shot(_ name: String) {
        let all = nodes()
        try? dump(all).write(toFile: "\(folder)/shots/\(name).txt", atomically: true, encoding: .utf8)
        try? XCUIScreen.main.screenshot().pngRepresentation.write(to: URL(fileURLWithPath: "\(folder)/shots/\(name).png"))
        if audit, #available(iOS 17.0, *) {
            var lines: [String] = []
            try? app.performAccessibilityAudit { issue in
                lines.append("\(issue.auditType.rawValue)\t\(issue.compactDescription)\t\(issue.element?.label ?? "")\t\(issue.element.map { "\($0.frame)" } ?? "")")
                return true
            }
            try? lines.joined(separator: "\n").write(toFile: "\(folder)/shots/\(name).audit.tsv", atomically: true, encoding: .utf8)
        }
    }

    /// Typing without a focused box ends the whole test, so ask first.
    private var focused: Bool {
        app.descendants(matching: .any).matching(NSPredicate(format: "hasKeyboardFocus == true")).firstMatch.exists
    }

    private func run(_ step: String) throws {
        let parts = step.split(separator: ":", maxSplits: 1).map(String.init)
        let c = parts[0], a = parts.count > 1 ? parts[1] : ""
        switch c {
        case "tap": try tap(a, exact: false, seek: false)
        case "tapx": try tap(a, exact: true, seek: false)
        case "stap": try tap(a, exact: false, seek: true)
        case "stapx": try tap(a, exact: true, seek: true)
        case "hold": try tap(a, exact: false, seek: false, hold: 1.2)
        case "tapn", "stapn":
            let p = a.split(separator: ":", maxSplits: 1).map(String.init)
            try tap(p[1], exact: false, index: Int(p[0])! - 1, seek: c == "stapn")
        case "maybe": try? tap(a, exact: false, seek: false)
        case "tab":
            let b = app.tabBars.buttons[a]
            if !b.waitForExistence(timeout: 20) { throw Stop(why: "no tab \(a)") }
            b.tap(); usleep(1_300_000)
        case "nav":
            let b = app.navigationBars.buttons[a].firstMatch
            if !b.waitForExistence(timeout: 8) { throw Stop(why: "no bar button \(a)") }
            b.tap(); usleep(1_300_000)
        case "field":  // The nth box that takes typing and lies clear of the bars.
            for _ in 0..<12 {
                let bars = nodes().filter { $0.type == 21 || $0.type == 22 }.map(\.frame)
                let f = nodes().filter { n in [49, 50, 52].contains(n.type) && n.frame.height > 20 && n.frame.midY > 60
                    && n.frame.midY < size.height - 40 && !bars.contains { $0.contains(CGPoint(x: n.frame.midX, y: n.frame.midY)) } }
                if f.count >= Int(a)! { let r = f[Int(a)! - 1].frame; at(r.midX, r.midY).tap(); usleep(900_000)
                    if focused { return }
                    // Fixed links can cover the box after scrolling, so bring it lower and press again.
                    scroll(down: false, by: 0.2); continue }
                scroll(down: true, by: 0.3)
            }
            throw Stop(why: "no field \(a)")
        case "xy":
            let p = a.split(separator: ",").compactMap { Double($0) }; at(p[0], p[1]).tap(); usleep(900_000)
        case "type":
            if !focused { throw Stop(why: "nothing has the keyboard") }
            app.typeText(a); usleep(500_000)
        case "clear":
            if !focused { throw Stop(why: "nothing has the keyboard") }
            app.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: Int(a) ?? 12)); usleep(400_000)
        case "hide": // Leave the keyboard through its own control.
            for n in ["Done", "Close", "Hide keyboard"] where app.buttons[n].exists && app.keyboards.count > 0 { app.buttons[n].firstMatch.tap(); break }
            usleep(500_000)
        case "back":
            let b = app.navigationBars.firstMatch.buttons.element(boundBy: 0)
            if b.exists && b.isHittable { b.tap() } else { throw Stop(why: "no back button") }
            usleep(1_200_000)
        case "edge":
            at(1, size.height / 2).press(forDuration: 0.05, thenDragTo: at(size.width * 0.9, size.height / 2)); sleep(1)
        case "down": scroll(down: true)
        case "up": scroll(down: false)
        case "top": // Starts below the navigation bar, and stops when nothing moves.
            var last = ""
            for _ in 0..<14 { let now = dump(nodes()); if now == last { break }; last = now; scroll(down: false, by: 0.5) }
        case "left": at(size.width * 0.85, Double(a) ?? 300).press(forDuration: 0.03, thenDragTo: at(size.width * 0.15, Double(a) ?? 300)); sleep(1)
        case "wait": usleep(UInt32((Double(a) ?? 1) * 1_000_000))
        case "see":
            for _ in 0..<12 { if !matches(a, exact: false, nodes()).isEmpty { log("  seen \(a)"); return }; sleep(1) }
            throw Stop(why: "not seen: \(a)")
        case "unseen": if !matches(a, exact: false, nodes()).isEmpty { throw Stop(why: "still seen: \(a)") } else { log("  absent \(a)") }
        case "note": log("  " + a)
        case "shot": shot(a)
        case "pages": // name:count — the whole page, one picture for each screenful.
            let p = a.split(separator: ":").map(String.init); var last = ""
            for i in 1...(Int(p.last!) ?? 3) {
                if gone { throw Stop(why: "THE APP CLOSED BY ITSELF") }
                let now = dump(nodes()); if now == last { break }; last = now
                shot("\(p[0])-\(i)"); if i < (Int(p.last!) ?? 3) { scroll(down: true, by: 0.5) }
            }
        case "dump": log(dump(nodes()))
        case "sys":
            let b = board.buttons[a]
            if b.waitForExistence(timeout: 8) { b.tap(); sleep(1) } else { throw Stop(why: "no system button \(a)") }
        case "sysdump": log(dump(nodes(board)))
        case "home": XCUIDevice.shared.press(.home); sleep(2)
        case "open": app.activate(); sleep(3)
        case "relaunch": app.terminate(); app.launch(); sleep(4)
        case "rotate": XCUIDevice.shared.orientation = a == "left" ? .landscapeLeft : .portrait; sleep(2)
        case "cycle": // Minimise and return to a recording this many times. A tap that takes 30 s never saw the app settle.
            let back = app.buttons["Return to recording"].firstMatch, minimise = app.navigationBars.buttons["Minimise recording"].firstMatch
            var slowest = 0.0
            for i in 1...Int(a)! {
                for (name, button) in [("minimise", minimise), ("return", back)] {
                    if !button.waitForExistence(timeout: 20) { throw Stop(why: "cycle \(i): no \(name) control") }
                    let started = Date(); button.tap(); let took = Date().timeIntervalSince(started)
                    slowest = max(slowest, took)
                    if took > 30 { log("  STUCK cycle \(i) \(name) \(Int(took)) s"); return }
                }
            }
            log("  CYCLES \(a) slowest \(String(format: "%.1f", slowest)) s")
        case "url": try host("url \(a)"); sleep(3)
        case "host": try host(a); if a.hasPrefix("save") { app.launch(); sleep(4) }
        default: throw Stop(why: "unknown step \(c)")
        }
    }

    func testWalks() throws {
        continueAfterFailure = true
        let text = try String(contentsOfFile: folder + "/walks.txt", encoding: .utf8)
        var walk = "", bad = false, n = 0, failed: [String] = []
        // A new simulator can time out on the test driver's first launch. This one is before any data is loaded, so
        // that a later failure belongs to the app.
        app.launch(); sleep(5)
        for raw in text.components(separatedBy: "\n") {
            var line = raw.trimmingCharacters(in: .whitespaces)
            if line.isEmpty || line.hasPrefix("#") || line.hasPrefix("a ") { continue }
            if line.hasPrefix("i ") { line = String(line.dropFirst(2)) }
            if line.hasPrefix("== ") {
                let p = line.dropFirst(3).split(separator: " ").map(String.init)
                walk = p[0]; bad = p.contains("android"); n = 0; audit = p.contains("audit")
                if bad { continue }
                log("== \(line.dropFirst(3)) @\(Int(Date().timeIntervalSince1970))")
                app.terminate()
                do { try host("reset " + p.dropFirst().joined(separator: " ")) } catch { log("FAILED reset \(error)"); bad = true; continue }
                if XCUIDevice.shared.orientation.isLandscape { XCUIDevice.shared.orientation = .portrait }
                app.launch(); sleep(5)
                continue
            }
            if bad { continue }
            n += 1
            do {
                if gone && !line.hasPrefix("relaunch") && !line.hasPrefix("open") && !line.hasPrefix("host") { throw Stop(why: "THE APP CLOSED BY ITSELF") }
                try run(line)
            } catch {
                log("FAILED \(walk) step \(n) [\(line)] \((error as? Stop)?.why ?? "\(error)")")
                if !gone { shot("fail-\(walk)"); log(dump(nodes())) }; bad = true; failed.append(walk)
                if app.state != .runningForeground { log("APP STATE \(app.state.rawValue)") }
            }
        }
        log("WALKS DONE failed=\(failed.joined(separator: ","))")
    }
}
