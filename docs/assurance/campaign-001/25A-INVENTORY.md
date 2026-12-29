# 25A. What exists, and how each part was judged

The list is [data/coverage.csv](data/coverage.csv): **one row for each feature, page, question and journey on each platform, each with a final disposition.** `scripts/audit/coverage_001.py` makes it from the
pictures and prints the counts, so the figures below cannot drift from the evidence.

<!-- COUNTS -->
| | Android | iPhone |
| --- | --- | --- |
| Features: 51 | opened in this campaign 51 | opened in this campaign 51 |
| Pages: 150 | opened in this campaign 144; covered by automated tests only 1; read in the source only 1; not on this platform 1; not verified 3 | opened in this campaign 131; covered by automated tests only 1; not on this platform 4; not verified 14 |
| Questions found new: 28 | opened in this campaign 13; covered by automated tests only 15 | opened in this campaign 8; covered by automated tests only 20 |
| Journeys: 28 | walked to the end 22; walked in part 4; covered by automated tests only 2 | walked to the end 15; walked in part 4; covered by automated tests only 4; not verified 5 |
<!-- /COUNTS -->

## What the dispositions mean

| Disposition | Enough evidence means |
| --- | --- |
| Opened in this campaign | The published Android file, or the simulator app of the same commit, showed it. A picture exists and was looked at |
| Walked to the end / in part | Every step of the journey worked on screen / some steps rest on tests |
| Covered by automated tests only | A test runs the real rule or storage. Nobody saw the page in this campaign |
| Read in the source only | Not reachable by an athlete |
| Not on this platform | The other platform does it another way, or it does not exist there: [25C](25C-IPHONE.md) |
| Not verified | No evidence that counts. The reason is in the row. **Never counted as passed** |

## Found new

The old list named 38 dialogs. Reading every dialog in the source found **28 questions it had missed**, such as "remove this set", "keep changes before switching", "delete this preview". They are rows D01 to D28.

| | Before | Now |
| --- | ---: | ---: |
| Features | 51 | 51 |
| Pages, dialogs and other surfaces | 150 | 178 |
| Journeys | 28 | 28, and the brief's own [18](25D-JOURNEYS.md) |

## The gaps the brief asked about

| Gap at the start | Now |
| --- | --- |
| 31 pages never opened on at least one platform | 3 on Android and 14 on iPhone are still not verified; the other rows are opened, or rest on tests |
| 102 pages changed since their last walk | Opened again on Android except the pages named in [25B](25B-ANDROID.md); on iPhone except those in [25C](25C-IPHONE.md) |
| 14 journeys unfinished on at least one platform | To the end: 22 of 28 on Android and 15 on iPhone. In part: 4 and 4. By tests only: 2 and 4. Not verified: 0 and 5 |
| 65 findings of the last audit | 60 confirmed corrected, 2 wait for a phone, 2 are later work, 1 partly corrected: [FINDINGS.md](FINDINGS.md) |

## The rest of the inventory

| | Where |
| --- | --- |
| Ways into each page | 58 named routes in `PageTitle.kt`, five tabs, notifications, widgets and links. `PageTitleTest` fails when a route has no name |
| Shared and own code of each platform | [25H](25H-TECHNICAL.md) |
| Storage and backup | 80 tables, schema 26, backup format 19: [25G](25G-DATA.md) |
| Coaching rules | [25E](25E-COACHING.md) |
| Connections outside | Health Connect, Apple Health, heart-rate sensors over Bluetooth, GPS, the update check |
| Permissions | Android: location, notifications, activity, Bluetooth, health read and write, internet for updates, install updates, battery exemption. iPhone: location, health read and write, Bluetooth. Reviewed in [25H](25H-TECHNICAL.md) |
| Dependencies | [vulnerabilities-app.csv](data/vulnerabilities-app.csv), [vulnerabilities-build.csv](data/vulnerabilities-build.csv) |
| Accessibility | [25I](25I-PRODUCT.md) |
| Automated tests | 3,104 test functions: 1,253 shared rules, 803 storage, 313 shared pages, 698 Android, 37 iPhone screen tests. Counted in the source on this branch, 8 of them written for this campaign |
