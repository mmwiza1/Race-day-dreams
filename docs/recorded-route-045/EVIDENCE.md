# 0.45 recorded route review

All runs here are synthetic. The approved image is design work. The baseline is the prior Android instrumentation capture. New Android images are real Compose component renders in an isolated Android host test, without device chrome or the enclosing activity. They do not establish on-device behaviour.

| 0.44 app | New Android host · light | New Android host · dark |
|---|---|---|
| ![Circular fixture](before.png) | ![Irregular pace route and story](android-host/pace.png) | ![Dark](android-host/dark.png) |

[Approved benchmark](approved.png) · [Plain](android-host/plain.png) · [Heart rate](android-host/pulse.png) · [Chart tap and matching route ring](android-host/selection.png) · [Average only and GPS break](android-host/missing.png) · [200%](android-host/large.png)

[Splits](android-host/splits.png) · [Pace](android-host/card-PACE.png) · [Heart rate](android-host/card-HEART_RATE.png) · [Elevation](android-host/card-ELEVATION.png)

## Reproduction and review

Temporary Robolectric 4.15.1 API 35 native graphics harness, xhdpi, 392 dp width with extra vertical space for the scrolling contents. Render RouteCard in SharedRaceDayTheme with the irregular path from CoachingScreenshotTest, 1,801 one-second records, then draw the Compose view to PNG on idle. For missing data clear timed HR, retain the summary and flag a discontinuity at sample 800. For related cards use SharedRunAnalysis. The initial window capture timed out. Direct view rendering passed. No test harness dependency ships. For full Android activity capture use CoachingScreenshotTest during scheduled integration checks.

Compared to the study the summary uses the measured 6.19 km and explicit moving time. The gradient, graph, labels and story remain readable in both themes. The large type render wraps the marker toggle and metrics and replaces tight endpoint captions with a key. The numeric legend, chart height, checks, readout and step actions supplement colour. The active ring can cover a nearby distance badge. At a crossing use the profile to disambiguate. Real small-phone scroll, switch control, TalkBack and VoiceOver remain device checks.

Local evidence includes 12 RunAnalysis040Test cases, three RecordedRouteTest cases and the Android host render exercise passing. The iPhone Kotlin script compiled shared production and test sources. It does not execute XCTest. Do not infer full history performance, hardware GPS reliability or physical accessibility results.

## Draft checks on 69222cb

[Apple job](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53152287838/job/164593965742) passed. Original PNG attachments from ios-review-screenshots artifact 18411079573, iPhone 17 Pro simulator.

| Short simulated recording | Separate virtual course |
|---|---|
| ![Activity summary with Route selected](iphone-simulator/ios-recorded-route-synthetic.png) | ![Dream Route Tokyo](iphone-simulator/ios-dream-route-card.png) |

The recording capture ends at the summary. It confirms entry to the selected route and shows a rounding difference between the overall distance (one decimal) and card (two). It cannot verify the canvas. The follow-up XCTest scrolls once and attaches ios-recorded-route-canvas before GPX export. Inspect that attachment on the next run. Also review a longer trace with timed HR on iPhone.

[Android emulator](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53152287838/job/164593965543) exceeded the existing 20-minute step limit. Last progress 669/1038 with zero failures reported. No completion evidence for GpsRunDetailTest. Run that class first at integration, including selection and large dark text, then the full required set. No workflow edits. Local Android instrumentation compilation and all 30 gate script tests passed.

[Inventory check](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53152287837/job/164593965887) caught S080's stale generated status. Regenerated it and synchronised INVENTORY.md (14 changed, 137 potentially reusable). All nine scripts/test-ci-report.py tests passed locally after correction. Remote formatting passed. No release sign-off.
