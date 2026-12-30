# What 0.40 does, measured before any change

Run again on 30 December 2026 on `aede37721` with the app's own planner and invented athletes.
`seasons.tsv` and `future-programmes.tsv` came out identical to the [campaign data](../assurance/campaign-001/data),
so those files are the baseline and are not copied here. The measurement and muscle tables differ from the
campaign, because 0.40 changed the catalogue.
Repeat: `CAMPAIGN_OUT=<folder> ./gradlew --offline :sharedDomain:jvmTest --tests '*Campaign001*'`.

**Limit of this baseline.** The invented athletes repeat fixed weights without effort, and nothing they do
reaches the next plan. It shows what is *planned*, not how the app *reacts*. 0.41 needs a test where done,
missed and hard sessions come back into the plan.

## Running

| Athlete | Most in a week | Longest run |
| --- | --- | --- |
| Owner's scenario, all four priorities | 40.0 km | 16.0 km |
| The same with three runs | 39.0 | 17.6 |
| 10 km, 12 weeks | 38.9 | 14.0 |
| Half marathon, 24 weeks | 34.0 | 16.0 |
| Half, ill for a week | 36.4 | 16.4 |
| First marathon | 55.1 | 24.8 |
| Experienced marathon | 86.2 | 32.0 |

## Strength, owner's scenario

| Priority | Sets in a session | Hard legs before a hard run | Notes shown |
| --- | --- | --- | --- |
| Running first | 13.6 | | |
| Balanced | 16.2 | 0 | 79 |
| Strength first | 15.8 | 16 | 141 |

Strength first asks for more recovery trouble and gives **fewer** sets than balanced.

## Twelve weeks for fourteen athletes

| | Exercises used | The same in every week |
| --- | --- | --- |
| Beginner outdoors, nothing | 9 | 9 |
| Beginner at home, bands | 9 | 9 |
| Outdoors, bands and bar | 12 | 12 |
| Weighted calisthenics | 16 | 16 |
| Gym, strength | 26 | 24 |
| Gym, muscle | 26 | 24 |
| Short AMRAP and EMOM | 14 | 5 |
| Different times each day | 6 | 6 |
| Gym and outdoors in turn | 12 | 12 |
| Strength and running | 14 | 9 |
| Boulderer | 10 | 8 |
| HYROX | 41 | 18 |
| Back after a break | 11 | 8 |
| Less time and equipment | 5 | 5 |

The first two rows are equal: **having bands changes nothing in the totals.**

## Why

| Seen | Cause in the code |
| --- | --- |
| The long run stays at 16 km | `OriginalTrainingPlanGenerator` has two limits. The cautious one (`longCap`, 19 to 21 km) is never reached, because `usefulLong` stops at 16. The week is held at about 40 km by a reference for the distance |
| Strength is the same for months | `StrengthProgrammeGenerator.phases()` makes one long development phase, and the workout is composed once for each phase. All its weeks are copies |
| Strength first gives nothing | It only drops a protection for running and loosens the choice of days. The limits for sets depend on experience, not on this wish |
| Three conditioning workouts in turn | The step up needs the *same* exercises within 28 days, while the plan changes among three versions. The rules for progress exist and rarely run |
| Bands and belts hardly matter | The first suitable name in a fixed list wins, and bands come last. Weighted pull-ups, dips and push-ups are in no list |
| One length and one set of equipment | A programme stores a single value for all days |

## Timers

| Exists | Where | Missing |
| --- | --- | --- |
| Rest countdown: pause, resume, reset, skip, ±30 s, survives closing and locking | `GymRestTimer`, stored in `gym_rest_timers` | Automatic start; rest between exercises |
| Rest finished: notification, optional sound; vibration can be chosen on Android | `GymRestAlerts`, `AppleGymServices` | |
| Block clock for AMRAP, EMOM, intervals and time caps, worked out from the workout's active time | `BlockClock` | Preparation countdown; set-up time counted between blocks; last-seconds warning |
| Sound and vibration when an interval changes, both phones | `BlockCues` | Works only with the workout on screen |
| Countdown or stopwatch for one exercise | None | All of it |

Android may deliver an alarm late to save power (`setAndAllowWhileIdle`). The clock itself stays right.
