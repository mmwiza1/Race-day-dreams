# 24C: accessibility

## What changed

| Finding | Change |
| --- | --- |
| ACC-04 | Selectors stack instead of cutting words off when the text is large: the calendar's view selector, the Progress tabs and the exercise chips. No text scaling is limited. |
| Extra | A picture that opens a guide says it is a button and what it opens. |
| ACC-02 | A form error is announced and marks its own field. In a set table, the cell that is wrong has an error outline and the message "Enter a number." |
| ACC-03 | Every wait says what is happening ("Restoring your backup. Keep the app open.") instead of showing a bare progress bar. |

Charts, muscle maps and exercise pictures were reviewed. They already had written descriptions, next and
previous point actions, per-week values and text summaries, so they were not changed. Text contrast was already
measured by `MaterialThemeTest`, `Part4AppearanceTest` and `ChartTokensTest`.

ACC-01 (rows under 48 dp in Android's goal form) was resolved by removing that form: see `24B-FORMS.md`.

## What each kind of check proves

| Check | What it shows | Status |
| --- | --- | --- |
| Source checks (`FormStandardTest`) | No screen uses a field outside the shared form | Passed locally |
| Screen tests on an emulator (`Usability038ScreenTest`) | Labels, roles, errors and layout in the tree a screen reader reads | Compiled; run in the release checks |
| Large text at 200 % on simulated devices | Words stay readable and reachable | In the 24G walk |
| TalkBack or VoiceOver used by a person | How it sounds and flows in use | **Not done** |
| A physical phone | Touch, speech and real text settings | **Not done** |

Automated checks alone do not certify TalkBack or VoiceOver support. The last two rows stay on the owner's
device checklist.
