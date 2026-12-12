# 0.24 Part 7E — accessibility results

Evidence levels (as in [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md)): **S** source inspection,
**C** calculation, **T** automated test, **V** simulator or emulator observation, **P** physical
device. No **V** or **P** evidence was possible in this environment (no emulator, simulator,
Xcode or device). **TalkBack and VoiceOver have not been tested and are not claimed to pass.**

## Fixes

| ID | Change | Where | Evidence |
|---|---|---|---|
| A24-01 | Load entry labels say "each weight" for per-implement loads, and "total" when chosen on a mixed-equipment exercise; repetition labels say "per side" or "per direction"; rope pulls say "total, both hands". Ordinary barbell labels are unchanged. Saved older sets keep their unqualified labels | Gym Now, Android past-workout form, shared iOS form (`SetDetailsPolicy.loadEntryQualifier`, `repetitionsQualifier`) | S, T (`Accessibility7eContractTest`) |
| A24-02 | Illustration/title mismatches corrected in 7B and I-3 | Catalogue | S, C (audit 311/311) |
| A24-03 | Muscle-workload disclosure rows are buttons with "Show/Hide exercises" actions and "Expanded/Collapsed" state | `StrengthProgression.kt` | S |
| A24-04 | Set-table "previous" and note cells wrap to two lines instead of truncating; the table already becomes a labelled stack at 150%+ text; shell titles were already capped in 0.11 (C-06) | `StrengthSetTable.kt` | S |
| A24-05 | PB trend and body-weight charts: long series are summarised instead of read point by point; "Next point" and "Previous point" screen-reader actions select points, announced as state | `StrengthTrend.kt`, `ReviewAndWeightScreens.kt` | S |
| A24-06 | Not changed (optional). Free-text duration keeps its validation messages | — | — |
| A24-07 | Search also matches equipment and main body-area words (3+ letters), ranked below all name and alias matches | `ExerciseSearch.kt` | T |
| A24-08 | Legacy duplicates hidden from new selection (7B.1) | Catalogue | T |
| New | Stretch regions on the muscle map are striped, because the stretch and secondary colours differ by only 1.06–1.07:1 in luminance (computed). The legend swatch is striped too; the legend words and spoken description already named each role | `MuscleMap.kt` | C, S; approximation render [stretch-stripes-preview.png](stretch-stripes-preview.png) (Chromium SVG with the same geometry and settings, not the app) |

## Checked and acceptable (no change)

| Area | Result | Evidence |
|---|---|---|
| New iOS past-workout form | Every control has a visible text label; buttons at least 48 dp (`CoachSpace.Touch`) or 56 dp; status messages in a polite live region; delete needs confirmation (native alert on iOS) | S |
| PB records screen (now shared) | Unchanged semantics from Android | S |
| Muscle map | One spoken description per figure naming primary, secondary and stretched muscles; legend uses words; names list in "Muscle names" | S |
| Discipline accents | AA in both themes (7A) | C |
| Drop set, each/total, setting controls | Filter chips with text labels, 48 dp minimum | S |

## Outstanding (7F or owner)

- TalkBack end-to-end: Gym Now with set details; past-workout log; PB chart actions (A24-R2). **V/P**
- VoiceOver end-to-end on iOS, including the new Log workout and Edit/Delete routes (A24-R2). **V/P**
- iOS Dynamic Type at accessibility sizes (A24-R1). **V**
- 200% text captures of Gym Now and the past-workout forms with the longest new exercise names. **V**
- Instrumented tests that match entry labels by text (`GymNowScreenTest`, `CoachingInteractionTest`, `RefinementUiTest`) must pass in 7F; labels changed only for per-side, per-implement and chosen-total exercises.
