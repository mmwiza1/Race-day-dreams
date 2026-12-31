# Findings of campaign 001

41 findings on the published 0.39.0. Made from `scripts/audit/findings_001.py`; the same facts are in [findings.csv](data/findings.csv) and [findings.json](data/findings.json).

| Kind | Critical | High | Medium | Low |
| --- | ---: | ---: | ---: | ---: |
| Architectural debt | 0 | 0 | 0 | 3 |
| Confirmed defect | 0 | 1 | 4 | 6 |
| Evidence gap | 0 | 0 | 1 | 1 |
| Usability weakness | 0 | 0 | 6 | 19 |

**No finding loses saved training, leaks data or endangers an athlete.** One loses a draft that was not finished yet: C1-31. Size: S small, M medium, L large. Findings of the earlier audit are at the end.

## C1-34. On iPhone the app can close by itself while something reads the screen for the user

**High** · Confirmed defect · sure: high that it happens, medium on how often, low on what VoiceOver does · size M · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Accessibility |
| Platforms | iPhone |
| Evidence | Closed in 1 of 6 repeats (run 52545372492, with crash report) and once before (52538341197, no report kept), iPhone 17 simulator, published files |
| Steps | Plan, Generate my programme, scroll the plan while a screen reading tool asks for the text of each item |
| Expected | The app stays open |
| Seen | It closes. The crash report ends in AccessibilityElement.accessibilityLabel of Compose Multiplatform 1.8.2: a label is asked for on an item that is probably gone |
| Effect | A VoiceOver user could be thrown out of the app. Saved data is safe. Without such a tool this code should not run. Raised from medium to high after the owner's review: for someone who depends on VoiceOver, an app that closes while it is read is a barrier, not a nuisance. Not tried with VoiceOver or on a real phone, so the effect is likely, not proven |
| Cause | Most likely the toolkit, not our code. A similar crash (compose-multiplatform issue 5543, AccessibilityElement.bounds) is closed there; only its title was read |
| Advice | Move to a newer Compose version and repeat the same six walks; report it to its makers if it stays |
| Test | Walk c001-crash, at least 20 repeats, before and after |
| Decision | Accepted. Correct in 0.40. Stays open if the cause is not shown: not coming back after an update is not enough |
| Accepted when | The cause is shown, and a test that fails with it passes without it. The app stays open. Proof: walk c001-crash, at least 20 repeats, before and after |
| Needs first | Compose upgrade |

## C1-01. Strength plans hardly change over time

**Medium** · Usability weakness · sure: high · size M · priority high · planned for 0.41

| | |
| --- | --- |
| Part of the app | Strength coaching |
| Platforms | Both |
| Evidence | 25E-COACHING.md, 25K-STRENGTH-REQUIREMENTS.md, 14 programmes |
| Steps | Make a strength programme of 16 to 24 weeks and compare its weeks |
| Expected | Exercises, sets or repetitions change with a stated purpose every few weeks |
| Seen | Only one to four changes in 24 weeks for all 14 athletes. Weeks 3 to 16 of the balanced season are the same |
| Effect | Boredom; trained athletes stop improving once weight cannot rise |
| Cause | The planner has a build phase, an easier week and a race phase, but no blocks in between |
| Advice | Planned blocks of four to six weeks: one supporting exercise and the repetition range change, main lifts stay |
| Test | Count planned changes in 24 weeks for the 14 athletes |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | Exercises, sets or repetitions change with a stated purpose every few weeks. Proof: count planned changes in 24 weeks for the 14 athletes |
| Needs first | None |

## C1-02. The half marathon long run stops at 16 km eleven weeks before the race

**Medium** · Usability weakness · sure: high · size M · priority medium · planned for 0.41

