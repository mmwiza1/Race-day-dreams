# Apple design standards for Race Day Dreams on iOS

Researched in Part 6A on 7 December 2026.

- **Apple pages** were read through Apple's public documentation data endpoint (`developer.apple.com/tutorials/data/<path>.json`), the source of the rendered pages. The dates are each page's own change-log entries. API pages have no change log, so their first-availability version is given instead.
- **JetBrains pages** were read from `kotlinlang.org`; the dates are each page's "last modified" footer.
- **Not read:** WWDC session videos and transcripts. They are cited only as titles found by search.
- **Not available:** Apple's HIG "Navigation bars" page returned no data. Navigation-bar guidance below comes from the Toolbars, Layout and Liquid Glass pages instead.

## Sources

| Source | URL | Date or availability | Relevance |
| --- | --- | --- | --- |
| HIG · Tab bars | https://developer.apple.com/design/human-interface-guidelines/tab-bars | updated 8 Jun 2026 (Liquid Glass guidance 16 Dec 2025) | Tab bar purpose, labels, SF Symbols, visibility, Liquid Glass background |
| HIG · Materials | https://developer.apple.com/design/human-interface-guidelines/materials | updated 9 Sep 2025 | Liquid Glass is the navigation and control layer, not content |
| HIG · Color | https://developer.apple.com/design/human-interface-guidelines/color | updated 16 Dec 2025 | Colour in Liquid Glass controls |
| HIG · Layout | https://developer.apple.com/design/human-interface-guidelines/layout | updated 9 Sep 2026 | Safe areas, layout guides |
| HIG · Toolbars | https://developer.apple.com/design/human-interface-guidelines/toolbars | updated 16 Dec 2025 | Bar items, icons with accessibility labels |
| HIG · Sheets | https://developer.apple.com/design/human-interface-guidelines/sheets | updated 24 Mar 2026 | Sheet button placement, detents |
| HIG · Alerts | https://developer.apple.com/design/human-interface-guidelines/alerts | updated 2 Feb 2024 | Default and Cancel buttons, destructive actions |
| HIG · Action sheets | https://developer.apple.com/design/human-interface-guidelines/action-sheets | — | Source-anchored action sheets |
| HIG · Pickers | https://developer.apple.com/design/human-interface-guidelines/pickers | updated 5 Jun 2023 | Date pickers |
| HIG · Accessibility | https://developer.apple.com/design/human-interface-guidelines/accessibility | updated 9 Jun 2025 | VoiceOver, Dynamic Type, motion, contrast |
| HIG · Typography | https://developer.apple.com/design/human-interface-guidelines/typography | updated 16 Dec 2025 | Dynamic Type |
| HIG · SF Symbols | https://developer.apple.com/design/human-interface-guidelines/sf-symbols | updated 28 Jul 2025 | Tab and bar icons |
| HIG · Managing notifications | https://developer.apple.com/design/human-interface-guidelines/managing-notifications | — | Notification behaviour |
| Adopting Liquid Glass | https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass | — | Adoption checklist; standard components adopt automatically |
| `UIDesignRequiresCompatibility` | https://developer.apple.com/documentation/bundleresources/information-property-list/uidesignrequirescompatibility | iOS 26.0 | Opt-out; ignored when building for iOS 27 or later |
| `UITabBarController` | https://developer.apple.com/documentation/uikit/uitabbarcontroller | iOS 2.0 | Native tab container |
| `UITab` | https://developer.apple.com/documentation/uikit/uitab | iOS 18.0 | Newer tab API (optional) |
| `UINavigationController` | https://developer.apple.com/documentation/uikit/uinavigationcontroller | iOS 2.0 | Stack, back button, interactive pop |
| SwiftUI `TabView` / `Tab` | https://developer.apple.com/documentation/swiftui/tabview , https://developer.apple.com/documentation/swiftui/tab | iOS 13.0 / iOS 18.0 | SwiftUI alternative |
| SwiftUI `NavigationStack` | https://developer.apple.com/documentation/swiftui/navigationstack | iOS 16.0 | SwiftUI alternative |
| `tabBarMinimizeBehavior(_:)` | https://developer.apple.com/documentation/swiftui/view/tabbarminimizebehavior(_:) | iOS 26.0 | Optional tab bar minimisation |
| `glassEffect(_:in:)` | https://developer.apple.com/documentation/swiftui/view/glasseffect(_:in:) | iOS 26.0 | Custom glass. **Not proposed.** |
| Enhancing your app's content with tab navigation | https://developer.apple.com/documentation/swiftui/enhancing-your-app-content-with-tab-navigation | iOS 18.0 sample | Tab patterns |
| `UIKeyboardLayoutGuide` | https://developer.apple.com/documentation/uikit/uikeyboardlayoutguide | iOS 15.0 | Keyboard avoidance in UIKit containers |
| `UNUserNotificationCenterDelegate` | https://developer.apple.com/documentation/usernotifications/unusernotificationcenterdelegate | iOS 10.0 | Notification taps and foreground presentation |
| `userNotificationCenter(_:didReceive:withCompletionHandler:)` | https://developer.apple.com/documentation/usernotifications/unusernotificationcenterdelegate/usernotificationcenter(_:didreceive:withcompletionhandler:) | iOS 10.0 | Tap handling |
| JetBrains · Liquid Glass in a Compose Multiplatform app | https://kotlinlang.org/docs/multiplatform/ios-liquid-glass.html | 21 Jul 2026 | Official native-shell pattern and alternatives |
| JetBrains · Integration with UIKit | https://kotlinlang.org/docs/multiplatform/compose-uikit-integration.html | 1 Dec 2026 | Compose inside `UITabBarController` and `UINavigationController` |
| JetBrains · Integration with SwiftUI | https://kotlinlang.org/docs/multiplatform/compose-swiftui-integration.html | 1 Dec 2026 | Compose inside SwiftUI |
| JetBrains · Compatibility and versions | https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html | 1 Dec 2026 | Latest CMP 1.13.0 (iOS 14+); Kotlin 2.2.20 recommended for iOS |
| JetBrains · iOS accessibility | https://kotlinlang.org/docs/multiplatform/compose-ios-accessibility.html | 22 Jul 2025 | VoiceOver mapping of Compose semantics |
| JetBrains · What's new in CMP 1.8.0 | https://kotlinlang.org/docs/multiplatform/whats-new-compose-180.html | — | Swipe-down dismissal of modal Compose controllers, interop scrolling, a11y traversal |
| WWDC25 sessions 356, 284, 323 | https://developer.apple.com/videos/play/wwdc2025/356 , /284 , /323 | Jun 2025 | Titles only: new design system, UIKit and SwiftUI adoption |

