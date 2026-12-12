# Application-wide accessibility audit (0.24 Part 7A)

Audited on 9 December 2026 against `main` at `524a3357`. This is the **investigation** stage.
Remediation is planned for 7E.

## Evidence levels

Every finding states which kind of evidence supports it:

| Level | Meaning | Used in 7A? |
|---|---|---|
| **S: static source** | Read from Kotlin or Swift source or resources | Yes |
| **C: computed** | A measurement derived from source values (for example contrast ratios) | Yes |
| **T: automated test** | Existing instrumented or XCUI tests that exercise semantics | Existing tests cited only. No tests were run in 7A. |
| **V: simulator/emulator observation** | TalkBack or VoiceOver observed on a virtual device | **No.** This container has no KVM or simulator. |
| **P: physical device** | Real-device TalkBack, VoiceOver, Dynamic Type or switch control | **No.** It has been outstanding since 0.21. |

No compliance claim is made. In particular, nothing here shows that TalkBack or VoiceOver users
can complete any workflow. That needs V and P evidence in 7E and 7F.

## Standards applied

- **Material accessibility guidance:** 48 dp targets, content descriptions, state descriptions,
  headings, traversal, and text scaling to 200%.
- **Apple Human Interface Guidelines:** VoiceOver labels, traits and values; Dynamic Type; 44 pt
  targets; native confirmation alerts.
- **WCAG 2.2 principles adapted to native apps:**
  - 1.1.1 non-text content;
  - 1.3.1 info and relationships;
  - 1.4.1 use of colour;
  - 1.4.3 / 1.4.11 contrast;
  - 1.4.4 resize text;
  - 2.5.8 target size;
  - 3.3.2 labels or instructions;
  - 4.1.2 name, role, value.
- **Project standard:** `docs/UI_DESIGN_STANDARDS.md` (targets at least 48 dp, reflow at 200% text,
  TalkBack and VoiceOver where available).

## Baseline measurements

Scope: `app/src/main/java`, `sharedUi/src/commonMain` and `sharedUi/src/iosMain`.

