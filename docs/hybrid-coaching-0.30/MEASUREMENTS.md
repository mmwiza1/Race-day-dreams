# 0.30 measurements

## Planning and coordination

Median of 51 runs after 30 warm-up runs, on a development container's JVM. Not a phone, and not a
limit; useful only to spot a large regression. Source: `HybridSeason030Test.timings`.

| Operation | Median |
| --- | --- |
| Three-race season, strength programme and climbs for 16 weeks | 20.86 ms |
| Hybrid notes over 121 sessions | 0.10 ms |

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
