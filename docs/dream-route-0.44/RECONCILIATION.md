# Every requirement of 0.44

**Done** needs a proof; anything else needs the owner's word. States: open, done, partly, unverified, deferred by the owner, after the merge.

| ID | Requirement | State | Proof |
| --- | --- | --- | --- |
| A1 | Current implementation | done | [Research](RESEARCH.md), what existed |
| A2 | Competitor research | done | [Research](RESEARCH.md), other products |
| A3 | Geographical data | done | [Research](RESEARCH.md), map data; [plan](ARCHITECTURE.md) |
| B1 | Route catalogue | done | [Courses](COURSES.md) |
| B2 | Distance-indexed geometry | done | `DreamRoutes.at`, `DreamCoursesTest` |
| B3 | Geometry quality | done | [Research](RESEARCH.md), course lines; `DreamCoursesTest` |
| B4 | Landmarks | done | [Courses](COURSES.md), landmarks |
| C1 | Journey modes | done | One run keeps its Dream Route card, now from the start line or where the athlete chooses (`DreamRouteSettings`); a journey goes over many runs: [design](ARCHITECTURE.md) |
| C2 | Journey lifecycle | done | `DreamJourney044Test`: choose, start, pause, resume, finish, remove; `DreamJourneysTest`: archive, repeat, several at once |
| C3 | Journey data model | done | `DreamJourney`, `DreamJourneysTest` |
| C4 | Storage compatibility | done | `DreamJourneyRepositoryContract`; `scripts/test-schema.py` |
| D1 | Eligible activities | done | Outdoor, treadmill, hand-entered and imported: `oneLongRunOrAMixOfEverySourceFinishesACourse`; time only, other sports and impossible distances: `DreamJourneysTest` |
| D2 | Athlete control | done | `DreamJourney044Test`: counts by itself, added, left out; earlier runs only by the athlete |
| D3 | Corrections and deletions | done | `DreamJourneyRepositoryContract` |
| D4 | Journey completion | done | `DreamJourneysTest`, `DreamJourneyRepositoryContract` |
| D5 | Training integrity | done | [What must not change](ASSURANCE.md#what-must-not-change) |
| E1 | Navigation | done | Settings, Training and Progress; no new tab. `DreamJourney044Test` and `NativeShellTests` go there by taps |
| E2 | Route discovery | done | `JourneysScreen`: name, place, distance, edition, outline, landmarks, source and limits |
| E3 | Journey overview | done | `JourneyScreen`; `DreamJourney044Test` |
| E4 | Activity Analysis integration | done | `JourneyRunCards` in the existing cards; `DreamJourney044Test` |
| E5 | Journey history | done | `JourneyScreen` and the list of finished and archived ones; `DreamJourney044Test` |
| E6 | Motivation | done | A quarter, half and three quarters, landmarks and the finish, said once on the page. No notification, no streak: `JourneyText` |
| F1 | Shared rendering principles | done | One drawing for both phones, `JourneyCourseMap`; the covered part is drawn last and arrows give the direction |
| F2 | Actual versus virtual routes | done | Different pages, titles and map styles; every virtual map says that it is not where the athlete ran: `Journeys044Test` |
| F3 | Accessibility | done | [What was checked](ASSURANCE.md#accessibility) |
| F4 | Performance | done | [Speed](ASSURANCE.md#speed) |
| G1 | Dream Route findings | done | The Dream Route card was seen on the iPhone: [pictures](PICTURES.md). OUT-02 keeps only dark and large text |
| G2 | Existing Wiki visual limitations | done | Looked at only in ordinary runs, as asked: the Wiki home on iPhone with the largest text was [seen](PICTURES.md). The rest of OUT-10, OUT-11 and OUT-12 stays in the [register](../assurance/OUTSTANDING.md) |
| G3 | GPS investigation | done | Nothing in GPS recording was changed. #54 and REL-04 stay open in the [register](../assurance/OUTSTANDING.md) |
| G4 | Deferred work | done | All stay in the [register](../assurance/OUTSTANDING.md) and the [phone checks](../assurance/campaign-001/DEVICE_CHECKLIST.md) |
| H1 | Functional scenarios | done | [Every situation with its test](ASSURANCE.md#the-briefs-situations) |
| H2 | Mathematical correctness | done | [Arithmetic](ASSURANCE.md#arithmetic) |
| H3 | Regression protection | done | Every earlier test still runs and passes: [counts](ASSURANCE.md#the-release-run) |
| H4 | Production-path assurance | done | [Through the real app](ASSURANCE.md#the-release-run): `DreamJourney044Test` on Android 9, 15 and 16, `NativeShellTests` on iPhone |
| H5 | Visual evidence | done | [Pictures](PICTURES.md), opened and read, with what they do not show |
| H6 | CI efficiency | done | [Machine time](EFFICIENCY.md): what was spent, what could have been saved, and how the new order worked |
| I1 | Acceptance reconciliation | done | This page, checked by the gate |
| I2 | Final acceptance conditions | done | Every condition of the brief has its row above |
| I3 | Publication | done | [Evidence](PUBLICATION_EVIDENCE.md) |
| I4 | Documentation | done | README, release notes, roadmap, [courses, sources and licences](COURSES.md), register, assurance and handover are in the pull request |
| I5 | Final delivery report on the publication | done | Given to the owner on 1 January 2027; its figures: [evidence](PUBLICATION_EVIDENCE.md) |
| I6 | Assurance Campaign 002 assessment, after publication | done | [Assessment](../assurance/ASSESSMENT_0_44.md). Nothing started |
| OUT-02 | iPhone picture of the Dream Route card | done | [Seen in the running app](PICTURES.md) |
| READY | The order before a pull request is marked ready | done | [Machine time](EFFICIENCY.md): no duplicate draft check |
| REHEARSAL | Rehearsal of the publication, before the merge | done | [Run 53069351866](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53069351866), 1 January 2027: every release file can be taken from the tested builds; published nothing |