| | |
| --- | --- |
| Part of the app | Running coaching |
| Platforms | Both |
| Evidence | 25E-COACHING.md |
| Steps | Make a half marathon plan of 16 weeks or more |
| Expected | The long run grows towards about 18 to 20 km when the athlete tolerates it |
| Seen | 16 km from week 5 until the race |
| Effect | Less preparation for the last 5 km. The link with faster times is from one study, not proof |
| Cause | A chosen limit. The plan says why it holds |
| Advice | Let the long run grow in the last eight weeks for athletes who completed the earlier ones; keep today's as the careful choice |
| Test | Season simulation: longest run by athlete |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | The long run grows towards about 18 to 20 km when the athlete tolerates it. Proof: season simulation: longest run by athlete |
| Needs first | Research review |
| Related | COACH-03, resolved in 0.37 by explaining the choice. This questions the choice itself |

## C1-03. Strength first adds no strength work but keeps its cost

**Medium** · Usability weakness · sure: high · size M · priority high · planned for 0.41

| | |
| --- | --- |
| Part of the app | Hybrid coaching |
| Platforms | Both |
| Evidence | 25E-COACHING.md |
| Steps | Compare the same season with Balanced and Strength first |
| Expected | More useful strength work, or fewer clashes |
| Seen | The same 7 squat sets and 10 hard leg sets a week, and 16 hard leg days before a hard run |
| Effect | The athlete pays for a choice that gives nothing |
| Cause | The priority changes the order of days, not the weekly sets |
| Advice | Give strength first more main-lift sets, and move the clash when a free day exists |
| Test | Season simulation: sets and clashes by priority |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | More useful strength work, or fewer clashes. Proof: season simulation: sets and clashes by priority |
| Needs first | C1-01 |
| Related | Follow-up to COACH-02's stated limit |

## C1-04. Running stops after the last race

**Medium** · Usability weakness · sure: high · size S · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Running coaching |
| Platforms | Both |
| Evidence | 25E-COACHING.md |
| Steps | Let a plan with races end |
| Expected | The app offers easy running or a new goal |
| Seen | Weeks without any running until the athlete makes a new plan |
| Effect | A gap by omission |
| Cause | The plan ends with its race |
| Advice | One card after the last race: keep easy running, or choose a goal |
| Test | Season simulation after the last race; a walk of the card |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The app offers easy running or a new goal. Proof: season simulation after the last race; a walk of the card |
| Needs first | None |

## C1-05. A first 5K plan may never reach the time the race takes

**Medium** · Usability weakness · sure: high · size S · priority medium · planned for 0.41

| | |
| --- | --- |
| Part of the app | Running coaching |
| Platforms | Both |
| Evidence | 25E-COACHING.md |
| Steps | Complete beginner, 5K in eight weeks |
| Expected | One session near the expected time on foot, walking included |
| Seen | The longest session is 24 minutes |
| Effect | Many first-timers need 35 to 45 minutes |
| Cause | Limits meant to protect beginners are the same for every length of plan |
| Advice | Lengthen one run-walk session slowly, or say plainly what the plan leads to |
| Test | Simulation: longest session against expected race time |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | One session near the expected time on foot, walking included. Proof: simulation: longest session against expected race time |
| Needs first | Research review |

## C1-13. Exercise rows are centred one by one instead of lined up

**Medium** · Confirmed defect · sure: high · size S · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Both |
| Evidence | Pictures k-choose-light, -dark, -large, o-choose-small-keyboard, on Android and iPhone; ExercisePicker.kt:86; 25K-STRENGTH-REQUIREMENTS.md, the owner's report |
| Steps | Progress, log a past workout, choose an exercise |
| Expected | Pictures and names start on one line |
| Seen | Each row sits in the middle, so the left edge is ragged. On a small phone the open keyboard leaves room for one result |
| Effect | Slow to scan a list of over 500 |
| Cause | The row's text column does not take the full width |
| Advice | Let the column fill the row; the other lists are right |
| Test | A layout test: equal left edges at both text sizes |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Pictures and names start on one line. Proof: a layout test: equal left edges at both text sizes |
| Needs first | None |

## C1-15. Weighted bodyweight exercises are never planned

**Medium** · Confirmed defect · sure: high · size M · priority high · planned for 0.41

