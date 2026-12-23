# Apple Health and recording reliability (0.31, 14B)

Nothing here has run on a real iPhone. The shared rules pass on the JVM and the iPhone simulator, and Xcode builds the
iPhone parts. Real Apple Health records, GPS and interruptions still need an iPhone.

## Apple Health: defects fixed

| Defect | Now |
| --- | --- |
| One unusual workout or measurement failed the whole import, every time | That record is left out and counted. The rest are saved. Kept records are never changed by it |
| A failed Apple Health read was shown as "Your local data could not be read or saved" | It says Apple Health could not be read, or that the iPhone is locked |
| Nothing showed when the last import ran or whether it worked | Settings shows it, and VoiceOver is told when it changes |
| Runs older than 12 weeks could not be imported | **Import all past runs** |

## Apple Health: how it behaves

- **Permission.** iOS does not say whether reading was refused. No runs found is reported as that, never as
  "refused".
- **Duplicates.** Matched by Apple's record identity. Repeating an import or a full import adds nothing twice.
- **Deleted in the app.** Stays deleted after any import.
- **Deleted in Apple Health.** Not removed here, because a missing record looks the same as withdrawn permission.
  Apple has a deletion feed; using it needs a real iPhone to verify, so it is deferred.
- **Missing values** stay unknown, never zero.
- **Imports start** when the runner asks. There is no background import, and none is promised.
- If one kind of measurement cannot be read at all, nothing from that import is saved, and it can be retried.

**Deferred.** Health trends (heart-rate variability, resting heart rate, sleep, steps) are new wearable metrics and belong to
0.32. Saving runs to Apple Health needs write permission, duplicate handling with other apps and a real iPhone to verify;
it is a documented exclusion for 0.31.

## Recording: defects fixed

| Defect | Now |
| --- | --- |
| Turning location off and on again during a run ended the route for good, silently | The run says distance has stopped and time continues. Location restarts when access returns. The gap is not filled in |
| One unreadable interrupted recording stopped the app from opening | The app opens. The recording is left in place, reported and explained |
| If discarding a run failed, recording had already stopped, with nothing to show it | Storage is changed first; on failure the run carries on |
| A storage error during a run was hidden once the page was idle | Shown |
| **Allow location access** did nothing after a refusal | Opens iPhone Settings |

Unchanged and already tested: a run interrupted with fewer than two GPS points can be saved as time only; a
finished run is saved once; recovery adds one run and touches no other.

## What is known about each part

| | Built | Simulator | Real iPhone | Needs |
| --- | --- | --- | --- | --- |
| Recording in the foreground | Yes | 0.30 code only | No | Location permission |
| Background and locked-screen GPS | Yes | Cannot prove it | No | Background location mode, already declared |
| Recovery after iOS ends the app | Yes | 0.30 code only | No | – |
| Apple Health import | Yes | Permission choice only | No | HealthKit entitlement in the signature |
| Diagnostics, past workouts, run detail | Yes | No | No | – |
| Widget | Yes | Separate build | No | App Group; left out of the published IPA. 14C |
| App updating itself | Not possible on iPhone | – | – | – |

The published IPA is **unsigned** and must be re-signed to install. The app does not require a paid Apple
developer membership to be used. Whether HealthKit survives re-signing with a free Apple ID depends on the
signing tool and must be checked on a real iPhone; everything else works without it.
