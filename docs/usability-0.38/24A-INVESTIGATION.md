# 24A — What 0.37 does today

Baseline: published 0.37.0-test1 / 55, source `4e59b4723` on `main`. Each finding below was checked in the 0.37 source.
What it looks like is recorded by the walk `scripts/audit/walks/u38.txt`, run on the published 0.37 files and again on 0.38
([BASELINE_SCREENS.md](BASELINE_SCREENS.md)). The register is
[FINDINGS.md](../post-0.35-comprehensive-product-audit/FINDINGS.md).

## The 15 findings

| ID | Still true in 0.37 | Cause | Where | Same cause elsewhere | Tests today |
| --- | --- | --- | --- | --- | --- |
| ACC-01 | Yes, Android | Rows are 46 dp high in the older Java goal form | `OnboardingView.java` | None once ARCH-01 is done | Look and colour only |
| ACC-02 | Yes, both | One of about 40 fields sets the error state. The rest show a separate line of red text | 42 raw text fields in 28 files | Every form | One field |
| ACC-03 | Yes, Android | The restore screen draws a bar with no words | Data and storage | `CoachLoading` already does it properly | None |
| ACC-04 | Yes, both | Segmented controls and tabs squeeze or clip their words | Calendar, Progress, exercise page | Every segmented control | Settings only (0.35.1) |
| ARCH-01 | Yes, Android | The first-run goal form is a 1,232-line Java view inside a Compose page. iPhone uses the shared Kotlin form | `GoalFormScreen.kt`, `OnboardingView.java`, `MainActivity.java` | — | Both forms, separately |
| UI-01 | Yes, both | Drawn shoes carry marks close to real logos | Four guides clearly, two more to check | None found in 541 pictures | None |
| UI-02 | Yes, both | Selection brackets were left in the picture | Lying Windshield Wipers | None found | None |
| UI-03 | Yes, both | A repeated pose, a missing jump, a cropped bar | High Knees, Pop Squat, Landmine Press | None found | None |
| UI-04 | Yes, Android | Dates are entered three ways: a picker, typed ISO text and typed DD/MM/YYYY | Programme start, races, goals, baselines | 14 screens pass their own date field in | Picker only |
| UI-08 | Yes, both | Chip rows set the gap across but not down. Narrow boxes break words | Race form, check-in, paused run, bouldering | 134 wrapping rows | None |
| NAV-02 | Yes, Android | The top bar says "Race Day Dreams" on every page except Settings | `CoachShell.kt` | iPhone already names its pages | Title of Settings |
| UX-09 | Yes, both | Fixed text is shown without checking that it applies | Home, recovery, run detail, warm-up | — | None |
| UX-10 | Yes, both | Words from the code reach the athlete | Restore, programme preview, custom exercise, PBs, evidence | — | None |
| UX-12 | Yes, both | The workout picker lists the last 14 sessions counted from today, not from the run | `SharedRunDetailSections.kt` | — | None |
| DATA-03 | Yes, both | Android accepts any weight above zero, does not read "72,5", and deletes at once. The shared page asks nothing either | `ReviewAndWeightScreens.kt`, `SharedBodyMeasurementsCoordinator.kt` | Height | Zero and above 1,000 kg are refused in `BodyWeight` |

Already partly answered, and not to be done again: 0.35.1 fixed the Settings page (nine groups, wrapping at large text) and its
title. 0.28 gave set entry one reading of numbers, commas included (`EntryNumbers`). 0.31 made one loading component. iPhone
already has native dates and a Done key.

## The other authorised work

- **History filters.** Android has kind, search, dates, run type and "Clear filters" (`WorkoutHistoryScreen.kt`). iPhone has
  none. The rule itself is already shared (`WorkoutHistoryQuery`), and only the screen and its paging are Android's.
- **Coaching notes.** A note's identity (`Advice.key`) holds the kind, the date and the sessions. "Keep as planned" stores that
  key. Three things repeat:
  1. A weekly pattern includes every session in it, so one changed session makes it look like a new note.
  2. A note that has not been answered fills the same card, just as loudly, every day.
  3. There is no way to see what was decided, and no way to take back "Keep as planned".