| | |
| --- | --- |
| Part of the app | Strength coaching |
| Platforms | Both |
| Evidence | Programme supplement/04, 96 sessions |
| Steps | Experienced athlete with bars, belt and vest; calisthenics |
| Expected | Weighted pull-ups and dips once body weight is easy |
| Seen | None in 96 sessions |
| Effect | The plan is too easy for its athlete |
| Cause | The planner's pool leaves weighted variants out |
| Advice | Let them in when history shows enough repetitions |
| Test | The programme as a permanent test |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | Weighted pull-ups and dips once body weight is easy. Proof: the programme as a permanent test |
| Needs first | C1-01 |

## C1-16. Owning bands does not change a strength programme

**Medium** · Confirmed defect · sure: high · size M · priority high · planned for 0.41

| | |
| --- | --- |
| Part of the app | Strength coaching |
| Platforms | Both |
| Evidence | Programmes supplement/02 and /03 |
| Steps | Choose bands as equipment |
| Expected | Band rows, presses and curls |
| Seen | The same plan as without equipment |
| Effect | No pulling at home although the band allows it |
| Cause | Bands are used only by conditioning and single workouts |
| Advice | Let the planner use them; the anchor stays a separate question |
| Test | The programmes as a permanent test |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | Band rows, presses and curls. Proof: the programmes as a permanent test |
| Needs first | C1-01 |

## C1-24. Five rules can break without a unit test noticing

**Medium** · Evidence gap · sure: high · size S · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Tests |
| Platforms | Tests |
| Evidence | 25H-TECHNICAL.md, data/deliberate-faults.tsv |
| Steps | Put the five faults in and run the unit tests |
| Expected | Red |
| Seen | Green |
| Effect | None today; a later mistake would not be noticed |
| Cause | Missing cases, and one test whose numbers cannot fail |
| Advice | Five small tests |
| Test | The same five faults |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Red. Proof: the same five faults |
| Needs first | None |

## C1-25. Changing a running programme is hidden

**Medium** · Usability weakness · sure: high · size S · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Both |
| Evidence | 25I-PRODUCT.md |
| Steps | Start a programme, then look for a way to change its days |
| Expected | A button on the programme's page |
| Seen | Two pages behind Build my own programme |
| Effect | Athletes start again, or give up |
| Cause | An older place kept |
| Advice | Change future workouts on My strength programme |
| Test | A walk of the steps |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | A button on the programme's page. Proof: a walk of the steps |
| Needs first | None |

## C1-31. On Android, closing the app loses a workout you are typing in or building

**Medium** · Confirmed defect · sure: high · size S · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Android |
| Evidence | Runs 52548468947 and 52554532895 on Android 15: y-log-before-1, y-log-after-1, y-build-before-2, y-build-after-1; GymNowViewModel.kt:34, HistoricalStrengthWorkoutForm.kt:25 |
| Steps | Log a past workout, save one exercise, or build your own workout and add one. Go to the home screen, swipe the app out of the recent apps, open it again |
| Expected | The draft is still there. The page said 'Back Squat saved to workout draft' |
| Seen | Both pages are empty, without a message. The draft survives when Android itself closes the app in the background |
| Effect | A whole session copied from a photograph can be lost before Finish. A workout that is being trained live is safe, and so is everything already finished |
| Cause | These drafts are kept only in a store that Android empties when the app is swiped away. iPhone and the climbing session use lasting storage |
| Advice | Keep both drafts in lasting storage, as on iPhone, and offer to go on with them |
| Test | Save an exercise, remove the app from the recent apps, open it, expect the draft |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The draft is still there. The page said 'Back Squat saved to workout draft'. Proof: save an exercise, remove the app from the recent apps, open it, expect the draft |
| Needs first | None |

## C1-06. Block patterns stop near 50 minutes

**Low** · Usability weakness · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Conditioning |
| Platforms | Both |
| Evidence | 25E-COACHING.md |
| Steps | Ask for 75 or 90 minutes with a block pattern |
| Expected | The length asked for, or the limit shown before choosing |
| Seen | About 50 minutes; the reason comes afterwards |
| Effect | The athlete chooses twice |
| Cause | A limit on blocks for each pattern |
| Advice | Show the limit on the choice |
| Test | Length matrix |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The length asked for, or the limit shown before choosing. Proof: length matrix |
| Needs first | None |

