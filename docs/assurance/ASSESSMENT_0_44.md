# Assessment after five versions: 0.44.0-test1

1 January 2027. Required by [WHEN_TO_RECOMMEND.md](WHEN_TO_RECOMMEND.md). **Nothing has been started.**

**Deferred by the owner on 1 January 2027** until the GPS reliability corrections are delivered and verified on real phones. Scope and findings are kept: [record](RECORD.md). The text below is the assessment as it was given.

## Recommendation

**Yes: begin campaign 002 on the published 0.44.0-test1 / 62, before the next features.** Ask every question again, but open only pages that changed or were never opened. Repeating campaign 001 in full is not worth it.

| For it | |
| --- | --- |
| Coaching | 0.41 changed how running, strength and mixed plans develop. Since then mainly tests and simulations have judged it |
| Linked features | Watch workouts, records, recovery, plans, the Wiki and journeys now read the same runs and workouts. Each was checked by itself |
| Data | The database and the backup format changed several times since 0.39 |
| Size | 489 code files changed since 0.39, about 39,600 lines added |
| Teaching | 517 articles; a qualified coach has read none |

| Against it | |
| --- | --- |
| No serious fault is known in the published version | The full checks of 0.44 found no fault in the app |
| A campaign cannot answer the largest gap | GPS, watches, sound and screen readers need a real phone |

## The page list is behind

[INVENTORY.md](INVENTORY.md) counts 51 features, 178 pages and 28 journeys; 27 pages were never opened on one phone or both, 13 changed since, and 9 journeys are unfinished on a phone. **The true gap is larger:** the list records the changes of 0.40 and 0.43, but not those of 0.41, 0.42 and 0.44. Bringing it up to date comes first. It costs no machine time and decides how much must be opened.

## Proposed scope

Modules are those of [PLAN.md](PLAN.md).

| | Checkpoint | Modules | Needs machines |
| --- | --- | --- | --- |
| A | Bring the page list up to date; choose what to open | | No |
| B | Data: old backups, updates that skip versions, large histories (OUT-09) | M5, M6, M8 | Some |
| C | Linked features: one run or workout through every page that reads it, corrected and deleted | M4, M7 | Some |
| D | Coaching: long plans read by a person, compared with the reference workouts | M9 | Little |
| E | **Teaching**, in the order of [campaign 002](CAMPAIGN_002.md): Olympic lifts and two-bell movements first, then finger loading; 399 articles have had no second reading | | No |
| F | Changed and never opened pages on both phones, large text, a tablet; OUT-02, OUT-10 to OUT-12 and OUT-14 | M2, M3, M10, M11, M13 | Most |
| G | Security, speed and size, and whether the tests notice faults put in on purpose | M12, M14, M16 | Some |
| H | The owner's phone and watch, at any time | M17 | No |
| I | Report and proposed corrections, then stop | | No |

Reused from the release instead of repeated: every automatic suite (M1) and the release files (M15). Left out: a new comparison with competitors.

## What it gives

- Faults between features, found before an athlete meets them.
- A judgement of the coaching by reading it, not only by limits that tests check.
- Teaching corrected where a mistake could hurt someone.
- A page list that can be trusted again when deciding what to test.

## What it costs

| | |
| --- | --- |
| Machines | Campaign 001 used 1,775 minutes. Less is expected, because suites and files are reused and only part of the pages is opened. Checkpoint A gives the number. It costs no money while the repository is public |
| Longest wait | Free Macs |
| The owner | One gym session with the watch and one recorded run; finding a qualified coach, if wanted |

## If it waits

- The next version builds on coaching judged mainly by tests, and the page list falls further behind.
- What an athlete has saved is not at known risk: every release tests the update and the backup.
- **Meanwhile, always:** full suites, the signed update and real pictures of changed pages.

## The owner's choices

1. **Commission campaign 002 as above (recommended).**
2. Commission only A, C, D and E: linked features, coaching and teaching.
3. Defer, with a version or date to look again. At the least, do A.
4. Continue the roadmap.
