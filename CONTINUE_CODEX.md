# Race Day Dreams — Codex continuation and recovery

## One-line resume prompt

`Read CONTINUE_CODEX.md and continue from the current repo state`

This file is a durable recovery procedure, not a frozen task list. Live repository state, the owner's latest explicit instructions, and `AGENTS.md` take precedence over historical notes. Do not assume a prior session's plan is still unfinished.

## Permanent validation reminder

Follow [docs/TESTING_AND_ASSURANCE.md](docs/TESTING_AND_ASSURANCE.md). Older checkpoints below that ask for full CI, another gate or a public simulator app describe their time, not the rules.

## Mandatory first steps — every resumed session

1. Read `AGENTS.md`, this file, the current user request, and relevant architecture/test/release documentation.
2. Inspect `git status --short --branch`, `git diff`, staged diff, recent `git log`, current branch/upstream, and actual remote `main`. Fetch safely. Check existing PRs, reviews, and CI for the active branch.
3. Determine what is already implemented, committed, pushed, tested, merged, or published. Inspect source and tests rather than trusting a previous summary or old SHA.
4. Identify the **latest owner-authorised unfinished task** from the current request and repository evidence. Do not invent a new release, revive archived tasks, or repeat completed work.
5. Preserve valid uncommitted and remote work. Do not reset, clean, overwrite unrelated edits, force-push, or rewrite history without explicit owner authorisation. If work is ambiguous or conflicting, explain the blocker before destructive action.
6. Continue from the smallest safe unfinished step, completing coherent implementation and regression tests. Keep an accurate progress checkpoint in this file if work must stop again.

## Draft recorded route · 0.45 integration only

See [PR 141 handover](docs/recorded-route-045/RECONCILIATION.md) and [approved design](docs/recorded-route-045/README.md). Shared presentation only. Keep draft, preserve #54 and REL-04, no Campaign 002 or release actions.
Implementation 69222cb. [Capture evidence and remaining checks](docs/recorded-route-045/EVIDENCE.md). Apple passed but the captured summary excludes the canvas. Android timed out. S080 inventory corrected locally. Keep the existing draft for 0.45.

## Current checkpoint — 0.44.0-test1 / 62 published

- Published and verified on 1 January 2027: PR #139, `3fd343aca`. Evidence: `docs/dream-route-0.44/PUBLICATION_EVIDENCE.md`. Marathon courses over many ordinary runs, the 2026 London line, landmarks. Database 29, backup 22.
- Owner, 31 December 2026: geography in proportion. A recognisable course is enough; approximate places are fine if marked so; distances and the counting of runs must be exact.
- **Owner, 1 January 2027:** campaign 002 is deferred until the GPS corrections are delivered and verified on real phones; its scope is kept in `docs/assurance/ASSESSMENT_0_44.md`. GPS issue #54 stays open while real evidence is collected. **Do not begin 0.45, GPS corrections, other features or the campaign without the owner's word.**
- Open: `docs/assurance/OUTSTANDING.md`. The next update test starts from 0.44.0.

## Previous checkpoint — 0.43.0-test1 / 61 published

