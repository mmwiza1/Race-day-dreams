# 0.42 Connected Workout Intelligence

- [The owner's brief](BRIEF.md) · [Research](RESEARCH.md) · [Architecture](ARCHITECTURE.md) · [Requirements, one by one](RECONCILIATION.md) · [Publication evidence](PUBLICATION_EVIDENCE.md)

| Checkpoint | State |
| --- | --- |
| A Reconciliation, research, architecture | Done |
| B Coaching corrections | Done: [what changed](COACHING.md) |
| C Model, storage, backup | Done: storage 28, backup 21, tested on real SQLite |
| D Android import | Done: [how it works and what is proven](IMPORT.md). The switch is under Health and recovery |
| E iPhone import | Done in code and compiled; its tests passed on Apple |
| F Adding exercise details | Done |
| G Measurements and analysis | Done |
| H Plan links, recovery, duplicates, writing back | Done |
| I Screens and settings | Done; its screen test passed; the new pages were not seen (OUT-08) |
| J Release management | Done: [what 0.41 cost and what changed](EFFICIENCY.md) |
| K Assurance and publication | [Done](ASSURANCE.md). Published on 31 December 2026 as 0.42.0-test1 / 60 |

## 0.41, set right

- **C1-05, a first 5K plan, was not done in 0.41.** The owner moved it to 0.42; there is no 0.41.1.
- Partly done in 0.41: more variety with bands or no equipment. Stays open, and grows only if a small correction is enough.
- Not verified: the Dream Route card on iPhone (OUT-02) and everything that needs a real phone.
- **The 0.41 release page still holds one wrong sentence.** This session may not edit releases. Under *Improvements*, "Strength first really means it: hard runs and hard leg days are kept apart, with fewer repeated notes." should read: "Strength first really means it: your main lifts get more sets, with fewer hard leg days in a row and fewer repeated notes. Leg work can still come the day before a hard run; the plan says so." The release notes in this repository are already right. Publishing 0.42 replaces the page.
