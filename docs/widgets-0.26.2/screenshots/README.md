# Widget visual review and local verification

The files below are Android framework previews from the production `RemoteViews` renderer on API 34 using Robolectric’s native graphics mode. They use synthetic schedules, Android fonts and the application’s actual resources. The single widget PNGs have transparent outer corners and were drawn at 3× density. The contact sheet arranges those captures for easy comparison.

[Open the Android review sheet](android-preview/race-day-dreams-widget-review.png)

[API 28 emulator home screen](android-launcher/api28-small-running-medium-hybrid.png) shows the installed small running and medium hybrid widgets together on Launcher3 using a synthetic snapshot. The launcher selects a more compact layout than the wider preview examples below.

| Preview | Evidence |
| --- | --- |
| [Small running, light](android-preview/android-small-running-light.png) | A running prescription leads the jade tile. |
| [Small strength, reps](android-preview/android-small-strength-reps-light.png) | Barbell back squat is the headline, with 3 × 8 reps and lower-body workout context. |
| [Small strength, timed, dark](android-preview/android-small-strength-timed-dark.png) | The full single-arm kettlebell suitcase hold name, its signature caption and duration per side. |
| [Small strength, 200% text](android-preview/android-small-strength-timed-200-percent.png) | The full timed exercise and prescription in the 148 × 180 dp tile. |
| [Restricted strength, 200% text](android-preview/android-restricted-strength-200-percent.png) · [Minimum size, 200%](android-preview/android-minimum-strength-200-percent.png) | The full timed exercise and prescription at 116 × 132 and 110 × 110 dp. Restricted tiles omit the decoration and footer to protect readable space. |
| [Medium hybrid, light](android-preview/android-medium-hybrid-light.png) | Separate jade and violet tiles. The strength tile shows its signature name, prescribed time, exercise count and estimated duration together. |
| [Medium strength, reps, dark](android-preview/android-medium-strength-reps-dark.png) | The rep-based signature on the left, its prescription and total workout estimate on the right. |
| [Rest day, dark](android-preview/android-medium-rest-day-dark.png) · [No upcoming sessions, light](android-preview/android-small-no-upcoming-light.png) | A known rest day and an empty upcoming schedule have distinct headings and content. |

## Validation

- Source `9b29eea9a294e9329ea1b7c9f05798a765bfd741` assembled locally with `:app:assembleDebug`. The 71 passing shared UI tests were reused from the clean run on identical shared code, including seven widget tests on scheduling, real prescriptions, completion, signature selection, cache rollover and missing references. The modified renderer uses the repository-pinned Kotlin formatting.
- A temporary native Android capture harness exercised all ten configurations. It checked the measured text layout and clipping bounds for the whole signature name and prescription, their relative font sizes, caption suppression at larger text and restricted sizes, and the original count and estimate in both medium strength layouts. It also checked the empty-schedule title. The harness and its dependencies are local review tooling.
- The debug APK is 71,184,308 bytes at `0.26.1-test1 / 40`, min API 28. Its 19 named widget XML files occupy 11,502 compressed bytes. The review PNGs live under `docs/`. A matched release APK comparison remains a release check.
- Working exercise counts and duration use the existing shared projection and established workout estimators. The earlier authored-workout test covers a calculated estimate that differs from the requested duration. Names, prescriptions, units and optional estimates are read from the snapshot.
- The API 28 stock launcher recovered from a System UI stall and hosted both widgets. Android 12+ launcher previews, physical screen-reader review and iOS widget rendering remain open. Apple CI compiled and embedded the optional extension for iPhone and simulator separately from the app-only distribution packages. Physical App Group provisioning remains open. [WidgetKit preview fixtures](../../../iosApp/TrainingWidget/TrainingWidget.swift) · [Final validation](../FINAL_VALIDATION.md)

## Design acceptance

| Criterion | Review result |
| --- | --- |
| Task clarity | Day and discipline are identified. Rest is distinguished from a schedule with no upcoming sessions. |
| Visual hierarchy | The exercise name leads strength. The prescribed work leads running. |
| Interaction efficiency | The medium hybrid view retains independent activity tap targets. Launcher interaction remains a platform check. |
| Progressive disclosure | Medium has room for workout context. Compact and enlarged tiles give the name and prescription priority. |
| Consistency | The fixed jade and violet accents accompany written discipline names. The strength treatment follows the approved reference and shared default. |
| Visual quality | Light, dark, rep-based, timed, hybrid, rest and empty cases were inspected in the actual Android rendering. |
| Accessibility | The full timed example fits at 200% in both regular and minimum test dimensions. Platform screen-reader order and Apple Dynamic Type remain physical or simulator checks. |
| Functional integrity | Snapshot data and the existing workout estimators supply the display. The patch draws and labels them in the existing read-only widgets. |

[Implementation, platform boundaries and physical-device checklist](../IMPLEMENTATION.md)