## C1-07. Coach-made conditioning repeats three sessions

**Low** · Usability weakness · sure: high · size M · priority low · planned for 0.41

| | |
| --- | --- |
| Part of the app | Conditioning |
| Platforms | Both |
| Evidence | 25E-COACHING.md |
| Steps | Generate six weeks |
| Expected | More variety or visible progress |
| Seen | Three sessions in turn |
| Effect | Boredom |
| Cause | A fixed rotation |
| Advice | More sessions, and progress in each kind |
| Test | Simulation: different sessions in six weeks |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | More variety or visible progress. Proof: simulation: different sessions in six weeks |
| Needs first | None |

## C1-08. Pages stretch across a tablet, and some screen files are very large

**Low** · Architectural debt · sure: medium · size M · priority low · planned for 0.42

| | |
| --- | --- |
| Part of the app | Screens |
| Platforms | Both |
| Evidence | Source, 25H-TECHNICAL.md. Not seen on a tablet |
| Steps | Open the app at tablet size |
| Expected | A readable column |
| Seen | Full-width text and buttons; page files of up to 1,790 lines |
| Effect | Harder to read; harder to change |
| Cause | No maximum width |
| Advice | A maximum width in the shared page; split the largest files when they are next changed |
| Test | Picture at tablet size |
| Decision | Accepted. Planned for 0.42 |
| Result | 0.42: a readable column of 840 dp on every page, now also the exercise library, the calendar and the live run. The test at tablet width runs with the release. Very large screen files are split when they are next changed |
| Accepted when | A readable column. Proof: picture at tablet size |
| Needs first | None |

## C1-09. Known notices in build tools

**Low** · Architectural debt · sure: medium · size S · priority low · planned for 0.42

| | |
| --- | --- |
| Part of the app | Build |
| Platforms | Build only |
| Evidence | 25H-TECHNICAL.md, data/vulnerabilities-build.csv |
| Steps | Compare the build's libraries with the public list |
| Expected | No known notices |
| Seen | Notices in tools that build the app. None ships in it |
| Effect | None for athletes |
| Cause | Older versions brought in by the Android build tools |
| Advice | Update the build tools with the next routine update |
| Test | The same comparison |
| Decision | Deferred past 0.42 by the owner, 30 Dec 2026 |
| Accepted when | No known notices. Proof: the same comparison |
| Needs first | None |
| Related | SEC-01 covered the shipped library and is resolved |

## C1-10. Outside build steps are named by a movable label

**Low** · Architectural debt · sure: high · size S · priority medium · planned for CI, before 0.40

| | |
| --- | --- |
| Part of the app | Release |
| Platforms | Build only |
| Evidence | 25H-TECHNICAL.md |
| Steps | Read the workflows |
| Expected | Each outside step fixed to one exact version |
| Seen | Labels such as @v2, one of them in the publishing job after signing |
| Effect | A changed step could touch a release |
| Cause | Common habit |
| Advice | Name exact commits, first in the publishing job |
| Test | A check that refuses labels |
| Decision | Accepted. Correct in the CI piece before 0.40 |
| Accepted when | Each outside step fixed to one exact version. Proof: a check that refuses labels |
| Needs first | Owner approval: a CI change |

## C1-11. Android does not say beside the button that a backup is readable

**Low** · Usability weakness · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Privacy |
| Platforms | Android |
| Evidence | 25H-TECHNICAL.md |
| Steps | Open Your data on both platforms |
| Expected | The same warning beside the button |
| Seen | On Android only under Privacy |
| Effect | Someone may share health data without realising |
| Cause | Different page text |
| Advice | The iPhone's sentence on Android |
| Test | A test of the page text |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The same warning beside the button. Proof: a test of the page text |
| Needs first | None |

## C1-12. A new boulder problem starts as Flash

**Low** · Usability weakness · sure: medium · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Bouldering |
| Platforms | Both |
| Evidence | Pictures climb-problem-1 and -2 |
| Steps | Add a problem during a session |
| Expected | No result chosen, or the last one used |
| Seen | Flash, the best result, is already chosen |
| Effect | An unsent problem can be saved as a success |
| Cause | A default value |
| Advice | Start without a result and ask |
| Test | A test of the empty form |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | No result chosen, or the last one used. Proof: a test of the empty form |
| Needs first | None |

