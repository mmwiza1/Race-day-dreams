# Backlog

> Written for 0.35.0. Since then, every finding planned for 0.35.1 is resolved; what became of each is in [FINDINGS.md](FINDINGS.md).

Every finding, most important first: severity, then proposed release, then size. S is small, M medium, L large. Sizes are relative, not dates.

| # | Finding | Kind | Severity | Size | Release | Change |
|---|---|---|---|---|---|---|
| 1 | **REL-01** Health connections have not been proven on phones | Phone check | High | S | Phone check by the owner | Do checks 2 to 6 of the device checklist and keep a diagnostics file. |
| 2 | **REL-02** Recording, timers, notifications, widgets and battery have not been proven on phones | Phone check | High | M | Phone check by the owner | Do checks 7, 8 and 12 to 16 of the device checklist. |
| 3 | **FUNC-04** On iPhone, a HYROX practice workout can never be started from Practice | Function | High | S | 0.35.1 | Refresh when the builder opens on both platforms; add a test that starts from Practice with a new coordinator. |
| 4 | **FUNC-05** On iPhone, the widget settings are drawn on top of each other and cannot be used | Function | High | S | 0.35.1 | Wrap both pages in the shared scrolling page; add a layout test that presses each row. |
| 5 | **NAV-01** Opening a planned gym workout from Calendar gives an empty past-workout form | Navigation | High | S | 0.35.1 | Use one shared route for planned strength on both platforms, look in both programmes, and add a test for each. Fall back to the form only for a past day with no plan. |
| 6 | **FUNC-02** On Android, "Create programme" on the Strength tab opens the old six-week generator | Function | High | M | 0.35.1 | Send every "create" button to the current generator. Keep old programmes readable, then retire the old generator. |
| 7 | **UX-08** On iPhone, choosing "Train for a race" leads to an empty Plan page and a form set to general fitness | User experience | High | M | 0.35.1 | Use the shared goal steps on iPhone and carry the first choice into them. |
| 8 | **COACH-05** Programmes largely ignore longer session lengths | Coaching | High | M | 0.36 | Fill towards the asked time within safe weekly sets for the level (more exercises, warm-up, longer rest, optional conditioning), and say plainly when the app chooses to stay shorter. |
| 9 | **ARCH-02** Two programme generators and two programme types are both live | Architecture | High | L | 0.36 | Convert old programmes into the current type once, keep the originals for history, and delete the old generator and its screens. |
| 10 | **ACC-05** On Android, the boxes for weight and repetitions have no name for a screen reader while empty | Accessibility | Medium | S | 0.35.1 | Give the box a description on Android too, and check it with TalkBack. |
| 11 | **ACC-06** On iPhone, many rows are read as plain text beside a button without a name | Accessibility | Medium | S | 0.35.1 | Join the texts on the button itself; test the tree on iPhone. |
| 12 | **DOC-01** On iPhone, "Privacy, safety and licences" has no safety advice | Wording | Medium | S | 0.35.1 | Move the text to shared code and show it on both. |
| 13 | **FUNC-07** On iPhone, a planned run cannot be moved, skipped or logged by hand | Function | Medium | S | 0.35.1 | Use the shared page on iPhone. |
| 14 | **NAV-04** "Open session" on the Strength tab opens the whole programme, not the session | Navigation | Medium | S | 0.35.1 | Link straight to the session. |
| 15 | **NAV-05** Opening a recorded gym workout from Plan gives an empty form on Android and a blank page on iPhone | Navigation | Medium | S | 0.35.1 | Pass the workout's identity; open its detail page. |
| 16 | **NAV-06** The Plan tab ignores an active strength programme when there is no running plan | Navigation | Medium | S | 0.35.1 | Draw the week when either kind of programme is active. |
| 17 | **NAV-07** Finished workouts open from some lists and not from others | Navigation | Medium | S | 0.35.1 | One row component that always opens the workout, in date order, under "Recorded workouts". |
| 18 | **PRIV-01** On iPhone, the app has no way to delete all its data | Privacy | Medium | S | 0.35.1 | Add the same confirmed deletion on iPhone. |
| 19 | **UI-07** Fixed links and doubled controls crowd the iPhone gym pages | User experience | Medium | S | 0.35.1 | Remove the link row from working pages; keep one back control; show muscle and equipment in the picker. |
| 20 | **UX-01** With a goal and a history but no plan, Home does not offer to create one | User experience | Medium | S | 0.35.1 | Show "Create your running plan" when a goal exists without a plan. |
| 21 | **FUNC-01** HYROX cannot be chosen as the first goal | Function | Medium | M | 0.35.1 | Offer HYROX in the first step and lead to the race form. |
| 22 | **COACH-06** Few pulling choices for beginners without equipment, and 22 exercises without a substitute | Coaching | Medium | S | 0.36 | Add a towel or table row, a band row and a prone pull, and fill the 22 gaps. |
| 23 | **UX-03** The same action has many names | User experience | Medium | S | 0.36 | Agree a short word list and apply it everywhere; keep the shortcuts. |
| 24 | **UX-05** A goal lift that cannot be programmed is mentioned only behind "Why this programme?" | User experience | Medium | S | 0.36 | Suggest equipment from recent workouts, and show a missing goal lift at the top of the preview with one button to fix it. Rename "capabilities". |
| 25 | **UX-11** Programme forms ignore what the app already knows | User experience | Medium | S | 0.36 | Suggest level and equipment from recent workouts, and show that they were suggested. |
| 26 | **COACH-01** A hybrid athlete can be scheduled every day for months without being told there is no rest day | Coaching | Medium | S | 0.37 | Count complete rest days across all sports; when none is left in 14 days, say so and offer to drop or merge a session. Keep it advice. |
| 27 | **UX-02** Home and the weekly review say "Still learning your training" however much is recorded, unless there is a running plan | User experience | Medium | S | 0.37 | When no run was planned, say "No plan that week" and describe the recorded training. |
| 28 | **COACH-02** Running jumps to its highest week of the season less than two weeks before the last race | Coaching | Medium | M | 0.37 | Limit a post-race block to the earlier peak and to a bounded weekly rise from the bridge weeks; add a season test on week-to-week load. |
| 29 | **COACH-03** Long preparations stop building about half-way | Coaching | Medium | M | 0.37 | Re-base the cap at each phase, or tell the athlete when a rebuild would let the plan grow; keep the weekly rise limits. |
| 30 | **UI-01** Some exercise pictures show shoes with marks that closely resemble a real brand's logo | User experience | Medium | S | 0.38 | Paint out the marks in the named files and check shoes in the artwork checklist. Take legal advice before a public launch if unsure. |
| 31 | **ACC-02** Form errors are not marked on the field | Accessibility | Medium | M | 0.38 | One shared field with label, unit, supporting text and error state; move forms to it in stages. |
| 32 | **ARCH-01** Android sets goals with an old Java view while iPhone uses the shared form | Architecture | Medium | L | 0.38 | Use the shared form on Android and delete the Java view. |
| 33 | **ARCH-04** The Gym Now coordinator does too much | Architecture | Medium | M | 0.39 | Split into suggestion, live workout and templates, with no change in behaviour. |
| 34 | **REL-03** Three tests or runs fail now and then for unknown reasons | Reliability | Medium | M | 0.39 | Capture logs and a screen recording at the next failure; do not mute the tests. |
| 35 | **ARCH-03** Some storage rules exist twice, in Java and in shared code | Architecture | Medium | L | 0.39 | Move one repository at a time, behind the existing upgrade fixture. |
| 36 | **INT-01** Runs inside mixed workouts have no GPS | Longer term | Medium | L | Later | Possible later: let a run part borrow the recorder's distance only, leaving the workout in charge. Needs battery and locked-screen proof on a phone first. |
| 37 | **DATA-02** Goal pages say effort was not recorded when repetitions in reserve were logged | Data | Low | S | 0.35.1 | Use the same effort value as Progress. |
| 38 | **FUNC-06** On iPhone, the programme page does not show the programme's sessions; they are only under Gym now | Function | Low | S | 0.35.1 | Open the shared overview on iPhone. |
| 39 | **NAV-08** The Strength tab does not mention an unfinished workout | Navigation | Low | S | 0.35.1 | Show the same card on Strength. |
| 40 | **PRIV-02** The Android delete message leaves out much of what is deleted, and nothing says it worked | Privacy | Low | S | 0.35.1 | Name every kind of data; colour Delete as a warning; return to the first page. |
| 41 | **UI-06** Saving an empty historical personal best shows a programming message | User experience | Low | S | 0.35.1 | Use the shared form Android already has the parts for. |
| 42 | **UI-09** The iPhone Plan page repeats "Optional movement support" 14 times | User experience | Low | S | 0.35.1 | Use the Android card. |
| 43 | **UI-10** iPhone shows dates, pace and distance in several styles | User experience | Low | S | 0.35.1 | One formatter for each kind of value. |
| 44 | **UX-06** Home counts down to a B race before the main race | User experience | Low | S | 0.35.1 | Count down to the main race and name the next one. |
| 45 | **UX-07** Wording on easy and first runs does not match the run | User experience | Low | S | 0.35.1 | Show the warning only on hard days; describe strides by count; call a short first run by its purpose. |
| 46 | **UI-05** Page headers and main buttons differ on strength pages | User experience | Low | S | 0.36 | One page header and one primary button per sport. |
| 47 | **UX-04** Gym Now offers four ways to begin a workout before anything useful is shown | User experience | Low | S | 0.36 | Join the two generated choices, and hide the planned choice when no programme exists. |
| 48 | **COACH-04** HYROX preparation reaches only 1.2 km of running inside a workout | Coaching | Low | S | 0.37 | Say in the overview which kind of practice the calendar left out, and offer one longer run-and-station workout. |
| 49 | **DATA-01** The planned-distance percentage counts runs from before the plan existed | Data | Low | S | 0.37 | Count recorded distance from the plan's start date, or hide the percentage in a part week. |
| 50 | **NAV-03** Calendar opens on past training, not the coming days | Navigation | Low | S | 0.37 | Open on Week, or start the list at today. Correct the title. |
| 51 | **ACC-01** Goal set-up rows on Android are slightly under the 48 dp touch size | Accessibility | Low | S | 0.38 | Goes away with ARCH-01. |
| 52 | **ACC-03** Restoring a backup shows a bar without words | Accessibility | Low | S | 0.38 | Add text and an announcement. |
| 53 | **ACC-04** Two labels are cut off at the largest text size | Accessibility | Low | S | 0.38 | Let the row scroll or stack at large text. |
| 54 | **DATA-03** On Android, any positive body weight is accepted, and a measurement is deleted without a question | Data | Low | S | 0.38 | Ask when a weight is far from the last one or outside 30 to 300 kg; ask before deleting. |
| 55 | **NAV-02** Every page is titled "Race Day Dreams" | Navigation | Low | S | 0.38 | Show the page name in the bar on sub-pages. |
| 56 | **UI-02** Lying Windshield Wipers shows stray selection brackets round the feet | User experience | Low | S | 0.38 | Repaint the picture. |
| 57 | **UI-03** Three pictures leave out part of the movement | User experience | Low | S | 0.38 | Correct when artwork is next edited. |
| 58 | **UI-04** Dates are entered in three different ways | User experience | Low | S | 0.38 | Use one shared date field with a picker. |
| 59 | **UI-08** Choice chips touch each other when they wrap, and some words break in the middle | User experience | Low | S | 0.38 | One chip group and one value box with the spacing built in. |
| 60 | **UX-09** Messages and buttons appear when there is nothing to act on | User experience | Low | S | 0.38 | Show each only when its condition holds. |
| 61 | **UX-10** Internal words reach the athlete | User experience | Low | S | 0.38 | Replace them using one word list. |
| 62 | **UX-12** A past run can be linked to a planned session on an unrelated day | User experience | Low | S | 0.38 | Offer sessions within a day or two of the run first. |
| 63 | **ARCH-05** Unused entry points remain | Architecture | Low | S | 0.39 | Remove after one release with a check. |
| 64 | **SEC-01** The serialization library has a low-rated known weakness | Security | Low | M | 0.39 | Upgrade Kotlin and the library together in a maintenance release. |
| 65 | **FUNC-03** No watch app, workout videos or store listing | Function | Informational | L | Later | Decide after the fixes below; none is needed for the owner's own training. |
