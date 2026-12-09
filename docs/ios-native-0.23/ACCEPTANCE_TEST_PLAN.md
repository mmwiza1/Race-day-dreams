# 0.23 acceptance test plan (native iOS)

This plan reuses the existing infrastructure:

- the Kotlin `iosTest` source sets;
- the `apple-shared` job, which builds the framework, runs the Native tests, runs the simulator launch check and runs the XCUITest suite on the newest iPhone simulator. It is triggered for `iosApp/`, `*/src/ios*` and the workflow, and exports review screenshots;
- the Android instrumented matrix (API 28, 35, 36);
- the API 35 optimised release gate;
- the canonical screenshots.

**No new permanent CI job is proposed.** No existing test is removed or weakened.

## Where each check can run

| Check | Local (Linux container) | Existing Apple CI | iOS simulator | Physical iPhone | Owner-provided signing |
| --- | --- | --- | --- | --- | --- |
| Shared Kotlin (JVM) tests and Android unit tests | ✓ | — | — | — | — |
| Kotlin/Native `iosTest`: coordinator, routes, notification router, runtime | ✗ needs macOS | ✓ (`apple-shared`) | — | — | — |
| Native navigation: tabs, Back, swipe-back, reselect, stack and scroll preservation | ✗ | ✓ XCUITest | ✓ | spot-check | ✓ to install |
| Liquid Glass appearance | ✗ | ✓ screenshots on the iOS 26.x simulator | ✓ | ✓ | ✓ |
| Older-iOS fallback (16–25) | ✗ | ~ only if an older runtime can be installed on the runner (unverified) | ✓ with an older runtime | ✓ on an older device | ✓ |
| Deep link and notification routing | ✗ | ✓ router unit tests, plus XCUITest with an injected response | ✓ | ✓ real taps | ✓ |
| App recreation, background and foreground | ✗ | ~ XCUITest background and activate | ✓ | ✓ | ✓ |
| Recording continuity (GPS, lock screen) | ✗ | ~ the existing time-only live-coach test | ~ simulated location | ✓ required | ✓ |
| Keyboard and sheet interactions | ✗ | ✓ | ✓ | spot-check | ✓ |
| Light and dark, Dynamic Type, Reduce Motion and Transparency, Increase Contrast | ✗ | ✓ light and dark screenshots; ~ settings through `simctl` | ✓ | ✓ | ✓ |
| VoiceOver | ✗ | ~ accessibility-element assertions | ~ Accessibility Inspector | ✓ required | ✓ |
| Android regression | ✓ JVM and lint | ✓ full matrix, optimised gate and canonical screenshots | — | — | — |
| Android signed upgrade 0.22 → 0.23 | ✓ emulator (6E) | ✓ CI `UPGRADE_CHECK` | — | Galaxy S24 (owner) | production key in CI only |

"Owner-provided signing" means installing on a physical iPhone needs the owner's own Apple ID signing. Race Day Dreams does not introduce Apple signing.

## Scenarios

### Native navigation (6B)

1. **Fresh start.** Five tabs, Home selected. The labels are Home, Plan, Calendar, Progress and Strength, each with its symbol. VoiceOver reads "Home, tab, 1 of 5, selected".
2. **Nested push, then switch tabs.**
   - Strength › Exercises › an exercise detail, scrolled halfway.
   - Switch to Plan, then back to Strength: the same exercise is shown at the same scroll position.
   - Reselect Strength: it pops to the Strength root.
3. **Back.** Settings › Body measurements › Back returns to Settings, not Home (N23-01). The edge-swipe gesture does the same. A long press on Back shows the stack history.
4. **Each former `ApplePage` destination is reachable.** There is a checklist of the 34 values against the routes.
5. **No duplicate Back buttons or titles** on any pushed shared screen (N23-08).
6. **Settings** opens as a sheet and Done dismisses it. Restoring a backup reopens the session once and resets every stack to its root.
7. **Recording.**
   - The Record bar button presents recording full screen, and the tab bar is hidden.
   - Swipe-down is blocked while recording is active or finishing.
   - Minimise shows the accessory (iOS 26) or the banner (older iOS); tapping it returns to recording.
