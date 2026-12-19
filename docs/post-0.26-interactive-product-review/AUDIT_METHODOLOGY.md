# Audit methodology

## What was tested

- **Build under test:** the published `Race-Day-Dreams-0.26.0-test1.apk` (versionCode 39, release-signed, SHA-256 `49c4213d…077b`). It was not rebuilt or modified. The production source at `3ac6a252` is identical to the source tested by the previous audit: `git diff 3ac6a252 -- app sharedDomain sharedUi` is empty.
- **Device:** Android 9 (API 28) x86_64 emulator, 1080 × 2280 px, 440 dpi, with software CPU and GPU emulation (no KVM). See [EMULATOR_ENVIRONMENT.md](EMULATOR_ENVIRONMENT.md).
- **Interaction:** every observation in this review comes from real taps, typing, swipes, system key events, permission dialogs, location injection, process kills and a device cold boot. These were driven through `adb` and the UI Automator accessibility tree. The tooling is [`scripts/audit/ui.py`](../../scripts/audit/ui.py) plus small shell loops. It is development-only and not packaged.

## Evidence levels used in every register

| Level | Meaning |
|---|---|
| **Executed (interactive)** | Performed in the published app through the UI on the emulator; screenshot captured. |
| **Executed (artifact)** | Checked automatically against the published APK file itself (e.g. artwork bytes). |
| **Partially verified** | Part of the flow was executed; the rest needed data, time or hardware that was not available. |
| **Prior evidence** | Not re-executed here; the previous audit (PR #72) or 0.26 release CI covers it on identical source. |
| **Unverified** | Neither executed nor covered. Scored N/A. |

Source code was read only to explain what the UI showed (root cause) or to explain why a path does not exist. Source reading never replaced executing a feature, and no feature is reported as passing from source inspection alone.

## Profiles and data

- **HYB (hybrid):** created entirely through the UI. Half marathon "Spring Half" on 18 Apr 2027, 3 runs a week (Tue/Thu/Sat), gym Mon/Wed. Then, through the UI: a GPS run, a bouldering session (3 problems), two generated Gym Now sessions, a strength programme (Get stronger, 2 days a week, barbell) and the programme workout "Full body 1".
- **Fresh profiles** for the journeys were made with `pm clear` followed by the UI onboarding (see user-journeys/).
- **Seeded history:** where a journey needs months of history, this is stated in that journey. No months-long usage is claimed. A simulated history is never described as real use.
- No genuine owner data or health data was used. No Health Connect provider exists on the image.

## Location (GPS) testing

A synthetic route was injected with `adb emu geo fix` (one fix every 2 s, about 6 m per fix). This shows how the app handles a stream of good fixes, pause/resume, backgrounding and process death. **It is not evidence of real-world GPS accuracy.** The emulator cannot inject poor horizontal accuracy, batched or delayed delivery, or stationary drift. Those cases are therefore *Unverified* here, and physical Galaxy S24 GPS validation remains outstanding.

## Timing

Software emulation is many times slower than a phone. **No responsiveness, frame-rate or duration observation from this emulator is reported as a performance finding.** Logging efficiency is measured in **actions** (taps, text entries, confirmations) and **screen transitions**, not seconds. Emulator speed is not human task time.

## Accessibility

TalkBack is not present on this AOSP system image, and Play services are not available to install it. Accessibility was therefore assessed through:
- the accessibility node tree (content descriptions and labels, as TalkBack would announce them);
- font scale 1.3 and 2.0 (`settings put system font_scale`);
- display-size and narrow-width runs (`wm density` / `wm size`);
- light and dark themes (`cmd uimode night`).

These checks are **not** a screen-reader test. TalkBack and VoiceOver on physical devices remain owner acceptance items.

## Exercise guides

- **Automated, all 382:** the previous audit's catalogue sweep (identical source) plus a new check of the published APK: all 377 `guide_*.webp` files are present byte-for-byte.
- **Interactive:** a risk-based sample of 52 exercises, each opened through library search, with the "How to do it" tab, illustration, muscle map and steps captured. The sample covers technically demanding, recently added, unilateral, equipment-variant and unusual-logging exercises, and the 0.26 preparation additions. Only those 52 were inspected on screen; the other 330 were **not** visually inspected in this review.

## Scoring

The rubrics and weights are those set in the brief; they are reproduced in [FEATURE_SCORECARDS.md](FEATURE_SCORECARDS.md) and [PRODUCT_QUALITY_SCORECARD.md](PRODUCT_QUALITY_SCORECARD.md). Every score cites observations. Where a dimension could not be observed it is N/A with a reason, and the coverage figure next to the score shows how much was observed. Unverified dimensions are never removed in order to raise a score.

A score that differs from the previous audit's score is **not** a product improvement or regression. The production code is identical; differences reflect the new evidence (interactive vs. source/domain), and each material difference is explained in [PREVIOUS_AUDIT_COMPARISON.md](PREVIOUS_AUDIT_COMPARISON.md).

## Competitors

Competitor findings are **desk research** from public product pages, help centres and app-store listings, dated 15 Dec 2026 ([COMPETITOR_RESEARCH_SOURCES.md](COMPETITOR_RESEARCH_SOURCES.md)). No competitor app was installed or used: the emulator has no Play Store, and no subscriptions were bought. Competitor standings are therefore qualitative, and no precise competitor scores are assigned.