## C1-14. The search misses everyday names

**Low** · Usability weakness · sure: high · size S · priority high · planned for 0.40

| | |
| --- | --- |
| Part of the app | Exercise library |
| Platforms | Both |
| Evidence | data/future-search.tsv |
| Steps | Search for squat and press, assisted pull up or band pull up |
| Expected | The thruster and the assisted choices |
| Seen | Nothing |
| Effect | The athlete believes the exercise is missing |
| Cause | Names missing from the search words |
| Advice | Add the names; say what is nearest when nothing fits |
| Test | The phrases as a test |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The thruster and the assisted choices. Proof: the phrases as a test |
| Needs first | None |

## C1-17. A pull-up bar counts as a low bar

**Low** · Confirmed defect · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Strength coaching |
| Platforms | Both |
| Evidence | data/future-lengths.tsv |
| Steps | Workout in a park with a pull-up bar |
| Expected | No inverted row without a low bar |
| Seen | 233 workouts contain one |
| Effect | An exercise that cannot be done |
| Cause | One kind of equipment for two heights |
| Advice | A low bar as its own choice |
| Test | The park matrix as a test |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | No inverted row without a low bar. Proof: the park matrix as a test |
| Needs first | None |

## C1-18. Asking for 70 minutes gives less than 65

**Low** · Confirmed defect · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Conditioning |
| Platforms | Both |
| Evidence | data/future-lengths.tsv |
| Steps | Conditioning for 65, then 70 minutes |
| Expected | Never shorter |
| Seen | 58, then 52 minutes |
| Effect | Surprise |
| Cause | The number of blocks changes at that point |
| Advice | Choose the plan nearest to the time asked |
| Test | Length never falls as time rises |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Never shorter. Proof: length never falls as time rises |
| Needs first | None |

## C1-19. No permanent test for a full phone

**Low** · Evidence gap · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Data |
| Platforms | Tests |
| Evidence | 25G-DATA.md |
| Expected | A test in every build |
| Seen | Only the campaign's own test |
| Effect | A later change could lose this safety unseen |
| Cause | Never written |
| Advice | Keep the campaign's test |
| Test | Itself |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | A test in every build. Proof: itself |
| Needs first | None |

## C1-20. No backup is possible above 32 MB

**Low** · Usability weakness · sure: high · size M · priority low · planned for 0.42

| | |
| --- | --- |
| Part of the app | Data |
| Platforms | Both |
| Evidence | 25G-DATA.md, data/backup-growth.tsv |
| Steps | Fill the app until its backup passes 32 MB |
| Expected | A backup, or a way to get the data out |
| Seen | A clear refusal. Data stays safe on the phone |
| Effect | Decades away for normal use; sooner with imported heart rates |
| Cause | A limit for memory |
| Advice | Write the backup piece by piece |
| Test | The growth test |
| Decision | Owner, 30 Dec 2026: fix in 0.42 |
| Result | **Partly fixed in 0.42 and 0.43** (the Android button, [measured](../../exercise-wiki-0.43/BACKUP.md)); the rest is [OUT-09](../OUTSTANDING.md). A backup can be 128 MB. In the storage code the growth test holds 3,600 detailed workouts (125 MB) in 192 MB of memory, and 900 in 64 MB. [Table](../../connected-workouts-0.42/backup-growth.tsv) |
| Accepted when | A backup, or a way to get the data out. Proof: the growth test |
| Needs first | None |

## C1-21. Pace unavailable is broken inside a word

**Low** · Confirmed defect · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Running |
| Platforms | Android seen |
| Evidence | Picture run-paused |
| Steps | Pause a run, open Route |
| Expected | Whole words |
| Seen | unavailabl / e at normal text size |
| Effect | Looks unfinished |
| Cause | A narrow number box also holds a sentence |
| Advice | A dash there, the words below |
| Test | Layout test with the longest value |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Whole words. Proof: layout test with the longest value |
| Needs first | None |

