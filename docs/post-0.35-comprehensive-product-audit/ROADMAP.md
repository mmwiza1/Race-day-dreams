# Remediation roadmap

**Approved by the owner on 26 December 2026.** Each release starts only when the owner says so. [FINDINGS.md](FINDINGS.md) is the authoritative list of what to fix; [BACKLOG.md](BACKLOG.md) gives every finding its release.
The phone checks (REL-01, REL-02) can start now, beside any release.

## 0.35.1 Functional reliability and platform parity

**Done on 27 December 2026: all 26 findings resolved.** What was done and what still limits each: [FINDINGS.md](FINDINGS.md). How each looks now: [screen evidence](../reliability-parity-0.35.1/SCREEN_EVIDENCE.md).

- **Aim:** Every link opens what it names, nothing the app offers is unusable, and iPhone has the daily actions Android has.
- **Findings (26):** FUNC-04, FUNC-05, UX-08, NAV-01, NAV-05, NAV-04, NAV-06, FUNC-02, FUNC-01, DOC-01, ACC-05, DATA-02, UI-06, UX-01, UX-06, UX-07, FUNC-07, FUNC-06, PRIV-01, PRIV-02, NAV-07, NAV-08, ACC-06, UI-07, UI-09, UI-10
- **Needs first:** None. **Size:** L. **Risk:** Medium: routes and page frames; erasing data must be complete and must ask first.
- **Athletes gain:** HYROX practice, widgets and race set-up work on iPhone; plans can be followed from Calendar and Plan; iPhone athletes can move, skip and log a run, see their programme and erase their data.
- **Checks:** A test that opens the practice builder without refreshing first; route tests on both platforms with each kind of programme; an erase test on real storage; the affected audit walks and the parity table repeated.
- **Done when:** Start this workout can be pressed on the first try from HYROX practice on both platforms; no overlapping text on the two iPhone widget pages, at normal and largest text; choosing a race first leads to a form set to a race; each entry in ENTRY_POINTS.md opens the page it names; no page opens empty; every row marked Missing on iPhone in PARITY.md is done or accepted in writing; erase leaves no athlete data and says so.

## 0.36 Unified programme intelligence

**All 8 findings resolved on 27 December 2026.** What was done and what still limits each: [FINDINGS.md](FINDINGS.md). Evidence: [22F assurance](../programme-intelligence-0.36/22F-ASSURANCE.md).

- **Aim:** One way to make a programme, with workouts of the length asked for.
- **Findings (8):** ARCH-02, COACH-05, UX-05, UX-03, UX-04, UI-05, COACH-06, UX-11
- **Needs first:** 0.35.1. **Size:** L. **Risk:** High: existing older programmes must keep working.
- **Athletes gain:** The strength side becomes simple and trustworthy.
- **Checks:** Upgrade and backup with old programmes; duration table repeated; real-storage journeys; full release checks.
- **Done when:** No new older-type programmes; planned time within 15% of the time asked, or a stated reason; old programmes still open and finish.

## 0.37 Hybrid coaching and recovery

**All 7 findings resolved on 28 December 2026.** What was done and what still limits each: [FINDINGS.md](FINDINGS.md). Evidence: [23F assurance](../hybrid-coaching-0.37/23F-ASSURANCE.md).

- **Aim:** Better long seasons.
- **Findings (7):** COACH-01, COACH-02, COACH-03, COACH-04, DATA-01, UX-02, NAV-03
- **Needs first:** None; best after 0.36. **Size:** M. **Risk:** Medium: changes training advice.
- **Athletes gain:** Safer, more useful plans for several races.
- **Checks:** Research first; the audit's season and horizon simulations repeated.
- **Done when:** Weeks without a rest day are pointed out; no peak in the last two weeks before a race; long plans build in waves.

## 0.38 Application-wide usability and accessibility

**All 15 findings resolved on 28 December 2026.** What was done and what still limits each: [FINDINGS.md](FINDINGS.md). Evidence: [24G assurance](../usability-0.38/24G-ASSURANCE.md).

- **Aim:** Same fields everywhere, with errors a screen reader can find.
- **Findings (15):** ACC-02, ARCH-01, ACC-01, ACC-04, UI-04, NAV-02, ACC-03, UI-01, UI-02, UI-03, UI-08, UX-09, UX-10, UX-12, DATA-03
- **Needs first:** None. **Size:** M. **Risk:** Medium: onboarding changes.
- **Athletes gain:** Easier set-up and real accessibility.
- **Checks:** Answers survive closing; large text; TalkBack on a phone.
- **Done when:** Every field marks its error; no Java goal page; page names in the bar.

## 0.39 Technical consolidation

**Published on 29 December 2026.** Four findings are resolved and REL-03 is partly resolved: [FINDINGS.md](FINDINGS.md). Evidence: [publication](../technical-maturity-0.39/PUBLICATION_EVIDENCE.md).

- **Aim:** Less duplicated code.
- **Findings (5):** ARCH-03, ARCH-04, ARCH-05, SEC-01, REL-03
- **Needs first:** 0.36. **Size:** L. **Risk:** Medium: storage code.
- **Athletes gain:** Faster, safer later releases.
- **Checks:** Upgrade fixture from every published version; backup round trip.
- **Done when:** One implementation of each storage rule; no known library notices.

## 0.40 Consolidated product acceptance and regression review

- **Aim:** Show that the remediation holds together.
- **Findings (0):** none of its own
- **Needs first:** 0.35.1 to 0.39 and the phone checks. **Size:** M. **Risk:** Low: review, not features.
- **Athletes gain:** Confidence in the whole app.
- **Checks:** The affected audit walks, coaching simulations and phone checklist repeated.
- **Done when:** Every finding has a final status; no confirmed defect is open without the owner's decision.

## Later Owner decisions

- **Aim:** Choose what is worth adding.
- **Findings (2):** INT-01, FUNC-03
- **Needs first:** Phone checks. **Size:** L. **Risk:** Not assessed.
- **Athletes gain:** Depends on the choice.
- **Checks:** Its own plan.
- **Done when:** A written decision for each.

## Added by the owner after the audit (27 December 2026)

Recorded only. Neither is started without the owner's instruction.

- **0.38, extra requirement: iPhone history filters.** iPhone's workout history gets the filters Android has, instead of only the Calendar list.
- **Proposed 0.41, Exercise Wiki and Training Education.** For each exercise: fuller guidance, benefits, main and supporting adaptations, do's and don'ts, and how it helps particular sports.

## Every finding has a place

| Where | Findings |
|---|---:|
| 0.35.1 Functional reliability and platform parity | 26 |
| 0.36 Unified programme intelligence | 8 |
| 0.37 Hybrid coaching and recovery | 7 |
| 0.38 Application-wide usability and accessibility | 15 |
| 0.39 Technical consolidation | 5 |
| 0.40 Consolidated product acceptance and regression review | 0 |
| Later Owner decisions | 2 |
| Phone checks by the owner (REL-01, REL-02) | 2 |
| **Total** | **65** |
