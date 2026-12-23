# 0.31 technical debt register

## Resolved in 14A and 14B

| Debt | Cost it had | Change |
| --- | --- | --- |
| Two implementations of live workout storage and session matching | A fix could reach saving but not correcting, or iPhone but not Android | Android uses the shared code; two Java files went from 1,812 to about 1,055 lines |
| 23 test files deleting the database directly | A late background read could reopen it and break the next test | `TestDatabase.reset`, holding the same lock as readers |
| Calendar regrouping all runs per day | Main-thread work that grows with history | One lookup per screen |
| Two past-workout forms, TD-05 (14B) | A fix or feature reached one platform only | One shared form; about 1,550 lines of two forms replaced |
| Diagnostic storage written only for Android (14B) | iPhone kept nothing | One shared store, two thin adapters |
| TD-06, version repeated in `android.yml` (14E) | Eight edits per release | One place, `app/build.gradle`, enforced by a test |
| Upgrade data chosen by memory | New tables could be missed | A manifest that must name every table |

## Remaining

| Ref | Debt | Practical cost | Proposal |
| --- | --- | --- | --- |
| TD-01 | Strength programme (869 lines), older dated programme (500) and draft (317) repositories in Java, beside shared versions | Same as the live-workout case | Not done in 14B: no defect required it. When strength programme storage is next changed, one repository at a time |
| TD-02 | Android validates and restores backups in Java; the shared code has its own reader | A format change must be made twice. Parity tests catch differences | Move one section per release. Not all at once: backups are the riskiest code |
| TD-03 | Smaller Java repositories with their own SQL: retention, body, preferences, gym tools, achievements, exercise choices, recording inventory | Low; rarely changed | When next touched |
| TD-04 | Migrations exist in `ProfileDatabase.java` and `SchemaStatements.kt` | Two edits per migration; `test-schema.py` fails if they differ | Keep the check |
| TD-07 | About 40 functions no production code calls, for example `FutureFitImporter`, `ProgrammeSwapSheet`, `HeroCard`, `SectionHeader` | Reading cost only; R8 already leaves them out of the APK. Found by a text search, so each needs checking | Remove in small groups when a file is open |
| TD-08 | Two display enums called `MuscleGroup` (dashboard, Gym Now) | Confusing name; different jobs | Rename when next touched |
| TD-09 | The `race_goal` compatibility row | None today | After backups before format 15 are dropped |
| TD-10 | Widget status words repeated in Kotlin (Android), shared Kotlin and Swift | Wording could drift | 14C |
| TD-11 | 21 tables without upgrade test data; most were planned for 14E and not done | An update fault in them would be found by storage tests, not by the signed update check | Seed them before the next database change |
| TD-12 | `main` repeats the Android tests after a merge that changed nothing they depend on | About an hour of CI, no risk | Extend evidence reuse, keeping the job that builds the published file |

## Dependencies and security

Checked on 23 December 2026 from `gradle/`, the resolved dependency graph and public advisories.
GitHub's advisory database could not be reached from here, so **this is not a statement that no
vulnerability exists**.

| Item | Finding | Action |
| --- | --- | --- |
| Guava, CVE-2026-102554 | Already constrained to the fixed 33.7.2 | None |
| kotlinx.serialization 1.7.3, [CVE-2026-135271](https://cveinfo.dev/cve/CVE-2026-135271) (deeply nested JSON; low, 3.7) | Affected. Fixed in 1.12.0, which needs Kotlin 2.4 (we use 2.1.21) | **Mitigated, upgrade deferred.** 14E adds a limit of 64 levels before parsing stored records, widget setups and the update file (`JsonDepth`); backups and recordings already had 32. Upgrade with Kotlin |
| Kotlin 2.1.21, CVE-2026-53914 and CVE-2026-135284 | Affect the build machine through a poisoned cache or dependency, not the app. CVE-2026-135282 needs KAPT, which is not used | A Kotlin upgrade is a separate decision, not 0.31 |
| SQLite inside sqlite-jdbc 3.46, CVE-2025-6965 | Tests only; not shipped | None |
| Unused or duplicate libraries | None found. One version of each library is resolved; preview tooling is debug only | None |

No dependency was changed.

**14B check:** the 124 libraries in the release build were checked against the public OSV database on 23 December
2026: no known vulnerability in any. A control with an old Guava version was detected, so the check works. OSV does
not list the kotlinx.serialization entry above, so that row stands. Build tools and test libraries were not in this
check. GitHub alerts are off for this repository; turning on Dependabot would keep this current.

**14E check:** no library changed since the 14B check, so its result stands for 0.31. OSV still lists nothing for
kotlinx.serialization, although public CVE sources do: no result there is not proof of safety.
