# Proposed releases

**A proposal. Nothing has been started, and the version numbers are suggestions.** Each release is one theme, so it can be tested and undone on its own.
The phone checks (REL-01, REL-02) can start now, beside any release.

## 0.35.1 Open the right page

- **Aim:** Every link to a gym session or workout opens that session or workout.
- **Findings:** NAV-01, NAV-05, NAV-04, FUNC-02, UX-06, UX-07, UX-01, FUNC-01
- **Needs first:** None. **Size:** S. **Risk:** Low: routes and wording.
- **Athletes gain:** Plans can be followed from Calendar, Plan and Strength.
- **Checks:** New route tests on both platforms with each kind of programme; one Android and one iPhone run.
- **Done when:** Each entry in ENTRY_POINTS.md opens the page it names; Create programme opens the current form.

## 0.36 One programme builder

- **Aim:** One way to make a programme, with workouts of the length asked for.
- **Findings:** ARCH-02, COACH-05, UX-05, UX-03, UX-04, UI-05, COACH-06
- **Needs first:** 0.35.1. **Size:** L. **Risk:** High: existing older programmes must keep working.
- **Athletes gain:** The strength side becomes simple and trustworthy.
- **Checks:** Upgrade and backup with old programmes; duration table repeated; real-storage journeys; full release checks.
- **Done when:** No new older-type programmes; planned time within 15% of the time asked, or a stated reason; old programmes still open and finish.

## 0.37 Season coaching

- **Aim:** Better long seasons.
- **Findings:** COACH-01, COACH-02, COACH-03, COACH-04, DATA-01, UX-02, NAV-03
- **Needs first:** None; best after 0.36. **Size:** M. **Risk:** Medium: changes training advice.
- **Athletes gain:** Safer, more useful plans for several races.
- **Checks:** Research first; the audit's season and horizon simulations repeated.
- **Done when:** Weeks without a rest day are pointed out; no peak in the last two weeks before a race; long plans build in waves.

## 0.38 One set of forms

- **Aim:** Same fields everywhere, with errors a screen reader can find.
- **Findings:** ACC-02, ARCH-01, ACC-01, ACC-04, UI-04, NAV-02, ACC-03, UI-01, UI-02, UI-03
- **Needs first:** None. **Size:** M. **Risk:** Medium: onboarding changes.
- **Athletes gain:** Easier set-up and real accessibility.
- **Checks:** Answers survive closing; large text; TalkBack on a phone.
- **Done when:** Every field marks its error; no Java goal page; page names in the bar.

## 0.39 Tidy foundations

- **Aim:** Less duplicated code.
- **Findings:** ARCH-03, ARCH-04, ARCH-05, SEC-01, REL-03
- **Needs first:** 0.36. **Size:** L. **Risk:** Medium: storage code.
- **Athletes gain:** Faster, safer later releases.
- **Checks:** Upgrade fixture from every published version; backup round trip.
- **Done when:** One implementation of each storage rule; no known library notices.

## Later Owner decisions

- **Aim:** Choose what is worth adding.
- **Findings:** INT-01, FUNC-03
- **Needs first:** Phone checks. **Size:** L. **Risk:** Not assessed.
- **Athletes gain:** Depends on the choice.
- **Checks:** Its own plan.
- **Done when:** A written decision for each.
