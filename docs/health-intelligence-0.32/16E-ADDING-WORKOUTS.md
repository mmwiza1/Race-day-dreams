# 0.32 checkpoint 16E — adding workouts to Health Connect and Apple Health

Off until the athlete turns it on in **Progress > Health and recovery**, separately for runs, strength and bouldering.

## What is written

| | Health Connect | Apple Health |
|---|---|---|
| Run, recorded or typed in | Running or treadmill session, and distance | Running workout, indoor or not, and distance |
| Strength | Strength training session | Traditional strength training workout |
| Bouldering | Rock climbing session | Climbing workout |
| Typed-in runs | Marked as manual entry | Marked as entered by the user |

Only the type, start, end and distance. **Heart rate, calories and routes are never written.** Weights, notes and grades are not either.
Imported runs, imported route files and runs a watch also recorded are never offered.

## Rules, the same on both phones

| Situation | What happens |
|---|---|
| Turned on | Counts from that moment. Android can still add one earlier recorded run by hand |
| Same workout again, or a restart | Nothing: `health_exports` remembers what was written |
| Corrected here | The same record is replaced |
| Deleted here | Its copy is deleted; if that fails it is tried again |
| Turned off | Nothing new is added. Copies stay until "Remove what this app added" |
| Older backup restored | A deleted copy does not return, and a missing workout is not deleted from the health app |
| New install, notes lost | The stable `rdd:` identifier replaces the earlier record instead of adding a second |
| Imports | Anything with an `rdd:` identifier is skipped, even from a copy signed under another identifier |
| One write fails | The others continue; it is tried again next time |

The choice stays on the phone and is not in backups. Both systems let an app delete only its own records.

## Limits

- Strength or climbing recorded by a watch as well shows twice in the health app. The screen says so.
- Samsung Health also reads from Health Connect, so added workouts may appear there. If it ever wrote one back as its own, the app
  would import it as a possible duplicate run. This is on the phone checklist.
- A run written by 0.31.1 or earlier follows corrections only after it is added once more by hand.
- **iPhone level of proof:** the shared rules are tested and the code compiles. Permission, saving, correcting and deleting have
  not been tried against a real Apple Health. The unsigned IPA must be signed by its user with the HealthKit entitlement; if a
  signing tool drops it, Apple Health cannot be used. No paid membership is assumed.
- Health Connect writing has not been tried on the owner's phone either.

## Diagnostics

The report gains `healthReadings`: for each measure the outcome, last attempt and success, counts, marker recoveries and failure
type, plus how many workouts are written, waiting to be deleted or removed. No readings, identifiers or workout details.

Findings closed in code: H32-07 and H32-08.

## Privacy and security review of 0.32

- No new library, network request or server. The only network access is still the optional app update check.
- Four new optional Android read permissions. Writing uses the two permissions the app already had. No background access.
- The iPhone file gains one permission text, for adding workouts. The HealthKit entitlement was already there.
- Readings, sources and identifiers stay out of diagnostics and logs, and readings stay out of backups. Tests cover both.
- The app names no condition, makes no medical claim and gives no calorie advice.
