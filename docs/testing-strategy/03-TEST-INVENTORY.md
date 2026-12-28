# 3. Every suite and job

## Categories

The brief's five categories are sound, with two changes:

- **Category 0, always.** A small set that no rule, label or saving may leave out. Without it, "conditional" slowly comes to cover everything.
- Category decides **when** a check must have been proved, not how often it runs. A proved result is reused until something it depends on changes.

| Category | Meaning |
| --- | --- |
| 0 Always | Needed for every app change or every publication |
| 1 Fast | Minutes, Linux, before anything expensive |
| 2 By risk | Chosen from the affected parts. Unknown means run |
| 3 Release | Once on the commit that will be published, or proved |
| 4 Campaign | Commissioned by the owner |
| 5 Phone | Only a real phone can show it |

"Reuse" below: **Yes** = by the evidence rules; **Commit** = same commit only; **No** = always run afresh.

## Automated checks

| Check | Where; usual time | Protects against | Has it found real faults? | Today | Proposed | May be left out when | Reuse |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Release scripts, version, notes (17 `scripts/test-*`) | Linux; 1 min | Wrong version, broken publishing tools | Yes, often | Every ready try | **0** | Never for a release | Commit |
| Formatting | Linux; 1 | Style | Style only | Every ready try | **1** | Documents only | Yes |
| Schema test | Linux; under 1 | Broken migration files | Not seen in logs | Android 15 job | **0** | Documents only | Yes |
| Older domain suites (48) | Linux; 2 to 3 | Training rules | Yes, 0.31.1 | Twice | **1**, once | Documents, artwork | Yes |
| `sharedDomain` host tests (1,005 common + 245 JVM) | Linux; part of 4 | Coaching, analytics, catalogue | Yes, mostly before CI | Android 15 job | **1** | Documents | Yes |
| `sharedStorage` host tests (769 + 14) | Linux; part of 4 | Saved data, backups | Yes, 0.31.1 after its new test | Android 15 job | **0** | Documents, artwork | Yes |
| `sharedHealth` host tests (46) | Linux; part of 4 | Imports, duplicates | Yes, before CI | Android 15 job | **1** | Not affected | Yes |
| `sharedUi` host tests (153 + 81) | Linux; part of 4 | Screen logic, forms, wording rules | Yes, before CI | Android 15 job | **1** | Documents | Yes |
| Critical journeys with a real database (`CriticalJourneysTest`, in `sharedUi` host tests) | Linux; part of 4 | Features that break each other | Built after the 0.33 escape | Android 15 job | **0** | Documents, artwork | Yes |
| Coaching simulations and season tests | Linux; within the above | Bad weeks over a season; the three half marathons and the strength goal | Yes, 0.36 and 0.37 | With domain tests | **1**; wider set **4** | Not affected | Yes |
| Guidance completeness | Linux; 1 once the repeat is gone | Missing guide or picture | Stopped 0.29 | Every ready try | **1** | No catalogue or guide change | Yes |
| Lint | Linux; part of 9 | Android mistakes | Not seen in logs | Android 15 job | **2** | No Android change | Yes |
| **iPhone test compile on Linux** (new) | Linux; 1 measured for `sharedDomain` | iPhone code that does not compile | Would have caught 4 of 4 | Not in CI | **1** | No shared or iPhone change | Yes |
| Android guard classes (31 tests) | Emulator; 2 to 3 | Quick signal | Yes | Twice per version | **1**, once | – | – |
| Android 15 device suite (1,057) | Emulator; 36 | Screens, storage, services | Yes: 0.31.1, 0.33, 0.35 | Every ready try | **3**; also **2** | No Android effect | Yes |
| — device database, backup, migration (428) | 1 to 2 of those | Athlete data | Yes, 0.35 | All versions | **0** on Android 15, **3** on 9 and 16 | Documents, artwork | Yes |
| — recording and recovery | seconds | Lost runs | Not since 0.29 | All versions | **0** | Documents, artwork | Yes |
| Android 9 device suite | Emulator; 36 | Oldest supported version | **Yes, alone, 0.31** | Every ready try | **3**, after Android 15 | No Android effect | Yes |
| Android 16 device suite | Emulator; 38 | Newest version | **Yes, alone, 0.31** | Every ready try | **3**, after Android 15 | No Android effect | Yes |
| — `CoachingScreenshotTest` on 9 and 16 | 13 to 16 of those | Look, by version | One unexplained crash | Every ready try | **2**, **4** | Theme, toolkit, versions unchanged | Yes |
| Optimised suite (1,011) | Emulator; 18 | Faults only in the released code | Yes, 0.22 | Every ready try | **3** | No Android effect | Yes |
| Upgrade rehearsal | Emulator; about 1 | Update from the last version | Tool faults | Android 15 job | **3** | – | Yes |
| Canonical pictures | Linux; 2 | Published pictures that are not real | Not applicable | Every ready try | **2** | No visible change | Yes |
| iPhone shared tests | Mac; 14 | Kotlin that behaves differently on iPhone; iPhone database | Compile faults; page count | Every try, drafts too | **2**, **3** | No shared or iPhone effect | Yes |
| iPhone framework, app build, launch | Mac; 9 | App does not start | Not since 0.29 | Every try | **2**, **3** | Same | Yes |
| iPhone on-screen tests (37) | Mac; 48 | Navigation, forms, recording, widgets | Yes, 0.31 | Every ready try | **3**; **2** on drafts | Same | Yes |
| Unsigned iPhone app | Intel Mac; 20 | No iPhone release file | Not in this period | Every ready try | **3** | Not a release and no iPhone effect | Yes |
| Universal simulator app | Intel Mac; 24 | No simulator release file | Not in this period | Every ready try | **3** | Not a release | Yes |
| Promotion rehearsal | Linux; short | A rebuild or stop after the merge | Yes, 0.37 | By hand | **3** | Not a release | No |
| Signing, package name, not debuggable | Linux; under 1 | Wrong or unsafe app | Not needed yet | Publishing | **0** | Never | **No** |
| **Signed upgrade from the published app** | Emulator; 1.4 | **Losing an athlete's history** | Stopped 3 releases for tool faults | Publishing | **0** | Never | **No** |
| Checksums, download and check, release page | Linux; under 1 | Damaged or wrong files | – | Publishing | **0** | Never | **No** |
| Signing identity | Linux; short | Lost or changed key | – | By hand | **4** | – | No |
| Dependency vulnerabilities | Linux; short | Known holes in libraries | In the audit | By hand | **2** when dependencies change; **4** | – | No |

## Checks that a person or a walker does

| Check | Cost | Has it found faults? | Proposed |
| --- | --- | --- | --- |
| Walk of changed pages, both platforms | 150 to 460 min | Yes: 0.35.1 and 0.38 | **3** |
| Short smoke journey (start, log, save, restart) | small part of a walk | Yes, in the audit | **3** |
| Complete walk of every page and journey | about 1,060 min | Yes, most of the audit's iPhone findings | **4** |
| Reading pictures one by one | – | Yes, 0.38 | **3** changed pages; **4** all |
| Deliberate faults, to test the tests | not yet run | – | **4** |
| Physical phone | the owner's time | Health Connect import, 0.26.1 | **5** |

"Not seen in logs" means it was not seen from 0.29 to 0.38. It is not a reason to remove a check.
