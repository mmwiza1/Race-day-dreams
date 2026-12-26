# Backlog

Every finding, most important first: severity, then proposed release, then size. S is small, M medium, L large. Sizes are relative, not dates.

| # | Finding | Kind | Severity | Size | Release | Change |
|---|---|---|---|---|---|---|
| 1 | **REL-01** Health connections have not been proven on phones | Phone check | High | S | Owner, any time | Do checks 2 to 6 of the device checklist and keep a diagnostics file. |
| 2 | **REL-02** Recording, timers, notifications, widgets and battery have not been proven on phones | Phone check | High | M | Owner, any time | Do checks 7, 8 and 12 to 16 of the device checklist. |
| 3 | **NAV-01** Opening a planned gym workout from Calendar gives an empty past-workout form | Navigation | High | S | 0.35.1 | Use one shared route for planned strength on both platforms, look in both programmes, and add a test for each. Fall back to the form only for a past day with no plan. |
| 4 | **FUNC-02** On Android, "Create programme" on the Strength tab opens the old six-week generator | Function | High | M | 0.35.1 | Send every "create" button to the current generator. Keep old programmes readable, then retire the old generator. |
| 5 | **COACH-05** Programmes largely ignore longer session lengths | Coaching | High | M | 0.36 | Fill towards the asked time within safe weekly sets for the level (more exercises, warm-up, longer rest, optional conditioning), and say plainly when the app chooses to stay shorter. |
| 6 | **ARCH-02** Two programme generators and two programme types are both live | Architecture | High | L | 0.36 | Convert old programmes into the current type once, keep the originals for history, and delete the old generator and its screens. |
| 7 | **NAV-04** "Open session" on the Strength tab opens the whole programme, not the session | Navigation | Medium | S | 0.35.1 | Link straight to the session. |
| 8 | **NAV-05** Opening a recorded gym workout from Plan gives an empty form for that day | Navigation | Medium | S | 0.35.1 | Pass the workout's identity; open its detail page. |
| 9 | **UX-01** With a goal and a history but no plan, Home does not offer to create one | User experience | Medium | S | 0.35.1 | Show "Create your running plan" when a goal exists without a plan. |
| 10 | **FUNC-01** HYROX cannot be chosen as the first goal | Function | Medium | M | 0.35.1 | Offer HYROX in the first step and lead to the race form. |
| 11 | **COACH-06** Few pulling choices for beginners without equipment, and 22 exercises without a substitute | Coaching | Medium | S | 0.36 | Add a towel or table row, a band row and a prone pull, and fill the 22 gaps. |
| 12 | **UX-03** The same action has many names | User experience | Medium | S | 0.36 | Agree a short word list and apply it everywhere; keep the shortcuts. |
| 13 | **UX-05** A goal lift that cannot be programmed is mentioned only behind "Why this programme?" | User experience | Medium | S | 0.36 | Suggest equipment from recent workouts, and show a missing goal lift at the top of the preview with one button to fix it. Rename "capabilities". |
| 14 | **COACH-01** A hybrid athlete can be scheduled every day for months without being told there is no rest day | Coaching | Medium | S | 0.37 | Count complete rest days across all sports; when none is left in 14 days, say so and offer to drop or merge a session. Keep it advice. |
| 15 | **COACH-02** Running jumps to its highest week of the season less than two weeks before the last race | Coaching | Medium | M | 0.37 | Limit a post-race block to the earlier peak and to a bounded weekly rise from the bridge weeks; add a season test on week-to-week load. |
| 16 | **COACH-03** Long preparations stop building about half-way | Coaching | Medium | M | 0.37 | Re-base the cap at each phase, or tell the athlete when a rebuild would let the plan grow; keep the weekly rise limits. |
| 17 | **UI-01** Some exercise pictures show shoes with marks that closely resemble a real brand's logo | User experience | Medium | S | 0.38 | Paint out the marks in the named files and check shoes in the artwork checklist. Take legal advice before a public launch if unsure. |
| 18 | **ACC-02** Form errors are not marked on the field | Accessibility | Medium | M | 0.38 | One shared field with label, unit, supporting text and error state; move forms to it in stages. |
| 19 | **ARCH-01** Android sets goals with an old Java view while iPhone uses the shared form | Architecture | Medium | L | 0.38 | Use the shared form on Android and delete the Java view. |
| 20 | **ARCH-04** The Gym Now coordinator does too much | Architecture | Medium | M | 0.39 | Split into suggestion, live workout and templates, with no change in behaviour. |
| 21 | **REL-03** Three tests or runs fail now and then for unknown reasons | Reliability | Medium | M | 0.39 | Capture logs and a screen recording at the next failure; do not mute the tests. |
| 22 | **ARCH-03** Some storage rules exist twice, in Java and in shared code | Architecture | Medium | L | 0.39 | Move one repository at a time, behind the existing upgrade fixture. |
| 23 | **INT-01** Runs inside mixed workouts have no GPS | Longer term | Medium | L | Later | Possible later: let a run part borrow the recorder's distance only, leaving the workout in charge. Needs battery and locked-screen proof on a phone first. |
| 24 | **UX-06** Home counts down to a B race before the main race | User experience | Low | S | 0.35.1 | Count down to the main race and name the next one. |
| 25 | **UX-07** Wording on easy and first runs does not match the run | User experience | Low | S | 0.35.1 | Show the warning only on hard days; describe strides by count; call a short first run by its purpose. |
| 26 | **UI-05** Page headers and main buttons differ on strength pages | User experience | Low | S | 0.36 | One page header and one primary button per sport. |
| 27 | **UX-04** Gym Now offers four ways to begin a workout before anything useful is shown | User experience | Low | S | 0.36 | Join the two generated choices, and hide the planned choice when no programme exists. |
| 28 | **COACH-04** HYROX preparation reaches only 1.2 km of running inside a workout | Coaching | Low | S | 0.37 | Say in the overview which kind of practice the calendar left out, and offer one longer run-and-station workout. |
| 29 | **DATA-01** The planned-distance percentage counts runs from before the plan existed | Data | Low | S | 0.37 | Count recorded distance from the plan's start date, or hide the percentage in a part week. |
| 30 | **NAV-03** Calendar opens on past training, not the coming days | Navigation | Low | S | 0.37 | Open on Week, or start the list at today. Correct the title. |
| 31 | **UX-02** The weekly review says "0 of 0 planned runs" and "Still learning" after a normal training week | User experience | Low | S | 0.37 | When no run was planned, say "No plan that week" and describe the recorded training. |
| 32 | **ACC-01** Goal set-up rows on Android are slightly under the 48 dp touch size | Accessibility | Low | S | 0.38 | Goes away with ARCH-01. |
| 33 | **ACC-03** Restoring a backup shows a bar without words | Accessibility | Low | S | 0.38 | Add text and an announcement. |
| 34 | **ACC-04** Two labels are cut off at the largest text size | Accessibility | Low | S | 0.38 | Let the row scroll or stack at large text. |
| 35 | **NAV-02** Every page is titled "Race Day Dreams" | Navigation | Low | S | 0.38 | Show the page name in the bar on sub-pages. |
| 36 | **UI-02** Lying Windshield Wipers shows stray selection brackets round the feet | User experience | Low | S | 0.38 | Repaint the picture. |
| 37 | **UI-03** Three pictures leave out part of the movement | User experience | Low | S | 0.38 | Correct when artwork is next edited. |
| 38 | **UI-04** Dates are entered in three different ways | User experience | Low | S | 0.38 | Use one shared date field with a picker. |
| 39 | **ARCH-05** Unused entry points remain | Architecture | Low | S | 0.39 | Remove after one release with a check. |
| 40 | **SEC-01** The serialization library has a low-rated known weakness | Security | Low | M | 0.39 | Upgrade Kotlin and the library together in a maintenance release. |
| 41 | **FUNC-03** No watch app, workout videos or store listing | Function | Informational | L | Later | Decide after the fixes below; none is needed for the owner's own training. |
