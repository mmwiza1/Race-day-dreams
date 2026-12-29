# Testing strategy review

Investigation after 0.38.0-test1 / 56, December 2026. **This is the history and the evidence, not the rules.** The owner approved option C on 28 December 2026: Stage 1 is in force, Stage 2 only observes.
The rules are in [TESTING_AND_ASSURANCE.md](../TESTING_AND_ASSURANCE.md); how Stage 1 was proved is in [section 15](15-STAGE_1_VALIDATION.md).

## In short

1. **The tests are mostly right. Repeating them is the problem.** A clean try costs about 160 Linux and 126 Mac minutes. Releases needed one to five full tries. Nearly
   half of 0.38's minutes were in jobs that failed or were cancelled.
2. **The 1,610 minutes I reported for 0.38 were wrong. The real total is 1,307.** GitHub lists finished jobs again after a retry, and I counted the copies.
3. **It costs time, not money.** The repository is public and GitHub bills nothing. Recent releases took 1.5 to 9 hours from the first full try to green.
4. **Do not drop Android 9 and 16 from releases.** In 0.31 each found a real fault that no other version showed. Run them after Android 15 has passed.
5. **Most old tests could be found once, on Android 15, before the full matrix.**
6. **GitHub protects nothing.** `main` has no protection and no required checks. Publishing is well guarded; merging is not.
7. **Recommended: option C.** In a replay of the last five releases it uses about 40% fewer minutes, and every release still runs every suite. The only cut is one tour of pictures on
   two Android versions. A release with a clean first try saves little, and may wait 45 minutes longer.
8. **A permanent assurance programme** starts from the post-0.35 audit. The first assessment is due when 0.39 is published.

## Documents

| | |
| --- | --- |
| 1 | [How CI works today, with a diagram](01-CURRENT-CI.md) |
| 2 | [What the runners spent](02-RUNNER-USAGE.md) |
| 3 | [Every suite and job](03-TEST-INVENTORY.md) |
| 4 | [What failed and what found it](04-FAILURE-HISTORY.md) |
| 5 | [What GitHub requires](05-GITHUB-REQUIREMENTS.md) |
| 6 | [ChatGPT's proposals A to J](06-PROPOSALS.md) |
| 7 | [What an ordinary change needs](07-ROUTINE-MATRIX.md) |
| 8 | [Comprehensive Product Assurance Programme](../assurance/PLAN.md) |
| 9 | [Coverage inventory](../assurance/INVENTORY.md) |
| 10 | [When to recommend a campaign, and deferrals](../assurance/WHEN_TO_RECOMMEND.md) |
| 11 | [What could be saved](11-SAVINGS.md) |
| 12 | [Three options](12-OPTIONS.md) |
| 13 | [Proposed plan](13-IMPLEMENTATION-PLAN.md) |
| 14 | [Risks and limits](14-RISKS-AND-LIMITATIONS.md) |
| 15 | [Stage 1: what changed and how it was proved](15-STAGE_1_VALIDATION.md) |
| Data | [jobs](data/jobs.csv), [replay](data/replay.csv), [repeated jobs](data/repeated-jobs.csv), [coverage](../assurance/coverage.csv) |

## The 20 questions

1. **Really redundant?** Running a job again when nothing it depends on changed. The second run of the guard tests and of the domain suites. The old bootstrap job. Pictures in the log.
2. **Perhaps redundant, needs evidence?** The picture tour on Android 9 and 16. Overlap between iPhone tours and recording tests. The universal simulator app.
3. **Essential?** Host tests, real-storage journeys, device database, migration and backup tests, recording recovery, signing, the signed upgrade, checksums, the download check. For each
   release also: all three Android versions, the optimised suite and the iPhone suite.
4. **Conditional?** Macs, Android 9 and 16 and pictures, on pull requests that are not releases.
5. **Campaign?** Walking every page and journey, all linked features, updates from every published version, deliberate faults, long simulations, speed, offline.
6. **A phone?** GPS, battery, locked-screen alerts, real health data, TalkBack and VoiceOver by ear, a real update, iPhone installation.
7. **GitHub requires?** Nothing before a merge.
8. **Our settings require?** Nothing. `main` is unprotected. Only our workflow and policy hold.
9. **Agree with ChatGPT?** I and J strongly. D and G. B during development. F, but inside the device suite.
10. **Disagree?** A: already done. B for releases. E: saves under 1% and is the only check of the released code. H: those tests cost 1 to 3 minutes. C between Android versions: little gain.
11. **Alternatives?** Keep results per job between pushes, Android 15 first, iPhone compile on Linux, one gate that never trusts "skipped".
12. **Realistic saving?** About 36 to 40% on average. From about 30 Linux minutes for a clean try to over 500 for a bad release.
13. **New risks?** A wrong "unrelated" list, later discovery of iPhone faults, more workflow logic.
14. **Keeping assurance alive?** One inventory changed with the app, separate modules, a record that continues, kinds of evidence kept apart.
15. **When to recommend it?** After five published app versions, or earlier on listed signs. We are at four.
16. **Deferrals?** Written down with reasons, risks, interim checks and a date. Not raised again without something new. Release checks never relax.
17. **Instructions for agents?** The text in [section 10](../TESTING_AND_ASSURANCE.md#whole-product-assurance).
18. **Before 0.39?** Stage 1, yes: it is small and 0.39 would benefit. Stage 2 should watch during 0.39 and act after it. The rest can wait.
19. **Is 0.40 the first campaign?** Better: test the **published 0.39**, and let 0.40 correct what is found. A campaign tests a fixed version. It is not a release.
20. **Your decisions?** Below.

## Decisions for the owner

| | Decision | My advice |
| --- | --- | --- |
| 1 | Option A, B or C | C, in stages |
| 2 | Stage 1 before 0.39 | Yes |
| 3 | Stage 2 with a shadow period during 0.39 | Yes |
| 4 | Picture tour on Android 15 only | Yes, but C works without it (36% instead of 40%) |
| 5 | Adopt the assurance programme, the five-version rule and the report section | Yes |
| 6 | First campaign on the published 0.39 | Yes; decide when 0.39 is out |
| 7 | Protect `main`, after the gate is proved | Yes. You change the settings |
| 8 | Do you use the universal simulator app from the release page? | If not, it could be dropped later |
| 9 | Look at the settings I could not read ([list](05-GITHUB-REQUIREMENTS.md#what-i-could-not-check)) | Please |
