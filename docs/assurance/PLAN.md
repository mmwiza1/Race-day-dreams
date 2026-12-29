# Comprehensive Product Assurance Programme

**In force since 28 December 2026**, approved by the owner. A campaign itself still needs the owner's word every time. Policy: [TESTING_AND_ASSURANCE.md](../TESTING_AND_ASSURANCE.md).

A campaign asks one question: **does the whole app, as published, work as one product?** CI asks a smaller one: did this change break something we already test?

The last one was the post-0.35 audit, including checkpoint 20I, on **0.35.0**. Its method, lists and walker are the starting point. It was not complete: no real phone, and 41
of 145 pages were not walked on at least one platform.

## Rules

1. Test **one published version**. Record its version, commit and checksums. Corrections go into the next release, not into the version under test.
2. Every item ends with a kind of evidence, or with a reason why not. There is no empty cell.
3. Reading source code is never counted as testing a page.
4. An emulator is never reported as a phone. A simulation is never reported as proof that coaching works for real people.
5. A material gap is named in the first paragraph of the report. "Comprehensive" may not be used without it.
6. Synthetic data only. The repository is public.
7. The app has no Linux or Mac version. Linux and Mac are where it is built and tested.

## Kinds of evidence

Strongest first: **P** physical phone · **I** interactive walk · **V** picture inspected · **A** automated test · **E** earlier evidence, with unchanged code proved · **S** source read ·
**B** blocked, with the reason · **U** not verified.

## Modules

Each module runs alone, can be repeated alone and has its own result.

| # | Module | What it covers | How | Finished when |
| --- | --- | --- | --- | --- |
| M1 | Automated base | Every suite, Android 9, 15 and 16, optimised build, both iPhone jobs | CI, or proof | All passed or proved |
| M2 | Pages and states | Every page, dialog, sheet, form and expanded part. Filled, empty, loading, error, disabled, missing data, permission refused | Walks, both platforms | Every row of the inventory has evidence |
| M3 | Journeys | The 28 journeys and the athletes below. Successful, refused, interrupted, recovered | Walks | Each finished, or a finding |
| M4 | Linked features | The table below, both what must change and what must not | Real-storage tests and walks | Every link tried |
| M5 | Data | Migrations, backups, damage, interruption, Android to iPhone and back, correction, deletion, duplicates | Device tests, seeded phones | Row counts and figures equal |
| M6 | Updates | Clean installation; signed update from **each** published version kept in the release list | Emulator, signed files | No row lost |
| M7 | Interruption | Restart, stopped process, device restart, locked screen, permission withdrawn, low memory, interrupted save, import and download | Emulator; phone | Recovered, or a clear message |
| M8 | Limits and mistakes | Empty, impossible and extreme values; dates; decimal comma; units; time zones; midnight; clock changes; double presses | Host tests, walks | Refused clearly, or handled |
| M9 | Coaching | Long simulations; below | Host, then a person reads the weeks | Pass marks met, worst weeks explained |
| M10 | Accessibility | Names, order, touch size, contrast, 200% text and the largest setting, small screens, keyboard, charts, muscle maps, spoken errors | Tools and walks; TalkBack and VoiceOver on a phone | Tool results and human results reported apart |
| M11 | Look | Every page, light and dark, three sizes; artwork, maps, charts | Pictures inspected | Differences explained |
| M12 | Speed and size | Start, long histories (years), programme creation, analytics, calendar, widgets, memory, battery | Host, emulator; phone | Compared with the last campaign, same machine type |
| M13 | Offline | Airplane mode, no Health Connect or Apple Health, broken import and download, connection returns | Emulator | Logging and coaching still work |
| M14 | Security and privacy | Libraries, secrets, permissions, diagnostics, backups, what is shared, signing, workflows | Tools and reading | No open serious item |
| M15 | Release | Package name, signature, checksums, origin, download, iPhone limits | Published files | Every file matches |
| M16 | Do the tests work? | Faults put in on purpose | Scratch branch, never merged | Each named test fails |
| M17 | Phone | [Checklist](../post-0.35-comprehensive-product-audit/DEVICE_CHECKLIST.md) | The owner | Results recorded; what was not done is listed |

### M3: athletes

Every campaign covers each of these at least once. [SYNTHETIC_ATHLETES.md](../post-0.35-comprehensive-product-audit/SYNTHETIC_ATHLETES.md) has ready-made data.

| Athlete | Journeys | Athlete | Journeys |
| --- | --- | --- | --- |
| New user | J01 J02 J03 | Several goals | J11 J12 |
| Returning user | J04 J21 | Little equipment | J07 J10 |
| Beginner runner | J01 J05 | Little time | J07 J10 J19 |
| Experienced runner | J05 J12 J16 | No health data | J24 |
| Strength only | J02 J10 J11 | After illness | J15 J25 |
| Runs first, also lifts | J04 J16 | Many years of history | J28 |
| Lifts first, also runs | J04 J11 | Uses accessibility features | J26, then M10 |
| HYROX | J13 J14 | Climber | J03 J18 |
| Several races | J12 | | |

