# 24B: shared form standards and validation

Implemented on Android and iPhone from shared code. Rules: `docs/UI_DESIGN_STANDARDS.md`, "Forms".
Enforced by `FormStandardTest`; behaviour checked by `CoachFormTest`.

| Finding | What changed |
|---|---|
| DATA-03 | A body weight outside 30 to 300 kg, or more than 20% away from the last one, is saved only after "Check this value". Zero, negative and over 1,000 kg are refused with the reason on the field. Unusual heights are asked about too. Deleting a weight asks first. Records already stored, imported or restored are untouched. |
| ARCH-01, ACC-01 | Android's own Java goal form (1,421 lines, with its unused Activity) is gone. Both platforms use `SharedGoalSetup`, with every explanation Android had: finish and performance goals, strategy comparison, why Performance is unavailable, the kept Performance preference, the name and distance check, and the pace over its distance. Drafts keep the same format, so a form left unfinished in 0.37 continues. |
| ACC-02 | One text field and one form state. A wrong value marks its own field, brings it into view, takes focus and is read with it. |
| UI-04 | One date field with a calendar. No screen asks for a typed date. |
| UI-08 | Every wrapped row of chips or buttons has space between its lines. |

**Unusual is not wrong.** `MeasurementPlausibility` only decides whether to ask. It never clamps, changes or
rejects a value.

**Kept as they were:** what saving an edited goal does. Android also builds the programme, and its button now
says so. iPhone saves the goal and offers the rebuild in Plan.

**Added after looking at the running app:** a wrong date moves the page to it and gets a red outline, an empty workout set says
why beside the set, and tick boxes have space before their words.

**Not changed:** the live set table keeps its compact cells, and the exercise search box keeps its own shape.

Screenshots of these forms on both platforms come from the matched walk; see `BASELINE_SCREENS.md`.
