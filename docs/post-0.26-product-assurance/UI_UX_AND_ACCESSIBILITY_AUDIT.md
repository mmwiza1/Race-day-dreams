# UI/UX and accessibility audit (checkpoint A4)

## Method and limits

The evidence has four parts:

1. **CI screenshots.** `docs/screenshots/` holds 533 PNGs, rendered by Android instrumentation at API 35 on `16c4ed25`. Those are the validated 0.26 sources, and only `docs/` differs on the published `3ac6a252`. There are 150 large-font variants and 135 dark variants.
2. **The 18 preparation screenshots from 9E** (`docs/workout-preparation-0.26/9e-screenshots/`).
3. **Source inspection** of the shared and Android UI.
4. **Existing automated semantics tests**: 64 sharedUi unit tests, and Android instrumentation at 9G.

**What I looked at myself.** I opened and reviewed **25 screenshots** as contact sheets:

- Home: light, dark and large-font, plus hybrid Home.
- Record a run.
- Gym Now.
- Bouldering: empty, home, session, and large-font home.
- Settings.
- Progress: running, and the strength focus.
- Strength: home, dashboard at large font, generated workout, log with previous values, muscle workload and PBs.
- Bench press guide.
- Live run: statistics at large font, and paused in dark mode.
- Onboarding.
- Calendar week.
- History.

The other 508 screenshots were **not individually inspected** in this audit.

**What I could not do.** No emulator, TalkBack, VoiceOver, simulator or physical device was available. Screen-reader behaviour is **not** established here; it remains owner acceptance item F26-17.

## 1. Design consistency

The design is coherent across the screens I reviewed. Each discipline has its own tonal colour: running is blue, strength violet, bouldering magenta and progress green. Every discipline page uses the same hero card (overline, title, one primary pill action, secondary rows). Material 3 typography, spacing and the five-tab navigation bar are consistent. Dark mode keeps both hierarchy and contrast, and the large-font variants reflow without clipping in the samples I reviewed.

**I recommend no redesign.** The established 0.18 design system is applied consistently.

Specific observations:

| Area | Observation | Assessment |
|---|---|---|
| Whitespace and card spacing | Cards use consistent 12–16 dp gutters. No excessive empty space appeared in the samples. | OK |
| Primary actions | Each screen has one filled pill action ("Start with Live Coach", "Gym now", "Start bouldering session", "Start GPS recording"). | OK |
| Navigation depth | Bouldering takes three steps (Strength → Bouldering → Start). It is not reachable from Home, Calendar or Progress until a session exists. | PA26-009 (A2) |
| Gym Now preview | The header shows the requested minutes, not the estimate. | PA26-001 (A2) |
| Gym Now equipment chips | The Q-Rope and rower chips change nothing and the screen does not say so. | PA26-003 (A2) |
| Strength past-workout log (Android) | **"Use previous sets"** (replaces every set with the last workout's sets, after confirmation) and **"Use last working set values"** (fills the entry fields only) both appear on an empty log, with similar wording. "Save exercise" and "Finish workout" form two save levels. The disabled "Finish workout" makes the order understandable. | PA26-020 (Low) |
| Complete backup location (Android) | It is on "Record a run", not in Settings. | PA26-016 (A3) |
| Bouldering empty state | The statistic reads "Climbing time · **None**". "0 min" or "—" would be clearer. | Cosmetic; noted, no ID |
| Progress tab order | Running and Strength swap order with the primary focus (running-first versus strength-first users). This is deliberate (0.25 8F.3) and the selected tab is always the user's focus. | Intentional |
| Units | Distance is in km, pace in /km, load in kg with the per-dumbbell label (0.24 7D), and Carioca in metres per direction (9G). No inconsistent units were seen. | OK |
| Save and discard | Drafts persist for strength (`SqliteStrengthDrafts`) and preparation (9F). Forms show "Clear set entry" or "Cancel set edit" before discarding. No unexpected loss of entered values was found in source. A UI tap test was not executed. | OK (source) |
| Confirmation dialogs | Present for destructive actions (delete workout or session, replace sets, restore). I found no redundant confirmations. | OK (source) |

## 2. Accessibility

| Check | Method | Result |
|---|---|---|
| Decorative icons | Source | Three `contentDescription = null` sites, all decorative (a glyph paired with text, a destination icon beside its label, a route image behind a captioned card). There are no unlabelled icon-only buttons. |
| Charts | Source | All 15 `Canvas` calls (in 8 sharedUi files) sit in files that provide `semantics`/`contentDescription` summaries (7E, 8F). This is a file-level check; per-chart announcements were not screen-reader tested. |
| Touch targets | Source | 72 files apply `heightIn(min = 48.dp)`, `CoachSpace.Touch` or `minimumInteractiveComponentSize`. The samples showed no undersized controls. |
| Large text (200 %) | Screenshots | The large-font Home, live run, Strength dashboard and bouldering screens reflow and truncate nothing in the samples. Headings wrap ("Start bouldering session" breaks onto two lines), which is acceptable. |
| Colour-only information | Screenshots and source | The muscle map's "Trained directly" and "Supporting only" use two red tones, but a legend and the text list beneath ("Glutes 279 sets…") carry the same information. Calendar markers pair colour with fill or outline and a key. OK. |
| Contrast | Screenshots | Dark mode keeps text contrast on the tonal cards. A programmatic contrast audit was **not** executed here; 7E A24-01..08 covered contrast fixes. |
| Headings and focus order | Source | Section titles use `semantics { heading() }` (for example `DiagnosticExport.kt`). Focus order follows composition order. **Not verified with a screen reader.** |
| Error announcements | Source | Form errors are rendered as text next to the field. Live-region announcement was not verified. |
| Exercise guidance | Screenshots and source | Illustrations carry descriptive `contentDescription` (`GuidanceArtwork.kt:28`). Muscle names are available as text. |

**No accessibility defect was confirmed.** The gap is evidence: TalkBack and VoiceOver use, Dynamic Type on iPhone, and the iOS large-text layouts were not executed. That stays with F26-17 / owner acceptance.

## 3. Findings from this area

| ID | Title | Class | Severity |
|---|---|---|---|
| PA26-020 | Two similar prefill actions on the Android past-workout log ("Use previous sets" and "Use last working set values") | UI/UX friction | Low |

Findings first recorded elsewhere also affect UX: PA26-001, PA26-003, PA26-009 and PA26-016.