- **Settings.** The nine groups are in place. This release checks them and changes no structure.

## Components

| Part | Implementations | Decision |
| --- | --- | --- |
| Text and number fields | `CoachTextInput`, plus 41 raw fields, 8 of them behind private helpers | One field |
| Set table cells (weight, reps, seconds) | 2 compact cells in `StrengthSetTable` | Keep: a table needs a compact cell. Add error and name |
| Dates | Android `DateInput`, two label-guessing wrappers, iPhone's native sheet, typed text | One date field. iPhone keeps its native sheet |
| Times of day | Host pickers | Keep |
| Chips | 134 wrapping rows with their own spacing | One chip group |
| Segmented controls, tabs | Material rows used directly | One control that wraps or scrolls |
| Toggles | Shared switch row (0.35.1) | Keep |
| Sliders | None | — |
| Errors | About 50 separate red lines, some announced | On the field, plus one announced line near Save |
| Destructive questions | `DestructiveConfirmation` (native on iPhone) | Keep, and use it for weights |
| Bottom sheets | One, the calendar day | Keep |
| Buttons, cards, headings, rows | `CoachButton`, `CoachCard`, `SemanticCard`, `CoachHeading`, `ActionRow` | Keep |
| Charts | Running trends, health, pace range, weekly bars | Keep the drawings and check the words |
| Muscle maps | `anatomy/MuscleMap.kt` | Keep the drawing and check the words |
| Coaching notes | `HybridAdviceCard` | Keep, with a quieter second state |

ARCH-01 is where one thing has two implementations that behave differently. Android's form explains the goal types and strategies,
says why Performance is not offered, steps back through its pages and refuses past race dates. The shared form lacks those, so they
move across before the Java form is removed.

## Design rules that already apply

[UI_DESIGN_STANDARDS.md](../UI_DESIGN_STANDARDS.md) stays the authority, with
[RACE_DAY_DREAMS_DESIGN_BENCHMARK.md](../RACE_DAY_DREAMS_DESIGN_BENCHMARK.md) and the approval rules in `AGENTS.md`. Kept as they are:
a colour for each sport, one clear main action, semantic cards, short summaries before detail, amber Settings icons, and light and
dark themes. The missing part is a written form standard. 24B adds it to that document.

## Design inconsistencies

| # | What differs | Fixed in |
| --- | --- | --- |
| 1 | An error is red text below the form on most pages, and on the field on one | 24B |
| 2 | A date is a picker, ISO text or DD/MM/YYYY | 24B |
| 3 | A unit is in the label, in brackets, after the box or missing | 24B |
| 4 | Chips touch when they wrap | 24B |
| 5 | Android's first form looks and behaves unlike the rest of the app | 24B |
| 6 | Tabs clip their words at large text | 24C |
| 7 | A sub-page has no name on Android and has one on iPhone | 24D |
| 8 | History can be filtered on Android only | 24D |
| 9 | The words "evidence", "prescription" and "retained" appear beside plain ones | 24D |

## Pass marks

1. No text field outside the shared field, the set table and the search box. A test fails the build otherwise.
2. A wrong value marks its own field, says what to enter, is read together with it, and keeps what was typed.
3. No date is typed as text in a form.
4. A body weight outside 30 to 300 kg, or far from the last one, is saved only after a question. Zero, less than zero and more than
   1,000 kg are refused by the rule itself. Existing records are untouched.
5. One goal form on both platforms, with every explanation Android had. An unfinished form from 0.37 still opens.
6. At 200% text, every tab, chip and main button can be read and reached on a 320 dp screen.
7. Every Android sub-page shows its own name, using iPhone's word for it.
8. iPhone's history has the same filters as Android's.
9. None of the listed internal words appears on an athlete's page. A test keeps it so.
10. The same unanswered note is shown in full once and quietly after that. A changed one returns in full. Underneath, the
    simulated athletes get the same notes as in 0.37.
11. Every corrected picture matches its written steps, or is reported as not corrected.