| Check | Result | Level |
|---|---|---|
| Hard-coded `fontSize = N.sp` | **0**. All text uses theme typography, so it scales with the system setting on Android. | S |
| `heading()` semantics | 51 | S |
| `stateDescription` | 42 | S |
| `liveRegion` | 41 (live run panel, gym rest and timers among them) | S |
| `toggleable` / `selectable` with roles | 25 | S |
| Raw `.clickable` | 13. Five reviewed: the calendar day uses `clearAndSetSemantics` with role, selected state and label; the set-row edit uses `Role.Button`; disclosure rows use state descriptions; **one** (muscle workload row) has no role (A24-03). | S |
| `contentDescription = null` | 3 (decorative) | S |
| Canvas charts | 14 files; **13** attach semantics. The 14th, `CityLandmarkArtwork`, is decorative art. | S |
| Tap-gesture chart selection | 4 charts. Strength progression and running trends expose per-point semantics with click actions. The Android-only PB trend and weight chart announce every point in one description but cannot focus a single point (A24-05). | S |
| `maxLines = 1` | 19 (set table cells, chips, shell titles, bouldering rows) | S |
| Discipline accent contrast | All six accents pass WCAG AA in both themes. Light primary on white: 6.50–7.87:1. Light container with #161616 text: 13.8–14.3:1. Dark primary with #161616: 10.6–11.4:1. Dark container with white: 9.4–10.8:1. | C |
| Font-scale tests | 9 Android instrumented test files set `fontScale` (Coaching interaction, Gym Now, Training Trends, Dashboard, Bouldering, Exercise detail, Activity history, Onboarding, screenshots) | T (existing) |
| Screenshots at 200% text | Earlier releases captured light, dark and 200% views (for example 0.11's 46 additions) | T (historical) |
| iOS XCUI | 24 UI tests drive the app through the accessibility tree. That shows elements are exposed to UIAccessibility, not that VoiceOver reads them well. | T (existing) |
| Exercise images | 246/246 have a written description that becomes the accessible label on both platforms (`AppleGuidanceImage` passes `art.description()`) | S |
| Destructive actions on iOS | `UIAlertController` confirmations (0.23 6C) | S |
| Dynamic Type on iOS | Compose Multiplatform text sizes come from the theme. Whether iOS Dynamic Type changes them, and at which sizes, **has not been verified**. | Unverified |

## Findings by severity

Severity is about genuine usability barriers, not cosmetic preference.

### High

**None confirmed from static evidence.** Two **unverified risks** are high priority for 7E because
the evidence needed to rule them out does not exist yet:

- **A24-R1: iOS Dynamic Type.**
  - Risk: if Compose text does not follow the iOS content size category, low-vision users cannot
    enlarge text on iPhone.
  - Check: simulator runs at accessibility sizes (AX1–AX5) on Today, Strength logging, Settings and
    recording.
- **A24-R2: TalkBack and VoiceOver completing the core strength workflow.**
  - The workflow: start a free workout, add an exercise, enter a set, save the exercise, then
    finish the workout.
  - Risk: elements are exposed, but reading order, set-table semantics and dialog focus have only
    been tested by scripts.
  - Check: a scripted TalkBack and VoiceOver walk-through on emulator and simulator, then physical
    devices.

### Medium

| ID | Finding | Where | Level | Proposed fix |
|---|---|---|---|---|
| A24-01 | Load and side conventions are not stated in set entry labels. "Load (kg)" and "Reps" do not say per dumbbell or per side, so screen-reader and sighted users alike enter ambiguous values (WCAG 3.3.2). Same root cause as F24-07 and F24-08. | `StrengthSetTable.kt:70–93`, Android historical form | S | Catalogue conventions drive full labels: "Load per dumbbell (kg)", "Reps per side". |
| A24-02 | Illustrations that do not match the exercise. `pistol-squat` describes an assisted pistol. `walking-lunge` is labelled barbell but shows bodyweight. `dumbbell-lunge` (a reverse lunge) has a generic name. Screen-reader descriptions faithfully describe a different movement from the title. | Catalogue | S | Corrections in 7B (F24-01, F24-03). |
| A24-04 | Single-line truncation at large text. Set-table cells, chips and shell titles use `maxLines = 1`. At 200% text, exercise names and values may truncate, and only the ellipsis is visible. Earlier 200% captures covered some screens; the set table with long new names (for example "Kettlebell Tandem-Stance Around-the-Body Pass", 45 characters) has not been checked. | `StrengthSetTable.kt:279,288,363,559`; `CoachShell.kt:67,129`; others | S | Render the longest new names at 200% in 7B and 7E. Allow two lines, or stack, where values truncate. |

### Low

| ID | Finding | Where | Level | Proposed fix |
|---|---|---|---|---|
| A24-03 | The muscle-workload disclosure row uses `.clickable` without `Role.Button`. Its state text is "Tap to show exercises" rather than "Collapsed" or "Expanded". | `StrengthProgression.kt:490` | S | Add the role and standard state wording. |
| A24-05 | The Android-only PB trend and weight charts select a point by tap only. All values are announced in one long description, which is long with many points. | `StrengthTrend.kt:42`, `ReviewAndWeightScreens.kt:56` | S | Follow the strength-progression pattern of per-point semantic nodes, or a list. |
| A24-06 | Duration is a free-text field ("seconds or m:ss"). It works, and validation messages exist. A structured minutes and seconds entry would be clearer and avoid parsing mistakes. | Android historical form; shared set entry | S | Consider with E-1 (hold timer) in 7D. |
| A24-07 | Exercise search does not match equipment or body-area words, so users who rely on search rather than chip filters miss results. | `ExerciseSearch.kt` | S | E-4 in 7D, or document the filters. |
| A24-08 | Duplicate catalogue entries (three barbell lunges, two dumbbell reverse lunges, two barbell rows, two machine calf raises) add noise to every list, which is worse when browsing with a screen reader. | Catalogue | S | Hide the legacy duplicates (D-4). |

### Not findings (checked and acceptable from source)

- **Recording screen:**
  - pane title "Live run";
  - polite live regions for changing metrics;
  - touch targets at least 48 dp (`CoachSpace.Touch`) and 56 dp;
  - heading semantics.
- **Calendar days:** combined label, selected state and button role.
- **Colour independence:** colours are not used alone for status in the reviewed lists. Calendar
  and dashboards carry text labels. This still needs a visual check in 7E for every chart legend.
- **Contrast:** the discipline accent tokens all pass AA. Neutral Material 3 colour roles were not
  re-audited.

## Screens covered and 7E coverage plan

| Area | Static review in 7A | 7E evidence to collect |
|---|---|---|
| Today / Home | Shell and cards: headings, live regions | TalkBack and VoiceOver order; 200% and AX5 captures |
| Plan / Calendar | Calendar day semantics OK | Week grid traversal; reschedule dialog focus |
| Progress | Charts expose semantics; green accent AA | Chart walk-through; colour-only legend check |
| Strength (library, Gym Now, live workout, history, analytics) | A24-01 to A24-05, A24-07, A24-08 | Full free-workout workflow with a screen reader; set-table reflow |
| Bouldering | `maxLines=1` rows; traversal groups present | Grade picker and attempts with a screen reader |
| Settings | Amber accent AA; iOS page sheet | Switch semantics; destructive confirmations |
| Recording | Live regions, targets | Start, pause and finish with a screen reader; locked-screen and accessory behaviour (iOS 26) |
| Supporting (routines, body, shoes, milestones) | Images described | Routine step reading order |

7E must label every result with its evidence level (S, C, T, V or P), as this document does.
