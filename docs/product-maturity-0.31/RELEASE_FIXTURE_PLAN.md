# 0.31 upgrade fixture

The release check installs the published app, gives it realistic data, updates it in place, and compares every
row. The data comes from `UpgradePathTest`. The comparison is only as good as the data, so 14A made the data
wider and made gaps visible.

## Added in 14A

- **`scripts/upgrade-fixture.json`** lists all 74 tables: seeded and what it represents, or not seeded and
  why.
- **`upgrade-snapshot.py coverage`** runs in `verify-android-upgrade.sh`. It fails if a table is not listed,
  a seeded table is empty, or an unseeded one has rows.
- **A test in `test-upgrade-snapshot.py`** fails on any pull request that adds a table without listing it.
- **More seeded data,** stored through the app's own repositories and read back after the update.

| Asked for in the brief | State |
| --- | --- |
| Profile and preferences; historical runs; Health Connect import state; running programme | Already there |
| Several races, priorities and states; completed race with its run; fatigue adjustments | Already there |
| Strength history; corrected sets; unfinished workout; manual PBs | Already there |
| Climbing sessions, projects and their attempts; diagnostic events; body weight; shoes | Already there |
| Raw GPS recording (61 points and an event) | **Added** |
| Structured strength programme, accepted then stopped, with its history | **Added** |
| Saved and favourite workout; rest timer settings; favourite and excluded exercises; seen PB | **Added** |
| Unfinished climbing session; height and body preferences; milestone setting | **Added** |
| Equipment choices | Inside the programme settings; the exercise library's own setting is planned |
| Widget choices | None exist until 14C |
| Preparation preference | Planned |

**Update, 0.31.1:** 69 of 74 tables are now seeded, plus a second seed. See `docs/catalogue-progress-0.31.1/15D-EFFICIENCY.md`.

## Not seeded in 0.31

Each unseeded table has its reason in the manifest. The main ones: a current structured programme (it cannot
be current together with the older kind, so it needs a second seed), an active recording interrupted by the
update, a matched planned workout, milestones, drafts, and health measurements.

Rules: store through repositories, never raw SQL; read back what the user would see; when a table is added,
seed it in the same pull request.

**The signed 45 → 46 upgrade passed** on 23 December 2026: 156 rows kept (PUBLICATION_EVIDENCE.md). The list above was
not seeded in 0.31; it is TD-11 in the debt register.
