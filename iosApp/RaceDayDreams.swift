import Combine
import RaceDayShared
import SwiftUI
import WidgetKit

@main
struct RaceDayDreamsApp: App {
    @UIApplicationDelegateAdaptor(RaceDayAppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        // The native shell (a UIKit tab bar controller) lays out its own bars and safe areas.
        WindowGroup {
            RaceDayRoot().ignoresSafeArea().onOpenURL { url in
                guard let link = URLComponents(url: url, resolvingAgainstBaseURL: false),
                      link.scheme == "racedaydreams", link.host == "training-widget",
                      link.path.isEmpty else { return }
                AppleTrainingWidgetKt.openAppleWidget(
                    disciplineName: link.queryItems?.first(where: { $0.name == "discipline" })?.value,
                    activityId: link.queryItems?.first(where: { $0.name == "activity" })?.value
                )
            }
            .onChange(of: scenePhase) { phase in
                if phase == .active { AppleTrainingWidgetKt.refreshAppleWidgetClock() }
            }
            .onReceive(NotificationCenter.default.publisher(for: UIApplication.significantTimeChangeNotification)) { _ in
                AppleTrainingWidgetKt.refreshAppleWidgetClock()
            }
        }
    }
}

/// Installs the notification delegate before launch finishes, as Apple requires, so a reminder tap
/// that launches the app is delivered. The delegate itself lives in shared Kotlin for the whole
/// process; routing waits there until the app is ready.
final class RaceDayAppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        willFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        AppleAppHostKt.installAppleDiagnostics()
        AppleAppHostKt.installAppleNotificationRouting()
        AppleWidgetScreensKt.installAppleWidgetPreview(bridge: NativeWidgetPreview())
        if ProcessInfo.processInfo.environment["RDD_UI_TEST_DATABASE"] == nil,
           let extensions = Bundle.main.builtInPlugInsURL,
           FileManager.default.fileExists(atPath: extensions.appendingPathComponent("TrainingWidget.appex").path),
           let file = WidgetContract.fileURL {
            AppleTrainingWidgetKt.installAppleWidgetPublisher(bridge: NativeWidgetPublisher(file: file))
        }
        // iOS 26: the minimised recording returns through the tab bar's native bottom accessory.
        // Earlier systems (and UI tests that ask for it) keep the shared "Return to recording"
        // banner. Registered before the shell is created.
        let banner = ProcessInfo.processInfo.environment["RDD_UI_TEST_RETURN_CONTROL"] == "banner"
        if #available(iOS 26.0, *), !banner {
            IosRecordingAccessoryKt.registerNativeRecordingAccessory(accessory: NativeRecordingAccessory())
        }
        return true
    }
}

/// A best-effort derived cache using the system App Group container. The IPA without the optional
/// extension never opens this container. Atomic writes allow an extension in another process to
/// read either complete version, and identical snapshots do not spend a WidgetKit reload.
private final class NativeWidgetPublisher: NSObject, AppleWidgetPublisher {
    private let file: URL

    init(file: URL) { self.file = file }

    func publish(snapshot: String) -> Bool {
        let data = Data(snapshot.utf8)
        guard data.count <= WidgetContract.maxBytes else { return false }
        do {
            if WidgetContract.readBounded(file) == data { return true }
            try data.write(to: file, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
            var cacheFile = file
            var values = URLResourceValues()
            values.isExcludedFromBackup = true
            try? cacheFile.setResourceValues(values)
            WidgetCenter.shared.reloadAllTimelines()
            return true
        } catch {
            return false
        }
    }
}

/// Settings → Widgets shows the extension's own drawing code, so the preview cannot differ from it.
private final class NativeWidgetPreview: NSObject, AppleWidgetPreview {
    private static var owner: UInt8 = 0