## Guidance that applies to Race Day Dreams

### Liquid Glass: what qualifies, and the requirements

- **Liquid Glass is a system material on system components.** In the words of Adopting Liquid Glass: "If your app uses standard components from SwiftUI, UIKit, or AppKit, your interface picks up the latest look and feel on the latest platform releases". Bars, sheets, popovers and controls adopt it automatically.
- **JetBrains is explicit:** "To adopt it in a Compose Multiplatform app, you need a native SwiftUI shell, because Liquid Glass effects are rendered by the system through native TabView, NavigationStack, and toolbar APIs". It also notes that UIKit `UITabBarController` and `UINavigationController` get the same appearance.
  - A Compose-drawn bar, blur or translucent surface is **not** Liquid Glass. JetBrains lists "imitated Liquid Glass effects" as a separate, non-identical alternative.
- **Requirements.**
  1. Build with Xcode 26 or later and the iOS 26 SDK. CI already does: Xcode 26.6, SDK 26.5.
  2. Run on iOS 26 or later.
  3. Do not set `UIDesignRequiresCompatibility` to YES. It is currently absent.
- **Older systems.** On iOS 16–25 the same UIKit components render their standard pre-26 appearance: an opaque or translucent bar with system blur. No application code differs.
- **`UIDesignRequiresCompatibility` is temporary.** Apple's page says the system ignores it when building for iOS 27 or later. Race Day Dreams should not depend on it.
- **Don't apply Liquid Glass to content.** The Materials page: "Don't use Liquid Glass in the content layer … Use Liquid Glass effects sparingly." Custom `glassEffect` is not proposed.
- **Accessibility settings.** Reduce Transparency, Increase Contrast and the user's preferred Liquid Glass look modify the material automatically for standard components. Custom effects would need their own handling, which is another reason not to add any.

