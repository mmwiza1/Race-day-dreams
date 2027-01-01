# Record of assessments, decisions and deferrals

Newest first. Nothing is deleted. Rules: [WHEN_TO_RECOMMEND.md](WHEN_TO_RECOMMEND.md).

## Now

| | |
| --- | --- |
| Last comprehensive assurance | [Campaign 001](campaign-001/README.md), on **0.39.0**, accepted 29 December 2026 |
| Published app versions since | **5 of 5** |
| Assessment | [Done for 0.44.0](ASSESSMENT_0_44.md): campaign 002 recommended, **deferred by the owner** until the GPS corrections are delivered and verified on real phones |
| Open | [The one list](OUTSTANDING.md) |

## Entries

### 1 January 2027 — campaign 002 deferred at 0.44.0

- **Cycles since the last campaign:** 5.
- **Decision, in the owner's words:** "Defer Assurance Campaign 002 until after the GPS reliability remediation has been delivered and physically verified." The [proposed scope](ASSESSMENT_0_44.md#proposed-scope) and every line of [OUTSTANDING.md](OUTSTANDING.md) are kept.
- **GPS:** issue #54 and REL-04 stay open. Evidence from real use is still being collected. No correction is authorised yet, and none may be made on a guess.
- **What stays unverified, and what that could cause:** how coaching, watch workouts, the Wiki and journeys work together, long plans, and the teaching, which no qualified coach has read. Faults there could reach an athlete first.
- **Checks that must still happen meanwhile:** full suites, run or proved, the signed update and real pictures of changed pages with every release.
- **Look again at:** the GPS corrections, once published and verified on real phones.
- **Ask earlier only if:** a [sign in the rules](WHEN_TO_RECOMMEND.md#recommend-earlier-when) appears that is not already in the assessment.

### 1 January 2027 — assessment after five versions

- **Recommended:** campaign 002 on the published 0.44.0-test1 / 62, before new features, opening only changed and never opened pages. [Reasons, scope and cost](ASSESSMENT_0_44.md).
- **Decision:** deferred the same day, see above. Nothing was started.

### 1 January 2027 — 0.44.0-test1 published

- **Result:** 45 of 45 requirements done. [Evidence](../dream-route-0.44/PUBLICATION_EVIDENCE.md). The rehearsal was done before the merge.
- **Narrowed:** OUT-02, the Dream Route card was seen on the iPhone in light; OUT-11, the Wiki home with the largest text. Dark, large text and the other pages stay open.
- **New:** OUT-14, a course map that can stay empty for a moment the first time.
- **Open:** every check with a real watch or phone; OUT-09; OUT-10 to OUT-13.

### 31 December 2026 — the owner accepts 0.43 and closes it

- **Closed with proof:** C1-30, [second look at the picture](../exercise-wiki-0.43/ARTWORK.md); OUT-08, [real pictures of the watch workout pages](../exercise-wiki-0.43/PICTURES.md#watch-workouts-out-08). PR #136 is integrated: [its record](../exercise-artwork/wiki-043/ORIGIN.md).
- **Kept open:** OUT-09, although the Android backup button is accepted; OUT-10 to OUT-13 and REL-05, new lines; every phone and watch check, GPS issue #54 included; C1-09 stays deferred.
- **Decided:** the teaching is a workstream of [campaign 002](CAMPAIGN_002.md). A [list before "ready"](../DEVELOPMENT_WORKFLOW.md#before-a-pull-request-is-marked-ready). The rehearsal is a line of every release's requirement list; that of 0.43 was missed.

### 31 December 2026 — 0.43.0-test1 published

- **Result:** 51 of 51 requirements done, C1-30 among them. [Evidence](../exercise-wiki-0.43/PUBLICATION_EVIDENCE.md).
- **Closed:** OUT-08, the watch workout pages were seen in the running app, on the Android emulator and the iPhone simulator. [Pictures](../exercise-wiki-0.43/PICTURES.md).
- **Open:** OUT-09, memory growth and the 128 MB limit; every check with a real watch or phone; one Android 9 test that failed once with a disk error (REL-03).
- **Assurance:** no campaign advised now. The watch check first; the full assessment after the next version. The owner decides.

### 31 December 2026 — 0.42.0-test1 published

- **Result:** 54 of 56 requirements done, C1-05, C1-08 and C1-20 among them. C1-09 and C1-30 deferred by the owner. [Evidence](../connected-workouts-0.42/PUBLICATION_EVIDENCE.md).
- **Corrected the same day, after the owner's questions:** 53 of 56. C1-20 is only partly solved: OUT-09.
- **Open:** every check with a real watch or phone (G1 to G10 first); OUT-08, the new pages were not seen on a device; OUT-09, large backups.
- **Assurance:** no campaign advised now. First the watch check; then a small check of coaching and storage after two or three weeks of real use. The owner decides.

### 30 December 2026 — 0.41.0-test1 published

- **Result:** nine of the ten findings planned for 0.41 corrected (C1-01, 02, 03, 07, 15, 16, 27, 28, 33). **C1-05 was missed**: nothing was changed for a first 5K. It was noticed after publication. [Evidence](../adaptive-coaching-0.41/PUBLICATION_EVIDENCE.md).
- **Closed:** OUT-01, a failed read is tried again and the climbing test passed (the first cause is not proven); OUT-03, the treadmill form on iPhone (run 52805290872); OUT-06, a run without distance (run 52815955331).
- **Open:** OUT-07, the first 5K plan; OUT-02, only the Dream Route card on iPhone; every phone check.
- **Assurance:** no full campaign now. A small one for coaching and storage after 0.42. The owner decides.

### 30 December 2026 — owner's decisions at the close of 0.40

- **GPS before a public release:** 2 % normally; 2 % while saving power, with 3 % as the provisional limit. Measured courses first, watches second. Continuity, locked screen, honest gaps and no lost runs count as much as distance. Repeated runs on real phones.
  [Criteria](OUTSTANDING.md#before-any-public-release).
- **Dream Route:** four improvements kept for later, O-18 to O-21 in [opportunities](OPPORTUNITIES.md). They do not hold up 0.40.
- **Release pictures check:** watched over the next five published versions. [Table](OUTSTANDING.md#being-watched).
- **Limits stay:** missing iPhone pictures and unseen charts are not completed visual assurance.
- **Approved:** pull request #130 may be merged, without an app release. 0.41 waits for the owner's prompt.

### 30 December 2026 — 0.40 approved, with what stays open

- **Decision:** the owner approved 0.40, subject to the outstanding checks. They are now in one list, [OUTSTANDING.md](OUTSTANDING.md).
- **Required before any public release:** GPS recording on real phones, normally and while saving power (REL-04).
- **Pull request #125:** closed without merging; everything in it had come to `main` with #126.
- **Release pictures:** the gate now refuses pictures that are really outdated. [Rule](../TESTING_AND_ASSURANCE.md#the-release-pictures).

### 30 December 2026 — 0.40.0-test1 published

- **Result:** all 27 findings planned for 0.40 corrected; states and proof in [0.40](../reliability-0.40/README.md). [Evidence](../reliability-0.40/PUBLICATION_EVIDENCE.md). `campaign-001/FINDINGS.md` keeps its words of the campaign.
- **C1-34:** cause shown and guarded, with a test. Not tried with VoiceOver on a real phone.
- **Open:** one climbing test failed once, cause not known; the phone checklist; the owner's word on protecting `main`.

### 29 December 2026 — campaign 001 accepted and closed

- **Decision:** accepted as the basis for the next cycle, with its evidence limits. The count of published versions starts again at 0.
- **Raised:** C1-34, the iPhone app closing while something reads its screen, from medium to high. For someone who depends on VoiceOver it is a barrier. It stays open until the cause is shown.
- **Kept open:** the restore of a full history on iPhone; everything on the [phone checklist](campaign-001/DEVICE_CHECKLIST.md). Checks that delete data now advise throwaway data.
- **Approved:** the walk workflow changes stay; reuse of the iPhone test app; outside build steps pinned to exact commits; `main` protected by the release gate without a second reviewer; the scope of 0.40.
- **Raw files, looked at again:** 263 files, 33 MB, and one small download. Only invented athletes, emulator pages and logs; a new search of all text and picture data found no key, address, account or place. The squash
  leaves them out of `main`. They stay reachable through the branch and pull request #124; history was not rewritten. Safeguards: `.gitignore`, and a test in every pull request that refuses raw output and files over 5 MB.

### 29 December 2026 — campaign 001 finished, waiting for review

- **Result:** [summary](campaign-001/SUMMARY.md). Nothing critical, and at that time nothing high (C1-34 was raised later, see above). What stays unverified is named there.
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
