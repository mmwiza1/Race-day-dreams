# Record of assessments, decisions and deferrals

Newest first. Nothing is deleted. Rules: [WHEN_TO_RECOMMEND.md](WHEN_TO_RECOMMEND.md).

## Now

| | |
| --- | --- |
| Last comprehensive assurance | Post-0.35 audit with checkpoint 20I, on **0.35.0**, December 2026 |
| Published app versions since | **5 of 5**: 0.35.1, 0.36.0, 0.37.0, 0.38.0, 0.39.0 |
| Assessment | [Made for 0.39.0](ASSESSMENT_0_39.md). [Campaign 001](campaign-001/README.md) on 0.39.0 is finished; its report waits for the owner |
| Open deferrals | None |

## Entries

### 29 December 2026 — campaign 001 finished, waiting for review

- **Result:** [summary](campaign-001/SUMMARY.md). Nothing critical or high. What stays unverified is named there.
- **Asked of the owner:** the decisions in the [roadmap](campaign-001/ROADMAP.md#decisions-for-the-owner) and in [25K](campaign-001/25K-STRENGTH-REQUIREMENTS.md).
- **Next campaign:** assess after five more published versions. Advised earlier: a small one for coaching and storage after 0.42.

### 29 December 2026 — looking and using; reuse of the iPhone test app

- **Agreed:** the [four levels](../TESTING_AND_ASSURANCE.md#looking-and-using-four-levels) are permanent policy.
- **Approved for after the campaign:** V-1, reuse of the iPhone test app, with [seven conditions](VISUAL_VERIFICATION.md#proposals-and-the-owners-decision).
- **Backlog, next CI efficiency review:** V-2 (more iPhone pages in the ordinary tour) and V-3 (walks grouped by athlete).
- **Accident:** 263 raw files (33 MB) and one small download were committed on the campaign branch and removed again. They hold invented athletes and stock emulator pages only; no credentials, personal details or
  phone data were found in the text, the pictures or their hidden data. A trial squash merge brings none of them into `main`. **Merge pull request #124 only by squash.** GitHub keeps the old commits
  with the branch and the pull request. History was not rewritten.

### 29 December 2026 — campaign 001 approved

- **Decision:** the owner approved the full campaign on the published 0.39.0-test1 / 57, all ten checkpoints without stops between them, ending with a review. Nothing deferred.
- **Added the same day:** an assessment of the owner's strength requirements ([brief](campaign-001/BRIEF_SUPPLEMENT.md)), inside the same campaign.
- **Accepted limits:** no phone checks during the campaign; the owner does them on Android and may ask friends with iPhones.
- **Next count of five versions** starts after 0.39.0. The owner still decides about every campaign.

### 29 December 2026 — assessment after five versions

- **Recommended:** a full campaign on the published 0.39.0-test1 / 57, before new features. Reasons, scope and cost: [ASSESSMENT_0_39.md](ASSESSMENT_0_39.md).
- **Decision:** approved the same day, see above.

### 28 December 2026 — programme adopted by the owner

- **Decision:** the programme, the five-version rule and earlier recommendations are approved. The **published 0.39** is the recommended version for the first campaign. Corrections would go into 0.40.
- **Still needs the owner:** the final word on version, scope, time and phone checks, after 0.39 is published. Nothing starts by itself.
- **At 0.39, prepare:** the updated inventory, the modules proposed, expected machine and waiting time, what needs a phone, and what stays out of reach.
- **Until then:** every release keeps its full suites, run or proved, its signed update and its walks of changed pages.

## For a deferral, copy this

```text
### <date> — campaign deferred at <version>
- Cycles since the last campaign:
- Decision and reasons, in the owner's words:
- What stays unverified, and what that could cause:
- Checks that must still happen meanwhile:
- Look again at: <version, date or event>
- Ask earlier only if:
```