## C1-22. Wrong plurals and a repeated sentence

**Low** · Confirmed defect · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Words |
| Platforms | Both |
| Evidence | Pictures builder-exercise-1, recover-live-1 |
| Steps | Build a workout with one exercise |
| Expected | 1 exercise |
| Seen | 1 exercises, 1 recorded sets, 1 sets, Its 0 problems |
| Effect | Looks unfinished |
| Cause | Fixed text beside a number. A skipped day in the calendar also says Skipped by choice twice |
| Advice | One shared plural helper |
| Test | The three texts |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | 1 exercise. Proof: the three texts |
| Needs first | None |

## C1-23. Charts are empty on Monday

**Low** · Usability weakness · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Analytics |
| Platforms | Both |
| Evidence | Pictures progress-running-2, progress-strength-3 |
| Steps | Open Progress early in the week |
| Expected | Something useful |
| Seen | A large blank frame above 26 weeks of data |
| Effect | The page looks broken |
| Cause | It always starts with This week |
| Advice | Start with four weeks when the week is empty |
| Test | A test on a Monday |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Something useful. Proof: a test on a Monday |
| Needs first | None |

## C1-26. Log a past workout has to be pressed twice

**Low** · Usability weakness · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Android |
| Evidence | Picture log-1 |
| Steps | Progress, Log a past workout |
| Expected | The form |
| Seen | A page with the same button |
| Effect | One step more each time |
| Cause | On Android the list and the form share a page; the iPhone opens the form at once |
| Advice | Open the form |
| Test | A walk |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The form. Proof: a walk |
| Needs first | None |

## C1-27. The workout preview is long

**Low** · Usability weakness · sure: high · size M · priority low · planned for 0.41

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Both |
| Evidence | Pictures length-* |
| Steps | Preview seven exercises |
| Expected | The whole workout at a glance |
| Seen | Five screens |
| Effect | Hard to judge the workout |
| Cause | A full card for each exercise |
| Advice | One line each, details on touch |
| Test | Picture |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | The whole workout at a glance. Proof: picture |
| Needs first | None |

## C1-28. Building your own programme shows many text links

**Low** · Usability weakness · sure: high · size M · priority low · planned for 0.41

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Both |
| Evidence | Picture own-workout-1 |
| Steps | Build a programme with several blocks |
| Expected | One menu for each block |
| Seen | Up to nine links for each block and workout |
| Effect | Hard to scan |
| Cause | Every action is always shown |
| Advice | A menu |
| Test | Picture |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | One menu for each block. Proof: picture |
| Needs first | None |

## C1-29. Some sentences are not plain

**Low** · Usability weakness · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Words |
| Platforms | Both |
| Evidence | 25I-PRODUCT.md |
| Steps | Move a run; open Recovery; close the past workout form |
| Expected | Plain words |
| Seen | No neighbouring conflict was found in the available evidence; Measurement changes: review a fresh target |
| Effect | The meaning is lost |
| Cause | Older pages |
| Advice | The wording in 25I |
| Test | The plain-words test refuses the old sentences |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Plain words. Proof: the plain-words test refuses the old sentences |
| Needs first | None |
| Related | UX-10 dealt with other sentences |

## C1-30. Overhead Dumbbell Lunge shows two dumbbells

**Low** · Confirmed defect · sure: high · size S · priority low · planned for 0.42

| | |
| --- | --- |
| Part of the app | Artwork |
| Platforms | Both |
| Evidence | data/illustration-review.csv |
| Steps | Open the exercise |
| Expected | One dumbbell, as the guide says |
| Seen | Two |
| Effect | An athlete may use the wrong load |
| Cause | The picture |
| Advice | Correct the picture |
| Test | A second look at the picture |
| Decision | Owner: 0.43, with the picture from PR #136 |
| Result | **Fixed in 0.43.** One dumbbell, same arm in both positions. [Second look](../../exercise-wiki-0.43/ARTWORK.md) |
| Accepted when | One dumbbell, as the guide says. Proof: a second look at the picture |
| Needs first | Artwork |

## C1-32. A round that is refused does not say why where you can see it

