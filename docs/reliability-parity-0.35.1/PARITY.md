# Android and iPhone after 0.35.1

The audit's comparison of 0.35.0 stays as it was written: [PARITY.md](../post-0.35-comprehensive-product-audit/PARITY.md). This page says
what became of every row there that was not "Same". Pictures: [SCREEN_EVIDENCE.md](SCREEN_EVIDENCE.md).

| Area | In 0.35.0 | Now | Finding |
| --- | --- | --- | --- |
| Race set-up | Differs | Same four steps | UX-08 |
| Strength-only start | Differs | Same | NAV-06 |
| Plan: movement support | Differs | Same card | UI-09 |
| Planned run: move, skip, log, link | Missing on iPhone | Same page | FUNC-07 |
| Finished gym workout opened from Plan | Broken on both | Opens its own page | NAV-05 |
| HYROX practice | Broken on iPhone | Same | FUNC-04 |
| Planned gym day in Calendar | Broken on Android | Same; on iPhone the day panel also closes itself | NAV-01 |
| Room on the live page | Differs | Fixed links removed | UI-07 |
| Exercise picker | Differs | Name, muscle and equipment on both | UI-07 |
| Sessions of the active programme | Differs | Same page | FUNC-06 |
| Earlier best saved with an empty box | Broken on Android | "Choose an exercise." on both | UI-06 |
| Settings: Widgets pages | Broken on iPhone | Same | FUNC-05 |
| Settings: Reminders | Missing on iPhone | Same | OWNER-SET-01 |
| Settings: safety advice | Missing on iPhone | Same | DOC-01 |
| Settings: erase all data | Missing on iPhone | Same | PRIV-01, PRIV-02 |
| Settings: categories and page name | Differs | Same nine; the bar reads "Settings" | OWNER-SET-01 |
| Names for screen readers | Differs | Named on both; not yet heard on a phone | ACC-05, ACC-06 |
| Dates on iPhone | Differs | One style | UI-10 |
| Older programme form | Differs | Create buttons no longer lead to it; older blocks stay readable | FUNC-02; ARCH-02 in 0.36 |

## Still different

| Area | Difference | Where it goes |
| --- | --- | --- |
| Combined history with filters | Android filters by kind and date; iPhone has the Calendar list, where every row opens | Not among the 26; open for the owner's decision |
| Page name in the top bar | Android shows the app's name except in Settings | NAV-02, 0.38 |
| Record page, start of a recording, start of a race recording | Layout and first press differ | Not among the 26; 0.38 |
| Body weight in Progress | A row on Android only | Not among the 26; 0.38 |
| Logging a past workout | Android has one page more | Not among the 26; 0.38 |
| App updates | An iPhone app cannot install its own update | Platform limit |
| Backup files, recording notification, Settings as a sheet | Each platform's own way | Accepted |
