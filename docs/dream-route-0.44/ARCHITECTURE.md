# How journeys work

## One rule decides everything

A journey stores **what the athlete chose**, never how far they are. The distance is worked out from the saved runs
each time it is shown. So an edited, deleted, refreshed, duplicated or restored run is always right, and there is
no counter that can drift.

| Stored | Not stored |
| --- | --- |
| Course version, dates, status, main journey, automatic on or off | Distance, position, percentage |
| The periods in which new runs count by themselves | Copies of runs |
| Runs added or left out by hand | Which landmarks were passed |
| What was true at the finish: first run, last run, number of runs | |

## Which runs count

Every run with a known distance that the app already counts once: outdoors, treadmill, manual, Health Connect or
Apple Health. Runs with time only cannot count. Walks and rides are never stored as runs. `PhysicalRunSessions`, the rule used for
weekly distance, merges the same run from two sources; a choice made on one record holds for the other.

## Sharing out a run

1. New runs go to the **one** main journey, if it is in progress and automatic. Only runs that started after the journey was started or resumed count by themselves.
2. Earlier runs count only when the athlete adds them.
3. Each journey takes what is left of the run and of its course. No metre counts twice.
4. What goes past the finish stays with the run. The athlete can add it to another journey, or move a whole run.
5. At the finish the journey is completed at 42.195 km and stops receiving runs. The next one is started by hand.

If a completed journey later loses distance through a correction, its completion stays, and the page says that it changed and offers to carry on.

## Where it lives

| Part | Place |
| --- | --- |
| Rules | `sharedDomain/.../journeys/` |
| Courses and landmarks | `sharedDomain/.../support/DreamCourses.kt` |
| Storage | `SqliteDreamJourneys`, table `dream_journeys`, database version 29 |
| Backup | Section `dreamJourneys`, backup version 22. Older backups restore with no journeys |

Removing a journey removes only its row. Reading loads runs from the oldest period or added run, not the whole history.

## One run on a course

The card of a single run stays. It now begins at the start line; halfway, the last stretch and a random part can be
chosen. A run that already moves a journey gets no second course; earlier runs keep theirs.

## Order of work

A courses and research · B new London line, landmarks · C and D rules, storage, backup · E and F screens on both phones ·
G iPhone picture of the card (OUT-02) · H checks through the real app · I release.