8. **Startup.** Exactly one session is opened, checked through a test-only counter exposed in the debug build. No placeholder flashes after the app is ready.

**6B status** (evidence: [NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md)):

| Scenario | Automated in CI | Still needs |
| --- | --- | --- |
| 1 Fresh start | `testTabsAreNativeAndKeepTheirOwnStacks`: five native tab buttons with their labels | VoiceOver wording on a device |
| 2 Push, switch, reselect | `testTabsAreNativeAndKeepTheirOwnStacks`, `testReselectScrollsTheRootToTopAndSwitchingKeepsTheScrollPosition`, coordinator tests | Strength › exercise detail path on a device |
| 3 Back and swipe-back | `testSettingsSheetKeepsItsOwnStackAndCloses`, `testSwipeBackAndACancelledSwipeBack`, coordinator tests | Long-press Back history on a device |
| 4 Every `ApplePage` reachable | `IosNavigationCoordinatorTest` maps all 34 values with their arguments | — |
| 5 No duplicate Back or titles | Screenshot review (light and dark) | Pushed screens not in the tour |
| 6 Settings and restore | Settings UI test; restore by `IosAppRuntimeTest` and `IosNavigationCoordinatorTest` | A real backup restore on a device |
| 7 Recording | `testRecordingMinimisesAndReturnsToTheSameRun{Light,Dark}` | The iOS 26 accessory (6D); lock screen and GPS on a device |
| 8 Startup, one session | `sessions=1` asserted in every shell test and at each lifecycle checkpoint | — |

### Interactions (6C)

1. **Dates.** Race date, plan start, unavailable date, result date, assessment run date and shoe purchase date all use the native picker. The stored values equal the 0.22 text-entry values for the same date, in UTC± time zones, and across a DST boundary.
2. **Destructive confirmations.** Destructive styling and Cancel. Cancel leaves the data unchanged.
3. **Numeric fields.** "Done" dismisses the keyboard, and the focused field stays above it in the gym builder and the historical strength form. This repeats the 0.22 keyboard-race case.
4. **VoiceOver focus.** Focus lands on the new screen's title after a push. Focus is contained in sheets.

**6C results** ([verification](NATIVE_INTERACTION_VERIFICATION.md)):

| Check | Result |
| --- | --- |
| 1 Dates | Race and result dates by XCUITest (Cancel keeps, Done sets, Clear removes). Date-only conversion by `IosHostPresentationTest` in six zones, including DST days. Other fields by code review and screenshots. |
| 2 Destructive | Native alert: Cancel keeps the draft, confirm clears it once (`testKeyboardDoneAndNativeConfirmationInTheWorkoutBuilder`). |
| 3 Numeric fields | Done hides the keyboard and keeps the value, in the running step editor (route bar item) and the gym builder (dialog Done). The historical strength form is Android-only; on iOS the equivalent is gym workout logging. |
| 4 VoiceOver focus | Not verified beyond labels and roles; the broad audit is 0.24. |
| Android | 524 canonical images pixel-identical; API 28/35/36 and the optimised gate pass; unsigned release APK 22,865,321 bytes (unchanged). |

### Notifications and lifecycle (6D)

1. **Router unit tests.**
   - A new payload parses. A legacy identifier `org.racedaydreams.evening.<id>` parses. Unknown identifiers are ignored.
   - Resolution covers planned, completed, moved, replaced, deleted and plan-deleted workouts.
   - Only the latest pending request is kept, and it is consumed once.
2. **XCUITest with an injected response:**
   - a cold launch with a pending route;
   - a warm route while on another tab;
   - a route while Settings is presented (the sheet is dismissed first);
   - a repeated activation.
3. **Foreground delivery** follows the owner's decision (banner or silent).
4. **Background and foreground** during recording. The elapsed time continues and no second session opens.
5. **Physical iPhone (owner):** real taps from Notification Centre and the lock screen, with the app terminated, backgrounded and open.

**6D results** ([verification](PLATFORM_INTEGRATION_VERIFICATION.md)):

