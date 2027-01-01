# When to recommend a campaign, and what if it waits

**In force since 28 December 2026.** The agent assesses and recommends. The owner decides. A campaign never starts by itself.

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
| Last comprehensive assurance | [Campaign 001](campaign-001/README.md), on **0.39.0** |
| Cycles since | See [the record](RECORD.md#now) |
| Mandatory assessment | Done for 0.44.0. [Campaign 002](CAMPAIGN_002.md) is deferred by the owner until the GPS corrections are delivered and verified on real phones |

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
| Large backups (OUT-09) | Look at memory and the 128 MB ceiling again with every change to storage or backup, and in every campaign |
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

The numbers are starting points. Propose changes after the first campaign.

An early recommendation names the sign and the modules it concerns. A targeted check is often enough.

## If the owner defers

Write in [RECORD.md](RECORD.md):

- date, version and cycles since the last campaign;
- the decision and the reasons, in the owner's words;
- what stays unverified, and what that could cause;
- the checks that must still happen meanwhile;
- when to look again: a version, a date or an event;
- what would make it sensible to ask earlier.

Then:

- Do not raise it again before that point **unless something new happens**, and say what is new. The report line below stays, as one line.
- Assess again at that point. Without one, after two more cycles.
- **A deferral never relaxes category 0 or category 3.** A release still needs its full suites, signed upgrade and signing checks.
- An unverified high risk in the area being changed gets a targeted check in that release.

## In every release report

Use the [template](RELEASE_REPORT_TEMPLATE.md) without being asked. If the answer is "yes", it goes near the top of the report.
