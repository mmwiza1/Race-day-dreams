# Claude checkpoint D · Bouldering design review

**Approved on 29 November with refinements, now applied.** The problem dialog is
compacted at standard text sizes, with the outcomes side by side where width allows. The
200% dialog frames were previously captured at 100%, because the test's large-text emulation
did not reach dialog windows. They are now recaptured with the device font scale at 200%, so
grade and attempts dialogs show the real large-text layout. All frames below are from the
refined build. These frames are actual captures of the redesigned
Android app at `37c82184b6660f19ce33a8ad5464c5cc06ce76ba` on branch `feature/rdd-ui-v2`. They are not mock-ups. Click any
image to open the original.

- **Before** is the published 0.17.0-test1 gallery (`docs/screenshots`), using the
  closest published Bouldering frame where an exact match does not exist.
- **Target** is the approved Bouldering reference (dark, violet). The dark frames use the
  violet Bouldering accent; light uses the default plum.
- **After** frames come from the instrumented Bouldering test on an API 28 Pixel 4 emulator
  (1080 × 2280), captured from the Compose root. 200% uses a dark theme with doubled font
  scale.
- **Fixture data:**
  - a new climber starts a live session;
  - V4 is flashed, V5 is sent on attempt four, and an ungraded problem is not sent after
    two attempts;
  - the session is saved at 1 h 15 min.

## Bouldering home · first visit

One hero starts a live session or logs a past one; the honest empty state follows.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-empty.png"><img src="../../screenshots/bouldering-empty.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-empty.png"><img src="after/light/piece5-empty.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-empty.png"><img src="after/dark/piece5-empty.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-empty.png"><img src="after/large/piece5-empty.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live session · just started

Identity row with a LIVE SESSION pill, climbing time as the hero figure, a figures strip and the 64 dp Add problem action.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-active.png"><img src="after/light/piece5-active.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-active.png"><img src="after/dark/piece5-active.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-active.png"><img src="after/large/piece5-active.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Add problem · grade

The selected grade leads; every grade is one tap.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-grade.png"><img src="after/light/piece5-grade.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-grade.png"><img src="after/dark/piece5-grade.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-grade.png"><img src="after/large/piece5-grade.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Add problem · attempts and outcome

A large attempts stepper and full-width outcome choices with their marks. Flash is unavailable after the first attempt.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-attempts.png"><img src="after/light/piece5-attempts.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-attempts.png"><img src="after/dark/piece5-attempts.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-attempts.png"><img src="after/large/piece5-attempts.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live session · three problems logged

Attempts, sends and flashes update as problems are added; recent problems lead with a distinct outcome disc.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-session-logged.png"><img src="after/light/piece5-session-logged.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-session-logged.png"><img src="after/dark/piece5-session-logged.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-session-logged.png"><img src="after/large/piece5-session-logged.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Recent problems

Flash (filled spark), sent (tonal tick) and not sent (outlined cross), each also written out.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-recent-problems.png"><img src="after/light/piece5-recent-problems.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-recent-problems.png"><img src="after/dark/piece5-recent-problems.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-recent-problems.png"><img src="after/large/piece5-recent-problems.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Review · validation

Saving checks the climbing time and explains what to fix.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-save-error.png"><img src="after/light/piece5-save-error.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-save-error.png"><img src="after/dark/piece5-save-error.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-save-error.png"><img src="after/large/piece5-save-error.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Saved session

The saved session repeats the figures strip and the outcome-led problem list.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-session.png"><img src="../../screenshots/bouldering-session.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-saved.png"><img src="after/light/piece5-saved.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-saved.png"><img src="after/dark/piece5-saved.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-saved.png"><img src="after/large/piece5-saved.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## History

Each session leads with its hardest send as a grade tile.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-home.png"><img src="../../screenshots/bouldering-home.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece5-history.png"><img src="after/light/piece5-history.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece5-history.png"><img src="after/dark/piece5-history.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece5-history.png"><img src="after/large/piece5-history.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Strength dashboard · Bouldering card

Climbers see a Bouldering card with the peak identity; lifting metrics stay separate.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-home-analytics.png"><img src="../../screenshots/bouldering-home-analytics.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/strength-bouldering-card.png"><img src="after/light/strength-bouldering-card.png" width="160" alt="Redesigned app, light"></a></td>
<td>Not captured</td>
<td>Not captured</td>
</tr>
</table>
## What to look at

- One live-session system shared with Running: identity and LIVE SESSION pill, the
  climbing time as the hero figure, a figures strip, then one dominant Add problem action.
- Outcomes are unmistakable without colour. Flash is a filled spark, sent a tonal tick and
  not sent an outlined cross, each also written out beside a large grade.
- Logging is three decisions: tap a grade, set attempts with the large stepper, choose an
  outcome. Flash is unavailable after the first attempt.
- The Strength dashboard's Bouldering card was captured in light only, because that test
  has a fixed theme.

## Verification scope

- **Passed on the API 28 emulator:**
  - the full SharedBoulderingScreenTest class (3 tests);
  - the log, resume, review, correct and delete flow in light, dark and 200%;
  - the Strength dashboard Bouldering card;
  - the debug app and instrumentation builds, and scoped formatting.
- **Not yet verified:** full CI on this branch, native iOS, physical devices, and manual
  TalkBack/VoiceOver.
