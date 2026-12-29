# Proposed roadmap from 0.40

A recommendation. Nothing starts without the owner. Findings: [FINDINGS.md](FINDINGS.md). The owner's strength requirements: [25K](25K-STRENGTH-REQUIREMENTS.md).

## Releases

| Release | Aim | Contents | Stored data | Size | Finished when |
| --- | --- | --- | --- | --- | --- |
| **0.40 Corrections** | Everyday faults gone, nothing new to learn | **C1-31 first (lost drafts on Android)**, then C1-04, 06, 10 to 14, 17 to 19, 21 to 26, 29, 32, 34 to 41. C1-34 needs a newer Compose version. From 25K: 10 and 15 minutes, a five-minute control, library link in Settings, more equipment in Gym Now | Unchanged | M | Each finding has its test; pictures of each changed page on both platforms; signed update |
| **0.41 Coaching that develops** | Plans that change on purpose | C1-01, 02, 03, 05, 07, 15, 16 | Unchanged | L | The 14 athletes and the seasons run again. Changes only where intended. Running programmes stay as they are until the athlete asks |
| **0.42 Places and days** | Gym, home and park; a time for each day | Places, minutes and place for each day, shorten today; C1-08, 09, 27, 28, 30 | New table, new backup version | L | Full update chain, backups both ways, all owner examples of a week |
| **0.43 Muscles and choice** | Say which muscles matter | Muscle priorities, optional exercises, one of these, assisted variants, missing exercises | Small additions | L | All six boards written without a compromise |
| **0.44 Exercise Wiki** | Why an exercise helps | Benefits, then text | Catalogue only | L | Every claim has a source or is marked as custom |

**Why this order.** 0.40 is small and safe, so it can ship first. 0.41 changes decisions but no stored data. 0.42 changes stored data but no decisions. Keeping those two apart means that when something goes
wrong, the cause is clear.

## The same work by kind

| Kind | Items |
| --- | --- |
| **Critical and high** | None found |
| **Data and reliability** | C1-19 and C1-24 (tests, 0.40); C1-10 (release step, 0.40); C1-31 (lost drafts, 0.40); C1-35 (full phone, 0.40); C1-20 (large backups, later); REL-03 (keep watching) |
| **Coaching** | C1-01 to C1-07, C1-15 to C1-18 |
| **Usability and accessibility** | C1-11 to C1-14, C1-21 to C1-23, C1-25 to C1-30, C1-32 to C1-34, C1-36 to C1-41 |
| **Technical debt** | C1-08, C1-09 |
| **Needs a phone** | REL-01 and REL-02: [checklist](DEVICE_CHECKLIST.md). They do not wait for a release and are the largest gap in what is known |
| **Future functions** | 25K, [OPPORTUNITIES.md](../OPPORTUNITIES.md), INT-01 |

## Decisions for the owner

1. Is 0.40 a release of corrections only, as advised?
2. May a harmless CI change (C1-10) be part of it?
3. Should `main` be protected on GitHub, so that nothing reaches it without passed checks?
4. The four questions at the end of [25K](25K-STRENGTH-REQUIREMENTS.md).
