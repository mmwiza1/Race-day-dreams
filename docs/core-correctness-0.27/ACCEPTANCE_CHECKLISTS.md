# 0.27 acceptance checklists

## Physical-device acceptance (owner)

Android, ideally the Galaxy S24:

- [ ] Start a programmed loaded-lift workout: ramp-up sets appear (UX26-001).
- [ ] Bodyweight lift / already-worked lift shows its specific reason (UX26-020).
- [ ] Delete a Health Connect run, sync, and force a full-history import: it does not return (UX26-002).
- [ ] Correct a GPS run's distance: totals and PBs update, the map shows the "distance corrected" note and no km markers.
- [ ] Start a free run, discard it: nothing saved, notification cleared (UX26-030).
- [ ] Deny then grant precise location mid-flow: the warning clears (UX26-008).
- [ ] Finish a strength workout early: Calendar "Partially completed", widget "Partly done today", Strength "· 1 partly" (UX26-013).
- [ ] Export a backup and restore it; restore a pre-0.27 backup; an edited backup is refused with data intact (PA26-015).
- [ ] Regenerate the plan the day after a goal race: the first week is easy (PA26-025).

iPhone (after Apple CI builds):

- [ ] Interrupted indoor recording recovers as time-only (PA26-005).
- [ ] Discard run, run management and partial widget status render correctly.

Carried forward, still open: USER-BUG-001 (Galaxy S24 Health Connect), Android 17 compatibility,
Android widget physical acceptance, iOS widget distribution/App Group provisioning, earlier
accessibility and performance checks (RELEASE_ACCEPTANCE_0.26.md).

## Proposed final release acceptance (0.27.0-test1 / 42)

1. Version bump to 0.27.0-test1 / 42 only after owner approval.
2. Full GitHub CI green:
   - Android API 28/35/36 and optimised API 35, including the GymNow, Coaching screenshot and new 0.27 instrumentation classes.
   - Apple shared compile plus XCTest, covering the uncompiled iOS changes listed in IMPLEMENTATION_REPORT.md.
   - WidgetKit extension compile.
3. Authentic signed upgrade from published 0.26.2-test1 / 41: all fixture rows, preferences and import exclusions survive; a 0.26.2 backup restores.
4. Published APK non-debuggable, pinned certificate, size within normal variance of 29.68 MB.
5. Owner device checklist above, or an explicit owner decision to publish with it outstanding.
