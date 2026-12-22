# 0.30 measurements

## Planning and coordination

Median of 51 runs after 30 warm-up runs, on a development container's JVM. Not a phone, and not a
limit; useful only to spot a large regression. Source: `HybridSeason030Test.timings`.

| Operation | Median |
| --- | --- |
| Three-race season, strength programme and climbs for 16 weeks | 22.01 ms |
| Hybrid notes over 121 sessions | 0.01 ms |
| Hybrid notes with 3,000 runs and 800 climbing sessions stored | 1.06 ms |
| Check-in suggestions, same history | 0.74 ms |
| One month of the calendar, same history | 36.84 ms |
| Project history over 800 sessions | 0.33 ms |

The last four come from `Timings030Test`.

**Recalculation.** A season is built only when the runner creates, updates or rebuilds the programme.
Screens keep the season comparison, check-in guidance and hybrid notes in `remember`, keyed by the app
state and the day, so redrawing does not repeat them. This was read from the code, not profiled.

## Coaching output (synthetic athletes)

| Check | Result |
| --- | --- |
| Hybrid athletes simulated | 72 over 16 weeks |
| Most days on which Home shows a coordination note | 110 of 112 at first; 15 of 112 after "keep" covers a weekly pattern and Home looks three days ahead |
| Mean structured sessions per plan, 108 running combinations | 10.5 before, 11.3 after |
| Mean peak weekly distance, same combinations | 45.2 km before and after |
| Mean longest run, same combinations | 17.0 km before and after |

Details: [simulation/README.md](simulation/README.md). These compare policies; they do not predict
fitness or injury.

## Upgrade rehearsal from the published 0.29

On the API 28 emulator, 22 December 2026. The published 0.29.0-test1 / 44 APK and a debug build of this
source numbered 45 were both re-signed with one throwaway key, because the release key is not available
here. The data came from `UpgradePathTest`, returned to schema 20 by `match-schema`.

- 44 → 45 updated in place; the user id and first-install time were kept.
- All 65 rows, every preference and 4 diagnostic events were kept. Integrity ok, 0 foreign-key violations.
- The five new tables were added and the saved race was copied into the season.

One allowance: this emulator exceeds Android's 10-second start limit, so a local copy of the script
accepted a slow start. It still required the window, a live process, no crash and identical data. The
release script is unchanged and strict. The authentic, production-signed upgrade remains a release step.

`verify-android-upgrade.sh` (same source, 9000 → 9001) also kept identical data, including races,
projects, planned climbs and check-ins, and Android refused a differently signed and an older build. Its
last step, the signed check on debug builds, stopped at the same 10-second limit.
