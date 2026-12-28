# 10. When to recommend a campaign, and what if it waits

**Proposed. It applies only after the owner approves it.** The agent assesses and recommends. The owner decides. A campaign never starts by itself.

## What counts as one cycle

One **completed development cycle** is a new app version that was **published and verified**: its files were downloaded and matched, and its evidence is on `main`.

| Counts | Does not count |
| --- | --- |
| 0.36.0, 0.37.0, 0.38.0 | Documents, workflow or tool changes |
| A corrective release such as 0.35.1, if app code changed | Draft checkpoints, pull requests, unpublished work |
| | Failed builds, retries, publishing the same version again |

The count starts again at 0 only when a campaign's report is accepted. A targeted check does not reset it.

## Now

| | |
| --- | --- |
| Last comprehensive assurance | Post-0.35 audit with 20I, on **0.35.0** |
| Cycles since | **4**: 0.35.1, 0.36, 0.37, 0.38 |
| Next mandatory assessment | When **0.39** is published. That is the fifth |

## The assessment

It is due after five cycles, whatever else happens. It takes minutes: read the inventory, the register and the last release reports, and answer the ten lines below. Then the owner
chooses:

1. Commission a campaign.
2. Commission a targeted check of named modules.
3. Defer.
4. Continue the roadmap.

## Recommend earlier when

| Sign | Measure |
| --- | --- |
| A serious fault reached a published version | One that loses or hides data, blocks training or crashes |
| Storage | A migration that rewrites existing rows, or a new backup format that older files must pass through |
| Architecture or dependencies | A module, the database, Kotlin, Compose or the target Android version replaced |
| Coaching | A planner or its limits changed for more than one sport |
| Linked features | A new feature that joins three or more others |
| Repeated surprises | Real faults in two full tries in a row, or the same unexplained test in two releases |
| Pages without evidence | More than a quarter of the inventory never walked, or changed since |
| Platforms drifting apart | Three or more known differences without a plan |
| Security | An open serious hole in a library, or doubt about the key |
| Distribution | First store release, first outside testers, a signed iPhone version, 1.0 |
| Time | Six months |

The numbers are starting points. Change them after the first campaign.

## If the owner defers

Write in `docs/testing-strategy/DEFERRALS.md` (created at the first deferral):

- date, version and cycles since the last campaign;
- the decision and the reasons, in the owner's words;
- what stays unverified, and what that could cause;
- the checks that must still happen meanwhile;
- when to look again: a version, a date or an event.

Then:

- Do not raise it again before that point **unless something new happens**, and say what is new. The report line below stays, as one line.
- Assess again at that point. Without one, after two more cycles.
- **A deferral never relaxes category 0 or category 3.** A release still needs its full suites, signed upgrade and signing checks.
- An unverified high risk in the area being changed gets a targeted check in that release.

## Section for every release report

```text
Product assurance
- Last comprehensive assurance: <version, date>
- Cycles since: <n of 5>
- Important changes since: <one line>
- Gaps built up: <pages, journeys, phone checks>
- Risk signs: <none, or which>
- Recommended now? <yes / no / targeted: which modules>
- Why:
- When:
- If it waits: <consequence>
- Meanwhile: <checks>
```

The agent fills this in without being asked. If the answer is "yes", it goes near the top of the report.

## Text for AGENTS.md, after approval

> **Product assurance.** Keep `docs/testing-strategy/data/coverage.csv` true in every pull request that adds, removes or renames a page, feature or journey. End every release report
> with the Product assurance section. After five published app versions since the last campaign, or earlier when a listed sign appears, assess and recommend. Never start a campaign
> without the owner. Record a deferral and do not repeat the request without something new. Never call a check comprehensive while material gaps remain.
