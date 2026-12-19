# Competitor feature matrix

Research date 2026-12-15. Sources and evidence classes: [COMPETITOR_RESEARCH_SOURCES.md](COMPETITOR_RESEARCH_SOURCES.md).
**No competitor was used hands-on.** Competitor cells come from official help pages, store listings and independent reviews.
Race Day Dreams (RDD) cells come from the interactive emulator audit of the published 0.26.0-test1 APK, plus earlier CI evidence where marked.

Legend: ✔ available · ◐ partial or limited · ✘ not offered · $ paid tier only · ? not established from sources.

## Running

| Capability | RDD 0.26 | Runna | Strava | Garmin Connect | NRC | Samsung Health |
|---|---|---|---|---|---|---|
| Race plans 5K → marathon | ✔ | $ | ◐ (plans come from Runna) | ✔ free (device) | ✔ free | ◐ Running Coach |
| Plan adapts to completed or missed runs | ✔ deterministic rules | $ ✔ | ? | ✔ | ◐ | ? |
| More than one race in a plan | ✘ single goal race (PA26-007) | $ ✔ B-races | ✘ | ✔ primary race + others | ✘ | ✘ |
| Phone GPS recording | ✔ | ✔ | ✔ | ◐ (watch-first) | ✔ | ✔ |
| Treadmill / manual entry | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Run preparation (warm-up) guidance | ✔ Quick/Standard/Extended/Skip | ◐ in workouts | ✘ | ◐ | ◐ audio | ? |
| Routes | ✔ Dream Routes (offline) | ✘ | $ | ✔ | ✘ | ◐ (Strava import) |
| Shoe tracking | ✔ | ? | ✔ | ✔ | ✔ | ? |
| Social / community | ✘ by design | ◐ | ✔ core | ✔ | ✔ | ◐ |
| Account required | ✘ | ✔ | ✔ | ✔ | ✔ | ✔ |

## Strength

| Capability | RDD 0.26 | Hevy | Strong | Fitbod | StrengthLog | Strava (2026) |
|---|---|---|---|---|---|---|
| Set / rep / load logging | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Exercise library with written guides | ✔ 382, all with written guides and art | ✔ | ✔ | ✔ | ✔ + video | ◐ |
| Anatomical muscle map per exercise | ✔ 23 regions | ◐ | ✘ | ✔ | ✔ | ✔ |
| Equipment-aware generated workouts | ✔ Gym Now | ✘ | ✘ | $ ✔ core | $ programs | $ coach workouts |
| Warm-up set calculator | ◐ built and free, but not shown in live workouts (UX26-001) | $ | ◐ | ✔ | ? | ✘ |
| Progression recommendations | ✔ | $ | ✘ | $ ✔ | $ | ✘ |
| Rest timer | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Unlimited routines / programmes free | ✔ | ✘ (4) | ✘ (3) | ✘ | ◐ | ✘ |
| Drop sets / unilateral / configuration-specific history | ✔ | ◐ | ◐ | ? | ◐ | ? |
| Per-muscle recovery view | ◐ guidance | ✘ | ✘ | $ ✔ | ✘ | ✘ |
| Supersets | ? (not found in UI audit) | ✔ | ✔ | ✔ | ✔ | ? |
| Plate calculator | ? | ✔ | ✔ | ? | ✔ | ? |

## Climbing

| Capability | RDD 0.26 | KAYA | Vertical-Life | Crimpd |
|---|---|---|---|---|
| Session logging | ✔ live + past | ✔ | ✔ | ✔ (workouts) |
| Grades, attempts, sends, flashes | ✔ V-scale + Font | ✔ | ✔ | ◐ |
| Gym topos / route database | ✘ | ✔ | ✔ core | ✘ |
| Projects tracked across sessions | ✘ (PA26-008) | ✔ | ✔ | ✘ |
| Climbing analytics | ◐ sessions, time, grades | $ ✔ | ◐ | $ ✔ |
| Climbing training plans | ✘ | ✘ | ✘ | $ ✔ |
| Interacts with run/strength recovery | ◐ | ✘ | ✘ | ✘ |

## Multi-sport / general

| Capability | RDD 0.26 | TrainingPeaks | Samsung Health | Garmin Connect |
|---|---|---|---|---|
| Run + strength + climbing in one plan | ◐ run plan + gym days + climbing log | ◐ $ | ◐ | ◐ |
| Training-load / fatigue chart | ◐ weekly load, recovery guidance | $ PMC | ✘ | ✔ |
| Drag-and-drop calendar | ✘ | $ ✔ | ✘ | ✔ |
| Works fully offline, on-device only, no account, no ads | ✔ | ✘ | ✘ | ✘ |
| Free with no paid tier | ✔ | ✘ | ✔ | ◐ (Connect+) |

## Competitive standing by area

| Area | Standing | Basis |
|---|---|---|
| Privacy, offline use, no account or subscription | **Leading** | Every benchmarked competitor needs an account and most put core features behind a paid tier |
| Strength logging depth (conventions, drop sets, configurations, guides, muscle maps) | **Competitive** | Matches the free tiers of Hevy, Strong and StrengthLog, and offers features those apps charge for (warm-up ramps once UX26-001 is fixed, progression) |
| Generated gym sessions | **Competitive** with Fitbod's paid core | Gym Now is equipment-aware; the duration-accuracy issues (PA26-001/002) remain |
| Running race plans | **Adequate** | Comparable to free NRC/Garmin structure, but one race only and less adaptive than Runna |
| Recording and social | **Behind** (social excluded by design) | Strava/Garmin ecosystems; RDD has no wearable or community features |
| Climbing | **Significant gap** against KAYA / Vertical-Life for experienced climbers; **Adequate** for casual logging | No topos, no projects, limited analytics |
| Hybrid run + strength + climbing in one app | **Competitive / distinctive** | Few competitors combine all three; Runna's strength does not affect running adaptation |

Competitor numeric scores are deliberately **not** given: no hands-on testing happened, so precise scores would rest on marketing material.