**Low** · Usability weakness · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Conditioning |
| Platforms | Both |
| Evidence | Pictures six-round-2, six-round-saved-1; SharedGymBlockLive.kt, RoundDialog |
| Steps | Start one of the timed boards, record a round, scroll down, leave a weight empty, press Save round |
| Expected | The empty box is marked, or the message is beside the button |
| Seen | Nothing seems to happen. The message is at the top of the question, which has been scrolled away |
| Effect | The athlete presses again while the clock runs |
| Cause | The error is the first line of a scrolling list |
| Advice | Mark the box and scroll to it |
| Test | Refuse a round with three exercises at the largest text |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The empty box is marked, or the message is beside the button. Proof: refuse a round with three exercises at the largest text |
| Needs first | None |

## C1-33. A workout made of blocks is hard to read back

**Low** · Usability weakness · sure: high · size M · priority medium · planned for 0.41

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | Android seen |
| Evidence | Pictures six-detail-1 to -7; StrengthScreens.kt:132 |
| Steps | Calendar, list, open a workout with blocks and eleven exercises |
| Expected | Block by block, as it was done |
| Seen | Every set first, one exercise after another; the blocks come after more than seven screens |
| Effect | The session cannot be recognised |
| Cause | The page was made before blocks existed |
| Advice | Show the blocks first, with their exercises inside |
| Test | Picture of one of the six boards |
| Decision | Accepted. Solve together in the advanced coaching release, 0.41 |
| Accepted when | Block by block, as it was done. Proof: picture of one of the six boards |
| Needs first | None |

## C1-35. On a full phone the Android app closes instead of saying why

**Low** · Usability weakness · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Reliability |
| Platforms | Android seen |
| Evidence | Run 52548609432, four walks; SQLITE_IOERR_SHMSIZE while opening the database |
| Steps | Fill the phone's storage completely, close the app, open it |
| Expected | A message: the phone is full, make room, your training is safe |
| Seen | The app closes at once. After making room it opens and everything is there |
| Effect | The athlete may think the training is lost, and remove the app |
| Cause | The error while opening the database is not caught |
| Advice | Catch it and show one plain page |
| Test | Open with a refused first write |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | A message: the phone is full, make room, your training is safe. Proof: open with a refused first write |
| Needs first | None |

## C1-36. Home says nothing is planned above days marked as planned

**Low** · Usability weakness · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Home |
| Platforms | Both |
| Evidence | Pictures s-home-2 (iPhone), h-zone-before-2 (Android); WeekAtAGlance.kt:204 |
| Steps | Choose gym days, make no gym programme, open Home |
| Expected | One answer: these are gym days without a programme |
| Seen | 'Nothing else planned', and below it three days with the ring that the key calls 'Planned' |
| Effect | Two answers to one question. A screen reader does say it well: 'Strength day, no programme yet' |
| Cause | The sentence leaves such days out, the week does not |
| Advice | Give these days their own mark, or say '3 gym days, no programme yet' |
| Test | One test of the sentence and the key |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | One answer: these are gym days without a programme. Proof: one test of the sentence and the key |
| Needs first | None |

## C1-37. The day number under Coming up is cut in half with the largest text

**Low** · Confirmed defect · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Accessibility |
| Platforms | iPhone seen |
| Evidence | Picture s-huge-home-6 (iPhone, run 52551191018); RddDesignSystem.kt:567 |
| Steps | Choose the largest text, open Home with runs planned, scroll to Coming up |
| Expected | Weekday and day number in full |
| Seen | The lower half of 31 and 2 is missing. The same date is written in full beside it |
| Effect | Looks broken for people who need large text; nothing is unknown to them |
| Cause | The coloured square keeps a fixed size of 48 while its text grows. Android uses the same code, but its pictures stop above this part |
| Advice | Let the square grow with its text |
| Test | A picture test of the row at the largest text |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Weekday and day number in full. Proof: a picture test of the row at the largest text |
| Needs first | None |

## C1-38. A treadmill form that is half filled in is lost on the way back