- Published and verified on 31 December 2026: PR #137, `dbe45482e`. Evidence: `docs/exercise-wiki-0.43/PUBLICATION_EVIDENCE.md`. Articles for all 517 exercises, search by ability, six exercises, the Android backup button. Database 28, backup 21.
- Open: `docs/assurance/OUTSTANDING.md`, first the owner's watch check (G1 to G10).
- **Do not begin 0.44 without the owner's brief.** It needs its own `RECONCILIATION.md`, which the gate reads. The next update test starts from 0.43.0.
- Before a pull request is marked ready, go through [the list](docs/DEVELOPMENT_WORKFLOW.md#before-a-pull-request-is-marked-ready). Mark it ready first, then push the candidate. The rehearsal, missed in 0.43, is a line of `RECONCILIATION.md`.
- Codex PR #136 is integrated and closed: `docs/exercise-artwork/wiki-043/ORIGIN.md`. Decided for the next campaign: `docs/assurance/CAMPAIGN_002.md`.

## Previous checkpoint — 0.42.0-test1 / 60 published

- Published and verified on 31 December 2026: PR #133, `305a5ff0f`. Evidence: `docs/connected-workouts-0.42/PUBLICATION_EVIDENCE.md`. What was built: `docs/connected-workouts-0.42/README.md`. Database 28, backup 21.
- Open: `docs/assurance/OUTSTANDING.md`, first the owner's watch check (G1 to G10); then OUT-09, the Android app backup button holds the whole file in memory, and OUT-08, pictures of the new pages on a device.
- **Do not begin 0.43 without the owner's complete brief.** The next update test starts from 0.42.0.
- **Already decided for 0.43 (31 December 2026):**
  - OUT-09: the Android backup button copies the finished file in blocks; test its own path with large histories, interruption and storage failures. The deeper limit and the 128 MB ceiling stay in the register.
  - Draft PR #136 (Codex artwork): review the replacements for Overhead Dumbbell Lunge and Plank Hip Dip independently against the exercise definitions, written guides, muscle maps, quality notes and phone-size evidence.
    Integrate them if they pass, then close C1-30. Look at its five proposed picture improvements together with the Wiki text.
  - Do not remake pictures that are good enough. Missing exercises stay at a threshold of seven. No second exercise for another name or another way of measuring.
  - Real screenshots of the main new pages, those of 0.42 included (OUT-08).
- A new release needs its own `RECONCILIATION.md`, which the gate reads.

## Previous checkpoint — 0.41.0-test1 / 59 published

- Published and verified on 30 December 2026: PR #131, `e6ee48666`. Evidence: `docs/adaptive-coaching-0.41/PUBLICATION_EVIDENCE.md`. What was built: `docs/adaptive-coaching-0.41/README.md`. Database 27, backup 20.
- C1-05, missed in 0.41, was done in 0.42.

## Previous checkpoint — 0.40.0-test1 / 58 published

- Published and verified on 30 December 2026: PRs #126 and #127, `99c0648a8`. Evidence, and how to avoid the stopped first publication: `docs/reliability-0.40/PUBLICATION_EVIDENCE.md`. Findings: `docs/reliability-0.40/README.md`.
- Scope and order of 0.41: `docs/reliability-0.40/ROADMAP.md`. It also takes the unfinished-work notice that is not read again after a failure.
- **What is still open, in one list:** `docs/assurance/OUTSTANDING.md`. GPS on real phones, also while saving power, is required before any public release.
- The gate checks the release pictures (PR #130). Fill in its table in `OUTSTANDING.md` for each of the next five published versions. PR #125 is closed, not merged.
- With the owner: protecting `main` (`docs/assurance/GITHUB_SETTINGS.md`), the phone checklist.
- The next update test starts from 0.40.0.

## Previous checkpoint — campaign 001 closed; CI piece, then 0.40

- The owner's [brief](docs/reliability-0.40/BRIEF.md) of 29 December 2026, checkpoints A to J, in order: A closes campaign 001 (PR #124, squash only); B is the CI piece (`docs/assurance/VISUAL_VERIFICATION.md`, V-1; pinned
  build steps; `main` protected); C to J are 0.40. **Do not begin 0.41 without the owner's word.**
- Findings, each with its release and condition for closing: `docs/assurance/campaign-001/FINDINGS.md`. Releases: `docs/assurance/campaign-001/ROADMAP.md`.
- C1-34 is **high** and is not closed by "it did not come back". C1-31 comes with it.
- Leave PR #114 alone. Stage 2 stays observation only.

## Previous checkpoint — 0.39.0-test1 / 57 published

- Published and verified on 29 December 2026: PR #122, `25f148265`. Evidence: `docs/technical-maturity-0.39/PUBLICATION_EVIDENCE.md`.
- ARCH-03, ARCH-04, ARCH-05 and SEC-01 are resolved. **REL-03 only in part:** `25D-RELIABILITY.md` says what is still unknown.
- Five versions since the last audit: `docs/assurance/ASSESSMENT_0_39.md` recommended a full campaign on the published 0.39, which the owner approved.
- For the next release: the update test must start from 0.39.0. A new shrinker or compiler version needs the optimised Android 15 tests, not only a build.

## Previous checkpoint — CI rationalisation, Stage 1 complete

- PR #121 (28 December 2026) applies option C, Stage 1. Rules: `docs/TESTING_AND_ASSURANCE.md`. Proof and limits: `docs/testing-strategy/15-STAGE_1_VALIDATION.md`. **Do not begin 0.39 without the
  owner's approval.** No app code or version changed; 0.38.0-test1 / 56 stays the published build.
- One plan (`validation-plan.py`), one `Release gate`, results kept per job (`test-evidence.py`). A new script or folder must be classified there, or everything runs.
- Documents start no app tests. A tool change starts only the checks that use it; tell the owner why before using emulators or Macs.
- **During 0.39:** save the Stage 2 table of every ready run (observation only; it must not skip anything), correct the two unreliable tests in
  `docs/testing-strategy/04-FAILURE-HISTORY.md`, and update
  `docs/assurance/INVENTORY.md`.
- **At the 0.39 publication:** use `docs/assurance/RELEASE_REPORT_TEMPLATE.md`; check that the simulator app is absent and both iPhone files are present; confirm that file promotion worked. It is the
  fifth version since the 0.35.0 audit, so recommend the assessment (`docs/assurance/WHEN_TO_RECOMMEND.md`).
- `main` has no branch protection. The owner's steps are in `docs/assurance/GITHUB_SETTINGS.md`.
- Runner minutes: use `scripts/ci-report.py`, which counts each job once.

## Previous checkpoint — 0.38.0-test1 / 56 published

- 0.38, checkpoints 24A to 24H, is complete. PR #118, release commit `00788c617`, built from `521ddf33f`. Evidence:
  `docs/usability-0.38/PUBLICATION_EVIDENCE.md`. **Do not begin 0.39 without the owner's approval.**
- `docs/usability-0.38/24G-ASSURANCE.md` has the 15-finding matrix, before-and-after pictures, form checks and known gaps.
- Forms: use the shared fields and the rules in `docs/UI_DESIGN_STANDARDS.md`. `FormStandardTest`, `PlainWordsTest` and `PageTitleTest` enforce them.
- `scripts/audit/walks/u38.txt` and `u38b.txt` take the same pictures of 0.37 and 0.38. Run the workflow "Product audit walks".
- For the next release: put the 0.38 checksums in `scripts/audit/published.sha256`; seed a remembered coaching note in `UpgradePathTest`; before the
  first full run, search the Android and iPhone tests for any wording, class or page that changed.
- PR #114 (Codex's showcase) stays separate. `docs/usability-0.38/SHOWCASE_COORDINATION.md` lists what 0.38 changes for it.

## Earlier checkpoint — 0.37.0-test1 / 55 published

- 0.37, checkpoints 23A to 23G, is complete. PR #116, release commit `4e59b4723`, built from `00fbe6920`. Evidence:
  `docs/hybrid-coaching-0.37/PUBLICATION_EVIDENCE.md`.
- `docs/hybrid-coaching-0.37/23A-INVESTIGATION.md` maps the planners and reproduces COACH-01 to 04, DATA-01, UX-02 and NAV-03.
- `docs/hybrid-coaching-0.37/23B-RESEARCH-AND-POLICY.md` decides the rules and the pass marks. Extend the existing planners and `HybridCoordination`;
  never add a second generator, a score or a combined workload number.
- Compare before and after with `SeasonAssurance037Test` (`SEASON_OUT` writes the tables). The 0.36 results are in `data/before/`.
- 23C is done: `23C-COORDINATION.md`. Notes can now offer a change (`CheckInCoordinator.acceptAdvice`), stored like a check-in change with
  `advice` instead of `checkInId`: database 26, backup 19. A new install runs `onCreate`, so every migration must be added there too.
- 23D is done: `23D-SEASON-AND-HYROX.md`; its rules are checks in `SeasonAssurance037Test`.
- 23E is done: `23E-ADHERENCE-AND-EXPLANATIONS.md`. Every "planned or done" figure goes through `PlanSchedule`; never compare runs with the current plan alone.
- 23F is done: `23F-ASSURANCE.md` has the comparison, weaker results, journeys, speed, walks and the seven-finding matrix. Walk `r37` in
  `scripts/audit/walks`, `scripts/audit/season_charts.py` for the charts, a whole season on real storage in `CarryOver030Test`.
- For the next release: seed a change accepted from a weekly note in `UpgradePathTest`. 0.36 could not hold one, so the 0.37 update did not carry it.
- PR #114 (Codex's showcase) stays separate. `docs/hybrid-coaching-0.37/SHOWCASE_COORDINATION.md` lists what 0.37 changes for it.

## Earlier checkpoint — 0.36.0-test1 / 54 published

- 0.36, checkpoints 22A to 22G, is complete. PR #113, release commit `9c591a842`, built from `6262e8af7`. Evidence:
  `docs/programme-intelligence-0.36/PUBLICATION_EVIDENCE.md`.
- **GitHub Showcase Coordination — Codex PR #114:** `docs/programme-intelligence-0.36/SHOWCASE_COORDINATION.md` lists what 0.36 changes for the
  showcase, new pictures and what to keep. PR #114 is reviewed by Codex and the owner; nobody else merges, closes or edits it. Keep its
  presentation structure in later releases, describe only the latest published build as released, and mark planned work as planned.
- Start with `docs/programme-intelligence-0.36/`. `22A-INVESTIGATION.md` has the consumer map, the baselines and the target: one programme type and
  store, one generator, one session composer, one time estimate, and older blocks converted once with their originals kept.
- Findings in scope: ARCH-02, COACH-05, UX-05, UX-03, UX-04, UI-05, COACH-06, UX-11. All are resolved in `scripts/audit/resolutions.py`.
- The permanent signed-update data now holds a HYROX race and an older programme (`scripts/upgrade-fixture.json`, `UpgradePathTest`).
- `SessionLength036Test` with `SESSION_OUT_DIR` set writes every maker's minutes at every length; compare with the 0.35.1 table in `data/`.
- Recorded for later, not to be built now: iPhone history filters (0.38) and an Exercise Wiki (proposed 0.41), in the audit's `ROADMAP.md`.
- `22B-RESEARCH-AND-POLICY.md` decides session length, set limits, the time model and the pass marks. Do not raise a set limit to reach a length.
- `22C-ONE-ARCHITECTURE.md`: one programme type, generator, composer and time estimate. Older blocks are converted when the app opens or restores;
  their originals stay readable. `OneProgrammeArchitecture036Test` fails if released code can create an older block again. Never add a second route.
- Tests seed older blocks with `OlderGymBlocks` (shared storage tests and Android tests), and build a current programme with `StrengthFixtures`.
- `22D-EXERCISE-SELECTION.md`: beginner pulling, reviewed partial alternatives, goals a plan leaves out, length rules for conditioning and HYROX.
- `22E-CREATION-AND-GYM-NOW.md`: Gym Now leads with the likeliest choice, forms start from `SuggestedSetup`, and the preview opens with `ProgrammeOverview`.
  One name for each action. Reuse those names in tests, walks and Swift.
- Upgrade check: `scripts/upgrade-snapshot.py` proves an older block becomes the same programme, session by session. A HYROX race is seeded too.
- Assurance: `Assurance036Test` (180 programmes, `ASSURANCE_OUT` writes tables), `Timings036Test`, `AuditSeason035Test` (`AUDIT_GYM_MINUTES`),
  and walk `r36` in `scripts/audit/walks`.
- `22F-ASSURANCE.md` has the comparison, the weaker results, the season scenario and speed. `EXAMPLE-WORKOUTS.md` is real generator output.
- Removing a screen that has a picture in `docs/screenshots`: also remove its name from `scripts/verify-dream-screenshots.py`, or Android fails after every test has passed.
- `CoachingScreenshotTest` runs only in the full checks, not in the focused Android run. After changing a label or the generator, run its strength
  tests on an emulator first. Without hardware acceleration three of them time out (0.35.1 does too): preparation, workout builder, future revision.

## Previous checkpoint — 0.35.1-test1 / 53 published

- 0.35.1, checkpoints 21A to 21E, is complete. PR #111, release commit `f078096b8`, built from `684f2404d`.
- Start with `docs/reliability-parity-0.35.1/`: `REMEDIATION.md`, `SCREEN_EVIDENCE.md`, `PARITY.md` and `PUBLICATION_EVIDENCE.md`.
- `docs/post-0.35-comprehensive-product-audit/FINDINGS.md` is the authoritative backlog: 34 resolved, 29 outstanding, 2 need a phone.
  `ROADMAP.md` gives the approved order. To record a change, add a line to `scripts/audit/resolutions.py` and run `scripts/audit/findings.py`.
- Permanent rules: "Assurance of screens, routes and data" in AGENTS.md. Tests must not depend on the weekday.

## Earlier checkpoint — 0.35.0-test1 / 52 published

- HYROX competition coaching, 19A–19H, is complete. PRs #107 and #108, release commit `b52f5b550`, built from `a080a7e6a`.
- Start with `docs/hyrox-0.35/`: `19A-RESEARCH-AND-POLICY.md`, `IMPLEMENTATION_PLAN.md`, `19H-SIMULATIONS.md`, `19H-VALIDATION.md` and
  `PUBLICATION_EVIDENCE.md`. Nothing further is authorised.
- One season, programme, workout store, best engine and run recorder. HYROX reads them; do not add a second of any.
- After 0.35 the owner plans a full product audit: `docs/hyrox-0.35/NEXT_AUDIT.md`. It is finished; see above.
- Shared *tests* must also compile for iPhone: use `Offsets.ofTotalSeconds(0)`, never `ZoneOffset.UTC`, which only exists on Android. Type-check
  tests as well as app code for iPhone after the last test is written.
- Pull requests test the signed update between two builds of the *same* source, so a schema change meets the published schema only on
  `main`. Before merging one, run `scripts/verify-signed-upgrade.sh` locally with the published APK and a release build, both re-signed with
  a throwaway key.
  The check waits until the app has read its data (0.36). Before that it could close a slow app first and never test a migration, so
  read the result: `added:` must name what the migration makes.
- A change of database or backup version needs the Android tests in `org.racedaydreams.data` and `portability` run locally first. The shared
  tests do not use Android's `BackupManager`.
- Mark the PR ready **before** the final push, or only the reduced checks run.
- Run the promotion rehearsal only after the whole Android run is complete, or it reports "nothing reusable".
- Installing on an emulator without hardware acceleration can take over ten minutes. Confirm the installed file is the new one before trusting a result.

## Previous checkpoint — 0.34.1-test1 / 51 published

- PR #105, release commit `230cc2bac`, built from `c17c8aa6f`. Evidence: `docs/conditioning-0.34/PUBLICATION_EVIDENCE_0_34_1.md`.
- Findings, evidence and readiness for HYROX: `docs/conditioning-0.34/ASSURANCE_0_34_1.md`.
- Significant new functionality adds a journey to `CriticalJourneysTest` with real storage (AGENTS.md).
- A block with a set length that ends early is stored as partly done, whatever the screen asks for (`GymExecutionEngine.endBlock`).
- Unexplained: one Compose crash on an API 28 emulator while a test screen closed; see "Open technical question" in the assurance report.
- Before the next storage change, add a structured workout and a saved structure to the signed update test's data.

## Previous checkpoint — 0.34.0-test1 / 50 published

- Conditioning and functional fitness, 18A–18G, are complete. PR #103, release commit `999fa5628`, built from `75ad43bb1`.
- Start with `docs/conditioning-0.34/`: `18A-RESEARCH-AND-POLICY.md`, `IMPLEMENTATION_PLAN.md`, `TIMERS.md`, `18F-SIMULATIONS.md`,
  `18G-VALIDATION.md` and `PUBLICATION_EVIDENCE.md`.
- One workout store, timer, personal-best engine and conditioning engine. Do not add a second of any of them.
- **Lessons:** test a new coaching path once with real storage; a stand-in hid a 0.33 storage limit (`RECENT_LIMIT`). When the backup version
  goes up, search tests for the new number used as a "future" version. After the Android run passes, a workflow commits refreshed
  screenshots to the branch: fetch before merging.
- A changed Android test makes `scripts/test-evidence.py` repeat the iPhone suite. `release-artifacts.py` already treats those files as
  unrelated, so the two could be aligned in a small separate change, if the owner wants it.
- Open: physical-phone checks (`TEST_BUILD.md`), USER-BUG-001, Android 17, Apple Health on a phone, the iPhone recording test stall, deferred
  pictures, cautious strength progression and two programme builders.
- **Nothing further is authorised.** 0.35 (HYROX) needs the owner's instruction.

## Previous checkpoint — 0.33.0-test1 / 49 published

- Strength goals and specialist coaching, 17A–17G, are complete. PR #101, release commit `f0396f210`, built from `6a08598be`.
- Start with `docs/strength-goals-0.33/`: `17A-RESEARCH-AND-ARCHITECTURE.md`, `IMPLEMENTATION_PLAN.md`, `17F-SIMULATIONS-AND-VALIDATION.md`
  and `PUBLICATION_EVIDENCE.md`.
- One goal model, one policy inside the existing builders, one progression engine. Do not add a second of any of them.
- First release published from reused files: `docs/release-engineering/BUILD_ONCE.md`.
- Open: physical-phone checks (`TEST_BUILD.md`), USER-BUG-001, Android 17, Apple Health on a phone, and the iPhone recording test stall
  (`docs/product-maturity-0.31/TEST_RELIABILITY_REGISTER.md`; look at the iOS 26 return control first).
- **Nothing further is authorised.** 0.34 (circuits, supersets, multi-metric logging) and 0.35 (HYROX) need the owner's instruction.

## Previous checkpoint — 0.32.0-test1 / 48 published

- **Finished.** Merged as `7be957244` (PR #98), published and verified 24 December 2026. Results, sizes and which tests were
  reused: `docs/health-intelligence-0.32/PUBLICATION_EVIDENCE.md`. No 0.32 work is left to build.
- **Release files are now built once** (after 0.32, no version change): `main` reuses the APK and iPhone files the pull request
  built. Rules: `docs/DEVELOPMENT_WORKFLOW.md`, "Reusing release files". Record: `docs/release-engineering/BUILD_ONCE.md`.
  The next release is the first real use, so run the rehearsal before merging it and read `release-ready` afterwards.
- Waiting on the owner: physical-phone checks (`TEST_BUILD.md`), the GitHub About text, and one correction on the old 0.31 page.
- **Lesson:** a renamed label breaks older on-screen tests. Search `app/src/androidTest`, `sharedUi/src/iosTest` and
  `iosApp/UITests` for every label a change removes, and run `scripts/test-android-gate.py`, before asking for the full checks.
- Not authorised: 0.33 strength goals, 0.34 circuits, 0.35 HYROX. USER-BUG-001 stays open until the owner's phone confirms it.

## Previous checkpoint — 0.31.1-test1 / 47 published

- **Finished.** Merged as `91bb10a61` (PR #96), published and verified 24 December 2026. Results, sizes and which tests were
  reused: `docs/catalogue-progress-0.31.1/PUBLICATION_EVIDENCE.md`. No 0.31.1 work is left to build.
- Waiting on the owner: physical-phone checks (`TEST_BUILD.md`),
  the GitHub About text, and one correction on the old 0.31 release page.
- Known: iPhone packaging sets the release time; the iPhone recording test can stall (cause unknown); five exercise pictures
  are held back and `landmine-clean-press` needs a new one. The notes below are the record of how it was built.

- The owner authorised 15A–15F together, with merge and publication of 0.31.1-test1 / 47 once the mandatory checks pass.
  Branch `feature/0.31.1-catalogue-progress`, one draft PR. Records are in `docs/catalogue-progress-0.31.1/`.
- **15A done:** all 170 pictures from PR #87 and PR #91 reviewed (`15A-REVIEW.md`, `artwork-review.tsv`). 161 accepted, 8
  corrected, 1 rejected. 134 of 135 new identities go in; `landmine-clean-press` waits for a new picture.
- **Rule for 15B:** a new set-up of an existing exercise is a picture and instructions only, never a new logging choice.
- **15B done:** 516 exercises, 164 new pictures, coaching decisions and before/after simulation (`15B-INTEGRATION.md`). New
  code: `CatalogueAdditions0311`, `CatalogueCore0311`, `CatalogueFunctional0311`, `GenerationReview0311`,
  `TechniqueVariations`. Shared tests pass; Android device and native iPhone tests run in 15F.
- **15C built:** `15C-PROGRESS.md`. This week is the default period; PBs come only from `StrengthRecords.progression`.
- **15D built:** `15D-EFFICIENCY.md`. `scripts/test-evidence.py` replaces `ios-evidence.py`; `android.yml` reuses the Android suite on `main`.
- **15E built:** README rewritten and checked by `test-showcase.py`; release documentation rule in `AGENTS.md`. The repository's
  About text and topics cannot be changed from an agent session; the owner has the wording.
- **15F, next:** make the PR ready, let the full Android and iPhone suites pass on one commit, merge with a clean title and body,
  watch `main` reuse the evidence, sign, prove 46 → 47 and publish. Then write `PUBLICATION_EVIDENCE.md`.
- **Before pushing shared changes, run all three:** the shared Gradle tests, `sh scripts/test-domain.sh` (48 older suites that
  Gradle does not run) and the iPhone compile of `commonTest`. The first 0.31.1 candidate failed because the last two were missed.
- Not in scope: 0.32 health import, 0.33 strength goals, 0.34 circuits and multi-metric logging, 0.35 HYROX coaching.

## Earlier checkpoint — 0.31.0-test1 / 46 published and verified

- PR #90 merged as `4e55bf27d`; PR #93 (test evidence reuse, no app code) as `1608f3f6b`, **the published commit**. Run
  51389030750. The signed 45 → 46 update kept all 156 rows. `docs/product-maturity-0.31/PUBLICATION_EVIDENCE.md`.
- The owner does the checks in `PHYSICAL_DEVICE_ACCEPTANCE.md`.
- **Permanent:** a merge alone does not invalidate a passed test (`docs/DEVELOPMENT_WORKFLOW.md`, "Reusing test evidence").

### How 0.31 was built

- The owner approved 14C.2, 14D and 14E together, with merge and publication of 0.31.0-test1 / 46 once every release
  condition passes. No stop between checkpoints. Commits use `[skip ci]` until 14E.
- 14C.2 is built: `docs/product-maturity-0.31/WIDGET_IMPLEMENTATION.md` and `WIDGET_CONFIGURATION.md`.
- Never rename `SmallTrainingWidget`, `MediumTrainingWidget` or the iPhone kind `RaceDayDreamsTraining`.
- Page rules exist in Kotlin and Swift. Change both, then regenerate the shared cases (see the document).
- `tools/widget-preview/run.sh` draws the app's own widget code and compares it with the approved sheets.
- **Passed on `c2dc39ead`:** Android 9, 15 and 16, the optimised release, both iPhone files, 36 iPhone tests.
- 14D is built: `docs/product-maturity-0.31/QUALITY_OF_LIFE_PROPOSALS.md` (plate calculator, training words, gym grades).

### Checking iPhone code without a Mac

`bash scripts/check-ios-kotlin.sh`. It checks all four shared modules and their tests in two to three minutes; the first time it also downloads the compiler. Limits:
[docs/TESTING_AND_ASSURANCE.md](docs/TESTING_AND_ASSURANCE.md#what-the-linux-check-can-and-cannot-find). `:sharedUi:compileIosMainKotlinMetadata` is **skipped** on Linux, whatever older notes say.

### Still true from 14B

- Draft [PR #90](https://github.com/mmwiza1/Race-day-dreams/pull/90), branch `feature/0.31-product-maturity`, one PR
  for 14A to 14E, all commits `[skip ci]`. Version, schema (21) and backup format (15) unchanged.
- Read `docs/product-maturity-0.31/`: `CHECKPOINT_14B_REPORT.md` first, then `IMPLEMENTATION_PLAN.md`.
- On iPhone a text field needs `contentDescription` to have a spoken name; `text` semantics are ignored there.
- Shared now, so fix once: diagnostic storage (`DiagnosticStore`), the past-workout form
  (`HistoricalStrengthForm` rules, `SharedHistoricalStrengthForm` screen), run-detail sections
  (`SharedRunDetailSections`, `SharedStructuredRun`), live gym saving and session matching.
- An unusual Apple Health record is left out and counted; it must never fail the whole import.
- Android tests clear the database with `TestDatabase.reset`, never `deleteDatabase`. A new table must be listed
  in `scripts/upgrade-fixture.json`. A screen showing many days uses `sharedCalendarDays`.
- For 14E: the upgrade start-check proposal is in `TEST_RELIABILITY_REGISTER.md`.
- Codex's PR #87 (catalogue and artwork) is separate; leave it alone.

## Previous checkpoint — 0.30.0-test1 / 45 published and verified

- PR #86 merged as `25adabc31`; PR #88 (release notes only) as `07faa8469`, the published commit. `main` run
  51191177861 published the Latest Development Build after the signed 44 → 45 upgrade passed (68 rows, every
  preference and 2 diagnostic events kept, schema 20 → 21, 0 FK violations). APK `5fcaf77f…4bb0`,
  29,974,647 bytes, certificate `e7af758a…929d`. Full evidence:
  `docs/hybrid-coaching-0.30/PUBLICATION_EVIDENCE.md`; the report, register, policy decisions, architecture
  notes and simulations sit beside it.
- Outstanding: physical-device acceptance (`docs/hybrid-coaching-0.30/ACCEPTANCE_CHECKLISTS.md`) and all
  carried-over items (USER-BUG-001, Android 17, GPS permission, widgets, iOS widget distribution, device
  accessibility and performance, iOS recording recovery, Apple CI reliability debt). PA26-003 and PA26-004
  stay Mitigated.
- Before merging a release, run `python3 scripts/test-release-notes.py`: it renders the current notes.
- A schema or coaching-policy change needs the Android `data` package, the Java suites and
  `scripts/test-android-gate.py` run as well: each caught something here that the JVM tests did not.
- GitHub often has no free macOS runner; an Apple job cancelled with "not acquired by Runner" is re-run on the
  same commit.

## Previous checkpoint — 0.29.0-test1 / 44 published and verified

- PR #84 merged as `54ca736b9` (clean title, no skip marker); `main` run 50999568459 published the Latest
  Development Build after the signed 43 → 44 upgrade passed (65 rows, every preference and 6 diagnostic
  events kept, 0 FK violations). APK `28469741…d466`, 29,778,039 bytes, certificate `e7af758a…929d`.
  Full evidence: `docs/user-experience-0.29/PUBLICATION_EVIDENCE.md`.
- UX26-034 and UX26-022 are resolved. A 0.27 defect (corrected GPS runs regained old splits) is also fixed.
- Outstanding: physical-device acceptance (`docs/user-experience-0.29/ACCEPTANCE_CHECKLISTS.md`) and all
  carried-over items (USER-BUG-001, Android 17, GPS permission, widgets, iOS widget distribution, device
  accessibility and performance, iOS recording recovery, Apple CI reliability debt). PA26-003 and
  PA26-004 stay Mitigated.
- iOS UI tests scroll with `scrollOn` (a drag that ends at rest): a tap straight after a flick can be lost.
- Emulator notes: four long tests lock up Android's display process locally and must pass in CI. Use a
  fresh emulator per small group, `wm size 540x1200`, `wm density 210`, and do not compile meanwhile.
- **Next:** await owner device checks and instructions. Do not begin 0.30 without authorisation.

## Previous checkpoint — 0.28.0-test1 / 43 published and verified

- PR #82 merged as `989a306d9` (clean title, no skip marker); `main` run 50833562634 published the
  Latest Development Build after the signed 42 → 43 upgrade passed (45 rows, every preference kept,
  integrity ok, 0 FK violations). APK `d6d8eaa2…f2ac`, 29,728,887 bytes, certificate `e7af758a…929d`.
  Full evidence: `docs/strength-intelligence-0.28/PUBLICATION_EVIDENCE.md`.
- Outstanding: physical-device acceptance (`ACCEPTANCE_CHECKLISTS.md`) and all carried-over items
  (USER-BUG-001, Android 17, GPS permission, widgets, iOS widget distribution, device accessibility
  and performance, iOS recording recovery, Apple CI reliability debt — the dark recording UI test
  stalled twice on `main` before passing). PA26-003 and PA26-004 stay Mitigated.
- **Next:** await owner device checks and instructions. Do not begin 0.29 without authorisation.

## Previous checkpoint — 0.28 implementation and release validation

- Draft [PR #82](https://github.com/mmwiza1/Race-day-dreams/pull/82), branch
  `feature/0.28-strength-intelligence`, all commits `[skip ci]`. No version change, release CI,
  merge or publication until the owner approves after 11C.
- 11A complete: see `docs/strength-intelligence-0.28/REMEDIATION_REGISTER.md`. Rerun the duration
  simulation with `./gradlew :sharedDomain:jvmTest --tests '*StrengthIntelligence028SimulationTest*'`
  (output in `sharedDomain/build/strength028/`; copy to `docs/strength-intelligence-0.28/simulation/`).
- Decisions: `CONSIDER_INCREASE` always carries a load; repetition-first advice is HOLD.
  Authored programmes keep `StrengthWorkoutBudget` (its minutes are persisted and checked on load).
- 11B complete (UX26-011/014/015/021/024/032/033), see the register. Live corrections use new
  `SET_EDITED`/`SET_REMOVED` execution events (no schema change). Shared equipment labels live in
  `EquipmentChoices`. Instrumented tests added to `SharedGymNowCoordinatorTest` and `MoveDate028Test`.
- 11C complete: `docs/strength-intelligence-0.28/` holds IMPLEMENTATION_REPORT.md (results, simulation,
  compatibility), POLICY_DECISIONS.md, ACCEPTANCE_CHECKLISTS.md (device + release), screenshots/
  (12 emulator images, provenance in README). ARCHITECTURE.md has a 0.28 section.
- Not locally verifiable: iOS compile of `AppleGymScreen.kt` and `AppleExerciseLibrary.kt` (Linux
  skips Kotlin/Native) — release CI must cover them. Release APK size: measure in CI.
- Emulator: the API 28 AVD runs under software emulation (`ANDROID_I_WANT_MY_TCG=yes`, `-accel off`);
  long batches can trip the system watchdog. Run classes in small groups; keep the app installed
  (`-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true`) to pull screenshots.
- Owner authorised final validation, merge and publication. Review changes done: low-load
  progression trial after the repetition buffer, Q-Rope hammer curl and pressdown beginner-friendly,
  authored workouts display `WorkoutDuration`, correction-integrity tests (see report "Owner review").
- Version bumped to 0.28.0-test1 / 43 (Android, iOS plist, CI artifact names, RELEASE_0_28_0.md).
- Release CI (21 December) found a real UX26-032 defect: both storage layers refused a non-append
  set change, so live corrections failed on the app's per-command save. Fixed by the shared
  `GymExecution.setsContinue` rule and a per-execution set-row rewrite (Kotlin `SqliteGymExecutions`,
  Java `SqliteGymExecutionRepository`). Stale 0.27 load expectations (82 → 82.5, 41 → 42.5) and two
  test defects were corrected without removing assertions; see the report's "Release CI findings".
- Completed: release CI, merge and publication (see current checkpoint).

## Previous checkpoint — 0.27.0-test1 / 42 published and verified

- Published 2026-12-20 from `main` `32ddb0fc1` by run 50681465771; evidence in
  `docs/core-correctness-0.27/PUBLICATION_EVIDENCE.md` (APK SHA-256 `6580022f…a0`, certificate
  `e7af758a…929d`, non-debuggable, signed upgrade 41 → 42 passed with all data preserved).
- PR #79 merged as `6aea576d`; its squash message inherited `[skip ci]`, so docs checkpoint #80
  triggered publication. Always pass an explicit `commit_message` without `[skip ci]` when
  squash-merging a release PR.
- Owner items still open: physical-device checklist, USER-BUG-001, Android 17, widget device
  acceptance, iOS widget distribution, Apple CI UI-test reliability.
- Do not begin 0.28 without explicit owner authorisation.

## Previous checkpoint — 0.27 10A–10C complete, awaiting owner review

- Draft [PR #79](https://github.com/mmwiza1/Race-day-dreams/pull/79), branch `feature/0.27-core-functionality-correctness`. All checkpoints pushed with `[skip ci]`. No version change, release CI, merge or publication.
- Every allocated finding is implemented. See [docs/core-correctness-0.27/REMEDIATION_REGISTER.md](docs/core-correctness-0.27/REMEDIATION_REGISTER.md), [IMPLEMENTATION_REPORT.md](docs/core-correctness-0.27/IMPLEMENTATION_REPORT.md), [ACCEPTANCE_CHECKLISTS.md](docs/core-correctness-0.27/ACCEPTANCE_CHECKLISTS.md) and [screenshots](docs/core-correctness-0.27/screenshots/README.md).
- Local validation:
  - JVM: domain 921, storage 721, sharedUi 75, all green.
  - Targeted API 28 instrumentation green.
  - GymNowScreenTest was inconclusive on the software-emulated device (focus timeout, Compose race). It must pass in CI.
  - No iOS code was compiled. The file list is in the report.
- **Next authorised action:** none. Await owner approval, then bump to 0.27.0-test1 / 42, run full release CI, do the signed 41 → 42 upgrade, merge and publish. Do not begin 0.28.

## Previous checkpoint — 0.26.2-test1 / 41 published and verified

- [PR #76](https://github.com/mmwiza1/Race-day-dreams/pull/76) was squash-merged as `0a06aeaa995468023e14d85e558c51eeb516085b`. Its tree equals verified head `e529d81c85cc1e2f4542c649880564a827d674a5`. The [documentation-only publication checkpoint, PR #77](https://github.com/mmwiza1/Race-day-dreams/pull/77), started the normal pipeline on `edb1123adbc6b7e08d45fe4e281c5c4a8294c4cd` with identical production and test sources.
- The [Latest Development Build](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development) is 0.26.2-test1 / 41. [CI](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50426941990) passed Android API 28, 35 and 36, optimised API 35, Apple shared and all 25 XCTest cases, packaging and the authentic signed 40 → 41 upgrade. All 45 existing fixture rows and every preference survived. The downloaded APK is non-debuggable, 29,679,735 bytes, with SHA-256 `fe048d555f10430d5695734ad3f89f0ecab1c3df66b97f678d0bda883dbc07c0` and the pinned signing certificate. Versioned and latest APK and iOS pairs and the update manifest were verified.
- Both Android widget sizes rendered together on the API 28 launcher. The standard unsigned iOS IPA remains app-only. The optional WidgetKit extension compiled and embedded for both SDKs and requires App Group provisioning. Native iOS widget rendering, physical widget interaction and screen-reader verification remain outstanding. [Final validation and device checklists](docs/widgets-0.26.2/FINAL_VALIDATION.md) · [Launcher and Android previews](docs/widgets-0.26.2/screenshots/README.md)
- The widget workstream is closed. USER-BUG-001 remains open pending the owner’s Galaxy S24 evidence. Preserve audit PRs #72 and #73 and the 0.27–0.31 roadmap. Await explicit authorisation before opening 0.27 work.

## Published baseline — 0.26.1-test1 / 40 published and verified (awaiting owner device checks)

- **Published:** 0.26.1-test1 / versionCode 40 is the Latest Development Build (tag `development`, pre-release). It comes from main `b5c3d2de`, a squash of PR #74 locked to head `e5a55794`; its tree is identical to that head. The validated source is `8d92f779`; the bot commit `e5a55794` changes only `docs/screenshots`. The main publication run is 49683200431, attempt 3.
- **Verified on the downloaded artifacts:**
  - APK SHA-256 `e1186404…6279`, 29,625,366 bytes (+49,152, +0.166 % against 0.26.0; DEX +43,000, artwork and resources unchanged);
  - certificate `e7af758a…d929d`; non-debuggable;
  - latest alias byte-identical;
  - iOS simulator zip, iPhone zip and .ipa match their checksums and aliases;
  - authentic signed upgrade 39 → 40 passed: in place, uid and first-install time kept, 45 of 45 rows and every preference kept, integrity ok and 0 foreign-key violations, and version 40 launched without crashing.
- **Evidence:** [FINAL_VALIDATION_0.26.1.md](docs/health-connect-diagnostics-0.26.1/FINAL_VALIDATION_0.26.1.md). It also covers the 0.26.0 reproduction (the same-time heart-rate test fails on old code and passes now), CI cycles 1–2, and the single-job retries for infrastructure failures: Apple slow runner, emulator `adb root`, Maven HTTP 429, and one intermittent Strength screenshot assertion.
- **USER-BUG-001 stays OPEN.** The most probable root cause is the intolerant change-feed processor introduced in 0.21 (`28a75779`), where one valid instantaneous heart-rate record failed every incremental import. **It is not verified on the owner's Galaxy S24. Do not describe it as resolved** until [PHYSICAL_DEVICE_ACCEPTANCE.md](docs/health-connect-diagnostics-0.26.1/PHYSICAL_DEVICE_ACCEPTANCE.md) passes (checks 2–6 and 10–11).
- **Diagnostics:** shared standard plus Android sink, export format 4 with a `healthConnectSync` section, and a clear-history action. The rules for new features are in DIAGNOSTIC_ARCHITECTURE.md, "Rules for future features". Follow them whenever a feature is added or changed.
- **Limitations:** no Android 17 (API 37) emulator exists in CI, so API 37 is checked on the owner's device only. iPhone builds have no diagnostic history store yet.
- **Follow-ups (not done):**
  - make `CoachingScreenshotTest.capturesV3StrengthProgressionVolumeAndWorkload` wait for the section after a range change;
  - the CI infrastructure flakes listed in FINAL_VALIDATION §6.
- **Not done (by instruction):**
  - UX26-001 behaviour;
  - PA26-001/002/003/025/026/028;
  - coaching changes;
  - 0.27.
  - Audit PRs #72 and #73 are preserved unchanged.
- **Next authorised action:** none. Await the owner's Galaxy S24 verification before closing USER-BUG-001 or beginning 0.27. Earlier 0.25 and 0.26 owner checks remain outstanding (RELEASE_ACCEPTANCE_0.26.md).

## Previous checkpoint — 0.26.0-test1 / 39 published and verified (0.26 complete)

- **Published:** 0.26.0-test1 / versionCode 39 is the Latest Development Build, released from main `3ac6a252` (squash of PR #69, locked to head `cdaf3a03`; only `docs/` differs from the validated source `16c4ed25`). Publication run 49448212942: publish attempt 1 failed with an environmental HTTP 429 from Maven Central before publishing anything, and the rerun of only that job passed.
- **Verified on the downloaded artifacts:**
  - APK SHA-256 `49c4213d…077b`, 29,576,214 bytes (+471,442, +1.62 % against 0.25);
  - certificate `e7af758a…d929d`;
  - latest alias byte-identical;
  - iOS artifacts match their checksums and aliases;
  - authentic signed upgrade 38 → 39 passed, with uid and first install time kept, 45 of 45 rows kept, integrity ok and 0 foreign-key violations.
- **Evidence:** [PART_9G_VALIDATION.md](docs/workout-preparation-0.26/PART_9G_VALIDATION.md) §6.
- **Owner acceptance outstanding (not completed):**
  - Galaxy S24 and iPhone checklists, including TalkBack, VoiceOver and Dynamic Type;
  - restoring a backup actually produced by 0.25 on a device;
  - visual approval of the seven illustrations and the preparation screens;
  - unresolved 0.25 physical checks.
  - All are listed in [RELEASE_ACCEPTANCE_0.26.md](docs/workout-preparation-0.26/RELEASE_ACCEPTANCE_0.26.md).
- PR #70 remains the original artwork and research reference.

## Previous checkpoint — 0.26 Part 9G (completed)

- **Validated source:** `16c4ed25` on `feature/0.26-workout-preparation`, PR #69. Cycle 3 is green on every Android and Apple job (Android run 49437178916, Apple run 49437178826). The bot commit `c6a4d88a` touches only `docs/screenshots`. Evidence is in [PART_9G_VALIDATION.md](docs/workout-preparation-0.26/PART_9G_VALIDATION.md).
- **Next step if this is interrupted:** check whether PR #69 is merged into main.
  - If not merged: squash-merge it, locked to the head SHA. Its tree must equal the validated tree, with only `docs/` differing.
  - If merged: follow the main publication run. Then verify the published APK (SHA-256, certificate, version 0.26.0-test1 / 39, latest alias) and the iOS artifacts, and record them in PART_9G §6 through a `[skip ci]` documentation PR.
- **Owner checks still outstanding** (not completed; see [RELEASE_ACCEPTANCE_0.26.md](docs/workout-preparation-0.26/RELEASE_ACCEPTANCE_0.26.md)):
  - Galaxy S24 and iPhone physical checks;
  - TalkBack and VoiceOver;
  - restore of a backup actually produced by 0.25;
  - visual approval of the seven illustrations and the 9E screens.
- **Do not begin 0.27** without explicit authorisation.

## Previous checkpoint — 0.26 targeted catalogue integration staged for owner review (approved)

- Continue on [draft PR #69](https://github.com/mmwiza1/Race-day-dreams/pull/69), branch `feature/0.26-workout-preparation`. Verify its live head first. [Catalogue implementation and checks](docs/workout-preparation-0.26/CATALOGUE_INTEGRATION_IMPLEMENTATION.md)
- Seven entries from [PR #70](https://github.com/mmwiza1/Race-day-dreams/pull/70) bring the catalogue to 382. The approved technical scope covers explicit rower availability, duration-only rowing, metres per direction for Carioca and manual-only B-skip. Owner visual decisions remain open.
- Verified implementation commit `ad6e0c60d97c1e9c5f72c1112f378b92dfdf1917`. Local validation passed 892 shared domain tests, 712 shared storage tests, both shared UI unit-test variants, retained Java suites, schema and artwork audits, and Android app and test APK assembly. The iOS-specific metadata task was skipped by the Linux host.
- All three targeted API 28 instrumentation tests passed. Review the [seven Android cards and guides, anatomical maps, manual logging and preparation captures](docs/workout-preparation-0.26/catalogue-android-review/README.md). These are emulator Compose captures. The 18 earlier preparation captures are desktop renders.
- No comprehensive CI, version change, merge or publication. Keep the PR in draft and preserve the original artwork and research on PR #70.
- Stop before Part 9G. When authorised, use the [release checklist](docs/workout-preparation-0.26/RELEASE_ACCEPTANCE_0.26.md) for the exact-head full CI batch and signed 0.25 upgrade. Verify complete workout duration across preparation, working sets or running segments, rest and transitions. Carry forward all physical-device and accessibility findings.

## Previous checkpoint — 0.26 Parts 9E–9F complete (locally validated)

- **Branch and PR:** `feature/0.26-workout-preparation`, draft PR #69. All pushed with `[skip ci]`.
  - 9E: `302ce21f` (strength), `6c717177` (running and setting), `53c24200` (mobility shortcut).
  - 9F: `603c0519` (Quick share fix, warm-up rest, integration and backup tests, screenshots), followed by a docs commit.
- **Read first:** `docs/workout-preparation-0.26/PART_9E_IMPLEMENTATION.md`, `PART_9F_IMPLEMENTATION.md`, `RELEASE_ACCEPTANCE_0.26.md`, `FINDINGS_REGISTER.md` (section "Status after Parts 9E–9F").
- **Implemented:**
  - one preparation engine (`GymWarmup` deleted);
  - a shared `PreparationSection` on Gym Now and live workouts, planned runs, race day, Run Now (Android), and Settings on both platforms;
  - warm-up card **Use** and rest;
  - treadmill switch;
  - bounded progress persistence and cleanup;
  - optional mobility shortcut.
  - No schema change (v20). The catalogue stays at 375.
- **Local validation (passed):**
  - sharedDomain jvm: 888 tests;
  - sharedStorage jvm: 710 tests;
  - sharedUi: 129 tests;
  - `:domain:test`;
  - app and androidTest compile;
  - iOS metadata compile;
  - format check.
- **Not run:** Android instrumentation, Xcode build and tests, emulator, simulator and physical devices, screen readers.
  - Screenshots in `9e-screenshots/` are desktop JVM renders, not emulator captures. The desktop target was temporary and removed; the harness is kept as `Shots9E.kt.txt`.
- **No full CI, merge, version change or release.**
- **Owner decisions pending:**
  1. Integrate the PR #70 catalogue additions. Requirements are in PART_9F §9: B-skip guide-only, add `Equipment.ROWER`, Carioca distance-per-direction labels, 382 built-ins, artwork approval.
  2. Authorise Part 9G.
  3. Visual approval of the 9E screenshots.
- **Next:** wait for owner approval. Do not integrate PR #70 or start 9G without it.

## Previous checkpoint — 0.26 Parts 9B–9D complete (domain engine), approved

- **Branch and PR:** `feature/0.26-workout-preparation`, draft PR #69.
  - 9B `f8801e81`, 9C `5440c668`, 9D and docs in the following commit (see `git log`).
  - All pushed with `[skip ci]`.
- **Implemented** — shared, deterministic preparation in `sharedDomain/.../domain/preparation/`:
  - `Preparation.kt` — models.
  - `PreparationSuitability.kt` — 78 catalogue entries.
  - `PreparationPreferences.kt`:
    - the global preference (D-2);
    - the per-workout override;
    - progress with four states (D-4), stored as versioned strings in the settings table.
  - `RunningPreparation.kt` (9C) — built on the existing routines:
    - no duplicate jog with a warm-up segment;
    - strides at the end of the warm-up segment;
    - race items are separate (D-3).
  - `StrengthPreparation.kt` and `WarmUpSetPlanner.kt` (9D):
    - RAMP blocks within the `ProgrammeTime` reservation;
    - numeric ramps from planned load, then comparable history, with no effort rating needed (D-7);
    - qualitative ramps for settings, Q-Rope, bodyweight, timed and unknown configurations;
    - equipment labels and increments;
    - rest guidance.
  - `GymWarmup.kt` — the effort requirement was removed (D-7); the file was later deleted in 9E (single engine).
- **Docs** in `docs/workout-preparation-0.26/`:
  - `PART_9B/9C/9D_IMPLEMENTATION.md`;
  - `SIMULATION_RESULTS.md` (every U/R/S/A scenario with its status);
  - `representative-outputs.md`;
  - `CATALOGUE_INTEGRATION_CONTRACT.md` (D-5);
  - updated findings (F26-19…21 new), implementation plan (with 9E–9F requirements), architecture §12 and inventory;
  - `docs/strength-coaching-0.25/ANALYTICS_CONVENTIONS.md` §12.
- **Local validation (all passed):**
  - `:sharedDomain:jvmTest` (882 tests) and `allTests`;
  - preparation and (then) GymWarmup tests after the final changes;
  - `:domain:test` (Java suites) and `:sharedStorage:jvmTest`;
  - `:app:compileDebugKotlin` and `:app:compileDebugAndroidTestKotlin`;
  - `:sharedUi:compileIosMainKotlinMetadata`;
  - `scripts/format-code.py --check`.
- **Not run:** Android instrumentation, full Apple build and tests, physical devices. No UI exists yet.
- **No UI integration. No full CI, merge, version change or release.**
- **Open owner decision:** D-5 catalogue additions. The recommendation is A-march, A-skip, butt kicks, carioca and a rowing machine, as a separate Codex task.
- **Next:** wait for approval of Parts 9E–9F. Do not start production UI integration without it.

## Previous checkpoint — 0.26 Part 9A complete (investigation only), approved

- **Programme:** 0.26 Intelligent Workout Preparation. Branch `feature/0.26-workout-preparation`, draft PR #69. Baseline main `76c8db99` (0.25.0-test1 / 38).
- **First branch commit `1b77ae98`:** a cherry-pick of the 0.25 post-publication handover `a3031008`, which existed only on `feature/0.25-strength-coaching`. It brings the final 0.25 evidence (PART_8H_VALIDATION, RELEASE_ACCEPTANCE_0.25, findings, plan) to main with the 0.26 merge. The old branch was not modified.
- **Documentation:** all in `docs/workout-preparation-0.26/`:
  - `PART_9A_INVESTIGATION.md` — inventory with source references;
  - `PREPARATION_RESEARCH.md` — evidence and sources;
  - `PREPARATION_ARCHITECTURE.md` — proposal;
  - `CATALOGUE_SUITABILITY_INVENTORY.md` with `catalogue-preparation-suitability.csv`;
  - `PREPARATION_SIMULATION_PLAN.md`;
  - `FINDINGS_REGISTER.md` (F26-01…F26-18 plus the preserved 0.25 items);
  - `IMPLEMENTATION_PLAN.md` (9B–9G and owner decisions D-1…D-8).
- **Key conclusions:**
  - Warm-up sets already exist (`SetEntry.warmUp`) and are excluded from every analytic.
  - Running warm-up distance is already inside planned km.
  - Preparation routines never create activities.
  - **No schema change is needed.**
  - What is missing is a deterministic, shared, context-aware preparation engine, the Quick / Standard / Extended / Skip choice, strength general warm-up content (time is already reserved in `ProgrammeTime`), and broader, equipment-aware ramp sets.
  - Do not add new routine IDs: backup restore rejects unknown IDs (F26-11).
- **No production code was changed. No CI, merge, version change or release.**
- **Next (historical):** Part 9A and decisions D-1…D-8 were approved with Prompt 2.

## Previous checkpoint — 0.25.0-test1 / 38 published and verified (Part 8H complete)

- **Release:** 0.25.0-test1 / versionCode 38 (iOS 0.25.0 build 38) is the Latest Development Build (release `development`, id 422624610). No stable tag was created.
- **Merge:** PR #67 was squash-merged as main `76c8db99`, locked to head `bd2515e9`. Main's tree equals that head's tree. The validated application source is `ac491c48`; only `docs/` differs.
- **CI:**
  - Pre-merge, on `ac491c48`: runs 49179203767 and 49179203742. Apple shared passed on attempt 2 after a simulator-slowness failure; the analysis is in the evidence file.
  - Publication: main run 49199505938, everything green first time.
- **Published APK:**
  - SHA-256 `024575d2313c1869b6173ec4b0a7bec97c644308d64e92ca29a4241dfe0b9382`, 29,104,772 bytes;
  - certificate `e7af758a…929d` (the pin);
  - the versioned and `latest-test` downloads are byte-identical;
  - it is the same file that passed the authentic signed upgrade 37 → 38: uid and first-install time kept, 70 tables and 45 rows preserved, integrity ok, 0 foreign-key violations.
- **Evidence:** [PART_8H_VALIDATION.md](docs/strength-coaching-0.25/PART_8H_VALIDATION.md) and [RELEASE_ACCEPTANCE_0.25.md](docs/strength-coaching-0.25/RELEASE_ACCEPTANCE_0.25.md).
- **Outstanding, not blocking this development build:**
  - Galaxy S24 and iPhone physical checks, including TalkBack, VoiceOver, Dynamic Type and large-history responsiveness (F25-22, F25-33);
  - owner visual approval of the 68 illustrations and 37 analytics screenshots;
  - F25-19: 11/11 passes so far, target 20.
- **PR #68** (Codex exercise preparation) is preserved, open and in draft.
- **Next:** no further work is authorised. Wait for the owner's next instruction (0.26 planning, or acting on physical-device or visual review results).

## Previous checkpoint — 0.25 Parts 8G.1 and 8G.2 complete for owner review (approved)

- **Branch:** `feature/0.25-strength-coaching`, draft PR #67.
- **8G commits:** `8826b93a`, `1a9685c2`, `4575c8c6`, `903130dc`, `6076762c`, `25686ed7`, `93dc322e`, `d87e40bf`, `4aec9ad9`, plus the documentation commit. All use `[skip ci]`.
- **Unchanged:** main and published 0.24.0-test1 / 37. No CI, merge, version change or schema change.
- **Start here:**
  - [8G record](docs/strength-coaching-0.25/PART_8G_IMPLEMENTATION.md);
  - [8H acceptance matrix and device checklists](docs/strength-coaching-0.25/RELEASE_ACCEPTANCE_0.25.md);
  - [findings](docs/strength-coaching-0.25/FINDINGS_REGISTER.md).
- **Delivered:**
  - one PB rule everywhere (F25-31);
  - analytics snapshot built off the main thread above 600 sets (F25-33; 12,480 sets: 35 → 7 ms desktop);
  - missed-session advice (F25-13);
  - one progression evidence rule (F25-23);
  - home press and bodyweight upper-back work (F25-27/28);
  - short-session core and single-leg coverage;
  - evidence-based lighter week;
  - Gym Now arms;
  - iOS historical PBs (F25-20) and persisted past-workout draft (F25-21).
- **Found and fixed:** an iOS build blocker from 8E.3 (F25-35, missing `JvmOverloads` import).
- **Local verification:**
  - `:sharedUi:compileIosMainKotlinMetadata` (corrected in 0.31: this is skipped on Linux and checks nothing).
  - Tests: shared domain 858, storage 708, shared UI 64, zero failures.
  - Java suites, Android app and androidTest compile, and format all pass.
- **Not run:** instrumented tests (including the F25-19 fix), the native iOS build and tests, and physical devices. All are listed in the acceptance file.
- **Next authorised action:** none. Wait for owner approval before Part 8H, CI, merge or publication.

## Previous checkpoint — 0.25 Parts 8F.2–8F.4 complete for owner review (approved)

- **Branch:** `feature/0.25-strength-coaching`, draft PR #67.
- **Commits:** `2d9a49c5` (shared models) and `15ef1669` (screens), followed by the 8F review and
  verification commit. All use `[skip ci]`.
- **Unchanged:** main and published 0.24.0-test1 / 37. No CI, merge or version change.
- **Start here:** [8F implementation and metric inventory](docs/strength-coaching-0.25/PART_8F_IMPLEMENTATION.md),
  [screenshot package](docs/strength-coaching-0.25/8f-screenshots/),
  [findings](docs/strength-coaching-0.25/FINDINGS_REGISTER.md) (F25-24 resolved in draft; new F25-31–34),
  [conventions §11](docs/strength-coaching-0.25/ANALYTICS_CONVENTIONS.md).
- **Delivered:**
  - **Strength tab:** action-first dashboard with the next session, report KPIs and the 23-region muscle map, training notes, recent PBs and recent workouts.
  - **Progress → Strength:** six reporting periods, trend chart, progression, PB history, volume by exercise, muscle training and movement balance.
  - **Exercise detail:** "PBs" became "Progress", with adaptive per-exercise analytics plus the record log.
  - **Deep links:** Android `exercise/{id}?section=Progress`; iOS `IosRoute.ExerciseProgress`.
- **Local verification:**
  - shared domain 837, shared UI 55, storage 708 tests, zero failures;
  - coaching simulation baseline unchanged;
  - format and artwork checks pass;
  - Android app and instrumented sources compile.
- **Not run:** instrumented tests (no emulator) and iOS compilation (no Xcode). Both are in 8H; see F25-32.
- **Benchmark (12,480 sets):** snapshot 23 ms, range switch 2–20 ms, exercise page 2 ms, in `analytics-benchmark.txt`.
- **Desktop render target:** temporary and never committed. To re-render, add `jvm('desktop')` to `sharedUi/build.gradle` and restore the harness from `Shots8F.kt.txt`. Desktop actuals are needed for `applicationIoDispatcher` and `ConfiguredGuidanceArtwork`.
- **Next authorised action:** none. Wait for owner approval of 8F before Part 8G, the remaining coaching remediation or 8H.

## Previous checkpoint — 0.25 Part 8E.3 staged for owner visual review

- **Primary:** `feature/0.25-strength-coaching`, draft PR #67. Implementation checkpoint
  `7f789aacc310d4e0ac0159e91ac3bd1242ca2896`. Prepared source remains in draft PR #68 at
  `a5e82f6fe20935e7ca27760680c39670363bd9de`. Main and published 0.24.0-test1 / 37 stay unchanged.
- **Start here:** [8E.3 implementation](docs/strength-coaching-0.25/PART_8E_IMPLEMENTATION.md),
  [owner artwork package](docs/strength-coaching-0.25/8e-artwork-review/README.md),
  [findings register](docs/strength-coaching-0.25/FINDINGS_REGISTER.md), and
  [implementation plan](docs/strength-coaching-0.25/IMPLEMENTATION_PLAN.md).
- **Integrated:** 64 new IDs (49 mobility, 8 Q-Rope, 7 gym), 375 built-ins in total, 68 new WebPs.
  Five Overhead March configurations use the optional per-set field. Existing IDs, historical
  evidence, backup formats, version and database schema are unchanged.
- **F25-29:** shared logging, configured guide and illustration, saved-set editing and history.
  Unknown configurations stay unassigned. iOS manual historical PB entry/history and durable
  draft persistence remain the established Part 8G work (F25-20/F25-21).
- **F25-30:** Q-Rope and endless rope are independent equipment labels. Six of eight existing
  generic exercises have a verified Q-Rope alternative. Specialist exercises stay manual.
- **Local verification:** shared domain 821, shared storage 708, shared UI 55, zero failures.
  Android production and instrumented suites compile. Two focused API 28 configuration picker
  tests passed, with light and dark 200% text captures. The 8B–8D scenario baseline is unchanged,
  and 8E.3 adds five reviewed generation candidates. See the implementation record for platform
  test evidence and pending owner and device checks.
- **Still open:** owner visual approval of all 68 staged images. F25-13, F25-19, F25-23, F25-24,
  F25-27, F25-28, limited core and unilateral choices in short sessions, repetitive six-week
  structure, Gym Now arms focus, and iOS and physical acceptance are preserved for later work.
- **Next authorised action:** wait for explicit owner approval. Keep both PRs in draft. Do not
  start 8F.2–8F.4, 8G or 8H and do not merge or publish.

## Previous checkpoint — 0.25 Parts 8B, 8C (incl. 8F.1) and 8D complete

- **Published release:** 0.24.0-test1 / 37 from main `1f493bc9` (tag `development`). Unchanged.
- **Branch and PR:** `feature/0.25-strength-coaching`, draft PR #67 (target 0.25.0-test1 / 38). All
  commits `[skip ci]`; no CI, merge, version change or release. Codex's preparation package is on
  draft PR #68 (`feature/0.25-exercise-preparation`, `a5e82f6f`); it was reviewed read-only and
  nothing from it is integrated.
- **Commits:** 8B `016c530c`, `291c8633`; 8C/8F.1 `f8f38ee1`; 8D `75941d51`, `00e290b9`; docs and
  handover in the commit that updated this section.
- **Start here:** `docs/strength-coaching-0.25/PART_8B_8D_IMPLEMENTATION.md` (what changed, before/
  after simulations, ADRs, test results, limitations L-1…L-9). Then `FINDINGS_REGISTER.md`
  (statuses updated; new F25-27…F25-30), `ANALYTICS_CONVENTIONS.md`, `PART_8E_HANDOVER_CONTRACT.md`
  (rewritten for 8E.3, with the PR #68 incompatibilities in §6).
- **Owner decisions applied:** R-1/R-2/R-3; drop-set stages may hold records but are not extra
  working sets (3.1); 20-minute sessions with a time model (3.2); adductor work counts by recovery
  demand (3.3); adaptive lighter weeks (3.4); full direct set credit per region, indirect separate,
  never summed (3.5).
- **Key code:** `TrainingClassification` / `TrainingExposure` (8B); `StrengthSetFacts`,
  `StrengthRecords`, `StrengthAnalyticsEngine`, `ExerciseConfigurations` (8C); `ProgrammeSlots`,
  `ProgrammeTime`, `ProgrammeAdaptation`, `GenerationReview`, `GymProgrammeGenerator` (8D).
- **Regenerable evidence** (tests fail on drift): `coaching-simulation-baseline.txt`
  (`REGENERATE_COACHING_BASELINE=1`), `generation-eligibility.txt` (`REGENERATE_ELIGIBILITY_REPORT=1`),
  `classification-changes.csv` (`REGENERATE_CLASSIFICATION_CSV=1`), `catalogue-coaching-audit.csv`,
  `analytics-benchmark.txt` (`RECORD_ANALYTICS_BENCHMARK=label`).
- **Local results at the docs commit:** sharedDomain 816/0 failures, sharedStorage 707/0,
  sharedUi 54/0, Java suites pass, Android debug and androidTest compile, guidance audit 311/311,
  assets verified, formatting clean. Not run: iOS compile (no Xcode), instrumented/emulator tests,
  physical-device accessibility — all for 8H.
- **Open:** F25-19 Gym Now flake (suspected test sync, 8G); F25-20/21/22 iOS and device work (8G/8H);
  F25-28 dumbbell press bench label; F25-29 configuration picker and per-configuration artwork (8E.3);
  F25-30 Q-Rope equipment decision (owner, 8E.3).
- **Next authorised action:** none. Wait for explicit owner approval of Part 8E.3. Do not start
  8F.2–8F.4 dashboards, iOS parity or asset integration without approval.

## Current checkpoint — 0.24 Part 7F release candidate

- **Authorised (10 December):** final validation, squash merge of PR #66 and publication of
  0.24.0-test1 / 37 after the mandatory gates. Parts 7C–7E are accepted. Published baseline:
  0.23.0-test1 / 36, main at 524a3357 when 7F began.
- **Read:** [7F checklist](docs/strength-mobility-0.24/7F_RELEASE_CHECKLIST.md),
  [7F verification](docs/strength-mobility-0.24/PART_7F_VERIFICATION.md), and
  [release notes](docs/RELEASE_0_24_0.md).
- **Release preparation:** inspect the three known instrumented suites and the dumbbell substitution
  test, test stored load basis and existing PB calculation compatibility, and verify 311 built-in
  exercise guides with no changes to 0.25 coaching policy. Final device and release results belong
  in the 7F verification record.
- **Integration progress:** `8b0846cf` prepared the release and `be2ee2ce` corrected test
  inventory and Kotlin/Native portability. The second ready run found stale Android screenshot
  assertions. Its unsigned iPhone build passed and the separate simulator runner disconnected.
  Full Android validation passed on `bc352d11` in run 48747585140. Canonical commit `c8558d7d`
  carries the verified images and matching source fingerprint. The 7F verification record links
  the API 35 APK and upgrade fixture. Use them for the mandatory authentic signed upgrade.
  The authentic signed upgrade passed on API 28 with all 45 fixture rows and both preference
  files intact. Read the verification record for the exact signing and candidate evidence.
  Apple device artifacts passed in run 48747585200 attempt 2 and were downloaded and checked.
  Simulator run 48797581029 exposed a historical XCTest keyboard-selection mistake. Run
  48815451801 passed the repaired input path and exposed a production iOS deletion-return defect.
  The correction is in `95cf15e8`. Android run 48860033974 attempt 2, canonical commit
  `8b26cc59`, and a fresh authentic signed upgrade all passed on that source. Apple run
  48860033861 passed Native, shared UI, simulator startup and device builds. Its XCTest step
  timed out twice on Intel with Xcode event-loop and lifecycle delays. The simulator-only
  runner now uses Apple Silicon with the same pinned Xcode and full suite. Verify the latest
  multiplatform run, XCTest and visual evidence before merging. The device and Android
  release code remain the verified `95cf15e8` production tree.
  Apple Silicon run 48951566328 passed the five workout XCTest cases, including edit, Keep,
  Delete and return to recalculated Strength records. The complete gate remains open. Three shell
  interactions failed and the light recording case hit its five-minute execution limit during
  Xcode idle waits. The next simulator run includes test-only changes to verify selected running
  days, numeric input retention and visible button taps. No production or Android inputs changed.
- **Merge conditions:** verify exact production source, complete Android and Apple gates, emulator
  signed upgrade with representative retained data, packaging and signing identity before merging.
  Verify the rolling release and downloadable artifacts after merging.
- **Deferred:** F24-23, F24-30, F24-32, F24-34, F24-35 and issue #65. Carry physical accessibility
  limitations forward with explicit verification levels.

## Previous checkpoint — 0.24 Stages I-2, I-3 and I-4 complete (accepted 10 December)

- **Authorised (10 December):** I-2, I-3 and I-4 as one workstream (done). Stop here: the next
  stages (7C, 7D, 7E, 7F) need owner approval.
- **Read first:** [docs/EXERCISE_DEVELOPMENT_STANDARDS.md](docs/EXERCISE_DEVELOPMENT_STANDARDS.md)
  (permanent standard), then [CATALOGUE_PROGRESS.md](docs/strength-mobility-0.24/CATALOGUE_PROGRESS.md)
  (tracker) and the I-2/I-4 section of [FINDINGS_REGISTER.md](docs/strength-mobility-0.24/FINDINGS_REGISTER.md).
- **Built:**
  - I-2 (`482c599b`): structured guides and anatomical targets for all 248 earlier exercises in
    ten family files `sharedDomain/.../strength/Guides*.kt`, registered in `ExerciseGuideLibrary.kt`.
    Coaching `BodyArea` groups unchanged; differences recorded in
    `docs/strength-mobility-0.24/legacy-classification-differences.csv` (owner decision F24-23).
  - I-3 (`3aebb47e`): 54 new exercises (`CatalogueAdditions024.kt`, guides in
    `GuidesNew024A.kt`/`GuidesNew024B.kt`), 56 approved images integrated (52 new, 4 corrected),
    provenance updated, earlier bodyweight walking-lunge art kept under a new name. New IDs are
    excluded from Gym Now and the programme generator until #65 (F24-24).
  - I-4: `BuiltInGuideCompletenessTest` (strict standard for every built-in ID, custom exercises
    exempt), `docs/EXERCISE_DEVELOPMENT_STANDARDS.md`, AGENTS.md section, plan and register.
- **Tests (local):** sharedDomain jvmTest 747/0; formatting; `test-domain.sh`;
  `ExerciseGuidanceAudit` 302/302 and 14/14; `verify-guidance-assets.py` 300 assets;
  `:sharedUi:testDebugUnitTest` and `:app:compileDebugKotlin` pass. iOS not compiled here.
- **Size:** measured packaged image growth +2,375,100 bytes (247 → 300 WebPs). APK impact of guide
  text and anatomy code is estimated, not measured; 7F measures the signed APK.
- **Outstanding for 7F:** iOS compile, device TalkBack/VoiceOver, measured APK size, full CI.
- **Next authorised action:** none. Wait for owner review; the plan's next stage is 7C.
- **State:** version 0.23.0-test1 / 36; main unchanged at `524a3357`; no CI run; PR #66 draft.

## Previous checkpoint — 0.24 Stage I-1 implemented (accepted 10 December)

- **Authorised (10 December):** Stage I-1 only (owner approved M-1 to M-5 with validation
  conditions). Do **not** start I-2 (catalogue rewrite) until the owner has reviewed the pilot.
- **Read first:** [STAGE_I1_IMPLEMENTATION.md](docs/strength-mobility-0.24/STAGE_I1_IMPLEMENTATION.md),
  then [scripts/muscle_map/README.md](scripts/muscle_map/README.md).
- **Built:**
  - `sharedDomain/.../strength/MuscleTargets.kt`: 23 `MuscleRegion`s mapped to the unchanged
    `BodyArea` groups, `MuscleTargets` (primary/secondary/stretched, per-side), the
    `MuscleTargetPolicy` consistency rules and the pilot `MuscleTargetCatalog`.
  - `sharedDomain/.../strength/ExerciseInstructions.kt`: structured guide fields, pilot
    `ExerciseInstructionCatalog`, and `ExerciseLoggingGuidance` generated from the counting and
    load rules.
  - `sharedUi/.../coach/anatomy/`: generated `MuscleMapGeometry.kt` and the reusable
    `MuscleMap.kt` component; `SharedTechniqueContent` shows the new hierarchy only for
    exercises with structured guides (Android and iOS callers pass the ID). All other exercises
    keep the old layout.
  - Pilot (10): back squat, bench press, deadlift, and the curls (dumbbell, barbell, EZ-bar,
    hammer, incline dumbbell, preacher, concentration).
  - Attribution for Body Muscles (Apache-2.0, commit `15c8085e`) in `THIRD_PARTY.md` and its
    bundled copy, plus the Android Settings licence text.
- **Decisions made:** `BodyArea` metadata kept unchanged; deadlift map follows the metadata
  (glutes + quads primary); deep muscles named in notes, never drawn on unrelated shapes;
  custom exercises get no invented targets.
- **Tests (local):** sharedDomain jvmTest 731/0 failures; sharedUi unit 50/0; sharedUi and app
  Android compile; formatting; `test-domain.sh`; guidance audit 248/248 and 14/14. iOS not
  compiled here (one extra argument; checked in 7F).
- **Screenshots:** `docs/strength-mobility-0.24/stage-i1-screenshots/`, rendered from the real
  shared composables via a temporary desktop target that was removed (not committed).
- **Outstanding:** TalkBack/VoiceOver on device; measured APK size (estimate 40–60 KB); owner
  review points R-1 (barbell guide length), R-2 (metadata enrichment proposals), R-3 (benchmark
  image not received).
- **Next authorised action:** none. Wait for owner review; on approval start I-2 batch 1
  (squats) as listed in STAGE_I1_IMPLEMENTATION.md §10.
- **State:** version 0.23.0-test1 / 36; main unchanged at `524a3357`; no CI run; PR #66 draft.

## Previous checkpoint — 0.24 instruction quality and muscle map: audit and design approved (M-1 to M-5)

- **Brief (10 December):** two permanent improvements before integrating the 56 guides:
  1. full written instructions for every exercise;
  2. one reusable anatomical muscle map replacing the "Primary muscles" text.

  Stage 1 is audit and design only.
- **Read first:**
  - [INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md](docs/strength-mobility-0.24/INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md);
  - [instruction-audit.csv](docs/strength-mobility-0.24/instruction-audit.csv), one row per
    exercise, 302 rows;
  - [muscle-map-poc/](docs/strength-mobility-0.24/muscle-map-poc/README.md).
- **Findings (confirmed):**
  - 248 catalogue IDs plus 54 staged = 302 exercises. None meets the new standard: there are no
    overview, breathing, safety or logging fields.
  - 184 need minor work and 118 need substantial work (64 catalogue, 54 staged).
  - The free-text guide `muscles` contradicts the `BodyArea` metadata in places, e.g. deadlift.
  - `BodyArea` is too coarse to draw (deltoids, trunk, lower back, forearms).
  - No guide explains rep counting: 69 `EACH_SIDE` and 1 `EACH_DIRECTION` exercises.
- **Proposal:**
  - Use the **body-muscles 1.0.0** geometry (Apache-2.0, copyright 2024 Ivan Vulović; licence
    and NOTICE stored). It is remapped to 23 of our own regions because the upstream labels are
    wrong in places. Never use upstream IDs.
  - Draw it with one shared Compose `MuscleMap` (`PathParser`, no new dependency).
  - Add `MuscleTargets` (primary/secondary/stretched) alongside the unchanged `BodyArea`.
  - Add new `TechniqueGuide` fields, with logging text generated from `ExerciseConventions`.
  - Stages I-1 to I-4 (audit §9).
- **Decisions pending:** M-1 to M-5 (audit §10). The owner's attached benchmark image was not
  received; the design follows the written description.
- **Outcome:** owner approved M-1 to M-5 on 10 December; Stage I-1 followed (above).
- **State:** no app code, production artwork, version (0.23.0-test1 / 36) or CI changed; main is
  unchanged at `524a3357`.

## Previous checkpoint — 0.24 Part 7B.2 artwork passed independent QA; owner approved integration subject to instruction work

- **Branch and PR:** `feature/0.24-strength-mobility`, draft PR #66, started from `217694ac`.
  Production code commit **`3f44e68e`**; later commits are `[skip ci]` documentation. No CI was run
  (AGENTS.md CI batching policy); PR #66 stays draft until 7F.
- **Read:** [PART_7B_2_IMPLEMENTATION.md](docs/strength-mobility-0.24/PART_7B_2_IMPLEMENTATION.md),
  [7b2-staged-definitions.json](docs/strength-mobility-0.24/7b2-staged-definitions.json),
  [ILLUSTRATION_SPECS_7B2.md](docs/strength-mobility-0.24/ILLUSTRATION_SPECS_7B2.md), the findings
  register (F24-19 to F24-22) and the CSV `status_7b2` column.
- **Done in code:** specialist-equipment safeguard (`ENDLESS_ROPE_MACHINE` never implied by "full gym",
  "machines" or "cables"); `bodyweight-bulgarian-split-squat` and `bodyweight-walking-lunge` (existing
  art); F24-05 Core label; lateral band walk placement cue. Catalogue 248 IDs, 243 offered.
- **Staged, not registered:** 51 new entries and 4 corrections, all fields ready. Integrate batch by
  batch only after each image is reviewed against its spec and accepted (procedure: implementation
  record §2.1). Never ship placeholders or weaken `ExerciseGuidanceAudit`.
- **Local tests:** sharedDomain 719, sharedStorage 701, sharedHealth 26, all domain suites, guidance
  audit 248/248 and 14/14, asset provenance, formatting: all passed.
- **Owner accepted the non-artwork portion (9 December).** Decisions recorded in the implementation
  record §9: generic incline rope art (mechanics verified), elevated/deficit pistol consolidated where
  equivalent, barbell cossack spec, C-1/C-2/suitcase lunge deferred; Gym Now rope option (F24-20) and
  equipment-dependent load conventions (F24-19) scheduled for 7D.
- **Artwork review checkpoint (final, 10 December):** the independent reassessment of the nine [batch 19](docs/strength-mobility-0.24/artwork-review/batch-19/README.md) corrections at `a1f7f007` passes all nine; the 47 earlier acceptances are byte-identical. **56 of 56 required guides pass independent QA; recommendation GO** ([INDEPENDENT_REVIEW.md §8](docs/strength-mobility-0.24/artwork-review/INDEPENDENT_REVIEW.md#8-final-reassessment-10-december)). Only cosmetic notes remain. The production bird dog is unchanged and the supplementary bird dog stays reference-only.
- **Source housekeeping (done):** 19 of the 20 proposed superseded PNGs were removed with an ordinary commit (31,589,313 bytes; history kept at `a1f7f007`) along with their 18 manifest entries. `batch-15/incline-machine-chest-press.png` is kept as the only seated weight-stack press reference. The manifest has 128 entries, all resolving, none uncatalogued; all doc links resolve.
- **Next authorised action:** none. Wait for the owner's visual approval of the 56 guides before integration (catalogue registration, WebP export, provenance, guidance audit), batch by batch, with local tests only.
- **State:** version 0.23.0-test1 / 36; main and the published release unchanged.
- **Artwork proof of concept 1 (vector, `scripts/exercise_art/`):** rejected by the owner (9 December)
  as cartoon-like. No API spend, paid service or credential is approved.
- **Artwork remediation, proof of concept 2 (3D, `scripts/exercise_art3d/`):** see
  [ARTWORK_PRODUCTION_POC.md](docs/strength-mobility-0.24/ARTWORK_PRODUCTION_POC.md) §6–§10. Local,
  free pipeline: CC0 MakeHuman body, rig and eyes (fetched by `fetch_assets.sh` at a pinned commit with
  SHA-256 checks; never committed), NumPy skinning and posing, Blender `bpy` wheel (development venv
  only) with Cycles CPU rendering, procedural strand hair, parametric trainers, Freestyle contour,
  Pillow composition in the house layout. Three candidates in `artwork-poc/second/` with comparison
  sheets. **Self-review: 70, 64 and 70 out of 100; none passes the 90 target.** Main gap: a rendered-3D
  look, not the painted benchmark style (consistency 11/20); the Zottman curl also fails on mechanics.
  §10 lists the limitations and options (A image API, E re-render the catalogue in 3D, F owner-supplied
  art, G 3D as pose references). Nothing integrated; the app, catalogue and provenance file are unchanged.
- **Artwork proof of concept 3 (asset-based, `scripts/exercise_art_assets/`, owner request 9 December):**
  reuses the existing original images (read only) by cutting out figures, removing objects and joining
  compatible halves. Scores 90 (pistol), 85 (Zottman) and 82 (tall-kneeling press); only the pistol meets the
  internal target. Rigid limb rotation failed and was dropped. Works for small edits and same-view halves, not
  for new joint angles, mixed views or equipment absent from the catalogue (rope machine). Provisional split of
  the 54 staged entries: about 17 small edits, about 18 hybrids, about 16 not feasible. See
  ARTWORK_PRODUCTION_POC.md §11–§15 and `artwork-poc/third/`. Nothing integrated.
- **Wall-supported curls (owner approval in issue #61, 9 December):** three entries staged (54 staged
  entries in total), CSV rows 157–159, specs batch 6 (56 images in total). No existing wall or strict
  curl in the catalogue; aliases are collision-free.
- **Exercise artwork development kit (9 December):** the owner accepted the first athlete
  sheet as the visual foundation. The [kit](docs/exercise-artwork/reference-library/README.md)
  includes the unchanged foundation sheet, a complementary movement sheet, native-resolution
  crops, transparent equipment, a searchable manifest and a provider-independent workflow.
  Use the benchmark, manifest and 7B.2 specs to select references. Three dry runs document
  where a fresh pose is still needed. The kit is development-only and is linked from AGENTS.md.
- **Kit validation (9 December, owner request):** see
  [LIBRARY_VALIDATION.md](docs/strength-mobility-0.24/LIBRARY_VALIDATION.md) and
  `artwork-poc/library/` (script `scripts/exercise_art_assets/kit_validation.py`). Zottman 85 (kit curl
  frames are mid-range; no start or top frames), tall-kneeling press 88 (no pad asset; soft at 100%),
  bird dog 61 (rejected: no contralateral pose; cut-outs fail). Pistol kept from `third/`. None
  production-ready. Smallest library fixes: pad/mat cutout, Zottman frame set, quadruped reach,
  larger crops. Awaiting owner review.
- **Direct artwork generation (10 December, owner authorised):** see the
  [artwork review](docs/strength-mobility-0.24/artwork-review/README.md) and
  [per-exercise tracker](docs/strength-mobility-0.24/artwork-review/BACKLOG.md).
  The tracker links the revised preferred guides. Candidate art and masters are development-only. Preserve review history and use [skip ci] for documentation checkpoints. Owner visual approval is required before runtime integration. Do not remove the proposed PNGs until the owner has reviewed the list.

## Previous checkpoint — 0.24 Part 7B.1 complete for owner review (catalogue corrections)

- **Branch and PR:**
  - `feature/0.24-strength-mobility`, draft PR #66. 7B.1 started from the accepted 7A head `e3da6735`.
  - **Production code head: `43905a0f`. Tested head: `5653c491`**, a test-only fix to the new capture test's semantics lookup. Later commits are `[skip ci]` documentation only (`docs/` and this file). There is no canonical screenshot commit; captures are taken in 7F.
- **Read:**
  - [PART_7B_1_IMPLEMENTATION.md](docs/strength-mobility-0.24/PART_7B_1_IMPLEMENTATION.md), which holds the changes, evidence, deferrals, the 7C eligibility policy and the first illustration specs;
  - the updated [requirements matrix](docs/strength-mobility-0.24/EXERCISE_REQUIREMENTS_MATRIX.md) (owner decisions section, and the CSV `status_7b1` column);
  - the [findings register](docs/strength-mobility-0.24/FINDINGS_REGISTER.md) (7B.1 status, F24-13 to F24-18).
- **Done:**
  - 31 aliases added, one duplicate removed, exact-alias ranking fixed;
  - Thruster renamed to Dumbbell Thruster (same ID), with snapshot continuity through `ExerciseCatalog.recognises()` / `sameDefinition()`;
  - three equipment values appended, plus vest, kettlebell and suspension alternatives;
  - `ExerciseConventions` metadata, not used by any calculation;
  - five legacy duplicates hidden through `ExerciseCatalog.selectable()`.
  - Catalogue: 246 IDs before and after; 241 offered for new selection.
- **Tests:**
  - `CatalogueCorrectionsContractTest` (10 tests);
  - `CatalogueContinuityRepositoryContract` (JVM and Apple, 3 tests);
  - `CoachingScreenshotTest.capturesCatalogueCorrectionsInAllDisplayModes`, which produces six required captures (`exercise-alias-search*`, `exercise-thruster-renamed*`).
- **CI:**
  - The first full matrix at `43905a0f` (run 48272143415) failed to compile the new instrumentation test (`getOrNull` is not imported).
  - The rerun at `5653c491` (runs 48273865739 and 48273865730): API 28 and API 36 passed (920 instrumentation tests each, including the new capture test), as did formatting, guidance completeness and the Apple device build.
  - API 35 and Apple shared were **cancelled** at 10:33 UTC when the owner amended the testing strategy. They are first verified in 7F.
  - PR #66 is back in draft.
- **TESTING STRATEGY (owner-amended, 9 December). Mandatory for 7B.1 to 7F; do not reintroduce checkpoint-wide CI:**
  - Run focused local tests for each checkpoint's changes, plus targeted regression tests where shared behaviour changes. Do not run the whole suite repeatedly.
  - Push checkpoint and handover commits to draft PR #66 with `[skip ci]`. Never mark the PR ready before 7F.
  - Do not modify CI workflows and do not weaken tests.
  - Full Android API 28/35/36, optimised Android, Apple shared, iOS UI, the device build and canonical screenshots run **once in 7F**, together with every mandatory pre-merge and publication gate, including the authentic production-signed pre-publication upgrade.
  - If a change genuinely needs earlier CI that cannot be run locally, explain why and ask the owner first.
  - This is also permanent owner policy in [AGENTS.md](AGENTS.md#mandatory-ci-batching--permanent-owner-policy-9-december-2026) (commit `c7820d1b`). Details: [implementation plan](docs/strength-mobility-0.24/IMPLEMENTATION_PLAN.md#testing-and-ci-strategy-owner-amended-9-december).
- **Process note F24-17 (for 7F):** after pushing, wait for the push-event runs to register before marking the PR ready, otherwise the ready event is merged into a draft-payload run.
- **Deferred:**
  - to 7B.2 (need art): walking-lunge, pistol-squat, cossack-squat, loaded tibialis-raise, the lateral band walk placement cue, and the Trunk/Core label (F24-05);
  - to 7C: deep squat hold (a new entry, D-8 condition not met), ankle rocks, toe raises / bodyweight tibialis (C-6), hip circles (C-5);
  - C-1 (kneeling adductor slide) and C-2 (upward rope pull) wait for owner input.
- **State:** version still 0.23.0-test1 / 36; main and the published release unchanged; no new art.
- **Next authorised action:** none. Wait for owner approval of 7B.2, together with the art for the first illustration batch (D-1).

## Previous checkpoint — 0.24 Part 7A complete for owner review (investigation only)

- **Branch and PR:**
  - Branch `feature/0.24-strength-mobility`, from `main` at `524a3357` (published 0.23.0-test1 /
    36), in the single 0.24 draft integration PR #66.
  - 7A is documentation only, and was committed with `[skip ci]`.
- **Read:**
  - [PART_7A_INVESTIGATION.md](docs/strength-mobility-0.24/PART_7A_INVESTIGATION.md), which is
    the index;
  - the [implementation plan](docs/strength-mobility-0.24/IMPLEMENTATION_PLAN.md);
  - the [findings register](docs/strength-mobility-0.24/FINDINGS_REGISTER.md).
- **State:**
  - No production code, version (still 36 / `0.23.0-test1`), CI or asset change.
  - Main and the published release are unchanged.
- **Key figures:**
  - 246 exercise IDs today;
  - issue #61 has 156 requirement rows, giving 106 new IDs and a projected 352 (347 displayed);
  - 60 mobility identities;
  - 96 new images, about +3.4 MB.
- **Outstanding owner decisions:**
  - D-1 to D-13 (D-1 is illustration production: this Claude session has no image-generation
    tool);
  - clarifications C-1 to C-8.
- **Next authorised action:** none. Wait for owner approval of 7B, or 7B.1 under D-12.
  - The plan's order is 7B.1 → 7B.2, then 7C and 7D, then 7E, then 7F.
  - Issue #65 (programme intelligence and warm-ups) stays out of scope.
  - The 0.23 Apple CI exception (N23-30) does not carry over.

## Previous checkpoint — 0.23 Part 6E: release of 0.23.0-test1 / 36 (published)

- **Branch:** `feature/0.23-native-ios`, PR #64 (ready). 6D was accepted at `aa39b4e4`.
  - Final production source: `20b740a9`.
  - The canonical bot commit `8acd80b3` and the [skip ci] documentation commits change only `docs/`.
- **Read:** the [handover](docs/ios-native-0.23/HANDOVER.md), the [6E release record](docs/ios-native-0.23/PART_6E_RELEASE.md) and the [release notes](docs/RELEASE_0_23_0.md).
- **Built in 6E:**
  - N23-28: `calendarDetailNeedsInPageBack`;
  - a gym-rest 0.22-parity test;
  - version 36;
  - release notes;
  - the authentic signed upgrade **before publication** in `android.yml publish-test-release`, using `scripts/verify-signed-upgrade.sh`, `scripts/upgrade-snapshot.py` and its test, and the API 35 `upgrade-seed-api-35` export.
- **Verified:**
  - Android run 48146644434 (API 28, 35 and 36, including `SIGNED_UPGRADE PASSED 9000 -> 9001`, canonical, formatting and guidance);
  - the unsigned iPhone build.
  - The Apple shared job (run 48146644415, three attempts) was **not fully green**. It was accepted under an **owner-approved exception for 0.23 only**: all 24 UI tests passed at least once, and every failure was a simulator stall or a time limit (N23-30).
- **Lessons:**
  - A docs commit with [skip ci] on the PR branch must not leak "[skip ci]" into the squash-merge message: set `commit_message` explicitly, or main's release run is skipped.
  - SystemUI demo mode breaks the API 28 permission-rationale capture.
  - The emulator cannot run in this container (no KVM); exercise emulator scripts through CI.
- **Next:** merge (squash), the post-merge main run, the pre-publication signed upgrade, publication, artifact verification, then the final handover. Do not begin 0.24.

## Previous checkpoint — 0.23 Part 6D complete for owner review (platform integration and recording lifecycle)

- **Branch:** `feature/0.23-native-ios` in draft PR #64. 6D started from the approved 6C head `f2f88954`. Final code head `8947f1ed`; then docs, the canonical re-capture `f435a053` and its merge. PR #64 was marked ready once for the checkpoint matrix (authorised in the 6D brief) and returned to draft.
- **Read:** the [handover](docs/ios-native-0.23/HANDOVER.md), [6D implementation](docs/ios-native-0.23/PART_6D_IMPLEMENTATION.md) and [verification](docs/ios-native-0.23/PLATFORM_INTEGRATION_VERIFICATION.md).
- **Built (iOS only):**
  - reminder routing: `AppleReminderRouting.kt` (identity, consume-once router, `UNUserNotificationCenterDelegate` installed in `willFinishLaunching`, foreground banners) and `IosReminderDelivery.kt` (waits for Ready, plan, closed Settings and minimised recording; Home plus a notice when unavailable);
  - session-owned finish: `RecordingFinalisation.kt` and `AppleRunRecorder.requestFinish`; restore refused while recording or saving;
  - heart rate: `HeartRateLink` keeps the chosen sensor while minimised and releases it on finish or close;
  - iOS 26 bottom accessory (`IosRecordingAccessory.kt`, Swift `NativeRecordingAccessory`), banner below iOS 26;
  - `scripts/ios-ui-scope.sh` and its regression test (N23-25).
- **Verified:** iOS unit tests and all 24 UI tests (run 48054004649); checkpoint at 98b5ab74: Android matrix 48073268261, optimised gate 48073757177, unsigned iPhone build 48073268214; final head 1861c8b5: Apple 48112388981 (all 24 UI tests passed) and Android 48112388930 passed. Release APK 22,865,321 bytes (local build).
- **Lessons:**
  - Read host counts after an asynchronous dismissal settles (N23-27).
  - Canonical screenshots carry the capture time; compare at pixel level outside it (N23-29).
  - A ready-for-review event that races a push is cancelled; toggle draft/ready after the push lands.
  - The Apple job can hit its 110-minute limit on a slow runner; a simulator data-migration failure is infrastructure.
- **Findings:** N23-01 to N23-29 in the [register](docs/ios-native-0.23/FINDINGS_REGISTER.md). H22-05 partially verified (architecture fixed); H22-06 not reproduced.
- **Next:** 6E (above). Accepted by the owner.

## Previous checkpoint — 0.23 Part 6C complete for owner review (native interactions)

- **Branch:** `feature/0.23-native-ios` in draft PR #64. 6C started from the approved 6B head `48804743`. Final code head `0830e9ba`, then the canonical re-capture `8b57cd4f` and the 6C docs. PR #64 was marked ready once for the full Android matrix (authorised in the 6C brief) and returned to draft.
- **Read:** the [handover](docs/ios-native-0.23/HANDOVER.md), [6C implementation](docs/ios-native-0.23/PART_6C_IMPLEMENTATION.md) and [verification](docs/ios-native-0.23/NATIVE_INTERACTION_VERIFICATION.md).
- **Built:** host hooks in `sharedUi/.../coach/HostPresentation.kt`, all `null` on Android:
  - `LocalHostDateInput`: native `UIDatePicker` sheets, date-only in UTC;
  - `LocalHostConfirmations`: `UIAlertController` for destructive confirmations;
  - `LocalHostKeyboardEditing`: a native Done bar item on routes, plus the in-dialog Done (`rememberHostDialogKeyboard`, `HostDialogTitle`, `HostDialogKeyboardDone`).
  - Also: no duplicate Settings heading; Calendar scroll-to-top on reselect.
- **Verified:** all 21 iOS UI tests (run 47997734589, and again ready-PR 48009465508); full Android matrix (48009465653, API 28 passed on a failed-job re-run); optimised API 35 gate (48009623860); 524 canonical images pixel-identical to main; unsigned release APK 22,865,321 bytes (unchanged).
- **Lessons:**
  - Compose dialogs on iOS cover the navigation bar, so give them their own controls.
  - Read `LocalFocusManager` inside a dialog, not outside it.
  - An in-Compose bar above the keyboard on a route froze scrolling; do not reintroduce one.
  - Compose exposes a field's text as its XCUI `label`.
  - Avoid `printf | grep -q` under `pipefail`.
- **Findings:** N23-01 to N23-26 in the [register](docs/ios-native-0.23/FINDINGS_REGISTER.md).
- **Next:** 6D (done above).

## Previous checkpoint — 0.23 Part 6B complete, approved at `48804743` (native iOS shell)

- **Branch:** `feature/0.23-native-ios` in PR #64, from main `ebd2226383d1086b8bb7d4b526ca162c90ec3592`. 6A was approved at `c7df2219`. PR #64 was marked ready only to run the full Android matrix, with the owner's approval, and returned to draft afterwards.
- **Read:** the [handover](docs/ios-native-0.23/HANDOVER.md), [6B implementation](docs/ios-native-0.23/PART_6B_IMPLEMENTATION.md) and [verification](docs/ios-native-0.23/NATIVE_SHELL_VERIFICATION.md).
- **Built:**
  - `IosAppRuntime` owns the one `AppleCoachSession` (readiness state, safe failed start, restore close-and-reopen, then stack reset);
  - `IosRoute`, `IosNavigationCoordinator` and `IosScreens` in `sharedUi/src/iosMain`: one `UITabBarController` with five `UINavigationController`s, one `ComposeUIViewController` per destination;
  - Settings as a page sheet with Done; recording full screen, minimisable, with a "Return to recording" banner until the 6D accessory;
  - `LocalHostProvidesNavigation` hides redundant Back buttons on iOS only; Android's default is unchanged;
  - Xcode 26.6 (17F113) pinned in `apple-shared` and `apple-device`.
- **Lessons:** do not cast Kotlin/Native objects to protocols adopted in Objective-C categories (use key-value coding); hosts use `OnFocusBehavior.DoNothing` because the content already pads for the keyboard.
- **Findings:** N23-01 to N23-21 in the [register](docs/ios-native-0.23/FINDINGS_REGISTER.md).
- **Next:** 6C (done above).

## Previous checkpoint — 0.22.0-test1 / 35 published (Part 5E complete)

- **Main and published build:** 0.22.0-test1 / 35 at `ebd2226383d1086b8bb7d4b526ca162c90ec3592`. Release run [47721663844](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47721663844). Read the [5E release record](docs/hardening-0.22/PART_5E_RELEASE.md) and [handover](docs/hardening-0.22/HANDOVER.md).
- **APK:** signed, 22,912,796 bytes, SHA-256 `c1f229158652d5ad7eddf405cf3f3c07ce0eb4337b6b29656038e7b32e61ba89`, pinned certificate `e7af758a…929d`.
- **Upgrade:** the authentic signed 0.21 → 0.22 upgrade preserved all data on the API 28 emulator.
- **Release gate:** the API 35 optimised gate runs before publication.
- **Open:** physical-device acceptance (S24 GPS and locked screen, Samsung Health and Health Connect latency, notification taps, physical signed upgrade, battery, size and startup, TalkBack, iPhone and VoiceOver, long iOS background periods). H22-05 is partial, H22-06 not reproduced, H22-07 and H22-09 deferred.
- **Next:** 0.23 (iOS reminder-tap routing) needs explicit owner approval and has not started. Issue #61 is planned for 0.24.

## Previous checkpoint — 0.22 Part 5D complete for owner review

- Continue on `feature/0.22-hardening` and [draft PR #62](https://github.com/mmwiza1/Race-day-dreams/pull/62), from approved Part 5C `c1d6952e`. Read the [5D implementation](docs/hardening-0.22/PART_5D_IMPLEMENTATION.md), [APK optimisation results](docs/hardening-0.22/APK_OPTIMISATION_RESULTS.md) and [handover](docs/hardening-0.22/HANDOVER.md).
- **Release build:** R8 and resource shrinking are on: 22,865,325 bytes, against 50,359,252 for the matched unoptimised build. Guava is 33.7.2-android and preview tooling is debug-only.
- **Optimised-test variant:** the `optimisedTest` build type (`-PrddOptimisedTests`) runs the instrumented suites against optimised code. The shared checks' manual `optimised_android` and `android_api` inputs run it in CI; the focused classes passed at API 28, 35 and 36.
- **Fix:** notification routing now waits for the navigation graph.
- **Next:** stop for owner review before 5E. Version, schema, signing and the release are unchanged.
- Main and the published signed build are 0.21.0-test1 / 34, `28a75779f7be9ee67a305a52d5e372171216d79a`.

## Previous checkpoint — 0.22 Part 5C complete

- Continue on `feature/0.22-hardening` and [draft PR #62](https://github.com/mmwiza1/Race-day-dreams/pull/62), from approved Part 5B `ea311e33da8e57512df67613018935773930fb20`. Read the [5C implementation](docs/hardening-0.22/PART_5C_IMPLEMENTATION.md) and [handover](docs/hardening-0.22/HANDOVER.md).
- H22-02 (reminders open their own workout, or Today with a note) and the update-notification crash are corrected. The [focused Android and Apple gates](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47649776028) passed on `b0a1b624437f8c6211cb2a2a8fc475ebd31ee0b1`. H22-06 is not reproduced and has no production change. H22-05 stays partially verified. Stop for owner review before 5D. Version, schema, signing and the release are unchanged.

## Previous checkpoint — 0.22 Part 5B complete

- Continue on `feature/0.22-hardening` and [draft PR #62](https://github.com/mmwiza1/Race-day-dreams/pull/62), starting from approved Part 5A `6b4ec8526a0f9d864d0cf820671ad8b694177f7f`. Read the [5B implementation](docs/hardening-0.22/PART_5B_IMPLEMENTATION.md), [findings register](docs/hardening-0.22/FINDINGS_REGISTER.md) and [handover](docs/hardening-0.22/HANDOVER.md).
- H22-01, H22-03 and H22-04 are corrected on the branch. The H22-05 Native probe confirmed recoverable persistence across cancellation. Active recording screen cancellation remains unconfirmed. The [focused Android and Apple gates](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47630186580) passed on `17858263d2d307d6a7219652ffd887847d72f39d`. Stop for owner review before 5C. Version, workflows and the release are unchanged.
- Main and the published signed build are 0.21.0-test1 / 34, `28a75779f7be9ee67a305a52d5e372171216d79a`. [0.21 release handover](https://github.com/mmwiza1/Race-day-dreams/blob/0d081a1ebf3d422282e75d0c760f344ca4fd9ff2/docs/performance-0.21/HANDOVER.md). Physical Galaxy S24 discovery/latency, iPhone, accessibility and separate GPS acceptance remain open.

## Previous checkpoint — 0.21 Part 4D local performance

- Continue on `feature/0.21-performance` and [draft PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60). The owner accepted Part 4C at `647f5e2c420dd13ac7b631484efa0f40d5e1113e` and approved Part 4D.
- Read the [implementation](docs/performance-0.21/PART_4D_IMPLEMENTATION.md), [benchmark evidence](docs/performance-0.21/PART_4D_BENCHMARK_RESULTS.md) and [handover](docs/performance-0.21/HANDOVER.md). The existing Part 4C Health Connect verification remains recorded separately.
- Focused verification passed, including 54 API 28 instrumentation cases and all 1,424 shared JVM tests. The benchmark report has the matched storage results and full Android SQLite snapshot samples.
- Verify the [draft checks](https://github.com/mmwiza1/Race-day-dreams/pull/60/checks) for the pushed Part 4D head. Stop for owner review before Part 4E. The published build remains 0.20.0-test1 / 33. The full release matrix and physical timing are later verification.

## Previous checkpoint — 0.20 coaching correctness, Part 3 · MAJOR

- **Branch:** `feature/0.20-coaching-correctness` (Part 2 ended at `bf96ed31`).
- **Part 3 (coaching intelligence and programme quality) is done.** It covers:
  - research-based coaching policy;
  - returning-runner tolerance from representative weeks;
  - two-day sessions;
  - long-run distribution;
  - periodisation;
  - beginner lighter weeks;
  - gym patterns from logs;
  - adaptation fixes found by three permanent six-month simulations;
  - readiness time limits;
  - confirming a manual baseline.
- **Records:** read [docs/coaching-0.20/HANDOVER.md](docs/coaching-0.20/HANDOVER.md), then
  [PART_3_IMPLEMENTATION.md](docs/coaching-0.20/PART_3_IMPLEMENTATION.md),
  [COACHING_POLICY.md](docs/coaching-0.20/COACHING_POLICY.md) and
  [ADAPTIVE_SIMULATION_RESULTS.md](docs/coaching-0.20/ADAPTIVE_SIMULATION_RESULTS.md).
- **Stop:** wait for owner review before Part 3A. Part 3A is the gym logging and layout checkpoint
  from GitHub issue #53, plus the Android `GymNowScreenTest` timeout.
- **Release order:** after Part 3A:
  1. the existing release verification;
  2. 0.20.0-test1 / 33;
  3. merge into main;
  4. the normal signed development release.
- **The iOS UI-step investigation** (section 10 of the Part 3 record) must be acted on before the
  final release verification.
- **Owner amendments after review** are implemented (section 8 of the Part 3 record).
- **First CI step of Part 3A:** compile the shared tests on Kotlin/Native. Part 3's first run
  failed on a JVM-only `minusWeeks` in tests, since fixed but not yet re-verified on CI. Shared test
  code must use only the `expect` `LocalDate` API.
- **NHS Couch to 5K is not implemented.** The beginner plan is original; see
  `LICENCES_AND_ATTRIBUTION.md`.

### Part 2 (done, accepted for continuation)

- **Part 2 is done:**
  - cross-week quality scheduling (the Monday/Sunday defect);
  - returning-runner restart;
  - readiness across short breaks;
  - accurate explanations.
- **Records:** read [docs/coaching-0.20/HANDOVER.md](docs/coaching-0.20/HANDOVER.md) and
  [PART_2_IMPLEMENTATION.md](docs/coaching-0.20/PART_2_IMPLEMENTATION.md).
- **Owner decision:** accepted for continuation into Part 3.
- **0.19.0-test1 / 32:** published from `b3c13c32`, and its APK, certificate and upgrade from 0.18
  are verified. The publication record is in `docs/reliability-0.19/HANDOVER.md` on
  `feature/0.19-running-reliability`. Physical GPS acceptance continues during the owner's normal
  running.

## Previous task — 0.19 running reliability programme, Part 1C · MAJOR

- Part 1C (recording quality, data integrity, final GPS hardening) is committed on
  `feature/0.19-running-reliability` from `52b21729`: `9736e2f6`, `4ca50bf2` and the documentation
  commit. Read [PART_1C_IMPLEMENTATION.md](docs/reliability-0.19/PART_1C_IMPLEMENTATION.md) first.
- CI [run 46678548517](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46678548517) on
  `4c31465e` passed: the iOS and focused Android checks.
- An owner test build needs the signing proposal in section 12 approved. Then comes the staged
  physical run in section 11. Do not claim GPS is fixed without it.
- Stop for owner review. Part 1D or Part 2 needs explicit approval. No version bump, release or
  main merge is authorised.

## Previous task — 0.19 running reliability programme, Part 1B · MAJOR

- Part 1B (GPS reliability implementation) is committed on `feature/0.19-running-reliability`
  from `c7b2e9cc`: commits `3f3bab6c`, `360d6106` and the documentation commit. Read
  [PART_1B_IMPLEMENTATION.md](docs/reliability-0.19/PART_1B_IMPLEMENTATION.md) first.
- The candidate is tested in code only. Next comes the owner's physical S24 locked-screen run
  against Samsung Health (section 9 of that document). Do not claim GPS is fixed without it.
- Stop for owner review. Part 1C (persisted quality model and eligibility) needs explicit
  approval. No version bump, release or main merge is authorised.

## Previous task — 0.19 running reliability programme, Part 1A · MAJOR

- Part 1A is a documentation-only investigation and design on
  `feature/0.19-running-reliability`, based on `59c71874d92765ad922c49c3c8121490e22606d8`.
  Main and the published development build are 0.18.0-test1 / 31 at this baseline.
- Start with the [Part 1A handover](docs/reliability-0.19/HANDOVER.md) and its
  linked research, design and test plan. The published recorder retains the
  known late-batch rejection mechanism. The 30 November recording instead
  strongly supports callback starvation at the recorder boundary. Its cause
  remains open.
- Part 1A was reviewed (Part 1A-R) and Part 1B was then authorised (above).

## Completed task — UI Redesign v2, checkpoint G.1

- The owner approved checkpoints A–G and authorised G.1: the six remaining screen refinements,
  iOS test hardening, version 0.18.0-test1 / 31, full CI, squash merge of
  [PR #56](https://github.com/mmwiza1/Race-day-dreams/pull/56) and publication of the development
  release, with no further approval gate unless a release blocker appears. No stable tag.
- Implementation and evidence: the handoff's "Claude checkpoint G.1" section, the
  [final report](docs/UI_REDESIGN_V2_FINAL_REPORT.md), the
  [Phase 8 matrix](docs/UI_REDESIGN_V2_PHASE8.md) and the
  [G.1 review](docs/design-review/claude-g1-final/README.md).
- If resumed before the merge: check the PR head's CI. If it is green, confirm that the merge
  tree differs from the tested commit only in `docs/`, then squash-merge.
- If resumed after the merge: verify the main workflow and the `development` release (APK and
  iOS downloads, checksums, signing certificate, update manifest version code 31). Record the
  results, then close the programme.
- Earlier checkpoint history is in the handoff (Phase 5A, Claude A–F, G).

## Previous task — Parts 1–4 integration and 0.17.0-test1 publication

- Completed. [PR #55](https://github.com/mmwiza1/Race-day-dreams/pull/55) was merged as
  `ce2efe6806caca0eeb26530f1edc20e1b31944ac`. The
  [merged-main workflow](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45959066129)
  passed after a focused retry for an iOS UI-test build timeout. The signed APK, update
  manifest and iOS developer downloads were verified on the
  [rolling release](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development).
  The following entries are historical. Physical checks and independent audits remain separate.

- On 26 November the owner authorised pushing the existing reliability branch, opening
  one integration PR against `main`, merging after all mandatory exact-head checks and
  screenshot review, and verifying the rolling development publication. Stop after
  publication verification. The independent audit is a separate task.
- The local Parts 1–4 checkpoint is `b1e9439a51567018d6a20dd02a0c906349f947b2`.
  Live main was `7823372c81d3fe09c9485ed6de5ee461d546f593` and an ancestor; the previous
  published build is 0.16.0-test1 / 29. This candidate prepares 0.17.0-test1 / 30.
- Use the pre-existing branch `ccr-60f602a7-tfmok3-reliability` and
  [integration PR #55](https://github.com/mmwiza1/Race-day-dreams/pull/55).
  [Draft Android formatting](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45889671296)
  passed. The first [draft shared run](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45889671295)
  exposed legacy substitution fixtures that expected the pre-expansion catalogue. Retained
  exact beginner expectations and added exact experienced rankings for the expanded catalogue,
  keeping a separate no-evidence case. The corrected local shared domain, health, storage and
  retained domain suite passed; visual guidance passed for 246 exercises and 14 routines.
  The next ready run's formatting failure was corrected with the repository formatter.
  Local Android lint and the non-debuggable release APK check passed. The
  [unsigned iPhone compile](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45891449399/job/140155027188)
  exposed a Core Location enum reference that Android cannot compile-check; the candidate now
  uses the value scoped under its Kotlin/Native enum type.
- Ready candidate `013585be` passed [Apple shared, simulator UI and unsigned device](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45892236357).
  The [Android matrix](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45892236302)
  reported three common fixture failures in workout capture, artwork dimensions and exercise
  ranking. API 35 also timed out saving the bouldering fixture and API 28 timed out saving
  manual weight. The test corrections cover the updated form and reviewed assets, preserve the
  substitution lifecycle assertions, and close the keyboard before save taps. The first local
  focused run passed artwork and substitution before an Android system crash. Run the full
  Android and Apple checks on the corrected head.
- PR #55 is ready. When
  API 35 publishes canonical screenshots, fetch the resulting commit and validate the
  actual source fingerprint, screenshot evidence and checks on the final PR head.
- Squash merge only when the full Android and Apple gates pass on the final head.
  Verify post-merge CI and release asset provenance, Android package, version, signing
  identity and SHA-256, update manifest, and all three unsigned iOS artifacts.
  Do not create a production tag or start audit work here.

## Development history — Parts 1–4 reliability work (owner request, 25 November 2026)

- Use one integration branch, `ccr-60f602a7-tfmok3-reliability`. The active worktree
  is `/workspace/scratch/rdd-reliability`. Part 1 was fetched at
  `58cf94c4e6749cf2df97a55f7d487a0b1624e1ea`; `a8d17a5a` and `c77d5d15`
  were verified as ancestors. The branch has no integration PR at this checkpoint.
- Part 1 remains intact: R-01 readiness wording, R-02 effective-frequency intensity,
  and the [GPS #54 investigation](docs/GPS_ISSUE_54_INVESTIGATION.md). The owner's
  available diagnostic and ordinary backup cannot establish the fix-delivery cause.
  Recording behaviour remains unchanged.
- Part 2 work: exercise-first historical gym entry, compact set editing and optional
  details, date-only scheduling and a distinct missing-duration value in the existing
  backup contract. Gym Now's early start retains the selected original prescription
  and records actual times. Calendar displays completion on the scheduled date.
  Shared persistence rejects duplicate completed sessions across programme revisions.
  Running adds a today shortcut to its existing reviewed one-off move.
- Part 2 verification: debug app and instrumentation APKs built. Formatting and diff checks
  passed. 53 focused JVM tests passed (21 gym execution, 19 association, 13 strength evidence/JSON).
  13 distinct focused API 28 cases passed across the development checks: historical entry in light
  and dark, earlier date and set/PB persistence, source editing, earlier running moves, truthful
  date-only history, and eight gym execution/storage cases covering direct duplicate rejection,
  recovery, original links, rollback and complete backup. The initial emulator aborted in Android's
  window-manager watchdog. The calendar path, affected assertions and exact duplicate checks were
  subsequently verified. No iOS simulator, API 35/36 or physical-device runs were requested or run.
- Local screenshots and test logs are under `/workspace/scratch/rdd-part2-evidence`. Reviewed
  `historical-entry-light-review.png`, `historical-entry-dark.png`, and `gym-early-final-light.png`.
  The Android historical form was updated. The shared scheduling/storage changes build on Android;
  iOS runtime verification is outside this checkpoint.
- Part 3 is authorised on this same branch, starting from local `dcde902c` and remote
  `58cf94c4`. Complete A (diagnostics), B (Gym Now), C (catalogue), D (duplicate runs), then
  E (treadmill). Stop for explicit Part 4 approval. Keep the GPS acceptance/distance rules pending
  a fresh real-world trace. No push, additional PR, version change, release or full matrix.
- A: Android records parallel coordinate-free delivery, loss, pause and staging evidence. Each
  report is a bounded snapshot, local to the installation, reviewed in Settings before manual
  export. Apple captures into the same report format. Report counts reflect the last written
  checkpoint, and a killed process may leave no final interruption event. App backup formats
  exclude these diagnostics. See [GPS investigation](docs/GPS_ISSUE_54_INVESTIGATION.md).
- A verification: two common JVM cases passed for delayed batches, rejection,
  missing acknowledgement and bounded timelines. Debug app and test APKs built. API 28 passed all
  seven focused diagnostic export/store and staging checks. See
  `/workspace/scratch/rdd-part3-diagnostic-instrument.log`. Apple simulator execution needs macOS.
  Task A is committed locally as `0ab53804` and `0f2899a1`. The live Android emulator service also saved a
  coordinate-free report with 36 callbacks, 35 accepted and disk-acknowledged points, and
  manual pause/resume events. This used injected emulator locations. The physical S24 trace is
  pending. Recording and persistence failures are covered; broader non-recording incident reporting
  was left out of this checkpoint.
- B implements a shared multi-group review and equipment-aware alternatives using the original
  planner's target and substitution rules. Local commit `1b13704c`. Two JVM and two API 28
  Compose cases passed, including actual replacement before Start with an empty set log.
  Preview capture is `/workspace/scratch/rdd-part3-evidence/gym-multi-group-preview-light.png`.
- C adds 26 catalogue entries (246 total), refreshed search aliases, and resistance bands
  plus secure anchors as separate equipment capabilities. Provenance passed for 247 assets,
  strict visual guide coverage passed 246/246 exercises and 14/14 routines, and the legacy
  catalogue suite passed 240 checks. The first JVM batch required updating the frozen catalogue
  boundary assertion to retain the original boundary at index 219 and verify the new appended
  entries. The revised focused JVM batch passed all 24 cases. Local commit `c6e99cb4`. Soldier
  get-up awaits a confirmed definition.
- D adds reversible duplicate-run comparison, including close same-source candidates. The exact
  1.5/5.1 km fixture selects Fitbit for counted evidence while retaining native plan provenance.
  Owned-record choices survive app backup and take effect again when the matching provider record
  is reimported. App backup still excludes provider histories and therefore provider-only pair
  choices. The first JVM domain batch passed 46 cases. Storage and Android comparison checks then
  passed, including reimport after core backup. Local commits `963e539d` and `ace37c53`.
- E reuses the actual-run form for explicit indoor treadmill entry, with optional planned-workout
  association and optional historical start time. App-owned treadmill classifications are retained
  in activity JSON. Health Connect's treadmill type and HealthKit's broader indoor flag are kept
  separately from source identity. Matching imported records reuse the physical-session grouping.
- Part 3 debug and instrumentation APKs built. Final focused JVM batch passed 55 cases (12 run
  grouping, 10 HealthKit mapping, 33 SQLite/activity/backup). Formatting passed for 1040 Kotlin and
  95 Java files. No database or backup version bump. API 28 passed 17 distinct focused cases:
  seven diagnostics, two Gym Now, three run comparison and treadmill, and five catalogue/run
  evidence regressions. See the logs and captures under `/workspace/scratch/rdd-part3-evidence`.
  Native iOS, the full device matrix and a physical S24 run are separate checks.
- Part 3 was pushed for preservation at `b6dcfa4d5ebc06ea48164411c61935dd04e98888`.
  The branch is unmerged. Keep GPS calculation changes deferred until a new outdoor
  diagnostic trace is available.
- The owner authorised the 26 November visual-hardening checkpoint on the same branch.
  [UI design standards](docs/UI_DESIGN_STANDARDS.md) are mandatory through `AGENTS.md`.
  The shared duplicate comparison uses selectable recording summaries, a saved-choice
  indicator and a separate confirmed local-copy action. Treadmill entry has a clearer
  heading and shorter timing guidance. The existing recording, grouping, storage and
  ownership rules still apply. Keep the checkpoint local and wait for explicit Part 4 approval.
- The focused UI review also covered the existing Gym Now setup/preview and historical
  logging captures. On API 28 the diagnostic session list, JSON review and Android save picker
  were opened with the Part 3 emulator recording fixture. Broader optional UI backlog:
  make the Gym Now generated result easier to reach from the long setup; review action
  hierarchy in historical set entry; give diagnostics a scannable session summary with raw JSON
  available for review and export. The long treadmill duration label sits close to the preceding
  field at 200% with the keyboard open. Consider a shorter label with the format as help text.
- Visual-hardening verification: final debug and test APKs built and formatting passed. API 28
  passed duplicate selection, cancellation and provider ownership, and unplanned treadmill entry
  in light and dark at approximately 360dp with 200% text. The planned treadmill association
  also passed in light. Actual captures exposed a clipped removal warning at 200%. The final
  review confirmed the shorter scrollable warning and both dialog actions were readable.
  Evidence and focused logs are in `/workspace/scratch/rdd-ui-hardening`. Native iOS,
  physical-device, manual TalkBack and full integration gates remain outside this checkpoint.
- The follow-up Part 3 correctness checkpoint builds on local UI commit `ed0bc4e8`.
  The 1.5 km RDD / 5.1 km Fitbit fixture reproduced inconsistent baseline and shoe counts.
  Baseline, adaptive and weekly coaching now use the shared counted-run projection.
  The history snapshot retains both sources and their underlying PB links, and the
  athlete can still count both separately. Shoe mileage uses the counted recording's
  distance and its assignment, or an unambiguous assignment from another copy.
  Gym Now maps Machines and Cables to their typed setups for generation and substitutions.
  One-off templates can select machine alternatives. Bands and anchors remain independent.
  Four regression assertions failed before the fixes. The final focused run passed 83
  shared-domain tests and 33 SQLite activity and backup/restore tests. Shared Android UI
  compilation passed. Device tests and native iOS compilation were outside this checkpoint.
  Logs are in `/workspace/scratch/rdd-part3-correctness`. Stop for review before Part 4.
  Preserve the local commits and the existing remote branch.
- Part 4 was explicitly authorised after `e7753f68` on the same branch. Independent
  Running, Gym / Strength, Bouldering and Settings accents use existing portable settings,
  without a schema or backup format change. Settings defaults to green and the other defaults
  follow their existing theme roles. The targeted UX changes cover treadmill duration entry,
  a readable diagnostic summary with full JSON, a separate Gym Now preview and clearer
  historical set and save actions. The 360 dp, 200% manual treadmill check exposed a
  shared scroll viewport extending behind the Android keyboard. Keyboard insets now
  shrink the viewport before scrolling is measured. Rechecked on the final Android build:
  the real keyboard was visible while the focused duration, typed value and format example
  stayed readable. Android debug and instrumentation APKs built. All eight focused
  SQLite backup/restore tests and the repository formatting check passed. API 28
  passed the accent, contrast, relaunch, Gym Now, historical logging and treadmill flows
  in light theme, and the colour, Gym Now, historical logging, treadmill and diagnostic
  review/export flows at 200% text in dark theme. Visually inspected diagnostic summaries
  in both themes. Android aborted the light diagnostic test after the capture with
  `INSTRUMENTATION_ABORTED: System has crashed`. The API 35 image could not provision
  its partition in this workspace. Native iOS,
  hardware and the full Android/iOS matrix are reserved for integration. Logs and source
  captures are in `/workspace/scratch/rdd-part4`. The visual review archive is in
  `/workspace/shared/downloads/Race-Day-Dreams-Part4-UI.zip`. Stop for owner review and
  independent audit. After approval, reopen the light diagnostic JSON and export on a stable
  Android emulator during final integration. Keep this branch local and leave the version,
  PR and release state alone.
- Part 4 Gym Now amendment: the designed workout form puts effort scale and training priority
  under a collapsed Advanced training preferences section with plain-English RPE and RIR
  explanations. Defaults remain RPE and Strength first. Switching to RIR and Balanced still
  affects generation after the section is collapsed. Android debug and test APKs built.
  Two focused API 28 tests passed in light theme and the advanced-options test passed in dark
  theme at 200% text. Inspected the collapsed, effort and priority states at 360 dp in both
  themes. Logs are in `/workspace/scratch/rdd-part4-advanced` and captures are in
  `/workspace/shared/downloads/Race-Day-Dreams-Gym-Advanced-Preferences.zip`.

## Previous task — Piece 5B (training programme, PR #51; merged as `7823372c`)

- Continue [PR #51](https://github.com/mmwiza1/Race-day-dreams/pull/51) on
  `ccr-60f602a7-tfmok3-training` in `/workspace/scratch/rdd-piece5b`. The primary
  checkout contains unrelated experimental history. Do not change it or parked PR #50.
- Owner authorised squash merge only after every software release gate and visual review.
  Base inspected at `60b5201b`; initial head `0bc2a4a0` passed its
  [draft shared run](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45473777369).
  The draft skips the unfiltered Android matrix and unsigned iPhone build.
- Piece 5B release candidate is `0.16.0-test1` / 29 (iOS `0.16.0` / 29).
  Database and backup formats are unchanged; keep the published signing identity.
- Changes: runner-approved rebuilds cap later weeks and individual sessions at the
  rebuilt workload until further review; timed recoveries keep active-time targets,
  with estimated distance budgeted separately. Workout details display recovery seconds.
  Added multi-runner review, Android recording/backup/upgrade, iOS live and five
  canonical capture scenarios. See [handover](docs/HANDOFF_5A_TO_5B.md).
- PR #51 is ready for review. API 28 local checks passed the in-place upgrade
  from the published 0.15.5 source with a temporary test key (identical database
  fingerprint), timed recovery link and complete backup, and dark 200% readiness.
  Both capture tests passed after correcting their navigation selector to Home
  and all five captures were reviewed. The replacement Android full gate is
  required on the new head; the earlier Android run was cancelled for the
  reproduced test defect. See the PR body for the active CI links.
- The first full gate on `813e6c15` passed API 35/36 and the unsigned iPhone
  build. API 35 verified 524 original captures and the signing/upgrade guard.
  API 28 stopped at a process crash without a stack in the existing Gym Now
  capture; that test and three preceding captures passed in a focused API 28
  reproduction. Only the failed API 28 job was retried on that head.
- [Android on `6340e671`](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45498117903)
  passed 857 tests and 524 valid captures on each API 28/35/36. Canonical screenshots
  have source fingerprint `e200244d13df7e525375a78dc4dc3680c17af4b9500e3057fc844dcf7baaba0f`.
- [Apple on `6340e671`](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45498117924)
  passed shared Native, simulator startup, unsigned device and four existing
  UI cases. The new case failed before recording. Focusing the Compose label
  opened the native keypad, as shown in the failed test's accessibility tree,
  while XCTest's `typeText` could not find native text-field focus. The next
  candidate taps digits on the actual keypad and retains all playback assertions.
- Exact head `eb1bb928` passed [Android](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45508070892)
  with 857 tests and 524 valid captures per API and no skipped tests. Rechecked the
  five new exact-head captures against the canonical images; only status bar
  pixels differ. [Apple](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45508070662)
  passed Native/shared, startup, unsigned builds and four existing UI cases. The
  new case entered 30 seconds, saved the workout and displayed Step 1 of 3,
  then failed to find Complete open step while the workout control disclosure
  was closed. Open it in XCTest before completing the step. All runtime,
  pause and interruption assertions still apply.
- The additional 13-profile probe passed 65 generated reviews and 324 assertions,
  including duplicate watch evidence, a missed recurring day, incomplete sync
  and actual heavy lower-body training. The PR body records the evidence.
- Extra API 28 probes passed actual foreground interval execution with a timed
  pause and retained run linkage, and a real old weekly review was actionable
  after upgrade. The rebuild proposal survived complete export and restore.
- Exact next steps: obtain green unfiltered API 28/35/36 and Apple shared/UI/device
  jobs, verify the canonical screenshot commit and source fingerprint, then
  merge if all required gates pass. Verify development publication before
  claiming release completion. Create the separate audit documentation PR only
  after the confirmed merge. Physical-device checks remain separate.

## Current verified baseline (20 November 2026)

- **Latest: `main` = `e46d884d` (0.15.2-test1 / 25, iOS 0.15.2 / 25), PR #30 merged (checkpoint
  269).** Published and verified by download on 21 November 2026: APK SHA-256 `8f484d61…b6d2`,
  signer cert `e7af758a…929d`, versionCode 25, `latest-update.json` versionCode 25, unsigned `.ipa`
  `4348bc50…8878`. Battery/performance work (0.15.3-test1) is in progress below.
- **Earlier: `main` = `66e963fb` (0.15.1-test1 / 24, iOS 0.15.1 / 24), the first release-signed
  publication (checkpoint 268).** The 0.14.0 details below are kept as the earlier verified state.
- **`main` = `44987a3bd9e0a03686a5caad64524ed7832de908` (0.14.0-test1 / versionCode 22; iOS 0.14.0 /
  build 22).** Verified live on 20 November 2026 (git, PR, Actions and the `development` release).
- [PR #26](https://github.com/mmwiza1/Race-day-dreams/pull/26) (bouldering, battery audit, handover)
  was squash-merged by owner approval ("please merge") as `44987a3` at 22:02 UTC on 19 November.
  Merged tree == verified head `b51f8b1` (canonical screenshots only) / source `159da63`. The PR-head
  gate on `159da63`: Android run 44607724202 and shared run 44607724201 SUCCESS (apple-shared
  attempt 1 stalled 45 min in setup-gradle with no log, an infrastructure loss; attempt 2 passed).
- Post-merge `main` run [44624667007](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44624667007)
  attempt 2 SUCCESS, including publish-test-release. Attempt 1 failed only in the iOS XCUITest
  `testFavouriteSurvivesRelaunchWithoutLocationPermission` ("The native Files picker did not expose an
  actionable Save control" after 60 s; iOS system UI, GPX export untouched by PR #26, passed on every
  PR run); one rerun of the failed job passed. Treat a repeat as a flaky test to harden, not rerun.
- **Published and checked by download:** `Race-Day-Dreams-0.14.0-test1.apk` 59,549,417 bytes, SHA-256
  `d8cf2fb37343bcfc5bc9f85cdcf482c0ead4d5c4b2f11e7128e4db817feb7e18`; `.sha256`, `latest-test.apk`
  alias and build-info all match; `development` tag → `44987a3`; build-info records iOS 0.14.0 / 22
  (simulator `2b0f9e50…`, iPhone unsigned `800bdd5d…`).
- Data formats: SQLite schema **20**, root JSON backup **14** (adds `climbing`), raw recording archive
  **3**, complete backup package **1**. Still no INTERNET permission in 0.14.0.
- **Signing finding (20 November):** every published APK is debug-signed with a *different* throwaway
  "CN=Android Debug" certificate, because `app/build.gradle` has no signing config and each CI runner
  creates a fresh debug keystore. Certificate SHA-256: 0.12.2 `1b241e16…`, 0.12.3 `01f3438b…`,
  0.13.0 `b3837765…`, 0.13.1 `1bbbdccc…`, 0.14.0 `56695050…`. **No existing installation can be
  updated in place by any other published build**; users have always had to back up, uninstall and
  restore. PR #27 addresses this.

## Previous verified baseline (19 November 2026 — 0.13.1; kept for history)

- Repository `mmwiza1/Race-day-dreams`, default branch `main`. **`main` = `2196212f0315da0cad5c9e6f1ed93c8da499d463`
  (0.13.1-test1 / versionCode 21; iOS 0.13.1 / build 21).** Verified live on 19 November 2026
  (git log, GitHub PR list, Actions and the `development` release), not copied from a summary.
- Merged and verified, in merge order (all squash-merged; each merged tree equals its verified PR head):

  | PR | Scope | Merge commit | Verified PR head / source | Post-merge `main` CI |
  | --- | --- | --- | --- | --- |
  | [#24](https://github.com/mmwiza1/Race-day-dreams/pull/24) | 0.13.0-test1 shared Kotlin Multiplatform / Compose Multiplatform Android + experimental unsigned iPhone app | `f7be1ab` (00:13 UTC) | head `529d310` (canonical screenshots) / source `039044a` | [44427299471](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44427299471) SUCCESS |
  | [#23](https://github.com/mmwiza1/Race-day-dreams/pull/23) | Staged draft/ready/main CI; unsigned iOS Simulator + iPhone ZIPs published with the APK from one commit; Skia/Skiko licence inventory | `146cde4` (01:48 UTC) | head `367200b` / source `a392ff9` | [44439687824](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44439687824) attempt 2 SUCCESS (re-ran only jobs lost to a Maven 404 and a lost Mac runner) |
  | [#25](https://github.com/mmwiza1/Race-day-dreams/pull/25) | 0.13.1-test1 Progress and Strength analytics dashboards | `2196212` (12:55 UTC) | head `456af32` (canonical screenshots only) / source `cfcd163` | [44528431552](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44528431552) SUCCESS first attempt |

- **Latest verified development build:** the rolling [Latest Development Build](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development)
  was published by run 44528431552 from commit `2196212` and checked by downloading every asset:
  `Race-Day-Dreams-0.13.1-test1.apk` 59,172,526 bytes, SHA-256
  `01703354747640b5081f9746fb4e7d97ea8f94360e7ab52bf32a05cd4788619d` (aapt: org.racedaydreams,
  code 21, 0.13.1-test1, no INTERNET permission); `-ios-simulator.zip` 67,003,022 bytes, SHA-256
  `8037b8451695b5437a001937261e815f97aa05df06c480a981ecf2a833b408f5` (Info.plist 0.13.1/21,
  iPhoneSimulator, unsigned); `-iphoneos-unsigned.zip` 41,620,321 bytes, SHA-256
  `5fd7d9ecd3c1b3991598c78aec0c02289708cb928f3f0d4ac93e87f53bc86519` (0.13.1/21, iPhoneOS,
  unsigned). `latest-*` aliases are byte-identical; `.sha256` files and build-info match; older
  0.12.2, 0.12.3 and 0.13.0 assets remain. Debug-signed / unsigned test builds only: no stable
  tag, Play Store, TestFlight or App Store distribution exists.
- Data formats unchanged since 0.12.1: SQLite schema **19**, root JSON backup **13**, raw recording
  archive **3**, complete backup package **1**. Android permissions unchanged; no networking.
- Last full software gate (PR #25 source `cfcd163`, PR-head runs
  [44520369536](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44520369536) and
  [44520369623](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44520369623), repeated on
  `main`): Android API 28/35/36 full instrumentation with 459 source-bound captures, lint,
  formatting, guidance, domain/schema/backup/release checks; iOS Native tests, framework link,
  simulator build and SQLite-19 startup, 4/4 XCUITests and unsigned iPhone build.
- **Outstanding physical acceptance (UNPERFORMED; software/emulator/simulator success is not
  hardware acceptance):** Galaxy S24/Pixel/Xiaomi and a real iPhone; outdoor GPS accuracy;
  locked-screen/background recording; real Health Connect, HealthKit and BLE heart-rate monitors;
  audio cues, battery and OEM background behaviour; rotation; human TalkBack and VoiceOver. The
  iPhone app needs the user's own Apple signing. Checklists live in `TEST_BUILD.md`.

## Active work — reliable Android app updates (PR #27, owner request, 20 November 2026)

Branch `feature/android-app-updates` from `main` `44987a3`; draft PR targeting `main`. Scope:
consistent APK signing via protected CI secrets (never committed), safe in-place upgrades preserving
all data, in-app update check against the official GitHub `development` release, verified download
(size, SHA-256, package, newer versionCode, same signing certificate as the installed app) and
Android's user-approved installation, a compact Settings "App updates" card with an optional
notification, release/CI verification, documentation and tests. Classified **major /
security-sensitive**. Android only: no iOS updater, TestFlight or App Store work. No battery
optimisations here.

Hard constraints: **do not merge without the owner's explicit approval; do not generate, publish or
transition a production signing identity or expose credentials without explicit authorisation.**
If signing needs the owner, document the exact setup and stop only the dependent signing/publication
steps. Never uninstall apps or delete user data automatically; never claim seamless updates for
installations that cannot support them (all existing debug-signed installs).

## Standing owner instructions (20 November 2026)

- Every iOS download section (release notes rendered by `scripts/release-notes.py`, README,
  TEST_BUILD) includes the **unsigned iPhone .ipa** link (`Race-Day-Dreams-<version>-unsigned.ipa`,
  `Race-Day-Dreams-latest-unsigned.ipa`), clearly labelled unsigned / re-sign before installing.
- Every progress update to the owner states an ETA (UTC) for the next result. Poll CI no more often
  than every 15 minutes (a background until-loop that stops on the first failed job).

## Active work — 2026 product experience redesign (owner request, 21 November 2026)

- **Plan:** a phased presentation-layer redesign, described in [docs/DESIGN_2026.md](docs/DESIGN_2026.md): benchmark, inventory, design system and roadmap C1–C8.
- **Phase B:** a PR on branch `ccr-60f602a7-tfmok3` (from `main` `9cf6774c`) demonstrates the design system on running Today, strength Today and Progress.
  - The new components are in `sharedUi/.../RddDesignSystem.kt` and `WeekAtAGlance.kt`.
  - Before images are in `docs/design-2026/before/`.
- **Status (22 November 2026):**
  - The owner approved Phase B and authorised merging PR #36 after one correction: the distance-only "Same days last week" comparison now shows in Distance mode only.
  - No version bump. The `main` workflow republishes the rolling `development` build as usual.
  - Next phases (V1 Running trends, V3 Strength progression, then C1–C8) each need separate owner authorisation. See `docs/DESIGN_2026.md` §3c, §5 and §6.
- **Phase B post-merge verification (22 November 2026):** PR #36 was squash-merged as `main` `730fd97d`, with a tree identical to the verified PR head.
  - The `main` run [45032992162](https://github.com/mmwiza1/Race-day-dreams/actions/runs/45032992162) passed. It covered Android API 28/35/36, Apple shared and device, formatting and guidance, and republished the rolling `development` release. The version is unchanged at 0.15.4-test1 / 27.
  - Verified by download:
    - the build info names `730fd97d` and run 45032992162;
    - the APK SHA-256 `01e89594…5ed2` matches its `.sha256` and the `latest-test.apk` alias;
    - apksigner reports certificate `e7af758a…929d`;
    - aapt reports `org.racedaydreams` / 27 / `0.15.4-test1`;
    - `latest-update.json` has versionCode 27, commit `730fd97d` and the same APK SHA and certificate;
    - the unsigned .ipa SHA-256 `e4a40636…00be` matches its `.sha256`.
  - On `main`: `RddDesignSystem.kt`, `WeekAtAGlance.kt`, `RunningTrendExplorer.kt` and `docs/DESIGN_2026.md`, with V1 and V3 marked as major priorities.
- **V1 Running trends (owner-authorised 22 November 2026):**
  - A draft PR from `ccr-60f602a7-tfmok3`, which merges `main` 730fd97d.
  - It moves the Training trends screen onto the shared explorer (§3d), adds heart rate as a fourth measure, and adds long-range month labels, steppers and a missing-data key.
  - Do not merge or release without explicit owner approval.
  - Do not start V2, V3, V4 or C1–C8.
- **V1 merged:** PR #37 was squash-merged as `main` `dbdfac0a`.
  - The post-merge run 45083875183 passed. API 35 needed one rerun after an onboarding "5K" visibility timing flake.
  - It republished 0.15.4-test1 / 27 with APK SHA-256 `44f59e31…3f2d` (matching its `.sha256` and the alias), certificate `e7af758a…929d`, manifest commit `dbdfac0a`, and .ipa SHA-256 `ca123db2…d3ee`.
- **Expressive tab composition:** see `docs/DESIGN_2026.md` §3f.
  - Applied to Strength and Progress → Strength training in PR #38.
  - The owner approved the direction app-wide on 23 November 2026, applied per screen purpose rather than copied: V3 final refinements are in PR #38, and each later screen group gets its own draft PR (see `docs/DESIGN_2026.md` §3g). No merge without explicit approval.
  - Workstream branches are stacked on V3 (`ccr-60f602a7-tfmok3`) while PR #38 is unmerged. The Home PR targets the V3 branch, so its diff holds only Home changes. Retarget it to `main` once V3 merges. Draft checks for a stacked PR are started by `workflow_dispatch` of "Shared Android and iOS checks" on its branch, because that workflow's `pull_request` trigger only covers PRs into `main`.
  - Planned order: W1 Home → W2 Plan and Calendar → W3 Progress Running/Overview → W4 activity, live, Gym Now and race/recovery screens → W5 onboarding (with the Galaxy S24 goal-selection retest), library, settings, bouldering and empty states.
- **V3 merged and published (23 November 2026):** PR #38 was squash-merged as `main` `2e2345a7`, with a tree identical to the verified head `2c796b06`.
  - Post-merge run 45149065398 passed. API 35 needed one rerun after the known onboarding "5K" timing flake.
  - It published 0.15.4-test1 / 27 from commit 2e2345a7.
    - APK SHA-256 `db552154…71b5f`, matching its `.sha256` and the `latest` alias.
    - `apksigner` certificate `e7af758a…929d`.
    - Unsigned .ipa SHA-256 `d80f6217…3efee`.
- **W1 Home merged (23 November 2026):** PR #39 was squash-merged as `main` `95305f41`, with a tree identical to the verified head `f7d4ff29` (source `8926dc51`: Android API 28/35/36, canonical screenshots, iOS shared and device all green).
  - Post-merge run 45175748454 passed. iOS apple-shared needed one rerun after a simulated GPS fix did not arrive in time.
  - It published 0.15.4-test1 / 27 from commit 95305f41.
    - APK SHA-256 `19fe06d6…18e8`, matching its `.sha256`, the `latest` alias and the update manifest.
    - `apksigner` certificate `e7af758a…929d`.
    - Unsigned .ipa SHA-256 `07616f5c…7080`.
- **Visual modernisation W2–W4d merged (23 November 2026):** integration PR #47 was squash-merged as `main` `471d5290`. The tree is identical to its verified head `8b3e7cb8`: source `eadf2de3` passed Android API 28/35/36, iOS shared and device, and one canonical screenshot regeneration of 524 captures.
  - It supersedes #42 (W2), #40 (W3), #41 (W4a), #43 (W4b), #45 (W4d) and #46 (docs). The owner chose one integrated validation over six separate runs. Those PRs are closed with comments naming their final heads, which went in unchanged.
- **W4c merged (23 November 2026, owner's conditional approval):** PR #44 was squash-merged as `main` `aa6fa233`. The tree is identical to its verified head `58cbe2f0` (source `b3812f81` = `main` `471d5290` + W4c). It includes the three owner-required fixes:
  - Android bouldering has a single app-bar Back, and iOS keeps its in-content Back.
  - The race-date countdown reads "Today".
  - Milestone titles have no ✓ and are announced with "Recognised <date>".
- **Final `main` verified:** run 45243713104 on `aa6fa233` was green on attempt 1.
  - It published 0.15.4-test1 / 27 from `aa6fa233`.
    - APK SHA-256 `5bbf7ed9…`, matching its `.sha256`, the `latest` alias and the manifest.
    - `apksigner` certificate `e7af758a…929d`.
    - Unsigned .ipa SHA-256 `a44de976…`.
  - The earlier `471d5290` run was cancelled by the next push to `main` before its API 28 and 35 infra reruns finished; `aa6fa233` covers that tree.
- **Whole-application audit (report only, 23 November 2026):** `docs/AUDIT_2026-11.md`, with area reports in `docs/audit-2026-11/`.
  - 24 confirmed bugs (P1 4, P2 16, P3 4) and 35 risks; no P0.
  - Top items:
    - D-3: the published APK is debuggable;
    - D-1 and D-2: version not bumped and stale release notes;
    - B-01: HealthKit runs dated in UTC in Calendar and review;
    - A-B1 and A-B2: Android recording edge cases.
  - Nothing is implemented. Fix-forward priorities wait for owner approval.
  - **Correction:** the API 35 "5K not displayed" flake is Home's "Current goal" text after recreation (a test-timing issue), not the onboarding goal control. It is not evidence for the Galaxy S24 issue.
- **Recurring CI flakes, for the reliability review (not visual work):**
  - **iOS `RunningWorkoutPersistenceTests.testFavouriteSurvivesRelaunchWithoutLocationPermission`:** three failures on loaded macOS runners on 23 November 2026, at "Could not reach Pause" and at the `gpsReady` wait on line 159. It also caused a job timeout. The simulated location fix is unreliable under load.
  - **Android API 35 onboarding "5K" not displayed:** seen after the V1 and V3 merges.
  - **Android Compose test-thread errors:** "multithreaded access to SnapshotStateObserver" and "performMeasureAndLayout called during measure layout", in tests unrelated to the change under test.
  - **Infrastructure:** `adb: device offline` and HTTP 429 download limits.
- **Remaining visual modernisation, owner-authorised 23 November 2026:** develop it concurrently, one draft PR per workstream into `main`.
  - **Workstreams:**
    - W2: Plan and Calendar, plus the hybrid same-day Home evidence.
    - W3: Progress Running and Overview.
    - W4: supporting screens, split into W4a (history and activity details), W4b (gym, exercise library and records) and W4c (recovery, race day, bouldering and dream routes).
    - W5: onboarding, settings and empty states; see `docs/design-2026/W5-plan.md`.
  - **Coordination rules:**
    - The shared design-system files are edited only by the coordinator.
    - Each workstream writes its notes to `docs/design-2026/<W>.md`.
    - There is one screenshot cycle per PR, run serially because canonical screenshot commits conflict between branches. After a merge, the other branches merge `main` and keep their own source.
  - **Approval:** no later workstream is merged without owner approval.
- **Outstanding issue to retest (owner-reported):** the running-goal selection buttons were unresponsive on the owner's physical Galaxy S24.
  - The agreed fix is in `docs/design-2026/W5-plan.md`: reuse the working selectable cards from `SharedStartingPath`, remove the goal checkboxes, and highlight the selection in gold. It is deferred to the final hardening stage.
  - Retest it on that device after the UI modernisation.
  - Do not mark it resolved on emulator evidence alone.
  - Not in V3 scope unless authorised.
- **V3 Strength progression (owner-authorised 22 November 2026):** see `docs/DESIGN_2026.md` §3e.
  - Draft PR only: no merge or release without explicit approval.
  - No further roadmap phase after V3.
- **Proportional testing (standing owner rule, 22 November 2026):**
  - **SMALL:** focused tests and targeted validation (for example `:sharedUi:testDebugUnitTest --tests …` locally).
  - **MEDIUM:** the relevant module and integration tests.
  - **MAJOR:** progressive testing with broader verification.
  - **RELEASE:** full mandatory release and signing verification.
  - Run a full Android/iOS cycle only when the repository requires it (ready-PR canonical screenshots, merge gates), once, after all changes. Never repeat it for small visual tweaks.
- **CI monitoring (standing owner rule):** check running CI every 15 minutes and also at each job's estimated completion time. Schedule both whenever a run starts.
- **CI note:** API 35's "persistence and draft tests" step now runs close to its 30-minute limit (27 min before Phase B's added captures). A timeout with 0 failures is a time-limit issue; rerun once. Raising the limit needs owner agreement.
- **Rules:**
  - **Do not merge, auto-merge or release without explicit owner approval.**
  - Do not start the C1–C8 phases before approval.
  - No algorithm, schema, integration, recording, signing or update change.

## Release 0.15.4-test1 — UX redesign (owner-authorised, 21 November 2026)

- **Approval:** the owner approved PR #34 (UX simplification, refinements, README showcase) and authorised the merge plus the next verified development release.
- **Versions:**
  - Android `0.15.4-test1` / versionCode 27 (was 0.15.3-test1 / 26).
  - iOS 0.15.4 / build 27.
  - Release notes: `docs/RELEASE_0_15_4.md`.
- **Unchanged:**
  - signing (permanent release certificate `e7af758a…929d`);
  - the update manifest format, package ID, schemas and backups;
  - Health Connect/HealthKit and GPS recording;
  - the five bottom destinations.
- **Merge and publication:**
  - Squash merge of PR #34 after the exact-head checks on the version-bump commit and its canonical-screenshot commit.
  - The trusted `main` run publishes the rolling `development` release.
  - Its `Race-Day-Dreams-latest-build-info.txt` records the exact merged commit, CI run and every artifact SHA-256. That is the authoritative post-merge evidence; no docs-only commit is made after release.
- **Verify by download:**
  - apksigner certificate equals `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`;
  - aapt reports `org.racedaydreams`, 27, `0.15.4-test1`;
  - the APK SHA-256 equals its `.sha256` and the `latest-test.apk` alias;
  - `Race-Day-Dreams-latest-update.json` has versionCode 27 with the same SHA and certificate;
  - the unsigned `.ipa` and the simulator and iPhone ZIPs are present with matching SHA files.
- **Outstanding physical checks:**
  - an in-place update from 0.15.3-test1 on a Galaxy S24;
  - a human TalkBack and VoiceOver pass of the redesigned screens;
  - an iPhone install of the unsigned `.ipa` with the tester's own signing;
  - the earlier GPS, battery and BLE checklists in `TEST_BUILD.md`.

## Completed — UX simplification and content hierarchy (owner request, 21 November 2026)

Owner-requested redesign of Home, onboarding, Progress, Strength and Settings for review with
ChatGPT. **Do not merge, do not enable auto-merge and do not treat green CI as approval: merge only
on the owner's explicit authorisation.** Branch `ccr-60f602a7-tfmok3` (merged up to `main`
`b1e99333`), PR targeting `main`. No version bump or release unless the owner asks. Scope, design
rationale, before/after captures and deferred items: [docs/UX_REVIEW.md](docs/UX_REVIEW.md).
Training algorithms, schema, Health Connect/HealthKit, recording and bottom navigation are
untouched. Tests changed only to open the new Settings sections or select a button by its click
action; no assertion was removed.

- **Round 2 (owner review 1, 21 November 2026):**
  - Direction approved; six refinements requested and implemented:
    - strength-first Progress, and a balanced hybrid Progress;
    - Home: Coming up promoted, and its actions grouped;
    - Strength Today: planned and unplanned workouts named apart;
    - Settings: no Settings action in its own top bar, and the last opened section remembered for the session (in memory only);
    - pace averages state their sample;
    - a real first-run capture.
  - Round 1 images are kept in `docs/ux-review/round1/`. Still **do not merge**; awaiting the next owner review.
- **Round 3 (owner review 2):**
  - The first-run choice has no Back or Settings (Android and iPhone).
  - Training volume is labelled "Training volume (load × reps)" with thousands separators.
  - The README showcase is refreshed with 14 current captures under six feature headings, with one download link after the gallery. `scripts/test-showcase.py` is updated to match.
  - Round 2 images are kept in `docs/ux-review/round2/`.
  - Still **do not merge** and do not release.
- 0.15.3-test1 (battery/performance, PRs #31–#33) is published and verified by download on
  21 November 2026: APK `bbdd2224…6459`, versionCode 26, signer `e7af758a…929d`, update manifest
  commit `b1e99333`, unsigned `.ipa` `45944e77…9b2a`, main run 44886264006 all green.

## Completed — battery and performance optimisation (0.15.3-test1, owner request, 21 November 2026)

Owner-authorised implementation of `docs/BATTERY_EFFICIENCY_AUDIT.md`, with automatic merge "once
implementation, regression testing and required CI checks have passed" (this work only; do not merge
unrelated PRs). Branch `perf/battery-efficiency` from `e46d884d`. Never trade GPS accuracy, recording
reliability, heart rate or data integrity for battery, and claim no battery percentage without
physical measurements. Do not touch signing credentials or the signing-activation workflow.

- **Implemented:**
  - A-1: notification posted only on change (`NotificationUpdateGate`, cached `PendingIntent`s,
    delete intent re-shows).
  - S-1: incremental live route (`IncrementalRoutePoints` + `RecordingStore.pointsFrom`, gap-checked,
    reset on failure).
  - S-2: linear week bucketing (`RecordedWeekAggregation.byWeek`/`weeklyCounted`, trend points) and
    linear `PhysicalRunSessions.sessions`.
  - A-8 (partial): plain refreshes merged while queued (`CoachOperationRunner.refresh(merge = true)`,
    used by `CoachViewModel.refresh(autoImport = false)`).
  - I-5: iOS gym clock and checkpoint driven by app background/foreground (`AppleAppVisibility`).
- **Deferred with reasons:**
  - A-8 skip-unchanged (time-dependent derivations, side-effect writes, no change counter without a
    schema change).
  - I-1 (no demonstrably redundant commit; `last_mono` is the recovery end time).
  - A-2 (needs Battery Historian).
  - I-3 (needs a real strap).
- **Evidence:** Section 0 of the audit doc. JVM benchmarks are in `DashboardHistoryPerformanceTest`
  (its output is in the jvmTest XML).
- **Checkpoint 270 (21 November 2026, Claude):**
  - [PR #31](https://github.com/mmwiza1/Race-day-dreams/pull/31) was merged as `3b4c06b5`. Its
    tree equals the verified head `aeb8dca2` (screenshots only), whose source is `c94071ea`. All
    PR-head jobs passed.
  - Post-merge run 44855647354 attempt 1 failed in two places:
    - API 36: a launcher ANR before any test ran.
    - `apple-shared`: `testAppleHealthRequiresAnExplicitReadChoice` could not reach "Weight".
  - Attempt 2 passed API 36, but `apple-shared` failed a different test:
    `testFavouriteSurvivesRelaunchWithoutLocationPermission` could not reach "Pause" after Start.
  - Root cause: the XCUITest `tap` helper waited only 2 s before swiping. On the loaded Mac runner
    (17 s app launch), the next screen had not appeared yet, so the swipe hit the old screen or
    scrolled the new control away.
  - Fix PR `fix/ios-ui-test-transition-waits` lets the first look wait 10 s for the transition. It
    does not change assertions or the swipe count. Publication of 0.15.3-test1 waits on that PR.
  - PR #32's first run passed both iOS tests, but API 28 timed out in the new
    `CoachOperationRunnerTest.refreshesThatImportOrAreNotMergeableAreNeverDropped`. This was a test
    race: every read published an equal state, and `StateFlow` does not re-emit an equal value, so
    the waiting collector could miss the final read. Each test read now publishes a distinct
    `startingPath`. Runner code is unchanged.
- **Checkpoint 271 (21 November 2026, Claude):**
  - [PR #32](https://github.com/mmwiza1/Race-day-dreams/pull/32) was merged as `1e8f09f6`.
  - Post-merge run 44871969884 attempt 1 failed in two places:
    - API 36: another launcher ANR before any test ran. The gate fails closed on purpose and is
      unchanged.
    - `apple-shared`: the Pause step now passed, but `GPX file saved.` did not appear within 20 s
      of tapping the system Files picker's Save.
  - Attempt 2 passed API 36. `apple-shared` failed the same test earlier: one simulated fix was set
    and "GPS ready" never appeared within 20 s.
  - Both are single-shot system interactions on the loaded Mac runner. They have nothing to do with
    the battery work, and the iPhone app and recording code are unchanged.
  - Follow-up PR (branch `ccr-60f602a7-tfmok3`) makes the test:
    - resend the same start fix (up to 10 times) until GPS is ready;
    - tap Save again (at most twice) only while the picker still shows it.
  - Both assertions are still required.
  - 0.15.3-test1 is published only after main passes.
- **Local results:**
  - `:sharedDomain:jvmTest` 548/548;
  - app and androidTest compile;
  - formatting check;
  - release-notes tests;
  - iOS code (`AppleAppVisibility`, `AppleGymScreen`, iosTest) is compiled and tested only on CI
    Mac runners.

## Active work — onboarding and running-analytics bug fixes (PR #30, owner request, 20 November 2026)

Focused bug-fix PR (branch `fix/onboarding-and-weekly-run-count`, 0.15.2-test1 / 25, iOS 0.15.2 /
25). Owner reports from a Samsung Galaxy S24; owner-authorised: "Open a PR for my review … Merge
following completion." Do not touch signing credentials or the signing-activation workflow.

- **Bug 1, onboarding review buttons.** Cause: `GoalFormScreen` mapped the app-wide
  `CoachUiState.busy` to `OnboardingView.setSaving`. Every `onResume` calls `model.refresh()`
  (and the first refresh may import Health Connect), so returning to the app disabled the whole form,
  relabelled Create my programme "Saving…", blocked Back and re-rendered with `scrollTo(0, 0)`.
  Save errors went only to a snackbar. Fix: the form disables only for its own save
  (`setSaving(true)` in `onSave`, cleared by the new `saveFailed(message)`; success navigates away),
  re-renders keep the scroll position, buttons are drawn explicitly as Material 3 filled/outlined
  shapes (the before-capture showed an *enabled* Create my programme drawn disabled-grey: the
  platform drawable ignored `setBackgroundTintList` under the app theme; a stateful
  `ColorStateList` on the replacement `GradientDrawable` then stayed disabled-grey on the emulator,
  so colours are now plain values from `isEnabled()` and the test samples drawn pixels), save failures are shown in the form with answers kept, the
  primary button is identified by tag (not label text), and actions have a 12 dp gap.
  `CoachOperationRunner.submit`'s `onFailure` now receives the shown message.
- **Bug 2, weekly run overcount.** Re-importing one Health Connect record is idempotent (keyed by
  provider + record ID). The overcount is cross-source: the same physical run arrives as several
  records (Samsung Health plus another app writing into Health Connect, or an import plus a manual
  entry or native recording), and every count/sum treated each record as a run. Fix: shared
  `PhysicalRunSessions` groups records from *different* sources (provider + origin package) that
  overlap for at least half of the shorter record; one counted record per run (planned-workout link,
  then rdd > gpx > health platforms > assessment > manual, then has distance). Used by
  `RecordedWeekAggregation`, `DashboardAnalytics.running`, trend points, `CalendarData.day` and
  achievements eligibility. Read-only: no stored record is changed, merged or deleted, and no
  migration is needed. The weekly chart has "Show the runs in this week", listing counted runs,
  their source and uncounted copies.
- **Bug 3, race distance.** Pace and programme always used the selected distance (`goal.distance()`),
  and the 10K pace was correct for 10K. Nothing compared the distance with the free-text race name,
  and the review said only "Goal: 10K". Fix: the review says "Race distance: 10K (10 km)" and "Target
  race pace: … over …". `RaceNameDistanceCheck` warns (never infers) when the name clearly names
  another distance, with a "Change race distance" action. 1:55:00 for a half marathon is 5:27/km.
- **Two to three runs a week:** no automatic frequency change exists (only the runner's form choice).
  Editing goals rebuilds the remaining programme from today, keeps every activity, total and older
  plan version (`PlanPreservation.retainCompleted`); new plan IDs mean earlier weeks' planned
  workouts are not carried into the new version. A future enhancement could carry them forward.
- **Before and after screenshots:** commit `0dc93f17` adds only the capture scenario
  (`progress-weekly-run-sources`, `onboarding-review-distance`, `onboarding-review-actions`; 474
  required frames) so CI captures the old behaviour; the fix commit recaptures the same steps.

### Recovery pointer — checkpoint 268 PR #29 merged; first release-signed 0.15.1-test1 published (Claude)

- PR #29 merged as `66e963fb` (verified head `9a613ed4`). Post-merge run 44786672669 attempt 3
  SUCCESS (API 36 reruns: formatter HTTP 429, then a systemui ANR before tests).
- Downloaded and checked: `Race-Day-Dreams-0.15.1-test1.apk` signer `CN=Race Day Dreams`, cert
  `e7af758a…929d`, versionCode 24, SHA-256 `3873f010…337b` == `.sha256` == latest alias; embedded
  pin matches; `Race-Day-Dreams-latest-update.json` matches; unsigned `.ipa` `38224af9…2022`
  published with checksum and linked in the release notes.

### Recovery pointer — checkpoint 267 activation merged; first signed publish refused by parser (Claude)

- PR #28 (activation: fingerprint `e7af758a…929d`, 0.15.1-test1 / 24, whitespace-tolerant decode)
  merged by owner authorisation as `eeccb89` (tree == verified head `70824dd`; source `34c891c6`
  gate API 28/35/36 799 each after infra reruns: API 28 emulator death, apple-device 54-min stall).
- Post-merge run 44748666246: every build/test job green. publish-test-release decoded the keystore
  and signed, then `certificate_sha256` refused: "Exactly one APK signer is required" (failed
  closed; **nothing published; development release still 0.14.0-test1; no release-signed APK
  exists yet**). Local apksigner 35.0.0/36.0.0 with 2048/4096-bit keys print `Signer #1 …`; the
  runner picks its newest build-tools, whose format is unknown. Fix in PR `feature/ios-ipa-and-ci-reliability`:
  pin build-tools 35.0.0 in the publish job, accept any `Signer … certificate SHA-256` line naming
  one certificate, print only public apksigner lines on refusal. Same PR: unsigned .ipa
  publication + links, flaky iOS GPS/Files waits hardened.
- **Next:** after that PR merges, verify the post-merge publish: APK cert == `e7af758a…`,
  versionCode 24, checksums, build-info, `Race-Day-Dreams-latest-update.json`, `.ipa` assets.

### Recovery pointer — checkpoint 266 PR #27 merged; signing identity verified; activation PR (Claude)

- PR #27 squash-merged by owner approval as `a064779f721840edc42f5cf8e46de61eb745054e` (tree ==
  verified head `4e2b104`; source `67833481` gate: API 28/35/36 799/799 each, upgrade script, iOS).
- Post-merge run 44714113936: attempt 1 build (36) failed on a 404 downloading the Kotlin formatter
  jar (infra) and apple-shared on the flaky XCUITest `testFavouriteSurvivesRelaunchWithoutLocationPermission`
  (line 130, simulated GPS distance; its second post-merge flake after PR #26 → harden in a small
  PR, do not loop reruns). Attempt 2: every build/test job green; publish failed at the keystore
  decode (`base64: invalid input`) although the secret had been fixed — a re-run appears to reuse
  the original run's secret snapshot. Attempt 3 (publish only) failed earlier, on Maven Central HTTP
  429 while resolving dependencies (infra), so it was not retried further: 0.15.0-test1 is NOT
  published; the development release stays 0.14.0-test1 until the activation PR's fresh post-merge
  run (current secrets) publishes 0.15.1-test1.
- Signing identity: secret first failed to decode (owner re-saved it). Main-only workflow run
  44727056097 passed: 4 secrets present, keystore/alias/both passwords OK,
  `CN=Race Day Dreams, O=Race Day Dreams`, SHA-256
  `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`. **Owner confirmed it matches
  their keystore backup and authorised activation.**
- Activation branch `feature/android-signing-activation`: fingerprint file, 0.15.1-test1 / 24,
  `docs/RELEASE_0_15_1.md`; decoders now ignore whitespace/CRLF in the secret. After its gate and
  merge, verify the published APK's certificate == fingerprint, versionCode 24, checksum, build-info
  and `Race-Day-Dreams-latest-update.json` before calling it the first release-signed build.

### Recovery pointer — checkpoint 265 PR #27 completion and signing activation plan (Claude)

- 20 Nov: owner reports the four `RDD_ANDROID_*` secrets are configured (not readable via this
  session's API proxy; never exposed to PR workflows). No fingerprint committed; **no release-signed
  APK published.** Full gate on `f55090d` was green on API 28/35/36 (798/798 each), shared Android/iOS
  and apple-device; bot screenshots `420137d`; `verify-android-upgrade.sh` on API 35: 9000→9001 in
  place with identical data fingerprint, verifier accepted 9002 / rejected key B, Android refused key
  B (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) and 9000 (`INSTALL_FAILED_VERSION_DOWNGRADE`).
- Earlier gate fixes: API 28 archives lack `signingInfo` → `GET_SIGNATURES` fallback (one signer
  still required); `AppPrivacyTest` now pins INTERNET + REQUEST_INSTALL_PACKAGES only, cleartext off,
  receiver unexported; FakeConnection streams from disk (two 60 MB heap copies broke the UI test).
- This completion commit: secrets-without-fingerprint is now an **identity check** in the main-only
  publish job (real key signs a scratch copy; public fingerprint in log/summary; test-signed APK
  still published, no manifest) instead of a refusal, so merging PR #27 cannot publish the first
  signed release and post-merge CI stays green. New main-only `workflow_dispatch`
  `signing-identity.yml` (public outputs only). Fixture labels derived from the real versionCode
  (older install = 0.14.0-test1/22, newer = 0.16.0-test1/24). New installer hand-off test.
- Gate on `f0fe326`: API 28 799/799 and iOS green; API 35/36 crashed in the new test because
  `appops set … REQUEST_INSTALL_PACKAGES deny` kills the app on Android 12+ (7 tests then unrun).
  The test now never toggles that access (default state + direct real PackageInstaller commit).
- **Next after owner approval to merge:** verify post-merge run and the identity-check fingerprint;
  then an activation PR committing `config/android-signing-certificate.sha256` + versionCode 24 +
  release note, merged only with owner authorisation → first release-signed APK and manifest;
  verify by download (cert, versionCode, checksum, manifest). Never claim it before that.

### Recovery pointer — checkpoint 264 Android updates implemented; draft PR #27 CI next (Claude)

- **Design:** CI re-signs the exact verified API35 APK in the publish job only
  (`scripts/sign-distribution-apk.sh`; secrets `RDD_ANDROID_KEYSTORE_BASE64`,
  `RDD_ANDROID_KEYSTORE_PASSWORD`, `RDD_ANDROID_KEY_ALIAS`, `RDD_ANDROID_KEY_PASSWORD`), requires the
  committed public fingerprint `config/android-signing-certificate.sha256`, one v2/v3 signer and
  identical contents, then publishes `Race-Day-Dreams-latest-update.json` (uploaded last, re-verified,
  no versionCode downgrade). Neither secrets nor fingerprint → unchanged test-signed publication, no
  manifest; only one of them → publication refused. **Signing is NOT configured; no production key
  was generated (owner authorisation required).** Setup steps: `docs/ANDROID_UPDATES.md`.
- App: rules `domain/update/AppUpdates.kt`, codec `storage/AppUpdateManifestJson.kt`, Android
  `update/` (client, `ApkVerifier`, `UpdateInstaller` PackageInstaller + unexported receiver,
  `AppUpdateCoordinator` singleton), `data/ActiveWork.kt` (restore's recording/gym/bouldering guards),
  Settings `AppUpdatesCard` after Appearance. Embedded fingerprint via manifest placeholder; only
  builds whose own cert matches it auto-check (daily, on app start, never during active work), so CI
  test builds never touch the network. New permissions INTERNET + REQUEST_INSTALL_PACKAGES only.
- Tests: 8 domain + 3 codec (JVM, pass locally: 519/683), `AppUpdateTest`, `AppUpdatesCardTest`,
  `UpgradePathTest` (focused draft classes), screenshots `settings-app-updates-*` (471 required),
  `scripts/verify-android-upgrade.sh` after the API35 gate (throwaway keys; restores gate APK),
  Python asset/release-note tests (17/12 pass). Signing script exercised locally with a throwaway key.
- Version 0.15.0-test1 / 23 (Android, iOS Info.plist, CI APK names), `docs/RELEASE_0_15_0.md`.
  Docs: `docs/ANDROID_UPDATES.md`, PRIVACY (first network access, Android only), README, TEST_BUILD
  (physical checklist UNPERFORMED), ARCHITECTURE. Draft PR must not merge without owner approval.

## Completed work — battery audit and bouldering (PR #26, owner request, 19 November 2026)

Branch `feature/bouldering-and-battery-audit` (from `main` 2196212). One branch, three ordered,
logically separate deliverables; the continuation update is part of this branch (no standalone
documentation PR):

1. **Phase 0 — handover (this update).** Done when committed on the branch.
2. **Phase 1 — battery efficiency audit (ASSESSMENT ONLY).** Report: `docs/BATTERY_EFFICIENCY_AUDIT.md`.
   Do **not** implement any battery optimisation until the owner and their senior engineer approve
   specific recommendations. Never trade GPS accuracy, background recording reliability, BLE heart
   rate or workout data integrity for battery. Do not invent measured figures; no physical-device
   profiling has been performed.
3. **Phase 2 — bouldering as a first-class Strength activity** (separate from weightlifting): sessions
   independent of programmes, problems/attempts/sends/flashes/incomplete climbs, V-scale and
   Fontainebleau with the original grade retained and conversions labelled approximate, preferred
   grading system, analytics using the PR #25 reporting periods, history/edit/delete, safe handling
   of unsaved/interrupted sessions, versioned backup/restore compatible with older formats. Must not
   create working sets, e1RM, lifting PBs or muscle-group workload. Five-tab navigation unchanged.
   Draft PR; **must NOT merge without the owner's explicit approval.** Full Android/iOS gate and
   actual-build screenshots before proposing merge.

Progress checkpoints for this work are recorded under "Latest recovery pointer — checkpoint 262+".

### Latest recovery pointer — checkpoint 262 battery audit COMPLETE; bouldering next (Claude)

- Phase 0 handover committed (`29b1e3d`). Phase 1 audit committed as `9412a4c`:
  [docs/BATTERY_EFFICIENCY_AUDIT.md](docs/BATTERY_EFFICIENCY_AUDIT.md), pinned copy
  https://github.com/mmwiza1/Race-day-dreams/blob/9412a4ce1ffcb22178b0c5892af15ce907b70156/docs/BATTERY_EFFICIENCY_AUDIT.md
- Static code audit only; no physical-device or profiler measurements were possible here and no
  figures are claimed. No P0. P1: A-1 Android run notification re-posted ~2x/s (post only on
  change); S-1 live route reloads every point every 5 s while visible (load incrementally).
  P2: S-2 dashboards recompute over full history on the main thread; A-8 full snapshot reload on
  every resume; I-1 iOS flushes SQLite every 1 s vs Android 5 s (integrity trade-off, owner
  decision); A-2 wake lock + 1 Hz GNSS during manual pause (measure first). P3 reliability notes:
  iOS never reconnects a dropped HR strap; iOS gym screen does not checkpoint on backgrounding.
- **Do NOT implement any of these until the owner/senior engineer approve specific items.** Keep
  low-risk (A-1, S-1, S-2) PRs separate from recording-pipeline changes (I-1, A-2).
- Next: Phase 2 bouldering on this branch (draft PR; no merge without explicit approval).

### Latest recovery pointer — checkpoint 263 bouldering 0.14.0-test1 approved for merge; final gate on PR #26 (Claude)

- `e02043e` domain + storage: `domain/climbing/Climbing.kt` (V-scale 19 / Font 24 grades, original
  grade kept, `approximately()` display-only; FLASH requires 1 attempt; sessions 1 min–24 h, ≤300
  problems; resumable `ClimbingDraft`), `ClimbingAnalytics` (PR #25 periods; distribution and
  weekly progression in the chosen system only; other-system/ungraded counted, never converted).
  Schema 20 (`ProfileDatabase` V20 markers → regenerated `SchemaStatements`; API-28-safe SQL, no
  UPSERT/json_extract): `climbing_sessions`, `climbing_session_draft` (id=1), `climbing_preferences`.
  Root JSON 14 `climbing` v1 on shared (`ClimbingArchiveJson`, `SqliteApplicationBackup*`) and
  Android (`AndroidClimbingBackup`, `SqliteBackupRepository`, `BackupManager.VERSION=14`). Roots
  1–13 restore empty climbing; unsaved draft never exported and blocks restore. Tests: 8 domain,
  6 repository (JVM + iOS), backup contract round-trip/blocks, schema 3 new (81 pass), Android
  fixtures drop v20 tables, `SharedBackupEnvelopeTest` Android==shared climbing equality.
- UI: `SharedBoulderingCoordinator` + `SharedBouldering{Home,Session,Review,Detail,History}`;
  Strength "More detail › Train › Bouldering" for everyone and a compact card only for climbers;
  Android routes `bouldering…` (activity-scoped `BoulderingViewModel`); iOS pages BOULDERING_* with
  Strength tab highlighted. `SharedBoulderingScreenTest` (flow incl. interruption/resume, review,
  correction, delete; dashboard separation) in draft focused classes; 6 new canonical captures
  `bouldering-*` (465 required). Docs: ARCHITECTURE, PRIVACY, TEST_BUILD physical checklist.
- PR #26 CI lessons (19 Nov): `94fb7ac` fixed 10 stale Android "backup root 13" asserts and the
  card's nested merged semantics. `468b408` made the iOS first-run launch check read
  `ApplicationSchema.VERSION` instead of a hard-coded 19; draft CI then went fully green (Android
  focused, iOS compile/native/launch/XCUITests). The first ready gate found a real race: the home
  screen's async `refresh()` could overwrite a just-started session, and "Start" before the first
  read could `INSERT OR REPLACE` over an interrupted draft. The coordinator now refuses to start
  while loading, joins pending draft writes before reading and re-reads if a local change happened
  meanwhile (regression test `startingBeforeTheDeviceIsReadNeverReplacesAnInterruptedSession`).
  The large-font capture now waits for "How am I doing?" (navigation labels hide at 2.0×).
- `6fb6fb0` full gate green (782 instrumentation tests on each API 28/35/36, shared Android/iOS,
  apple-device); the API 28 flow failure was an unscrolled tap on Start. Bot commit `35aadb7`
  added the 6 `bouldering-*` captures.
- 19 Nov: the owner approved the merge ("please merge"). Prepared as **0.14.0-test1 /
  versionCode 22** (`app/build.gradle`, `iosApp/Info.plist` 0.14.0/22, APK names in
  `android.yml`) with `docs/RELEASE_0_14_0.md`; the analytics capture now scrolls to "Hardest send
  by week" (it previously duplicated `bouldering-home`). Merge only after the full gate is green on
  the exact final head; then verify main, post-merge CI and the rolling development APK.

## Earlier baseline (12 November 2026 — superseded by the section above; kept for history)

- Repository: `mmwiza1/Race-day-dreams`; default branch `main`. **0.12.2-test1 / versionCode 18 is complete, merged and published**, not an unfinished feature branch.
- [PR #21](https://github.com/mmwiza1/Race-day-dreams/pull/21) — Material 3 spacing and exercise-library refinement — was squash-merged as **e4d5753513ef69c5c4c17560238be23e59caf923**. [Final PR-head CI 43256007882](https://github.com/mmwiza1/Race-day-dreams/actions/runs/43256007882) and [post-merge main CI 43262272308](https://github.com/mmwiza1/Race-day-dreams/actions/runs/43262272308) succeeded.
- The merged software gate passed **538 full Android instrumentation tests and 433 source-verified authentic screenshots on EACH API 28/35/36**, plus **700,108 domain checks / 47 suites**, 75 schema tests, backup/restore, lint, formatting, guidance, release and source/provenance checks. See `VERIFICATION.md` and `docs/VISUAL_REVIEW_0_12_2.md` for exact source and visual evidence.
- [Rolling Latest Development Build](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development) publishes **Race-Day-Dreams-0.12.2-test1.apk** (55,643,562 bytes, SHA-256 **144bb095ce2447b1b193e4db2a2b62a01c5940ee28b57842bc337d71146b791d**) with its checksum, tied to the verified merged `main` release. Debug-signed test build, not a stable/Play Store release.
- SQLite schema **19**, root JSON backup **13**, raw recording archive **3** and complete backup package **1** remain unchanged from 0.12.1. No new permissions, dependencies, GPS/Health Connect/strength engines, or icons were introduced by 0.12.2.
- PRs #19 and #20, 0.11/PR #18, and earlier Strength/GPS work are completed history. **Do not revive their old draft/merge/publication checkpoints.** Before acting, always inspect the real GitHub state; later documentation-only commits may move `main` beyond the release commit without changing the APK/source.
- **Physical acceptance remains UNPERFORMED:** Galaxy S24/Pixel/Xiaomi, outdoor GPS accuracy, locked-screen/background recording, real Health Connect/BLE, audio/battery, OEM rotation and human TalkBack. Synthetic narrow-window platform navigation clipping remains documented. Emulator tests are not physical verification.

## Completed design direction

The owner-authorised Material You modernisation is delivered. Preserve the central dynamic/branded light/dark theme, type hierarchy, rounded tonal surfaces, accessible disclosures, responsive navigation, safe system insets and retained sleeping/dreaming female-runner icon.

Running Home prioritises today's session, goal and upcoming training. Live distance/time/pace/GPS are glanceable, controls stack at 200% and Finish requires confirmation. Existing Strength, history, calendar, health, recovery, Race Day, shoes and settings inherit the shared design. Native goal and privacy forms keep safe, scrollable actions.

Existing official Material 3 APIs were reused without upgrading runtime dependencies. Newer experimental Expressive motion/loading APIs are intentionally omitted. The documented synthetic short-wide blank platform navigation strip remains a hardware/rotation acceptance limitation; app navigation tests pass. No data, engine, icon or permission rewrite is required.

## Implementation and delivery policy

- Follow `AGENTS.md`: feature development on a dedicated branch and PR, not directly on `main`. Small expressly authorised maintenance/documentation changes may follow its exception.
- Make narrowly scoped, reviewable commits. Do not silently modify unrelated features, tests, release automation or project policy.
- Run the relevant domain tests, unit/instrumentation tests, lint, formatting, build, schema/backup checks, and UI screenshot/accessibility gates appropriate to changed code. Diagnose failures; never weaken tests to manufacture green CI.
- Use the repository's release-note template, generator and validation instructions. Never invent build artifacts, download URLs, checksums, test passes or physical-device verification.
- Follow the repository's owner-authorised release/merge convention only for an explicitly authorised implementation scope; a request to audit, prepare a prompt or maintain this file is **not** permission to implement or merge the next feature.
- Before declaring a release complete, verify exact PR head CI, actual merged `main`, post-merge CI and the matching development APK/version/commit/checksum. Do not create a stable production tag without specific approval.

## Completed release — 0.12.3-test1 (13 November 2026)

- **MERGED/PUBLISHED:** [PR22](https://github.com/mmwiza1/Race-day-dreams/pull/22) squashmerged as`0f866185beac51760a3459806ad725eeda10ac56`. FinalPRheadb80a1e0 passed [43402640853](https://github.com/mmwiza1/Race-day-dreams/actions/runs/43402640853); actualmergedtree equals verifiedPRtree. [Post-main43408133512](https://github.com/mmwiza1/Race-day-dreams/actions/runs/43408133512) and gatedpublisher SUCCESS. Do not reopenPR22, restart completed work, begin another release or iOS port without a new request. Owner CIoptimisationPR23 remains SEPARATE; do not edit/merge it here.
- **Delivered:** Task-first British-English exercise/running/gym/health/backup wording; retained exact targets, fractionalRPE/RIR, reference/actual/estimated distinctions and separate save/review/activation. README fivegroups/16realimages/adjacentdownloads/fullgallery/archive. Serial/live-main byte-verified aliaspublisher, own-filename checksums, olderasset preservation and four real commit-pinned releasepreviews. Version0.12.3-test1/code19; SQLite19/rootJSON13/raw3/package1 unchanged. No calculation/engine/history/permission/navigation/icon/dependency change.
- **Verification:** EACH API28/35/36 passed25guards/543unique fulltests/451authentic captures on implementation, finalPRhead and mergedmain; allcompletedlogs checked. Guards repeat withinfullsuite, not extraunique tests. Domain700,189checks/48suites, schema75, backup/restore/retention, build/lint, pinned125Kotlin/161Java, release10/publisher7/showcase5/runner13/capturevalidator23 PASS. All220exercise/14routine guides complete. No assertion weakening, arbitrary delays or blind reruns.
- **Visual acceptance:** Canonicala2b20ca matches all451API35artifact14024788542 PNGs byte-for-byte; fingerprint`e2cfd08d05185f27e7889a0ed82b4e11e92b6f11ec244c313ed4581d123e57a9`.70original light/dark/200% views plus fullnative200% reviewed. TEST-ONLY API28fullcompositor capture corrects legacycrop and awaits actual statusglyphcontrast, retaining genuineletterboxing. No productionActivity change/image editing/rescale. Details/hashes in VERIFICATION.md and docs/VISUAL_REVIEW_0_12_3.md.
- **Published byte proof at merge checkpoint:** MainAPI35artifact14028664266 ZIP29,797,604bytes/SHA2560819dd866f690affd779afe8f27601ef0339f3ac34d2467b3b58265eff80d195. BOTH publicversioned/stableAPKs55,659,946bytes/SHA256`a8c0a335839e63aceb831f80ac1a2b4f3db1515bf6090202ea3cc0a5d13a4e68`, identical to mainartifact; ownSHAfiles correct, code19/minAPI28/noINTERNET. Releasebody/tag/source/run agree; four pinnedpreviewPNGs match repositorybytes; valid0.12.2asset retained. No stableproductiontag.
- **Actual GitHub presentation accepted:** MainREADME and rollingrelease rendered at1280/390/320px using realTLS-verifiedGitHub responses.16READMEimages/4releasepreviews decode per mode, noarticleoverflow; introduction, featuregroups, adjacentdownloads, installation and previews visually reviewed. Values labelled syntheticdemonstrations. [StableAPK](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-test.apk) and [SHA](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-test.apk.sha256) follow verifieddevelopmentbuilds; versionedpairs remain.
- **Maintenance/recovery boundary:** This final delivery record is an owner-authorised documentation-only maintenance checkpoint under AGENTS.md's exception, on`docs/0.12.3-completed-release-checkpoint`. It may advance main beyond the verifiedmergeSHA and trigger a new debugsignature/checksum for identical appsource. Always inspect actualmainCI/currentreleaseassetidentity before claiming the newestmain passed; the hash above records the verifiedmerge checkpoint. No implementation remains. Verify the following maintenance-main workflow and publicartifact pair if resuming before its completion; do not restart the release.
- **Proofs/tools:** `/workspace/scratch/plain-language/main0f-api35-apk/verification.json`, `main0f-public/verification.json`, `main0f-release/release-identity.json`, `showcase-main-browser/verification.json`, `release0f-browser/verification.json`, `476-api{28,35,36}-captures/verification.json`, `476-review/`. Helpers`verify_artifact.py`, `verify_public_pair.py`, `verify_release_identity.py` and GitHubbrowserreviewers validate actualsource/digests/safeZIP/public4files/aapt/pinnedpreviews/rendering. Refresh expired artifactURLs from connectedGitHubtools; never expose SAS or screenshotbase64logs. No localKVM; runtimeverification is GitHubActions.
- **Physical checks UNPERFORMED:** GalaxyS24/Pixel/Xiaomi, humanTalkBack, outdoorGPS, realHealthConnect/BLE, OEM audio/background/battery/rotation. Known forced-narrow platformnavigationstrip remains a physical/rotation limitation. TEST_BUILD.md retains all hardwarechecklists. Software/emulator/browser success is not hardware acceptance.

## Completed work — shared Android/iOS application, CI staging and analytics (PRs #23–#25)

**Status: COMPLETE, merged and published (see "Current verified baseline").** The checkpoints below
are the historical record of how it was built and verified; they are not an active task list.
Original scope note, kept for context:

The owner's 13 November request authorises Kotlin Multiplatform / Compose Multiplatform,
replacement of the Java domain implementation, shared existing UI, Health Connect / HealthKit,
platform storage/services and functioning Android AND iOS builds. This supersedes the earlier
no-iOS boundary. No version bump/publication until cross-platform ready. Do not merge this
incomplete migration merely because a focused checkpoint passes.

### Latest recovery pointer — checkpoint 261 PR #25 merged; 0.13.1-test1 published (Claude)

- Owner authorised "merge once you feel it is ready". PR #25 final source `cfcd163` passed the full
  ready gate (both workflows SUCCESS); the bot's canonical-screenshot commit `456af32` changes only
  `docs/screenshots/` (GitHub does not run workflows for GITHUB_TOKEN commits, so its runs show
  `action_required`; identical to the PR #24 convention) and the real captures were reviewed
  visually before merge. Squash-merged with an expected-head pin as `2196212`; merged tree ==
  `456af32`.
- Post-merge `main` run 44528431552 SUCCESS (all jobs incl. "Require current canonical screenshots
  on main", Apple shared/device and publish-test-release). Release assets downloaded and verified as
  recorded in "Current verified baseline".
- Lessons kept for future work: keep "More detail" group names different from tab names (tests and
  TalkBack see duplicates); iOS XCUITest sees only on-screen Compose nodes, so scroll/reveal before
  asserting and pause ~1 s after swipes (a tap during a fling only stops it); avoid per-tap frame
  polling (slow on the Intel Mac runner); the draft iOS scope step uses the paginated
  `pulls/{n}/files` API because `gh pr diff` refuses PRs with >300 files.
- Physical-device checks for the dashboards remain unperformed (TalkBack/VoiceOver by a person,
  real phones).

### Latest recovery pointer — checkpoint 259 iOS publication verified; analytics dashboards DRAFT (Claude)

- PR #23 squash-merged as `146cde4` (tree == verified head 367200b). main run 44439687824
  attempt 2 (re-ran formatting after a transient Maven 404 and apple-shared after a lost Mac
  runner) published, from ONE commit: 0.13.0-test1 APK (SHA-256 02d3b128…), universal unsigned
  iOS Simulator ZIP (37aeff0d…, x86_64+arm64, iPhoneSimulator), unsigned iPhone ZIP (637b54d4…,
  arm64, iPhoneOS), latest-* aliases, .sha256 files and build-info. All downloaded and checked:
  checksums, commit 146cde4, Info.plist 0.13.0/20, no code signature, all licence notices;
  APK 0.13.0-test1/20/min 28/no INTERNET; 0.12.2/0.12.3 assets preserved.
- Owner-authorised analytics work on `feature/analytics-dashboards` (DRAFT; must NOT merge
  without explicit owner approval; owner reviews visuals). Reference designs: owner's Progress,
  overview and Strength images. Implemented:
  - `sharedDomain/.../presentation/DashboardAnalytics.kt` reusing RecordedWeekAggregation,
    StrengthVolume, StrengthRecords and StrengthRecordPolicy (Epley); plan completion uses the
    calendar's plannedWorkoutId link; nulls for missing evidence; 6 commonTest contracts.
  - `sharedUi/.../SharedDashboards.kt`: SharedProgressDashboard (week hero, KPI tiles, existing
    SharedWeeklyRunningChart, recent runs, all drill-downs) and SharedStrengthDashboard (Gym now,
    KPI tiles, estimated-1RM trend, muscle-group donut, recent workouts, all drill-downs).
  - Android Progress/Strength tabs and iOS PROGRESS + new STRENGTH_HOME page use them; five-tab
    navigation unchanged. Tests scroll to links on the longer screens; 6 new required captures
    (457 total); iOS XCUITests attach dashboard screenshots exported as `ios-review-screenshots`.
  - Today is unchanged (asked before touching it). Bouldering excluded.
  - Draft run 44456340230 on 09bab8b: iOS framework/app/startup OK; XCUITest navigation (Progress
    dashboard) passed; Gym Now test failed waiting for an off-screen label (iOS exposes only
    on-screen Compose nodes) -> now waits for the top "Gym now" control. Android focused gate
    642/644: WeeklyUxTest tapped "PBs & progression"/"Body weight" without scrolling on the longer
    dashboards -> scroll added there, in Release05UiTest and three screenshot-test taps.
  - Checkpoint 260 (owner's "Final Analytics Dashboard Requirements"): PR #25 returned to DRAFT.
    Full gate on f2adea7: Android all green (bot screenshot commit 3a1cbc1); iOS 2/4 XCUITests
    failed because taps landed during a Compose scroll fling (tap only stops the fling) -> the
    test tap helper now waits for the element frame to settle. Implemented: reporting periods
    (4 wk/12 wk/6 mo=26 wk/1 yr=52 wk, whole weeks ending today); like-for-like comparisons
    (week-to-date vs same weekdays last week; period vs same-length earlier window, only when
    history covers it); moving pace kept labelled "moving"; plan completion by calendar rules
    (link, latest skip/move decision); gym programme completion by calendar gym-link rules;
    e1RM exercise selector (eligible exercises only), tappable/accessible points with source
    workout + "Heaviest recorded set" (actual, separate from estimate); muscle workload with
    primary shares, separate secondary involvement (once per set/group) and visible Unclassified
    segment; recent runs show source (ActivitySources.friendly) and open run details; recent
    workouts open the recorded session (Android strength/source/{id}, iOS STRENGTH_RECORD with
    return page); compact grouped "More detail"; 2-up KPI grid (1-up at 200% text, 4-up >=600dp);
    explanations behind toggles. New records = distinct (record type, workout) improvements;
    tile text says "Recorded bests improved · each record counted once per workout" (owner asked
    that the wording not imply a count of workouts).
    Draft run on cbefb4c: Android focused suite incl. SharedDashboardScreenTest GREEN; apple-shared
    failed in the ios_scope step because `gh pr diff` refuses PRs with >300 files (the canonical
    screenshot bot commit makes PR #25 475 files) -> now uses the paginated pulls/files API and
    runs the UI suite if the list cannot be read.
    Run on 170fc1d: iOS compile/framework/app/launch GREEN; XCUITests timed out (16 min): the
    frame-polling settle in tap() costs ~1 s per frame read on the Intel runner and disturbed the
    unrelated favourite/GPX test -> replaced by a fixed 1 s pause only after swipes.
    Draft run on 8ea4378 GREEN (Android focused + iOS 4/4 XCUITests). Owner then said "merge once
    you feel it is ready": version bumped to 0.13.1-test1 / 21 (app/build.gradle, Info.plist
    0.13.1/21, android.yml artifact names) with docs/RELEASE_0_13_1.md. Merge only after the full
    ready gate is green on the exact final head (incl. the canonical-screenshot bot commit), then
    verify main, post-merge CI and the rolling Latest Development Build (APK + iOS assets).
    Full gate on 8b15fa3: iOS all green; Android 28/35/36 failed only CoachingScreenshotTest
    click("Strength") (2 nodes) because More detail group headings "Strength"/"Progress" equalled
    tab names -> renamed "Strength training" / "Records & trends" (keep group names != tab names).
    Full gate on b0da811: API 35/36, guidance, formatting, apple-device GREEN; API 28 failed only
    the new empty-state capture (tapped "Progress" before the slow emulator showed tabs -> await
    first); iOS Gym Now flaked at "Default rest…" (expanded below viewport; iOS sees only on-screen
    nodes) -> reveal() scrolls until visible. Same assertions.
    12 domain contracts, SharedDashboardScreenTest (in draft focused classes), empty-state
    captures progress-/strength-dashboard-empty (459 required).

### Latest recovery pointer — checkpoint 258 PR #24 merged; PR #23 staged CI + unsigned iOS releases (Claude)

- PR #24 squash-merged as `f7be1ab` (tree == verified head 529d310 / source 039044a); main run
  44427299471 then verifies and publishes the 0.13.0-test1 APK.
- PR #23 (`ci/staged-pr-verification`, owner-authorised to merge after checks): main merged in
  (no force-push). Draft/ready/main staging per owner table; iOS UI suite on drafts only for native
  iOS paths or the `ios-ui-tests` label. Owner then asked to publish unsigned iOS builds:
  - `android.yml` `apple` job calls `multiplatform.yml` (now `workflow_call`) on push, and
    `publish-test-release` needs [build, guidance-completeness, formatting, apple]: one run, one
    commit for APK + `-ios-simulator.zip` (universal arm64+x86_64, built in apple-device) +
    `-iphoneos-unsigned.zip`, `latest-*` aliases, `.sha256` files and `-build-info.txt`.
  - `development-assets.py --prepare-ios/--verify-ios` refuse wrong commit, bundle version,
    build number or checksum; versioned assets upload before `latest-*` aliases; tag releases
    stay Android-only. Release notes, README (stable links + unsigned labels) and TEST_BUILD.md.
  - Skia/Skiko licence inventory COMPLETE: 19 static libs in Maven-verified
    skiko-iosarm64-0.9.4.2.klib; exact pinned texts (Skia m132 a00c390e98 DEPS) in
    `iosApp/licences/ios-native-NOTICES.txt`, bundled, listed in-app and asserted in CI.
- After merge: verify main run (Android + Apple jobs + publisher), the Releases page, README links,
  download every asset and check SHA-256, commit and versions. Then start the analytics DRAFT PR
  (owner must approve its merge).

### Latest recovery pointer — checkpoint 257 merge authorisation and backup-text regression (Claude)

- Owner explicitly authorised merging PR #24 then PR #23 once mandatory checks pass, then a
  new DRAFT analytics PR that must NOT merge without owner approval. Order chosen: PR #24
  first (verified; PR #23 predates its workflow and must be rebuilt on the merged main,
  and must also run the Apple workflow for all PRs and main, which today only targets
  the experiment branch).
- Pre-merge visual review: pixel-diffed all 451 canonical captures against main. 389 are
  effectively identical; date-relative fixture changes explain the rest except ONE genuine
  migration regression: `AthleteLanguage.BACKUP` lost its last concatenated Java lines
  ("copied; reading them again depends on the provider and your permissions. Keep your
  backup somewhere you trust."). A scan of 1,342 long Java string literals found no other
  truncation. Restored text; `PresentationProjectionContractTest` now asserts the full ending
  (fails on the truncated text, 14/14 pass fixed; local JDK 17 sharedDomain:jvmTest).
- Session environment `Race-day-dreams` allows dl.google.com for local Gradle; install
  `openjdk-17-jdk-headless` and pass `-Porg.gradle.java.installations.paths=<jdk17>`.

### Latest recovery pointer — checkpoint 256 full software gate GREEN on 6186f59 (Claude)

- Exact source `6186f59` (0.13.0-test1 / code 20) passed EVERY job:
  - android.yml [44407108219](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44407108219):
    guidance-completeness, formatting, build API 28/35/36 (full unfiltered instrumentation,
    lint, domain/schema/release/showcase/geometry checks; 451 captures uploaded per API,
    API 28 APK 58,943,010 bytes), canonical-screenshots (verified 451 and committed them as
    bot commit `2c8561a`, `docs/screenshots/source-commit.txt` = 6186f59).
  - multiplatform.yml [44407108265](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44407108265):
    android-shared; apple-shared (Native tests, framework link incl. new AppleCoachSpeech,
    UI/GPX decoder, simulator build, startup at schema 19, XCTest `Executed 4 tests, with 0
    failures`, `** TEST EXECUTE SUCCEEDED **`, result 14478168044); apple-device unsigned
    iosArm64 build SUCCESS (first ever run).
- Heads after 6186f59 (`2c8561a` screenshots, this checkpoint `[skip ci]`) change only
  `docs/` and recovery/verification text; `git diff 6186f59 HEAD` contains no app, test,
  build or workflow change. Owner may still require a fresh run on the exact merge head.
- PR #24 is READY, NOT merged, NOT published. Merge needs explicit owner approval; after merge,
  verify main CI and the 0.13.0-test1 development APK/version/commit/checksum per AGENTS.md.
- Physical device acceptance (Android + iPhone, TEST_BUILD.md) remains UNPERFORMED. No
  signed iOS distribution exists.

### Latest recovery pointer — checkpoint 255 audit fixes and 0.13.0-test1 (Claude)

- Owner approved implementing the independent audit's recommendations (18 November).
  Changes, batched into ONE push after the c29f370 full gate finished:
  - A1 `AppleCoachSpeech`: AVAudioSession Playback/VoicePrompt with DuckOthers +
    InterruptSpokenAudioAndMixWithOthers only while speaking; released (notify others) on the
    next 1 s recording tick via `settle()` or on stop; cues skipped during a CallKit call with
    vibration for haptic cues. `Info.plist` adds `audio` background mode.
  - A5 `Info.plist` adds `bluetooth-central` background mode for locked-screen HR straps.
  - A2 iOS bundles and lists every Android notice (third_party.md, Kotlin/coroutines/
    serialization, route MIT/CC0/NOTICE files, transitive notices) plus the upstream Skia
    BSD licence (`iosApp/licences/skia-LICENSE.txt`); multiplatform.yml asserts each file is
    in the built .app and that the bundled inventory equals THIRD_PARTY.md. THIRD_PARTY.md
    and its asset copy gain an identical Skiko/Skia row (Skia sub-components still need a
    full inventory before public iOS distribution).
  - A3 PRIVACY.md: iPhone section; Android-only background statement qualified.
  - A4 versionName 0.13.0-test1 / versionCode 20 (iOS 0.13.0 / 20), android.yml artifact
    names, `docs/RELEASE_0_13_0.md` (release-note tests 10/10 pass).
  - A6/A7 documented as known limitations (HealthKit scope; no iOS in-app data deletion).
  - A8 README iOS statement; A9 checkpoints 239 and earlier moved verbatim to
    `docs/CONTINUE_CODEX_ARCHIVE.md`. A10/A11 (CI cost, Node 20 actions) left to PR #23.
- Full gate c29f370 (android.yml 44398563175): `guidance-completeness` job 135135023977 failed
  in 14 s resolving AGP dependencies ("Could not find" jsr305, gson, asm...). Root cause: the
  migration made `scripts/test-domain.sh` use Gradle, but this ready-only job never ran on
  the draft branch and lacked the SDK + setup-gradle cache steps the build jobs have. Fixed
  by adding the same setup steps; no test or audit content changed.
- Gate on 42ac840: android.yml 44400715723 guidance-completeness, formatting and build
  API 35/36 SUCCESS, API 28 tests passed (artifact upload in progress when superseded).
  multiplatform.yml 44400715164: android-shared SUCCESS; apple-shared Native tests passed but
  framework link and apple-device failed compiling `AppleCoachSpeech.kt`: "Unresolved
  reference 'setActive'" (lines 64, 71). In Kotlin/Native `AVAudioSession.setActive` is a
  category extension and needs `import platform.AVFAudio.setActive`; restored. All other new
  AVAudioSession/CallKit/AudioToolbox references compiled.
- Local: pinned formatting applied (only AppleCoachSpeech comment rewrapped), release-note,
  showcase and screenshot-source tests pass. iOS Kotlin/Native compilation cannot run on
  Linux: the CallKit/AudioToolbox/AVAudioSession calls are verified only by the Apple CI job.
- Physical iPhone checks required for A1/A5: music ducking, podcast pause, call suppression,
  locked-screen cues, BLE strap while locked.

### Latest recovery pointer — checkpoint 254 owner-approved ready stage (Claude)

- Owner explicitly approved marking PR #24 ready for review on 18 November 2026 to run the
  full release gates; merge and publication still require separate explicit owner approval.
- Marking ready on `5e6398f` started NO workflow: GitHub skips `pull_request` workflows,
  including `ready_for_review`, when the head commit message contains `[skip ci]`. Never
  leave a `[skip ci]` commit as head before a ready transition or final gate. This commit
  (no skip marker) is the exact head for the full API 28/35/36, canonical screenshot,
  release/licence/format and unsigned iosArm64 gates. Record their run IDs and results here.
- A read-only independent audit runs in parallel and makes no source changes.

### Latest recovery pointer — checkpoint 253 green focused gate including Gym Now (Claude)

- Exact `13b5e75` run [44385737143](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44385737143)
  completed SUCCESS on both focused jobs. Android job 135089668569: shared JVM/domain,
  schema/backup, APK/lint, then API 35 emulator `644/644 completed (0 skipped) (0 failed)`;
  APK artifact 14465549126. Apple job 135089669145: Native tests, framework link, UI/GPX
  decoder tests, simulator app build, standalone startup with schema 19, XCTest build, then
  `Executed 4 tests, with 0 failures` and `** TEST EXECUTE SUCCEEDED **` (566 s). The new
  `testGymNowExposesSharedRestAndWarmupControls` passed (125 s): Strength → Gym Now → Bench
  Press suggestion → Timer settings → Optional warm-up → discard. Result bundle 14470552127.
  Earlier 9beae45 Android failure was an SDK system-image ZIP read error (infrastructure;
  no tests ran) and did not recur.
- Read-only data-safety review (no code change needed): iOS composes ONE
  `LocalBackupOperations` per session for backup, GPX import, restore and retention cleanup.
  Restore rejects ACTIVE/PAUSED/RECOVERABLE runs and ACTIVE/PAUSED/RECOVERY_REQUIRED gym
  executions inside its transaction; complete restore reuses that check; GPX import rejects
  an unfinished recording; cleanup rechecks consent, epoch, clock, open runs and replacement
  state per batch. AppleAppHost runs restore on the IO dispatcher via
  `serialiseDraftWrite`, then closes and reopens the session. Existing JDBC + Apple SQLite
  contracts cover overlap, rollback, stale approval and unfinished-state rejection.
  Old "destructive controls disabled" wording in ARCHITECTURE.md corrected.
- Known iOS parity gap for audit (not a blocker, owner decision): no in-app
  "Delete local app data"; `reset()` is not exposed on iOS.
- Next: owner approval to mark PR #24 ready, which triggers the full Android API 28/35/36
  matrix, canonical screenshots and the unsigned iosArm64 device build on the exact head.
  Do NOT mark ready, merge or publish without explicit owner approval. Documentation-only
  checkpoint commits may use `[skip ci]` mid-development only (see checkpoint 254).

### Latest recovery pointer — checkpoint 252 native gym selector and startup budget

- On `9beae45`, [44374630360](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44374630360)
  successfully built the Apple simulator app and the separate XCTest target.
  Apple Health choice, saved run/GPX and shared navigation passed. New Gym
  Now test stopped before rest assertions: XCTest queried TextField, while
  result artifact 14465106389 shows the Compose search is a TextView and
  the Bench Press suggestion is an enabled button. Select that button;
  keep rest, warm-up and discard assertions.
- The standalone step reached SQLite readiness and wrote its screenshot
  but hit the wall deadline while finalising. Its local Swift verifier
  compilation had taken roughly four minutes. Compile the verifier in
  its own step and use a bounded 19-minute startup / 72-minute job.
- Push together, verify exact new native results, and check Android's
  new accelerated job. Full gates remain pending. PR #24 stays draft.

### Latest recovery pointer — checkpoint 251 separate XCTest build and launch

- Exact `1c6812e` run [44363683776](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44363683776)
  passed Apple framework, simulator build and standalone startup. XCTest
  then timed out launching the app and hit the 16-minute deadline with
  an incomplete result bundle. The Gym Now test did not run.
- The workflow now explicitly terminates the standalone instance and
  separates build-for-testing from test-without-building, retaining the
  same simulator, result evidence and assertions. YAML, shell syntax
  and diff checks passed. Verify the new head on Apple. The Android BOM
  failure gets a fresh job with this push instead of a separate retry.
- On `9beae45`, [44374630360](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44374630360)
  has passed the Android Gradle configuration and shared JVM stage. Pinned
  formatting passed in workflow 44374630412. A local stub check confirmed
  both XCTest commands use the same simulator and derived-data path, and
  only execution writes the result bundle. Await real native execution.
- Android job 135050352154 passed shared tests, schema and APK/lint
  build. The emulator binary downloaded successfully, but SDK Manager
  could not read the API 35 system-image ZIP from a SeekableByteChannel.
  No emulator boot or instrumentation ran. Preserve Apple job
  135050352500. After it finishes, retry only Android if no source
  fix is needed. If the ZIP failure recurs, check SDK package delivery
  and runner disk logs before changing the emulator or test settings.
- Independently downloaded Google's API 35 default x86_64 revision 2
  image. Its 782,404,023 bytes, official SHA-1 and full ZIP validation
  matched. The image booted locally in software mode and accepted both
  APKs, but the app hit a process-start ANR before any targeted tests
  ran. The guest also logged Bluetooth stack crashes. No local API 35
  pass. Logs: `/tmp/rdd251-api35-{emulator,tests,crash,main}.log`.
  Use the accelerated CI runner for the Android-only retry.
- Keep PR #24 draft. Full software gates and unsigned device build
  remain pending.

### Latest recovery pointer — checkpoint 250 exact-head local verification

- Android job 135011582342 on `1c6812e` stopped during Gradle configuration
  because it could not resolve Kotlin Gradle plugins BOM 2.1.21. No CI
  instrumentation ran. Maven Central returned HTTP 200 for the same POM
  from the workspace. After Apple job 135011581845 completes, retry only
  Android once unless an Apple fix needs a new push.
- Exact-head offline Gradle passed 700,189 retained checks across 48
  suites, all shared JVM tasks, storage metadata compilation, both
  Android APK builds and lint. All 75 schema tests, 19 migration-boundary
  comparisons and 3 screenshot-source tests passed. Logs:
  `/tmp/rdd249-local.log` and `/tmp/rdd249-schema.log`.
- Preserve the [active run 44363683776](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44363683776).
  The new Gym Now XCTest and final full matrix/device build remain
  pending. Keep PR #24 draft.

### Latest recovery pointer — checkpoint 249 green focused cross-platform CI

- [Run 44352975227](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44352975227)
  on `28d4e8f` completed green. Android passed 644 focused API 35 tests.
  iOS passed Native/GPX, framework, build, startup, and all 3 XCUITests.
  XCTest explicitly reported TEST SUCCEEDED, 0 failures, 387.550 seconds.
  Startup screenshot 14454640518, simulator package 14454595540.
- Pushed the shared Gym Now rest/warm-up changes and native smoke test as
  `1c6812e`. [Exact-head run 44363683776](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44363683776)
  is active. Verify the new exact head, including the additional XCTest.
  Full Android API 28/35/36 and unsigned iPhone build gates remain pending.
  Keep PR #24 draft until ready for the full release stage.

### Latest recovery pointer — checkpoint 248 native gym preparation smoke test

- Added an iOS XCTest that opens Gym Now from Strength, adds Bench Press,
  checks the shared timer settings and warm-up disclosure, then
  deliberately discards the disposable unfinished workout. The Strength
  selector is restricted to buttons so the onboarding heading cannot
  intercept the tap. The prior iOS Progress-tab log confirms the shared
  bar exposes its tabs as buttons. Source
  labels and diff checks passed. Native compilation and execution
  remain pending.
- Preserve exact-head [44352975227](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44352975227)
  for `28d4e8f`. The Android job passed all 644 focused API 35 tests.
  Apple passed shared Native tests and is linking the framework.
  After Apple reports, batch this test with the local
  rest-control and shared-preparation commits and fix any demonstrated
  failure before the full platform gates. Keep PR #24 draft.

### Latest recovery pointer — checkpoint 247 shared gym preparation

- iOS Gym Now now uses the same Compose rest settings and warm-up
  guidance as Android. It includes default duration, suggestion toggle,
  interrupted-timer recovery, timer controls and warm-up review.
  iOS still owns its notification permission and suppresses the separate
  vibration preference, which its notification adapter cannot control.
- Both Android APKs compiled locally. Both targeted API 28 gym preparation
  tests passed, including dark mode at 200% text. Native UI verification remains
  pending. Keep this checkpoint and `ba1dc38` local until the Apple and
  Android jobs on [44352975227](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44352975227)
  have reported, then verify the batched head. PR #24 stays draft.

### Latest recovery pointer — checkpoint 246 iOS rest controls

- iOS Gym Now now exposes the shared coordinator's subtract-30-seconds
  and reset actions in the existing active/paused rest panel. It uses
  the same persistence and notification rescheduling path as the other
  timer controls. Paused timers show the remaining time. Targeted JVM
  timer tests and pinned formatting passed. Native UI verification remains pending.
- Keep this iOS-only change local while [44352975227](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44352975227)
  verifies `28d4e8f`. Then inspect its exact Apple and Android results
  and batch any necessary follow-up. PR #24 stays draft until the
  focused implementation can move into all final verification gates.

### Latest recovery pointer — checkpoint 245 completed iOS tests, timed-out CI

- [Run 44342650745](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44342650745)
  on `9f29d20` passed 642 focused Android API 35 tests, Apple Native/GPX,
  framework, simulator build and startup. Startup screenshot artifact
  14447897062 was visually reviewed and checksum verified. Synthetic
  source `3a48491` has the same tree as `9f29d20`.
- Apple log records all three XCUITests passing (Health choice, saved
  run with Files cancel/save, shared navigation), zero failures, 393.7 s
  executed. The runner then hit the step's 12-minute wall deadline
  during result finalisation, before completing the job. Expanded the
  step to 16 minutes and job to 65. Test assertions are unchanged.
- Pushed `28d4e8f` with the timeout adjustment, dated Gym Now, calendar
  and return navigation. [Exact-head workflow 44352975227](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44352975227)
  is active. Verify native workflow completion and the dated iOS path. Full platform gates remain pending.
  Keep PR #24 draft while scope or focused checks remain pending.

### Latest recovery pointer — checkpoint 244 calendar to dated Gym Now

- iOS calendar strength detail now offers a logging action when a
  programme has a session on that date. It opens the same date-filtered
  Gym Now picker as the shared Today action. No execution begins until
  the athlete selects a session. Back from dated Gym Now returns to the
  originating Today or the same dated Calendar detail. Existing calendar
  review remains accessible. Pinned formatting of both affected files and diff checks
  passed locally. Native execution of this route remains pending.
- [Run 44342650745](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44342650745)
  on `9f29d20` passed all 642 targeted Android API 35 tests. Its Apple
  job passed the shared Native tests and is linking the framework.
  Preserve this run. Keep the dated strength commits local until the
  native compile and Files results can be inspected. Then batch any
  demonstrated fix with them and verify the resulting head.
- PR #24 remains draft. Native export cancel/save, shared iOS navigation,
  the new dated logging path and full release gates remain pending.

### Latest recovery pointer — checkpoint 243 dated strength logging

- The iOS Today action “Log today's strength workout” used to open
  generic Gym Now and ignore the date. It now opens the shared planned
  workout picker for the specific date. Starting remains an explicit
  action, and another day's prescription cannot be selected from that
  view. A normal Gym Now entry still opens its overview.
- Both Android APKs built locally and formatting passed. All eight
  AuthoredGymNowScreenTest cases passed on API 28. The two new cases cover
  exact-date execution with empty actuals and the no-session case.
  iOS host execution remains pending. Keep this checkpoint local while
  [run 44342650745](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44342650745)
  verifies the UIKit import, Files and shared navigation.
- Next, inspect that exact Apple result, batch any demonstrated fix
  with this dated-entry work, then verify the resulting head. PR #24
  stays draft while scope or release checks remain pending.

### Latest recovery pointer — checkpoint 242 UIKit category import

- Apple job 134923933698 on `946c7ca` passed shared Native tests but
  failed linking the framework at the export delegate registration:
  Kotlin could not resolve `presentationController`. Added the explicit
  Kotlin/Native UIKit category-extension import. This needs Apple
  compilation, followed by the unchanged Files cancellation and save
  assertions. There was no XCTest result for this head.
- The independent Android API 35 job 134923932908 finished green.
  Pushed `9f29d20` with the import fix, shared navigation and release
  gates. Exact-head [run 44342650745](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44342650745)
  is in progress. Verify native compilation, export and navigation.
  The iPhone device job belongs to the full release stage. Keep the
  PR draft for focused work.

### Latest recovery pointer — checkpoint 241 iPhone device build gate

- Added an unsigned arm64 iPhone build job for the non-draft migration
  PR. It links the iosArm64 framework, compiles the app for iphoneos,
  checks the binary's architecture and platform, and uploads an archive
  with its source SHA and SHA-256 checksum. The normal draft workflow
  keeps its focused simulator and Android jobs. Marking the migration
  PR ready now also starts the established full Android matrix for that
  same commit. Manual dispatch can
  opt in once the workflow is available on the default branch.
- All 15 Android gate script tests, YAML and Bash syntax checks passed. A stubbed run checked the device
  target arguments, artifact naming, source stamp and checksum. Actual
  Xcode execution remains pending. Physical install and HealthKit
  verification still require the signing and device steps in TEST_BUILD.md.
- Keep this commit and `b2f78d7` local while exact Files run
  [44339045211](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44339045211)
  is active. Then batch with any Files fix. Do not mark PR #24 ready
  before the retained implementation is ready for full-stage verification.

### Latest recovery pointer — checkpoint 240 shared navigation parity

- iOS now uses the same Compose bottom navigation, icon paths,
  destination ordering and large-text semantics as Android. The native
  host still owns routing. It keeps Record and Settings as top actions
  and keeps bottom tabs reachable from iOS detail pages. Progress links
  to existing trends, recorded results, strength analytics, achievements
  and body measurements.
- Added a native XCTest that opens Progress and recorded results, returns
  via the Progress tab, and checks the Record and Settings actions.
  Local Android app and instrumentation APK assembly passed. Pinned
  formatting passed for 966 Kotlin and 95 Java files. All 5 shared
  navigation instrumentation tests passed on local API 28, including
  the original icon comparison and large-text checks. Native execution
  and iOS visual/accessibility verification are pending.
- Keep this batch local until the exact `946c7ca` Files verification
  in [44339045211](https://github.com/mmwiza1/Race-day-dreams/actions/runs/44339045211)
  reports. If Files still fails, inspect actual logs/video before pushing
  a coherent batch. Then verify the new navigation XCTest and capture
  the revised iOS home screen. Full platform gates remain pending.

### Archived checkpoints

Checkpoints 239 and earlier (including the original domain, storage, UI and iOS host
history) were moved verbatim to [docs/CONTINUE_CODEX_ARCHIVE.md](docs/CONTINUE_CODEX_ARCHIVE.md).
Consult it only when an older decision or SHA is needed; it is not an active task list.

### Historical migration next actions (completed by PR #24; context only, not an active task list)

1.135aeac08a and136source are locally verified. Normal-push combined135/136ONCE to ORIGINAL PR24
   if not already there; inspect actual head/CI first and preserve useful running Native work.
  13444136116110 BOTH jobs SUCCESS:632Android, JVM490/25/655, Native449/27/655/framework; format
  18contracts/975files SUCCESS. No need to wait/rerun it. New636Android/655Native/framework and
   current formatting require exact new-head verification. Fix actual failures without weakening
   assertions or blind reruns. Then remaining actual GymNow orchestration/active UI/platform
   inputs/assets/full Native services and actual iOS app host. No empty/throwaway host, duplicated
   domain/storage/root or already-ported feature operations, early destructive controls or merge.

2. Java domain conversion is COMPLETE (0Java sources). Preserve narrow JVM Kotlin SDK/IO adapters
   and actual shared UI. Do not restart domain ports or mistake framework linkage for an iOS app.
3. SharedStorage typed repositories/codecs/backup/retention kernels are COMPLETE over the SAME SQLite19 model; finish actual app binding, not another kernel restart.
   Existing native/schema/settings/exclusions/profile/focus/height/milestone/shoe/baseline/retention reader are
   implemented as above; preserve them. Running/actual/frozen workout/execution codecs are now shared
   as recorded in checkpoints55–59; preserve them. Programme, both association and concrete-preview codecs plus typed legacy gym history now exist
   as recorded in checkpoints60–63. Tools/timer storage and authoring decision/archive graph guards are implemented in checkpoint64.
   Normalized authored/draft/concrete/custom/decision readers are implemented in checkpoint65.
   Draft/custom/concrete-save commands and saved-workout library are implemented in checkpoint66;
   transactional revision-review snapshots are implemented in checkpoint67.
   Reviewed authored/concrete activation and normalized execution readers are implemented in checkpoint68.
   Explicit associations and archive graph guards are implemented in checkpoint69.
   Source-validated execution/actual commands are implemented in checkpoint71, with a REQUIRED
   compatible legacy fingerprint provider. Real provider73 is VERIFIED on Android and Native,
   including byte/number goldens and all21execution cases with system crypto; host wiring remains.
   No fixture lookup remains in these tests. Retention metadata snapshots/codec74 and required-
   validator root1–13 envelope75 exist; COMPLETE parent data/graph normalization is implemented82;
   raw1–3/package1 inspection/export/transactional restore and protected internal pruning now exist (103–109); remaining work is full host/operation/UI binding and final acceptance, not restarting kernels. Coaching76/core77/development78 /79 support/0.8/choices /80 body/achievements
   archive components now exist; preserve their exact payloads/source indexes and privacy rules.
   The COMPLETE composed parent validator is UserBackupDataJson82. Reuse71/73/74/75/76/77/78. Activity/result repositories are implemented in checkpoint53;
   preserve them. scripts/shared-schema.py --check
   proves exact Android schema1..19 statements/BOUNDARIES/current VERSION. Fresh retention identity
   uses real clock/UUID; upgrades remain protected/unreviewed. No native pruning until complete
   consent/preview/transaction/restore safeguards exist. Existing Android stores remain authoritative; checkpoint55 adds only a semantic reminder comparator for cross-codec compatibility.
4. State/runner, operational coaching/context, snapshot/source bindings and application root are
   COMMON and USED by Android (108–126); do not repeat them. Milestone orchestration is common130.
   Remaining feature-owned Gym Now/programme-generation/authoring/body/recovery orchestration,
   active UI/navigation and native app/SDK effects still need completion, including full permissions/
   HealthKit, native recording/BLE/notifications and real iOS app host/entitlements/usage strings,
   preserving Android Health Connect and all existing features. Visible-only health snapshots
   cannot infer deletion. Use actual shared screens and domain, not a separate product/prototype.
5. If adding a storage/platform module, include its runtime sources/build inputs in automated
   formatting and screenshot-source.py fingerprint coverage, and test its actual native storage
   on working macOS CI. Preserve foreign keys, one DB/transaction boundary, rollback/corrupt/future
   rejection, actual/history/source identities and current/older backup compatibility.
6. Final full Android28/35/36/iOS APP/regression/canonical screenshot/accessibility gates only
   when implementation ready. No premature version bump, merge or public publication.
   Physical HealthKit/Health Connect/GPS/BLE/audio/locked-screen/OEM/TalkBack remains unperformed.

### Reproducible local tooling / Apple verification

- Linux has JDK `/workspace/jdk17`, SDK `/workspace/android-sdk`, Gradle cache
  `/workspace/gradle-cache`, Android user home `/workspace/android-user`, Konan `/workspace/konan`.
  Use `JAVA_HOME`, `ANDROID_HOME`, `GRADLE_USER_HOME`, `ANDROID_USER_HOME`, `KONAN_DATA_DIR` with
  those paths; `./gradlew --no-daemon --project-cache-dir /workspace/scratch/kmp-gradle-project-cache
  -Dorg.gradle.workers.max=2 -Pkotlin.compiler.execution.strategy=in-process ...`.
- Local Gradle cache properties use inherited proxy/system CA trust; do not commit/expose them.
  Gradle needs socket/network access even for its daemon. No local Xcode/KVM, but actual GitHub
  **macOS 26 Intel / Xcode 26.6 works**. Do NOT claim unavailable macOS infrastructure: workflow
  `multiplatform.yml` already compiled/tested real Native modules and shared UI frameworks.
- `scripts/test-domain.sh` uses Gradle `:domain:prepareOfflineTests` to retain the original Java
  main-suite/audit harness with shared Kotlin dependencies, not a weakened substitute.
  Shared sources/build inputs are included in formatting and screenshot source fingerprints.

## End-of-session handoff

Summarise what changed, file paths, branch/PR/commit, tests actually run and their results, remaining work, and any real-device checks still needed. If interrupted by a usage limit, leave a concise accurate checkpoint above so the one-line resume prompt works without guessing.