### Navigation

- **Tab bars:**
  - are for navigation between top-level sections, not actions;
  - stay visible while navigating within a section, except under a modal;
  - always carry labels, preferably single words;
  - should use SF Symbols, preferring filled symbols;
  - should not hide or disable tabs; explain empty content instead;
  - should avoid colouring tab labels like the content background, preferring monochrome or a clearly different accent;
  - each preserve their own navigation state.
- **Navigation stacks** provide platform Back and the swipe-back gesture. The JetBrains pattern pushes one Compose-hosting view controller per destination.
- **Toolbar and navigation-bar items:**
  - prefer icons for common actions;
  - give every icon an accessibility label;
  - don't mix text and icons within one shared background group.
- **Settings and Record are actions or secondary destinations,** not tabs. HIG: "Use a tab bar to support navigation, not to provide actions."

### Presentation

- **Sheets.** iOS 26 sheets have larger corners, and half sheets are inset. Remove custom sheet backgrounds. Button placement guidance was updated in March 2026.
- **Alerts.** Use alerts for critical information and confirmation of destructive actions, with a clearly marked destructive button and Cancel.
- **Action sheets** originate from their source control on iOS 26. Always specify a source.
- **Pickers.** Use the system date picker for date entry rather than free text.

### Accessibility

- VoiceOver labels on every control and icon; tab buttons announce their label and selected state automatically.
- Dynamic Type: system bars scale automatically. Compose content already uses `fontScale`, and the shell caps chrome at 1.2× (`SHELL_MAX_FONT_SCALE`).
- Reduce Motion and Reduce Transparency: system components adapt. Avoid custom motion and translucency in the shell.
- Compose semantics map to native accessibility elements (JetBrains iOS accessibility page). `testTag` maps to `accessibilityIdentifier`.

### Notifications

- Assign the `UNUserNotificationCenter` delegate **before the app finishes launching** (`application(_:willFinishLaunchingWithOptions:)` or `didFinishLaunching…`); otherwise incoming responses can be missed.
- `userNotificationCenter(_:didReceive:)` handles taps. `willPresent` decides whether a notification is shown while the app is in the foreground.

### Compose Multiplatform interoperability

- `ComposeUIViewController` can be placed in any container view controller, including `UITabBarController` and `UINavigationController` (UIKit integration page, with a tab-bar example). `CADisableMinimumFrameDurationOnPhone` is required and already set.
- CMP 1.8 added:
  - swipe-down dismissal of a modal Compose controller;
  - iOS-like resolution of nested native and Compose scrolling;
  - accessibility traversal groups.
- When native navigation owns the bars, Compose screens must hide their own title bars and Back buttons (JetBrains' `LocalUseNativeNavigation` pattern). Otherwise people see duplicate bars and competing Back buttons.

## External reports (not Apple guidance)

Found by search and not verified here. They are recorded only as risks to test.

- **Recreating a `UITabBarController`** while it is hidden behind a full-screen modal reportedly breaks its Liquid Glass rendering. [Apple forum 824566](https://developer.apple.com/forums/thread/824566)
- **A standalone `UITabBar` over scrolling content** reportedly lacks the glass blur that `UITabBarController` provides. [Apple forum 791643](https://developer.apple.com/forums/thread/791643)
- **Several community write-ups** confirm that Compose cannot render system Liquid Glass and that the system bar must come from UIKit or SwiftUI:
  - [Kotlin Slack thread](https://slack-chats.kotlinlang.org/t/28963444/ios-native-tab-bar-with-liquid-glass-effect-on-a-compose-mul)
  - [DEV Community](https://dev.to/shivathapaa/i-built-jetbrains-official-liquid-glass-setup-then-deleted-it-4hoh)
  - [Medium](https://medium.com/mateedevs/liquid-glass-components-in-compose-multiplatform-71b7a9ffc56d)
- **iOS 27 and Xcode 27** appear to be released (September 2026, per third-party reports). Reports conflict on how `UIDesignRequiresCompatibility` behaves across SDKs. [Apple forum 832543](https://developer.apple.com/forums/thread/832543) and [858194](https://developer.apple.com/forums/thread/858194). Race Day Dreams does not use the key, so this affects only toolchain planning (see [the proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md#compatibility)).