**Low** · Usability weakness · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Running |
| Platforms | Both |
| Evidence | Run 52595133725, picture tread-again; run 52596421973; iPhone run 52592977711 |
| Steps | Run now, Treadmill run, type a distance, go back, open the form again |
| Expected | The distance is still there, or a question before it is dropped |
| Seen | Both boxes are empty and nothing was asked |
| Effect | Two numbers to type again; only notes would hurt |
| Cause | The form lives only as long as its page |
| Advice | Keep the values until the run is saved or discarded |
| Test | Type, go back, open again, expect the value |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | The distance is still there, or a question before it is dropped. Proof: type, go back, open again, expect the value |
| Needs first | None |
| Related | C1-31 |

## C1-39. Times are typed on the letter keyboard

**Low** · Usability weakness · sure: high · size S · priority low · planned for 0.40

| | |
| --- | --- |
| Part of the app | Running |
| Platforms | Both |
| Evidence | iPhone run 52592977711, picture tread-filled; SharedPlannedWorkoutScreen.kt:464, SharedGymBlockBuilder.kt:616 |
| Steps | Log a treadmill run, touch Duration |
| Expected | A keyboard with digits and a colon |
| Seen | Letters appear first; digits need one more touch, and letters can be typed into a time |
| Effect | One extra touch at every time in the app |
| Cause | A number keyboard has no colon, so the text keyboard is used |
| Advice | Offer separate boxes for hours, minutes and seconds, or add the colon by itself |
| Test | Touch the field, expect digits |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | A keyboard with digits and a colon. Proof: touch the field, expect digits |
| Needs first | None |

## C1-40. On iPhone a generated workout shows numbers instead of exercise pictures

**Low** · Usability weakness · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | Strength |
| Platforms | iPhone |
| Evidence | Picture length-45-1 on both platforms; AppleGymScreen.kt:56, SharedGymNowScreen.kt:1161 |
| Steps | Strength, Gym now, generate a 45-minute workout |
| Expected | A small picture beside each exercise, as on Android and as in the iPhone's own live workout |
| Seen | 1, 2, 3 in grey boxes |
| Effect | Exercises are harder to recognise before starting |
| Cause | The iPhone never hands its pictures to this page; the shared page then falls back to a number |
| Advice | Pass the same pictures as in the live workout |
| Test | A picture of the page on both platforms |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | A small picture beside each exercise, as on Android and as in the iPhone's own live workout. Proof: a picture of the page on both platforms |
| Needs first | None |

## C1-41. The first page does not say how to bring back a backup

**Low** · Usability weakness · sure: high · size S · priority medium · planned for 0.40

| | |
| --- | --- |
| Part of the app | First use |
| Platforms | Both |
| Evidence | Pictures start-choice-1 and -2 on both platforms, b-erased (iPhone run 52605745481); SharedStartingPath.kt |
| Steps | Install on a new phone, or erase everything, and open the app |
| Expected | Restore a backup, as one of the choices |
| Seen | Five ways to start, no word about a backup and no Settings button on the page. After choosing any start, Settings, Data and storage offers it |
| Effect | Someone with a new phone has to choose a start they do not need, and may think the history is gone |
| Cause | Restoring exists only inside Settings |
| Advice | One line under the choices: I have a backup. It opens the existing restore |
| Test | A walk: erase, restore from the first page |
| Decision | Accepted. Correct in 0.40 |
| Accepted when | Restore a backup, as one of the choices. Proof: a walk: erase, restore from the first page |
| Needs first | None |

## The 65 findings of the earlier audit

| State | Count | Which |
| --- | ---: | --- |
| Resolved | 60 | [The register](../../post-0.35-comprehensive-product-audit/FINDINGS.md) names the release of each |
| Waiting for a phone | 2 | REL-01 health connections; REL-02 recording, timers, notifications, widgets, battery |
| Planned for later | 2 | INT-01 GPS inside mixed workouts; FUNC-03 |
| Partly resolved | 1 | REL-03 unstable tests: see [25H](25H-TECHNICAL.md) |

New findings that touch an old one say so under "Related". None of them reopens it: C1-02 and C1-03 question limits that 0.37 had already written down.
