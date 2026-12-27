# What was seen on each platform (21D)

Made by walking the candidate on an Android 15 emulator and iPhone 17 and iPhone SE simulators with made-up data. Pictures were looked at one
by one. "Not seen on a screen" is a limit, not a pass. Causes, changes and automated checks: [REMEDIATION.md](REMEDIATION.md).

| ID | Affected | What was seen | Android | iPhone | After a restart | Not seen on a screen |
| --- | --- | --- | --- | --- | --- | --- |
| FUNC-04 | Both | Practice opens on the first press and starts | [1](screenshots/android-func-04-practice-live.webp) [2](screenshots/android-func-04-practice.webp) | [1](screenshots/iphone-func-04-practice-live.webp) [2](screenshots/iphone-func-04-practice.webp) | A half-done practice returns after a restart (automated test) | – |
| FUNC-05 | iPhone | Both pages scroll; nothing overlaps | Not affected | [1](screenshots/iphone-func-05-widget-setup.webp) [2](screenshots/iphone-func-05-widgets.webp) | Widget choices are kept | Widgets on a real home screen (REL-02) |
| UX-08 | iPhone | Four steps, from the first choice to a programme | [1](screenshots/android-ux-08-review.webp) | [1](screenshots/iphone-ux-08-goal-small.webp) [2](screenshots/iphone-ux-08-goal.webp) [3](screenshots/iphone-ux-08-kept.webp) [4](screenshots/iphone-ux-08-programme.webp) [5](screenshots/iphone-ux-08-review.webp) | The new programme is there after a restart | – |
| FUNC-01 | Both | HYROX chosen first; the race form opens | [1](screenshots/android-func-01-hyrox-race.webp) | [1](screenshots/iphone-func-01-hyrox-race.webp) | – | – |
| NAV-01 | Both | A planned gym day opens its session | [1](screenshots/android-nav-01-calendar.webp) | [1](screenshots/iphone-nav-01-day.webp) [2](screenshots/iphone-nav-01-session.webp) | – | – |
| NAV-04 | Both | "Open session" opens that session | [1](screenshots/android-nav-04-planned-gym.webp) | [1](screenshots/iphone-nav-04-open-session.webp) | – | – |
| NAV-05 | Both | A finished gym workout opens its own page from Plan | [1](screenshots/android-nav-05-done.webp) | [1](screenshots/iphone-nav-05-done.webp) [2](screenshots/iphone-nav-05-record.webp) | – | – |
| NAV-06 | Both | Strength comes first in Plan for a strength-first athlete | [1](screenshots/android-nav-06-plan.webp) | [1](screenshots/iphone-nav-06-strength-first.webp) [2](screenshots/iphone-nav-06-week.webp) | – | – |
| FUNC-02 | Both | Create buttons open the current generator | [1](screenshots/android-func-02-generator.webp) | [1](screenshots/iphone-func-02-generator.webp) | Older blocks still open (automated test) | – |
| DOC-01 | iPhone | The safety advice is shown in full | [1](screenshots/android-doc-01-safety.webp) | [1](screenshots/iphone-doc-01-safety.webp) | – | – |
| ACC-05 | Android | Empty boxes keep their names | Screen recording: empty boxes read "Actual load · kg", "Actual repetitions", "Actual distance · metres" | Not affected | – | TalkBack on a phone |
| DATA-02 | Both | The goal shows RPE 8 from 24 sets | [1](screenshots/android-data-02-goal-effort.webp) | [1](screenshots/iphone-data-02-goal-effort.webp) | – | – |
| UI-06 | Android | "Choose an exercise." | [1](screenshots/android-ui-06-message.webp) | Not affected | – | – |
| UX-01 | Both | Home offers "Create my running plan" | [1](screenshots/android-ux-01-home-plan.webp) | [1](screenshots/iphone-ux-01-home-plan.webp) | – | – |
| UX-06 | Both | The main race leads; the nearer one is named below | [1](screenshots/android-ux-06-main-race.webp) | [1](screenshots/iphone-ux-06-main-race.webp) | – | – |
| UX-07 | Both | "Easy endurance run" for a 15-minute first long run; strides are counted | [1](screenshots/android-ux-07-new-runner.webp) | [1](screenshots/iphone-ux-07-new-runner.webp) | – | – |
| FUNC-07 | iPhone | Move, skip, log and link are offered; a skip is recorded | [1](screenshots/android-func-07-options.webp) [2](screenshots/android-func-07-plan-after-skip.webp) [3](screenshots/android-func-07-planned-run.webp) [4](screenshots/android-func-07-skipped.webp) | [1](screenshots/iphone-func-07-options.webp) [2](screenshots/iphone-func-07-planned-run.webp) [3](screenshots/iphone-func-07-skipped.webp) | The skip is there after a restart | A move to a different date (automated tests cover it) |
| FUNC-06 | iPhone | The programme page lists weeks and sessions | Not affected | [1](screenshots/iphone-func-06-programme.webp) [2](screenshots/iphone-func-06-sessions.webp) | – | Moving a gym day (automated tests cover it) |
| PRIV-01 | iPhone | The explanation, Cancel, and the deletion | Not affected | [1](screenshots/iphone-priv-01-backup.webp) [2](screenshots/iphone-priv-01-cancelled.webp) [3](screenshots/iphone-priv-01-explain.webp) | The app is empty after a restart | – |
| PRIV-02 | Both | What goes, what stays, a backup offer and a result | [1](screenshots/android-priv-02-explain.webp) [2](screenshots/android-priv-02-restart.webp) [3](screenshots/android-priv-02-result.webp) | [1](screenshots/iphone-priv-02-restart.webp) [2](screenshots/iphone-priv-02-result.webp) | The app is empty after a restart | – |
| NAV-07 | Both | One list by date; every row opens | [1](screenshots/android-nav-07-list.webp) [2](screenshots/android-nav-07-plan-run.webp) | [1](screenshots/iphone-nav-07-list.webp) [2](screenshots/iphone-nav-07-strength.webp) | – | – |
| NAV-08 | Both | The unfinished workout is on the Strength tab | [1](screenshots/android-nav-08-unfinished.webp) | [1](screenshots/iphone-nav-08-unfinished.webp) | It returns after a restart | – |
| ACC-06 | iPhone | Rows are read as one named control | Not affected | Screen recordings: no control without a name on any walked page | – | VoiceOver on a phone |
| UI-07 | Both | One Back, no fixed links, tabs wrap, muscle and equipment once | [1](screenshots/android-ui-07-exercise-huge.webp) [2](screenshots/android-ui-07-exercise.webp) [3](screenshots/android-ui-07-library.webp) | [1](screenshots/iphone-ui-07-exercise-huge.webp) [2](screenshots/iphone-ui-07-exercise.webp) [3](screenshots/iphone-ui-07-gym-now.webp) [4](screenshots/iphone-ui-07-library.webp) [5](screenshots/iphone-ui-07-live.webp) [6](screenshots/iphone-ui-07-picker.webp) | – | – |
| UI-09 | iPhone | One movement-support card | Not affected | [1](screenshots/iphone-ui-09-plan-card.webp) | – | – |
| UI-10 | Both; mostly iPhone | "26 Dec 2026", "5:09/km", "7.8 km", "checked in December 2026" | [1](screenshots/android-ui-10-rulebook.webp) | [1](screenshots/iphone-ui-10-measurements.webp) [2](screenshots/iphone-ui-10-rulebook.webp) | – | – |
| OWNER-SET-01 | Both | Nine categories, light, dark, small screen and largest text | [1](screenshots/android-settings-1.webp) [2](screenshots/android-settings-dark-end.webp) [3](screenshots/android-settings-dark.webp) [4](screenshots/android-settings-huge.webp) [5](screenshots/android-settings-kept.webp) [6](screenshots/android-settings-small-huge.webp) [7](screenshots/android-settings-small.webp) | [1](screenshots/iphone-settings-1.webp) [2](screenshots/iphone-settings-2.webp) [3](screenshots/iphone-settings-dark-end.webp) [4](screenshots/iphone-settings-dark.webp) [5](screenshots/iphone-settings-data.webp) [6](screenshots/iphone-settings-health.webp) [7](screenshots/iphone-settings-huge.webp) [8](screenshots/iphone-settings-kept.webp) [9](screenshots/iphone-settings-reminders.webp) [10](screenshots/iphone-settings-small-huge.webp) [11](screenshots/iphone-settings-small-open.webp) [12](screenshots/iphone-settings-small.webp) [13](screenshots/iphone-settings-updates.webp) | Appearance and the open section's choices are kept | – |

A fault outside the 26 was corrected on the way: a finished workout's time now fits its tile
([Android](screenshots/android-extra-workout-time.webp), [iPhone](screenshots/iphone-extra-workout-time.webp)).

Settings before the change (0.35.0), from the audit:
[Android](../post-0.35-comprehensive-product-audit/screenshots/20i/android-settings-1.webp),
[Android dark](../post-0.35-comprehensive-product-audit/screenshots/20i/android-dark-settings-1.webp),
[iPhone](../post-0.35-comprehensive-product-audit/screenshots/20i/iphone-settings-1.webp),
[iPhone dark](../post-0.35-comprehensive-product-audit/screenshots/20i/iphone-dark-settings-1.webp).
