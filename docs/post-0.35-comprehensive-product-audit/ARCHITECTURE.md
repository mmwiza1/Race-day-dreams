# Architecture, data, performance, security and release (checkpoint 20F)

## Map

```mermaid
flowchart TB
  A[app: Android host, Java stores, widgets, recording service] --> U
  I[iosApp: Swift host, HealthKit, widgets] --> U
  U[sharedUi: screens and coordinators] --> D[sharedDomain: coaching, catalogue, analytics]
  U --> St[sharedStorage: SQLite schema 25, backup format 18]
  U --> He[sharedHealth: health rules]
  St --> D
  He --> D
  A --> Old[13,025 lines of Java: older repositories, goal set-up]
```

Production lines, all languages: sharedDomain 87,797, sharedUi 68,442, app 31,432, sharedStorage 20,746, sharedHealth 2,357, iosApp 2,024, domain 250.
Much of sharedDomain is catalogue and map data, not logic.

**Works well and should be kept:** one coaching engine for both platforms, coaching as plain functions without storage, one schema definition, one backup
format with strict limits, and "propose, then the athlete accepts" as the only way a plan changes.

**Costs most:** two programme generators (ARCH-02), Android's Java repositories beside the shared ones, and very large coordinators.
`SharedGymNowCoordinator` has 2,824 lines, 156 functions and 109 public entry points.

## Programme builder investigation

| | Older generator | Current generator |
|---|---|---|
| File | `GymProgrammeGenerator.kt`, 965 lines | `StrengthProgrammeGenerator.kt`, 763 lines |
| Length | Six weeks | Chosen by the athlete |
| Strength goals | Yes | Yes |
| Other races and recovery after them | No | Yes |
| HYROX stations and running | No | Yes, applied to the preview |
| Weekly conditioning | No | Yes, applied to the preview |
| Reached on Android | Strength tab, Create programme | Home, Calendar, or "Build or review programmes" |
| Reached on iPhone | Not reached for new programmes | Always |

Recommendation: one generator, one programme type and one editor. Order: (1) send all buttons to the current one, (2) convert an active old programme on
request, with a preview, (3) keep old versions readable in history, (4) delete the old generator. Steps 1 and 2 bring most of the benefit.
A blueprint workout builder and a programme builder are different tasks; both should stay.

## Data integrity

- New check: a complete backup of the synthetic athlete was restored into another database for 4 weeks, 1, 3 and 5 years. Every athlete row returned.
  Differences were expected: best efforts move to a "preserved" table, and four settings tables gain their default row
  ([`data/backup-round-trip.tsv`](data/backup-round-trip.tsv)). Correcting or deleting a run also removes its preserved bests (source).
- The synthetic athlete fills 15 tables in this check. The signed update test fills 74 of 79; the five others are listed with reasons in
  `scripts/upgrade-fixture.json`. The reasons hold: two are no longer written, one lives for minutes, one needs an old backup, one is covered by a second seed.
- Ten end-to-end journeys against the real schema were run again for this audit: 10 of 10 passed.

## Performance

Database reads on the audit computer, not a phone. Medians in milliseconds ([all values with 90th percentiles](data/storage-times.tsv)).

| History | Run summaries | Runs for coaching | All gym history | Complete backup | Restore | Backup size |
|---|---|---|---|---|---|---|
| 4 weeks | 11 | 5 | 1 | 101 | 89 | 0.2 MB |
| 1 year | 34 | 40 | 3 | 703 | 211 | 2.0 MB |
| 3 years | 31 | 29 | 10 | 848 | 397 | 2.8 MB |
| 5 years | 34 | 34 | 16 | 1,264 | 525 | 3.7 MB |

Reads stay almost flat from one to five years. A phone will be several times slower, but nothing here grows alarmingly. The seed stores detailed samples for part of the runs only, so
an athlete with a second-by-second trace for every run will have a much larger file. Frame rate, start time and battery need a real phone.

## Security and privacy

- 124 libraries in the Android release were checked against the OSV database on 26 December 2026: no known vulnerability
  ([list](data/dependency-vulnerabilities.csv)). The serialization advisory recorded for 0.31 is not in that result; its mitigation should stay until the library is raised.
- The app talks to GitHub for updates only. Cleartext traffic and Android's cloud backup are off. No analytics, advertising or account code.
- Exported components: the launcher page, the widget set-up page and the health permission explanation, which Android requires. Widget links are checked before use.
- Backups are readable files, by design, so they can be moved. The athlete should be told that they contain health data.
- `ui/MainActivity` is still declared, though not exported and never opened.

## Release engineering

Pull requests build the release files, `main` proves they match and promotes them, and only `main` can sign. A signed update test guards each release.
Remaining weak points: an intermittent Android 15 test, an unstable iPhone recording test, and an unexplained emulator crash on Android 9.
Their history is in the 0.35 validation record; none was reproduced in this audit.
