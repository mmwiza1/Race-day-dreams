# Strengths register

What Race Day Dreams does well, with interactive evidence from the published 0.26.0-test1 APK. These should be **preserved** in any remediation.

| ID | Strength | Category | Evidence | Why it matters / competitive note |
|---|---|---|---|---|
| ST-01 | **No data lost through interruptions.** A GPS run survived `kill -9`. A climbing session survived a process kill. A strength workout survived back navigation, a process kill and a full device cold boot, all with exact recovery and the interruption time excluded. | Reliability / data integrity | e2-run-18…22, e2-boulder-05/06, e2-str-16/17, e2-str-21…23 | Matches or beats dedicated loggers; a core trust property. Preserve the explicit "interruption kept as a gap" semantics. |
| ST-02 | **Honest race-readiness verdict with options.** "Your plan can't prepare you to run a Half Marathon by race day…" plus five concrete choices. | Coaching | e2-plan-01/02 | Rare in consumer plans, which usually promise success. Needs earlier surfacing (UX26-003), not softening. |
| ST-03 | **Transparent accounting language.** "No extra jog is added, so no running is counted twice". "Warm-up sets do not count as working sets, PBs, volume or progression evidence". "Your original prescription is retained". | Analytics trust | e2-run-03, e2-gym-14, e2-gym-15 | Users can predict what counts; few competitors explain it. |
| ST-04 | **Accurate recording on clean input.** Distance within 2% and pace within 1 s/km on the synthetic route; pause excluded about 160 m of movement; route gap drawn honestly. | Running | e2-run-12…14, e2-run-23 | Core correctness (physical GPS still to be validated). |
| ST-05 | **Background recording with an actionable notification** (Pause from the shade). | Running | e2-run-16/17 | Expected baseline, done properly. |
| ST-06 | **Efficient strength logging loop:** 5 actions for a first loaded set, 2 for a repeat, 1 extra for a drop set, no screen changes. | Strength UX | e2-str-09…19 | Close to Strong/Hevy; well within gym usability. |
| ST-07 | **Safe partial finishing.** "Finish this workout early?" explains exactly what is saved and keeps the plan. | Strength UX | e2-gym-15, e2-str-25/26 | Avoids corrupting plans or forcing junk sets. |
| ST-08 | **High-quality exercise guides:** consistent semi-realistic athlete artwork with phase captions, a front/back muscle map with primary/secondary legend, equipment, start position, numbered steps. 377/377 artwork files packaged byte-identical. | Content | screens/guides/, e2-run-05, APK check | On par with or above Fitbod/Hevy guide content; a free app with 382 illustrated guides is unusual. |
| ST-09 | **Search with aliases and new equipment** ("RDL" → 3 RDL variants; Q-Rope ×14; rower; preparation drills). Helpful empty state. | Content | e2-lib-search-* | Good discoverability once in the library. |
| ST-10 | **Equipment breadth:** 20 equipment chips including endless rope, Q-Rope, medicine ball, weight plate and rowing machine. | Strength | e2-gym-02/03 | Broader than most generators; the generation gaps (PA26-003) are what hold it back. |
| ST-11 | **Fast, correct bouldering logging:** 3 taps per problem, V/Font grids, correct attempt/send/flash totals. | Bouldering | e2-boulder-02…04 | Good for beginners/recreational climbers. |
| ST-12 | **One Progress view across running, strength and climbing**, with consistent periods. | Hybrid / analytics | e2-prog-01 | A genuine differentiator: Strava, Hevy and KAYA each cover one discipline. |
| ST-13 | **Privacy and offline.** Everything worked with no account and no network; local JSON backup with validation before replace; restore preserved run, workout, climb and route. | Privacy / data | e3-settings-07…10, e2-prog-01, e3-restore-run-route | Leading position against account-based competitors. |
| ST-14 | **Supportive, non-judgemental tone.** "You completed less than prescribed. That is useful evidence, not a failure." | Coaching tone | e2-run-28 | Good for beginners and returning athletes. |
| ST-15 | **Delightful Dream Routes** (offline virtual city routes with landmarks). | Motivation | e2-run-26 | Distinctive and cheap to keep. |
| ST-16 | **Guided mobility player** (1 of 4, illustration, dose, tip, Back/Next) offered after a workout. | Mobility | e2-str-27 | Low-friction recovery habit. |
| ST-17 | **Programme wizard and versioned programmes** with a clear preview of exercises, sets, RPE and rest. | Strength coaching | e2-prog-create-01…09 | Transparent compared with black-box generators. |
| ST-18 | **Planned vs spontaneous separation:** "Spontaneous training stays separate from planned sessions"; "Start early" dialog for tomorrow's planned session. | Hybrid / planning | e2-gym-01, e2-str-01…06 | Prevents silent plan corruption. |