    func view(snapshot: String, setup: String, today: Int32, wide: Bool, page: String?) -> UIView {
        guard let content = WidgetSnapshot.decode(Data(snapshot.utf8)),
              let setup = try? JSONDecoder().decode(WidgetSetup.self, from: Data(setup.utf8)),
              let day = content.day(Int(today), zone: content.zone) else { return UIView() }
        let shown = WidgetRules.show(content, day, setup, wide: wide, seconds: 0, minute: 12 * 60,
                                     pinned: page.flatMap(WidgetPage.init(rawValue:)))
        let widget = WidgetPageView(shown: shown, setup: setup, accents: content.accents, today: Int(today),
                                    arrow: { _, label in label })
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .ignoresSafeArea()
        let controller = UIHostingController(rootView: widget)
        // Compose shows native views through an opening, so a clear corner would show the window.
        // This is the colour of WidgetPreviewFrame around it.
        controller.view.backgroundColor = UIColor(red: 143 / 255, green: 163 / 255, blue: 191 / 255, alpha: 1)
        controller.view.isUserInteractionEnabled = false
        // The view does not keep its controller, which it needs to follow light and dark.
        objc_setAssociatedObject(controller.view!, &Self.owner, controller, .OBJC_ASSOCIATION_RETAIN_NONATOMIC)
        return controller.view
    }
}

/// The recording accessory: a `UITabAccessory` (iOS 26) whose system glass, placement, inline
/// minimised form and safe areas all come from UIKit. Its text is set from the recorder's
/// published status by the shared shell; it has no timer or location request of its own.
@available(iOS 26.0, *)
final class NativeRecordingAccessory: NSObject, IosRecordingAccessory {
    private var button: UIButton?
    private var onTap: (() -> Void)?

    func show(tabs: UITabBarController, onTap: @escaping () -> Void) {
        self.onTap = onTap
        guard tabs.bottomAccessory == nil else { return }
        var configuration = UIButton.Configuration.plain()
        configuration.image = UIImage(systemName: "figure.run")
        configuration.imagePadding = 10
        configuration.titleAlignment = .leading
        configuration.baseForegroundColor = .label
        configuration.title = "Recording"
        configuration.subtitle = "Return"
        configuration.titleTextAttributesTransformer = UIConfigurationTextAttributesTransformer {
            var attributes = $0
            attributes.font = UIFont.preferredFont(forTextStyle: .subheadline).withBold()
            return attributes
        }
        configuration.subtitleTextAttributesTransformer = UIConfigurationTextAttributesTransformer {
            var attributes = $0
            attributes.font = UIFont.monospacedDigitSystemFont(
                ofSize: UIFont.preferredFont(forTextStyle: .footnote).pointSize, weight: .regular
            )
            attributes.foregroundColor = UIColor.secondaryLabel
            return attributes
        }
        let button = UIButton(configuration: configuration)
        button.contentHorizontalAlignment = .leading
        button.accessibilityLabel = "Return to recording"
        button.accessibilityHint = "Opens the run being recorded."
        button.addAction(UIAction { [weak self] _ in self?.onTap?() }, for: .primaryActionTriggered)
        self.button = button
        tabs.bottomAccessory = UITabAccessory(contentView: button)
    }

    func update(title: String, detail: String, accessibilityLabel: String, accessibilityValue: String) {
        guard let button, var configuration = button.configuration else { return }
        configuration.title = title
        configuration.subtitle = detail
        button.configuration = configuration
        // Updated quietly: VoiceOver reads the value when focused, without repeated announcements.
        button.accessibilityLabel = accessibilityLabel
        button.accessibilityValue = accessibilityValue
    }

    func hide(tabs: UITabBarController) {
        tabs.bottomAccessory = nil
        button = nil
        onTap = nil
    }
}

private extension UIFont {
    func withBold() -> UIFont {
        guard let descriptor = fontDescriptor.withSymbolicTraits(.traitBold) else { return self }
        return UIFont(descriptor: descriptor, size: 0)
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
