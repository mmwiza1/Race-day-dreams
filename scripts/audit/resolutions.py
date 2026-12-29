"""Read by findings.py: what became of each finding. The original finding is never edited.

One line a change, oldest first: finding, date, release, state, what was done and what still limits it. A finding without a line is
Outstanding, or Awaiting physical-device check, and keeps the release that BACKLOG.md gives it.
"""
STATES = ["Resolved", "Partially resolved", "Outstanding", "Deferred", "Awaiting physical-device check"]
HISTORY = {}
def r(id, date, release, state, done, limits=""):
    assert state in STATES, (id, state)
    HISTORY.setdefault(id, []).append(dict(date=date, release=release, state=state, done=done, limits=limits))

D, R = "27 December 2026", "0.35.1"
r("FUNC-04", D, R, "Resolved", "The practice opens on the first press on both platforms: saved workouts are read first, and a refusal says why.")
r("FUNC-05", D, R, "Resolved", "Both iPhone widget pages are ordinary scrolling pages. The preview's square white corners were removed too.", "Widgets on a real home screen: REL-02.")
r("UX-08", D, R, "Resolved", "iPhone uses the shared four steps and carries the first choice into them. Answers wait after leaving or restarting.")
r("FUNC-01", D, R, "Resolved", "HYROX can be the first goal; the race form follows, then the programme.")
r("NAV-01", D, R, "Resolved", "One rule finds a strength session, planned, recorded or missing, on both platforms. The Calendar's day panel now closes when it opens a session; on iPhone it used to stay on top.")
r("NAV-04", D, R, "Resolved", "\"Open session\" opens that session.")
r("NAV-05", D, R, "Resolved", "A recorded gym workout opens its own page from Plan, Calendar and Home.")
r("NAV-06", D, R, "Resolved", "Plan shows the strength week. Without a programme, a strength-first athlete is offered one before running.")
r("FUNC-02", D, R, "Resolved", "Every create button opens the current generator. Older blocks stay readable and movable.", "The older generator's code is removed in 0.36 (ARCH-02).")
r("DOC-01", D, R, "Resolved", "Both platforms show the same safety advice.")
r("ACC-05", D, R, "Resolved", "Weight and repetitions keep their names while empty.", "Not yet heard with TalkBack on a phone.")
r("ACC-06", D, R, "Resolved", "Rows are one named control on iPhone.", "Not yet heard with VoiceOver on a phone.")
r("DATA-02", D, R, "Resolved", "Goal pages read effort as Progress does, including reps in reserve.")
r("UI-06", D, R, "Resolved", "The Android form uses the shared form and its messages.")
r("UX-01", D, R, "Resolved", "Home offers to create the plan, or to add the HYROX race.")
r("UX-06", D, R, "Resolved", "Home leads with the main race and names a nearer one below it.")
r("UX-07", D, R, "Resolved", "One name for each kind of run; no hard-effort warning on easy runs; strides are counted.")
r("FUNC-07", D, R, "Resolved", "iPhone has the same planned-run page: move, skip, link, log by hand. Both platforms now say on the page what a move or skip did.", "A move to a different date was checked by automated tests, not on a screen.")
r("FUNC-06", D, R, "Resolved", "The iPhone programme page shows the programme's weeks and sessions.", "Moving a gym day was checked by automated tests, not on a screen: the test data led to no suggestion.")
r("PRIV-01", D, R, "Resolved", "iPhone has the same confirmed deletion, finished at the next start if it is interrupted.")
r("PRIV-02", D, R, "Resolved", "The message names what goes and what stays, offers a backup and says when it is done.")
r("NAV-07", D, R, "Resolved", "One Recorded workouts list by date; every row opens.", "Filters by kind and date remain Android only (PARITY.md).")
r("NAV-08", D, R, "Resolved", "The Strength tab shows the same unfinished-workout card as Home.")
r("UI-07", D, R, "Resolved", "One Back, no fixed links, tabs wrap, and each exercise shows its muscle and equipment once.", "Pages inside Gym now and the custom exercise form still have a written Back beside the arrow (0.38 forms work).")
r("UI-09", D, R, "Resolved", "One movement-support card in Plan, as on Android.")
r("UI-10", D, R, "Resolved", "One style each for dates, times, pace and distance on iPhone. The rulebook note on the HYROX race day page is in words on both platforms.")

R = "0.36.0"
r("ARCH-02", D, R, "Resolved", "One programme type, one generator, one session length rule and one time estimate. A block made by the older generator becomes the current programme once, with nothing changed; the original stays readable. A test fails if released code can create one again.", "Code that reads older blocks stays for history and backups. Gym Now still chooses exercises for a single workout itself.")
r("COACH-05", D, R, "Resolved", "The time asked for is a limit and a target. In 180 simulated programmes no session ran over (1,795 before) and none was clearly short without a reason (3,371 before). 75 and 90 minutes can be chosen.", "Beginners, runners and bodyweight-only athletes who ask for 75 or 90 minutes get about 60, and are told why.")
r("UX-05", D, R, "Resolved", "A goal lift the plan cannot train is shown beside the start button and again before starting, with its reason and a button to review equipment. It is never folded away. Equipment is suggested from recorded workouts.", "Equipment is suggested only when a recorded exercise leaves no doubt.")
r("COACH-06", D, R, "Resolved", "Beginners get a pull with every kind of equipment that allows one, and a plain statement when none does. Full pull-ups are no longer a beginner fallback. Exercises without an alternative: 22 before, 1 now.", "Body weight alone offers no real pull. Cable internal rotation has no honest alternative.")
r("UX-03", D, R, "Resolved", "One name for each action on both platforms.")
r("UX-04", D, R, "Resolved", "Gym Now leads with today's planned workout or a generated one, and offers a planned workout only when there is a programme.")
r("UX-11", D, R, "Resolved", "Forms start from the current programme, or from at least three recorded workouts, and say so. Saved preferences are never changed.", "Experienced is never suggested.")
r("UI-05", D, R, "Resolved", "Strength programme and Gym Now pages share one header, button order and Back.", "Application-wide forms are 0.38 work.")

