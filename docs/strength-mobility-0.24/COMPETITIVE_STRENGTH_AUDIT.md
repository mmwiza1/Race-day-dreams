# Competitive strength application audit (0.24 Part 7A)

Researched on 9 December 2026.

## Method and limits

- **How the sources were read.** This session's network policy blocked direct page fetches
  (`selectfitness.com` was refused with HTTP 403). Every competitor fact below therefore comes from
  web search result summaries of the named pages, run on 9 December 2026. The pages themselves were
  not opened, and nothing was checked inside the apps.
- **Evidence labels.** Each fact is labelled by its kind of evidence:
  - **Vendor doc**: the company's help centre or feature page.
  - **Store listing**: App Store or Google Play copy, which is marketing.
  - **Competitor claim**: one vendor describing another.
  - **User report**: a forum or review post.
  - **Not found**: the search produced nothing.
- **What was deliberately excluded.**
  - No exercise counts are invented. Where counts conflict, all of them are shown.
  - No proprietary text, illustration or catalogue data was copied. Only feature-level facts are
    recorded.
  - No claim is made that Race Day Dreams is better than any competitor. The aim is to find gaps
    and good practice.

## Sources

| Ref | Source (accessed 9 Dec 2026 via search summary) | Kind |
|---|---|---|
| H1 | [Hevy Exercise Library: 400+ exercises and custom exercises](https://help.hevyapp.com/hc/en-us/articles/35688251991575-Hevy-Exercise-Library-400-Exercises-and-Custom-Exercises) | Vendor doc |
| H2 | [How to create custom exercises in Hevy](https://help.hevyapp.com/hc/en-us/articles/35700328894103-How-to-Create-Custom-Exercises-in-Hevy) | Vendor doc |
| H3 | [Bodyweight exercises in Hevy: bodyweight vs assisted vs weighted](https://help.hevyapp.com/hc/en-us/articles/38386262243223-Bodyweight-Exercises-in-Hevy-Bodyweight-vs-Assisted-vs-Weighted) | Vendor doc (title and summary only) |
| H4 | [Set types in Hevy explained](https://help.hevyapp.com/hc/en-us/articles/34896293707927-Set-Types-in-Hevy-Explained-Drop-Sets-Warm-Up-Sets-and-More) | Vendor doc |
| H5 | [Hevy features: workout set types](https://www.hevyapp.com/features/workout-set-types/) | Vendor feature page |
| H6 | [Hevy vs Strong comparison](https://www.hevyapp.com/compare/strong/) | Competitor claim |
| H7 | [AppleVis listing for Hevy](https://applevis.com/apps/ios/sports-activities/hevy-workout-tracker-planner) | Community listing |
| S1 | [Strong on the App Store](https://apps.apple.com/app/strong/id464254577) | Store listing |
| S2 | [Strong listing on Myket](https://myket.ir/app/io.strongapp.strong) | Third-party store listing (possibly outdated) |
| J1 | [JEFIT exercise database pages](https://www.jefit.com/exercises) | Vendor pages (counts differ by snapshot) |
| J2 | [JEFIT: 10 years of growth](https://www.jefit.com/blog/jefit-continues-to-evolve-celebrating-10-years-of-growth) | Vendor blog |
| J3 | [JEFIT log and track features](https://www.jefit.com/features/log-track) | Vendor feature page |
| J4 | [JEFIT on Google Play](https://play.google.com/store/apps/details?id=je.fit) and [App Store](https://apps.apple.com/app/id449810000) | Store listings |
| F1 | [The exercise science behind Fitbod's warm-ups and cool-downs](https://fitbod.me/blog/warmup-cooldown/) | Vendor blog |
| F2 | [Fitbod March 2023 mobility exercises](https://fitbod.me/blog/march-2023-mobility-exercises/) | Vendor blog |
| F3 | [Fitbod on the App Store](https://apps.apple.com/gb/app/id1041517543) | Store listing |
| O1 | [MacroFactor: log different weights or reps for each side](https://help.macrofactorapp.com/en/articles/378-can-i-log-different-weights-or-reps-for-each-side-of-my-body) | Vendor doc (other app) |
| O2 | [Exercise.com: set up an exercise as "Each Side"](https://www.exercise.com/support/set-up-exercise-as-logged-each-side) | Vendor doc (other app) |
| O3 | r/Hevy post requesting left/right logging (via search summary) | User report |

## Comparison

| Area | Hevy | Strong | JEFIT | Fitbod | Race Day Dreams (measured in this repo) |
|---|---|---|---|---|---|
| Catalogue breadth | "400+" exercises (H1) | "Over 200" (S2, possibly outdated); a store review calls the database "a bit limited" (S1, user report) | Snapshots of 1,295 and 1,310; blog says 1,400 (J1, J2) | "900+" in a 2023 blog (F2); "over 1000" in the store listing (F3) | **246** canonical IDs; 352 proposed after 0.24 |
| Exercise types | Weight & reps, bodyweight reps, duration; bodyweight vs **assisted** vs weighted bodyweight (H2, H3) | Includes **assisted bodyweight** and duration types (S1) | Not found in summaries | Not found | Load×reps, reps, duration, load×duration, distance, load×distance; **no assisted type** |
| Custom exercises | Free tier limited to 7; type fixed after saving (H1, H2) | Unlimited free, few fields (H6, competitor claim) | Not checked | Not checked | Unlimited, with body area, role and equipment metadata |
| Search and filtering | Equipment and muscle filters (H1) | Not found | Browse by muscle group or equipment; ~20 equipment choices (J1, J2) | Equipment per gym profile; bodyweight-only mode (F1) | Text plus alias search; filters for body area, role and equipment group, both platforms |
| Instructions and media | Not found in summaries | "Detailed instructions" and animated videos (S1) | Demonstration media and written steps per entry (J1) | Not checked | Original illustration, written set-up, movement, cues, mistakes and alternatives for **246/246**; accessible description per image |
| Set types (warm-up, drop, failure) | Normal, warm-up, drop, failure; rest timer does not start before a drop set (H4, H5) | Warm-up, failure and drop tags (S1) | Warm-up, working, failure and drop (J3) | Separate warm-up-set toggle (F1) | Warm-up flag only. **No drop or failure marker.** |
| Supersets and circuits | Supersets; more than two exercises makes a giant set (H4) | Supersets / grouped exercises (S1) | Supersets from a menu (J3) | Not checked | Superset groups of two or more, with rounds (`GymSupersets`) |
| Unilateral (per-side) logging | **Not found** as a feature; a user asks for it and uses notes (O3) | Not found | A Q&A says the unilateral setting does not change manual logging (search summary) | Not found | Not modelled. Convention is implicit. |
| Other apps' per-side approach | MacroFactor: L/R button per exercise (O1). Exercise.com: "Each side?" checkbox when defining an exercise (O2) | | | | Proposed L-1: catalogue-level convention, no set-level side yet |
| Timed exercises | Timers for duration exercises (H7) | Duration type (S1) | Not found | Not found | Duration entry. **No in-set hold timer.** |
| Previous performance reuse | Not checked | Not checked | Last session pre-fills each set (J3) | Not checked | "Last time" panel and "Use last time" in live workouts |
| Personal bests | Not checked | Not checked | Estimated 1RM per set; PB notification on the spot (J3, J4) | Not checked | PBs by heaviest load, reps at load, exact reps × load, e1RM, duration and distance, with historical PB entry (Android only) |
| Historical / past workout logging | Not checked | Not checked | A 2025 user review reports losing "record sets without doing a workout" (J4, user report, unverified) | Not checked | Android full form; **iOS has none** |
| Programmes | Routines and programmes (H4 neighbourhood) | Templates | Plans | Generated workouts adapt to equipment and history (F1) | Programme builder, templates, generation, Gym Now |
| Mobility and stretching | Not found | Not found | Not found | **80+** warm-up and cool-down moves: dynamic, static and foam roller. Toggled per gym profile. Notes static stretching is not typically included in warm-ups before max-strength or power work (F1, F2). | None in the catalogue; 14 routine movements for running |
| Accessibility | No accessibility statement found. The AppleVis listing does not mention VoiceOver issues (H7), which is weak evidence. | Not found | Not found | Not found | See [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md). Physical screen-reader verification is outstanding. |
| Android/iOS consistency | Both platforms | iOS and Android | Syncs across iOS, Android, web and watch (J4) | iOS-first (F3); Android exists (not verified here) | One shared catalogue and shared strength screens; history and PB parity gaps on iOS |

## What the evidence suggests for 0.24

1. **Breadth is not the gap that matters most.**
   - Competitors claim 200 to 1,400 exercises, and those figures are inconsistent and partly
     marketing.
   - The owner's real session failed on missing specific movements, not on total count. The
     matrix adds what the owner actually trains, plus a coherent mobility set.
   - No count target is adopted.
2. **Set-type markers are standard.**
   - All of Hevy, Strong and JEFIT tag drop and failure sets (H4, S1, J3).
   - Race Day Dreams can already log a weight reduction as consecutive sets.
   - A drop marker is a small, well-understood enhancement (D-11). It is not needed for accurate
     data.
3. **Assisted bodyweight is a recognised exercise type** (H3, S1). The proposal does not adopt
   negative load. It records assisted and counterbalance pistols as reps, with the assistance shown
   by the equipment, because load PBs would mislead (D-7). This is a deliberate difference.
4. **Per-side logging is unsolved even in leading apps.**
   - Hevy users fall back to notes (O3).
   - Smaller apps add an L/R toggle (O1) or an "each side" flag on the exercise (O2).
   - The flag-on-the-exercise pattern matches the proposed catalogue-level convention (L-1). It
     needs no storage change.
5. **Mobility.**
   - Fitbod's split into dynamic, static and soft-tissue work supports the proposed training types.
   - So does its guidance against static stretching before power work, and its per-gym toggles.
   - That matches issue #61's instruction not to prescribe prolonged static stretching before
     high-force work.
   - Routine generation stays in #65.
6. **Instructions.** Several competitors use animations. This app's static original illustrations,
   with full written and accessible descriptions, are a reasonable, smaller-footprint alternative.
   They cost about 49 KB per image (see the size estimate in the implementation plan).
7. **Accessibility.** No competitor publishes verifiable screen-reader evidence that was found.
   This is an area where measured, documented verification would itself be useful. No superiority
   claim is made.

## Not verified

- Exact current library sizes.
- Strong's per-type logging details.
- Whether Fitbod and Strong support unilateral logging.
- Competitor accessibility behaviour on real devices.

Each of these would need direct page access or app installs, which this session did not have.
