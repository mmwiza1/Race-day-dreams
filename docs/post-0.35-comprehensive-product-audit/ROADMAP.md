# Proposed releases

**A proposal. Nothing has been started, and the version numbers are suggestions.** Each release is one theme, so it can be tested and undone on its own.
The phone checks (REL-01, REL-02) can start now, beside any release.

## 0.35.1 Open the right page, and repair the iPhone

- **Aim:** Every link opens what it names, and nothing the app offers is unusable.
- **Findings:** FUNC-04, FUNC-05, UX-08, NAV-01, NAV-05, NAV-04, NAV-06, FUNC-02, FUNC-01, DOC-01, ACC-05, DATA-02, UI-06, UX-01, UX-06, UX-07
- **Needs first:** None. **Size:** M. **Risk:** Low to medium: routes, page frames and one start-up state.
- **Athletes gain:** HYROX practice, widgets and race set-up work on iPhone; plans can be followed from Calendar and Plan.
- **Checks:** A test that opens the practice builder without refreshing first; route tests on both platforms with each kind of programme; the audit's iPhone and Android walks repeated.
- **Done when:** Start this workout can be pressed on the first try from HYROX practice on both platforms; no overlapping text on the two iPhone widget pages, at normal and largest text; choosing a race first leads to a form set to a race; each entry in ENTRY_POINTS.md opens the page it names; no page opens empty.

## 0.35.2 iPhone catches up

- **Aim:** Daily actions that only Android has.
- **Findings:** FUNC-07, FUNC-06, PRIV-01, PRIV-02, NAV-07, NAV-08, ACC-06, UI-07, UI-09, UI-10
- **Needs first:** 0.35.1. **Size:** M. **Risk:** Medium: erasing data must be complete and must ask first.
- **Athletes gain:** iPhone athletes can move, skip and log a run, see their programme and erase their data.
- **Checks:** The parity table repeated; an erase test on real storage; Apple's accessibility audit repeated.
- **Done when:** Every row marked Missing on iPhone in PARITY.md is either done or accepted in writing; no row button without a name; erase leaves no athlete data and says so.

## 0.36 One programme builder

- **Aim:** One way to make a programme, with workouts of the length asked for.
- **Findings:** ARCH-02, COACH-05, UX-05, UX-03, UX-04, UI-05, COACH-06, UX-11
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
- **Findings:** ACC-02, ARCH-01, ACC-01, ACC-04, UI-04, NAV-02, ACC-03, UI-01, UI-02, UI-03, UI-08, UX-09, UX-10, UX-12, DATA-03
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