R = "0.37.0"
r("COACH-01", D, R, "Resolved", "Training on 14 days in a row with demanding days ahead raises one note that offers a rest day; the athlete can take, undo or decline it. Notes and explanations now say that easy running is not rest.", "Seven chosen training days are still filled: the example season has 9 full rest days in 26 weeks unless the athlete takes the offer.")
r("COACH-02", D, R, "Resolved", "Demanding leg sessions no longer sit before a hard run unless strength comes first (19 to 0 in the example season), stretches of three hard leg days fell from 37 days to 0, and running after a race never passes the earlier busiest week for four weeks.", "Strength first keeps 19 such pairs by choice; the app points them out.")
r("COACH-03", D, R, "Resolved", "A 24-week marathon plan grows past the 16-week one, 45.2 to 55.1 km at its busiest, inside the same weekly and long-run limits. 10K and half marathon plans hold on purpose and say why.", "Plan length alone never adds running.")
r("COACH-04", D, R, "Resolved", "Running inside HYROX workouts starts in week 7 instead of 15 and grows to 1,800 m instead of 1,200. If no part simulation fits, the plan says so and how to add one. Weeks without stations beside a race are explained.", "It restarts at 800 m after the last half marathon. No study tests how much is best.")
r("DATA-01", D, R, "Resolved", "Each day counts against the plan in force on that day. Runs before a plan, accepted rest, skipped, moved and duplicate runs are each counted once and correctly.", "A run before the plan counts only if the athlete links it.")
r("UX-02", D, R, "Resolved", "A week without planned runs says so and shows what was recorded. Without a running plan, Home and the weekly review describe last week.")
r("NAV-03", D, R, "Resolved", "Calendar opens on this week, today first, with a button to next week. Recorded training is behind View activity history on both platforms.", "A view chosen earlier is kept.")
R = "0.38.0"
r("ACC-01", D, R, "Resolved", "The old goal form with 46 dp rows is gone. Its replacement, the shared form, uses rows of at least 48 dp.")
r("ACC-02", D, R, "Resolved", "One shared field and form. The wrong field turns red, comes into view and is read with its message, including cells in the set table.", "Not yet heard with TalkBack or VoiceOver on a phone.")
r("ACC-03", D, R, "Resolved", "Restoring says \"Restoring your backup. Keep the app open.\" and announces it. Other long waits also say what is happening.")
r("ACC-04", D, R, "Resolved", "Calendar's view buttons, the Progress tabs and the exercise page's tabs stack when their words do not fit. Text scaling is not limited.")
r("ARCH-01", D, R, "Resolved", "Android and iPhone use one goal form. The Java form and its page are removed, and an unfinished form carries on.", "Saving an edited goal also rebuilds the plan on Android; iPhone offers that in Plan.")
r("UI-01", D, R, "Resolved", "The marks were painted out of all six pictures.")
r("UI-02", D, R, "Resolved", "The brackets were removed.")
r("UI-03", D, R, "Resolved", "High Knees shows both legs, Pop Squat shows the jump, and Landmine Press shows the bar and pivot in both positions.")
r("UI-04", D, R, "Resolved", "One date field with a calendar everywhere. No date is typed.")
r("UI-08", D, R, "Resolved", "Wrapped rows have space between their lines, radio circles have space before their labels, and boxes are wide enough for whole words.")
r("NAV-02", D, R, "Resolved", "Every page below Android's tabs shows its own name, with the iPhone's word for it.")
r("UX-09", D, R, "Resolved", "Each listed message now appears only when it applies.")
r("UX-10", D, R, "Resolved", "About 200 messages were rewritten in plain words. A test keeps the listed words out.")
r("UX-12", D, R, "Resolved", "Sessions planned within two days of the run come first. Others are behind \"Show sessions from other days\".")
r("DATA-03", D, R, "Resolved", "A weight outside 30 to 300 kg, or more than 20% from the last one, is saved only after a question. Deleting asks first. Stored values are never changed.")

D, R = "29 December 2026", "0.39.0"
r("ARCH-03", D, R, "Resolved", "Android uses the storage, backup, restore and clean-up code that iPhone uses. Android-only storage code fell from 12,531 to 2,151 lines. No table or backup format changed.", "The 0.38 Android code is kept in the tests only, to prove that old data still opens.")
r("ARCH-04", D, R, "Resolved", "One class of 158 functions became an entry point of 38 and seven parts with one job each. Only one part can start a command. The pages behave as before.", "The number of lines is about the same.")
r("ARCH-05", D, R, "Resolved", "The strength/history route and 42 unused declarations are gone, and a check in every build refuses new ones.", "46 names stay, each with a written reason. The check compares names, so it can miss an unused function that shares a name.")
r("SEC-01", D, R, "Resolved", "kotlinx.serialization 1.13.0 with Kotlin 2.4.21. A test fails if a version without the correction returns.", "A notice about Kotlin's own build tool stays open until Kotlin 2.5. It never reaches a phone.")
r("REL-03", D, R, "Partially resolved", "The Android 15 run tests failed because of their own set-up, now corrected. The iPhone recording stall was reproduced (3 in 262 returns on 0.38) and did not occur in 320 returns on 0.39.", "The exact iPhone mechanism and the cause of the 0.34.1 crash are not known. The unfinished strength set test has a likely cause only.")