### M4: linked features

| When this changes | These must follow | These must **not** change |
| --- | --- | --- |
| Workout finished | History, progress, bests, recovery, goal, Today, widget, health export | Other planned sessions |
| Workout corrected | Bests, totals, adherence, goal, export | Date of other workouts; accepted plan changes |
| Workout deleted | Totals, bests fall back, export removed | Backup files already made |
| Run corrected | Pace, splits, route figures, shoes, week | Imported original; race goal |
| Race added, moved, removed | Plan, taper, recovery days, strength days, season page | Finished workouts; strength goal |
| Race result entered | Recovery period, next race | Earlier results |
| Strength goal set, paused, reached | Programme, Gym Now, progress | Running plan, unless days clash |
| Programme changed | Calendar, Today, widget | Finished sessions; other programme kept |
| Tired today: accepted | That day, widget, reminder | Later weeks, unless offered |
| Tired today: refused | Nothing | **Everything** |
| Activity imported | Load, week, duplicate check | The same run already recorded |
| Health permission withdrawn | Health page says so | Saved history |
| Climbing session | Recovery, week, finger load | Running plan, unless offered |
| Equipment changed | New sessions, substitutes | Finished workouts |
| Units changed | All displays | **Saved values** |
| Backup restored | Programme, goals, history, choices, widgets | The file; nothing at all if it is refused |
| App updated | Version | **All data and settings** |

New features add a row when they are built.

These also cross every discipline and are tried in each campaign: a run, a gym day, a climbing day and a HYROX session in one week; two accepted changes to the same day; a race inside a strength block; one
long-term athlete who has all of them.

### M9: coaching scenarios that must always be included

- **Three half marathons and a HYROX in one season**, with a strength goal (`AuditSeason035Test`, `SeasonAssurance037Test`).
- A squat goal on top of running, with little time.
- Beginner, 20 to 30 minutes, few weights; a missed week; illness; two goals that disagree; a year without a race.
- **The owner's real gym sessions**: compare generated workouts with every entry of the [reference library](REFERENCE_WORKOUTS.md), using its table. Good sessions for each athlete, not copies.
- For each: the hardest week, the longest run of hard days, sessions refused or moved, and whether the athlete's own choice was kept.

### M16: faults to put in

Start with real ones: the 0.33 goal blocking Gym Now; the 0.31.1 long sentence that could not be read back; a backup reader one format behind; a corrected run keeping old splits; a
table missing from a new installation; a database closed while saving; a wrongly signed file; an iPhone field without a name. If the named test still passes, the test is the finding.

## What cannot be covered here

| Area | Why | Who can |
| --- | --- | --- |
| Real GPS, battery, locked-phone alerts | Emulators do not have them | Owner, Galaxy S24 and Watch 7 |
| Samsung Health, Health Connect with real data | Same | Owner |
| TalkBack and VoiceOver by ear | A tool reads names, not experience | Owner or a tester |
| iPhone installation, Apple Health, iPhone widgets on a phone | Files are unsigned; needs a phone and a signing identity | Owner, if available |
| Other phone makers | No devices | Testers, later |
| Whether the coaching improves results | Needs real athletes and time | Real use |

## Running a campaign

- **One manual workflow, `assurance.yml` (to be built for the first campaign).** It asks for the version, the modules, the platform and the features. "All" is one of the choices. It grows out of `audit-walks.yml`.
- **Modules are separate jobs.** One failure stops nobody else. Walks stay split into groups of under 90 minutes.
- **It continues where it stopped.** A small record holds, for each item: version, commit, run, result, kind of evidence, date. A finished item is not repeated.
- **Reuse** follows the CI evidence rules, and only for automated modules. A walk is reused only if nothing its page depends on has changed, and is then marked **E**, not **I**.
- **Pictures** are taken in sessions that walk anyway. A page that was only looked at counts as **V** or **E**, never **I**: [the four levels](../TESTING_AND_ASSURANCE.md#looking-and-using-four-levels).
- **Order:** M1, M5, M6 first, because lost data matters most; then M4, M3, M2; then the rest. M16 can run beside them.
- **Keeping:** pictures and logs 90 days in GitHub. The report, tables and chosen pictures go into the repository.
- **Second look:** someone who did not make a finding or picture checks a sample. Here that can be the other development agent.
- **Result:** the inventory updated, findings with numbers, gaps, a comparison with the last campaign, and a proposed plan. Then stop for the owner.

Expected cost: about 700 Linux and 640 Mac minutes for a full campaign, from the audit's walks plus one full matrix. That is a projection.
