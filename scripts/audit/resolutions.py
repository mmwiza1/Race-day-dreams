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