| Check | Result |
| --- | --- |
| 1 Router unit tests | `IosReminderRoutingTest`: new and legacy payloads, foreign identifiers, consume-once, cold start, warm taps, unavailable workout, Settings and full-screen recording waits, restore. The lookup is by ID in the plan at activation, so moved and completed workouts (still in the plan) open and replaced or deleted ones fall back to Home with a notice; only the missing-workout case has its own test. |
| 2 XCUITest (simulated activation) | Cold start with a missing workout (notice once); a planned workout opens on Home and is consumed once. Settings and recording waits are covered by unit tests only. |
| 3 Foreground delivery | Banner, list and sound for workout reminders (unit test); not capturable in UI tests. |
| 4 Background and foreground during recording | Minimise, all tabs, Settings, five minimise/return cycles, pause, Finish & save: one session, no host growth, `finalisation=idle` and `hrSources=0` afterwards. App background/foreground on the simulator not separately exercised. |
| 5 Physical iPhone | Outstanding (owner). |
| Recording finalisation (H22-05) | `RecordingFinalisationTest` on real SQLite; see the verification record for what is demonstrated and what is protected by design only. |
| Accessory | iOS 26 native accessory and banner fallback, light and dark screenshots; accessibility label, hint and value asserted. |
| Android | Full matrix, optimised gate and canonical screenshots pass; no Android-compiled change; release APK 22,865,321 bytes. |

### Older-iOS fallback

- The app is built with `IPHONEOS_DEPLOYMENT_TARGET = 16.0`, unchanged, and must compile without availability warnings.
- iOS 26-only APIs (the tab accessory and minimise behaviour) are guarded. In Swift this means `#available(iOS 26, *)`; in Kotlin, a runtime OS-version check.
- **Runtime verification on iOS 16–25 is not available on the current CI image,** which has only the 26.2, 26.4 and 26.5 runtimes. Options for 6E, for owner choice:
  - a one-off manual run that downloads an older simulator runtime, if the runner permits (unverified);
  - an owner check on an older iPhone.

  The result is recorded as untested if neither is possible.

### Liquid Glass

- **Screenshots on the newest iOS 26 simulator**, in light and dark: tab roots, a pushed detail with content scrolling under the bars, the Settings sheet, and recording.
- **Checks:**
  - the bars are system glass, not a Compose surface;
  - no custom background is set on the bars;
  - the content stays legible;
  - Reduce Transparency and Increase Contrast render opaque or high-contrast bars, captured through `simctl` accessibility settings where supported.

### Android regression

- **Canonical screenshots** (524) are regenerated and must be **identical**.
- The **instrumented suites** at API 28, 35 and 36 and the **API 35 optimised gate** must pass unchanged.
- **Release APK size** is compared with 22,912,796 bytes; a difference over a few KB must be explained.
- **No change** to permissions, minSdk 28, R8 rules, exercise artwork or Dream Routes assets.

## 6E results

- **Android regression:**
  - the matrix at API 28, 35 and 36, the optimised API 35 gate and the canonical screenshots passed on `20b740a9` (run 48146644434);
  - canonical differences are only time-dependent (N23-29);
  - the unsigned release APK is 22,865,321 bytes, unchanged.
- **Signed upgrade:** verified before publication from the published 0.22 APK (see [PART_6E_RELEASE.md](PART_6E_RELEASE.md#authentic-signed-upgrade-before-publication)).
- **Apple:**
  - the shared tests passed in all three attempts;
  - all 24 UI tests passed at least once on `20b740a9`;
  - no single `apple-shared` attempt passed. This was accepted under an owner-approved exception for 0.23 only (N23-30).
- **Older-iOS fallback and iPad:** build-checked only; no runtime was available.

## Physical checks (owner, outstanding)

- An iPhone on iOS 26:
  - Liquid Glass bars;
  - swipe-back;
  - recording with the screen locked;
  - reminder taps from the lock screen;
  - HealthKit import;
  - VoiceOver and Dynamic Type at the largest sizes.
- An iPhone on iOS 16–18 (if available): the fallback appearance and behaviour.
- The 0.22 physical items remain open: S24 GPS and Samsung Health, Android notification taps, Android signed upgrade on a phone, battery, size and startup, TalkBack, and long iOS background periods (H22-06).
