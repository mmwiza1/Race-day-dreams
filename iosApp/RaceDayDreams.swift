import RaceDayShared
import SwiftUI

@main
struct RaceDayDreamsApp: App {
    var body: some Scene {
        // The native shell (a UIKit tab bar controller) lays out its own bars and safe areas.
        WindowGroup { RaceDayRoot().ignoresSafeArea() }
    }
}

struct RaceDayRoot: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        do {
            let directory = try FileManager.default.url(
                for: .applicationSupportDirectory, in: .userDomainMask,
                appropriateFor: nil, create: true
            )
            return AppleAppHostKt.raceDayViewController(
                databasePath: directory.appendingPathComponent(Self.databaseFileName()).path,
                bundleIdentifier: Bundle.main.bundleIdentifier ?? "org.racedaydreams.ios"
            )
        } catch {
            let controller = UIHostingController(rootView: Text("Could not open local training data."))
            return controller
        }
    }

    /// The app's own database. The UI tests launch the app with a process environment variable
    /// (which a home-screen launch never has) naming a separate, empty database, so each test
    /// starts from a known first-run state. Only a `uitest-…sqlite` file name is accepted, and
    /// the person's own database is never opened, moved or deleted by this path.
    private static func databaseFileName() -> String {
        if let name = ProcessInfo.processInfo.environment["RDD_UI_TEST_DATABASE"],
           name.range(of: "^uitest-[A-Za-z0-9-]{1,64}\\.sqlite$", options: .regularExpression) != nil {
            return name
        }
        return "racedaydreams.sqlite"
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
