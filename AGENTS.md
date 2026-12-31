# Race Day Dreams repository instructions

## Development workflow and main branch

`main` is the protected integration/release branch by project policy, even when GitHub server-side branch protection is not available to the current automation connection.

For implementation work:

1. Do not develop directly on `main`.
2. Fetch and inspect the live `main` branch before starting work.
3. Create or continue a dedicated feature/fix branch.
4. Preserve valid existing work; do not force-push, reset, or rewrite history unless the repository owner explicitly asks for it.
5. Open a pull request targeting `main` for implementation changes.
6. Do not merge while required CI is red or pending. Inspect and fix the root cause of failures rather than weakening tests or repeatedly rerunning them blindly.
7. Merge only when the agreed scope is complete, migrations/backups are safe, required tests are green, and release documentation is accurate.
8. After merge, verify the actual `main` head and post-merge workflow before treating the release checkpoint as complete.

For owner-authorised feature releases, deliver the whole agreed scope, pass all mandatory
software/visual gates on the exact final PR head, then mark ready and merge automatically using
the established repository convention. A draft is a development state, not final delivery.
Verify the actual merged main tree, evidence equivalence and outstanding release checks, and verify the corresponding rolling
Latest Development Build APK, version, commit and checksum before claiming publication.
Do not request another approval solely for an already authorised merge. A later explicit manual-
review instruction overrides this default. Never bypass branch protection, force a merge, merge
incomplete work or red/pending checks, weaken tests, or claim unperformed hardware acceptance.
Migration/backup/retention safety remains mandatory. No stable production tag without specific
authorisation. If permissions prevent merging/publication, report the exact limitation honestly.

Small repository-maintenance/documentation updates may be made directly by the repository owner or an explicitly authorised maintenance action, but Codex feature development must still use a branch + PR workflow.

When `CONTINUE_CODEX.md` is present, treat its generic continuation rules as permanent and its active-release section as the authoritative current scope. Always inspect live repository state before following checkpoint SHAs or version numbers recorded there.

## Testing and assurance — permanent owner policy (28 December 2026)

**[docs/TESTING_AND_ASSURANCE.md](docs/TESTING_AND_ASSURANCE.md) is the only authority**, for Claude, Codex and every future agent. Read it before choosing, running, reusing or removing a check, and before
every release. It replaces the policy of 23 December and keeps its principles: *test intelligently, not repetitively; test the code, not the branch; build once, verify and promote.* In short:

- Every app release has every suite, on Android 9, 15 and 16 and on iPhone, **run or proved** by an earlier job that nothing relevant has changed since. Reuse is decided by the scripts, one job at a time.
- iPhone simulator tests run when a change can affect the iPhone app. Otherwise the last iPhone result is reused, never simply omitted.
- **Keep validation in proportion.** Documents never start app tests. A change to scripts or workflows runs only the checks that use them. Before using emulators or Macs for such a change, tell the owner why.
- `Release gate` must pass. **A skipped job is never a passed test.** Never merge around it, and never use `[skip ci]` to avoid a check that the change needs.
- Before pushing shared code or tests: `bash scripts/check-ios-kotlin.sh`. It finds iPhone compile errors on Linux. It runs no test and replaces none.
- Signing, the signed upgrade, checksums and the download check always run on `main`. Physical-device acceptance stays separate.
- A pull request that changes a feature, page, state or journey updates [docs/assurance/coverage.csv](docs/assurance/coverage.csv) in the same pull request.
- Every release report has the CI efficiency and Product assurance sections of the [template](docs/assurance/RELEASE_REPORT_TEMPLATE.md). After five published versions, or earlier when a listed sign appears,
  assess and recommend a campaign. Never start one without the owner. Record a deferral, and do not repeat the request without something new.
- **Every requirement before the merge (0.42):** keep the release's `RECONCILIATION.md` true from the first checkpoint. The gate refuses a release with a forgotten requirement. Only the owner defers one.
- **Proof goes the way the athlete goes (31 December 2026):** for import, backup, restore, saving, editing, deletion and making a programme, test the app's own path, not only the storage function below it.
- **Main new pages need a real screenshot of the app before release.** A preview made from code is extra evidence and is always called a preview. Both rules: [testing and assurance](docs/TESTING_AND_ASSURANCE.md). They add no walk and no CI job by themselves.
- **Before the first full run:** `scripts/before-full-run.sh`.
- **No patch release by habit (0.42):** a fault that is not critical goes into the next planned release. Recommend a release of its own only for severity, urgency, data integrity, security, a serious regression,
  or a wait that is not acceptable, and name its cost in checks, packaging and publication. The owner decides, and every check stays.
- Stage 2 (Android 15 first, checks chosen by risk) is **observation only** until the owner approves it. So is any further reduction.

## Efficient implementation and validation — standing owner policy

**Use the smallest safe workflow for the actual request.** Follow [docs/DEVELOPMENT_WORKFLOW.md](docs/DEVELOPMENT_WORKFLOW.md) for scope tiers, targeted development testing, CI staging and prompt conventions. It applies to future Codex sessions, including resumes. The latest explicit owner instruction overrides a default tier.

- **Small** (copy, labels, README, narrowly scoped spacing): inspect affected files and nearby tests, make one focused change, run relevant fast validation. Do not expand into an app-wide audit, version bump, new APK release, screenshot regeneration or exhaustive device matrix unless the requested deliverable, code impact or final release gate genuinely requires it.
- **Medium** (one screen or contained feature): test the affected flow and dependencies first; review changed screens and accessibility. Expand scope only for discovered coupling or failures.
- **Major/risky** (GPS, training rules, Health Connect, persistence/migration, backup/retention, permissions, concurrent operations, iOS architecture): use checkpoints, targeted regression suites and the release checks of the policy above.
- Avoid repeatedly rereading the entire codebase, rerunning unchanged successful tests, or pushing frequent intermediate commits that each start expensive CI. Prefer one coherent implementation pass and focused local fixes. After an expensive failure, reproduce the specific failing tests before launching the matrix again.
- **Never trade away safety or source integrity:** a passed `Release gate` on the exact head, schema/backup checks where applicable, real screenshot/source validation for modified UI, and release-specific post-merge verification remain mandatory for owner-authorised releases.
- **Do not bundle unrelated tasks** simply to fill out a release. An ordinary small change is not automatically a new test APK release. Group small fixes into an explicitly requested patch when practical. Preserve the established owner-authorised PR merge/publish policy when a release is requested.

## Mandatory CI batching — permanent owner policy (9 December 2026)

Applies to all AI development agents, all release plans and resumed sessions. This supersedes any earlier default requiring full CI at every checkpoint.

- During implementation checkpoints, run focused local tests and relevant regression checks only. Major scope does not by itself justify a full matrix at each checkpoint.
- Save coherent checkpoint commits and handover documentation to the existing draft PR using the established CI-skip mechanism where applicable. Do not change workflows to bypass checks.
- Consolidate applicable platform and shared checks into one final integration batch before merge, subject to the policy above.
- If earlier remote CI is genuinely necessary because targeted validation cannot be performed locally, explain the reason and obtain explicit owner approval first.
- Fix failures with targeted reproduction before rerunning affected required gates. Never weaken tests, bypass required checks or merge red/pending CI.
- Preserve source-bound pre-merge evidence, post-merge equivalence and outstanding release checks, production-signed pre-publication upgrade verification and artifact checks. These are release gates, not intermediate checkpoint tests.
- Every implementation plan and handover must reflect this policy. A checkpoint is not a release. Only an explicit owner instruction may override this batching rule.
- **Reused evidence and release files:** the scripts decide, on pull requests and on `main`. Never loosen their checks to get a reuse, never rewrite the commit recorded inside a file, and never give a
  pull request the signing key. Before a release merge, bring the branch up to date with `main` and run the
  [rehearsal](docs/DEVELOPMENT_WORKFLOW.md#reusing-release-files).
- **Merges that change no app version** (workflow, script or document work): keep `[skip ci]` in the merge title. Without it
  `main` starts a publishing run for a version that is already out, and the signed upgrade check stops it.
- **Release merges (permanent, 0.28):** when merging a release PR, always supply an explicit, clean merge commit title and body with no CI-skip marker. Never accept the default squash message, which inherits `[skip ci]` from checkpoint commits and stops the `main` publication pipeline (this happened in 0.26.2 and 0.27). After merging, confirm that the `main` push run of the Android workflow has started before reporting the merge.

## Multi-step workflow tests — permanent standard (0.29)

Tests for multi-step editing and recording workflows must reproduce the actual sequence of user
actions and persistence boundaries. Where the application saves after each modification, regression
tests must also save and verify after each modification rather than batching all changes into one
final save.

## Real-storage journeys — permanent standard (0.34.1)

Significant new functionality needs representative integration tests that use the real production persistence and the service boundaries
it crosses, with real schema, repositories and limits. Replace only the clock, ids and hardware. Mocked unit tests remain valuable but must not be
the sole evidence for critical end-to-end functionality.

- Add the journey to `sharedUi/src/androidUnitTest/.../CriticalJourneysTest.kt`: it runs on every build in seconds. Use a history longer than any page.
- Cover the actual sequence: make, do, save, reopen, correct, reuse, back up and restore, as far as the feature reaches.
- Prove a regression test once: put the defect back, see it fail, and take it out again.

## Assurance of screens, routes and data — permanent standard (0.35 audit, 26 December 2026)

These add to the CI batching, evidence reuse and artifact promotion rules above. They replace none of them.

1. **Real persistence.** A critical journey that changes data is tested against the real production storage, not only against mocked repositories.
2. **Routes.** Every new or materially changed navigation entry point is verified to open the destination it names.
3. **Screens.** Every new or materially changed screen needs an authentic rendered screenshot that somebody has looked at.
   How to get it, and what it cannot prove: [the four levels](docs/TESTING_AND_ASSURANCE.md#looking-and-using-four-levels).
4. **Journeys.** Significant new functionality is walked end to end as an athlete would use it.
5. **Both platforms.** Shared functionality is verified on each platform it affects. Shared code that works on Android can still fail inside the iPhone frame (FUNC-04, FUNC-05).
6. **Parity.** Whenever functionality is added or materially changed, assess the other platform and update
   `docs/post-0.35-comprehensive-product-audit/PARITY.md`. Explain or allocate every difference.
7. **Regression.** A confirmed defect gets a test that fails without the fix.
8. **Evidence has kinds.** Keep these apart, and never report one as another: source inspection, compilation, automated assertions, interactive traversal, physical-device verification.
9. **Proportion.** Validation follows risk. Do not repeat the full screen audit or unaffected suites for a routine release.
10. **Reuse.** Earlier successful evidence stays valid while implementation, dependencies, resources, configuration and relevant environment are equivalent.

The findings register `docs/post-0.35-comprehensive-product-audit/FINDINGS.md` is the authoritative remediation backlog. Record how a finding was resolved; never delete it. How to do this cheaply:
[docs/DEVELOPMENT_WORKFLOW.md](docs/DEVELOPMENT_WORKFLOW.md#checking-screens-and-routes).

## Mandatory UI design and visual acceptance

Follow [docs/UI_DESIGN_STANDARDS.md](docs/UI_DESIGN_STANDARDS.md) and consult the
[owner-approved visual benchmark](docs/RACE_DAY_DREAMS_DESIGN_BENCHMARK.md) for every new
screen or meaningful UI change. Answer all eight mandatory acceptance questions using actual
renders of the relevant interaction states. Record the evidence, defects and verification limits.

### Forms, access and wording — permanent standard (0.38)

- Reuse the shared parts (`CoachTextInput`, `CoachDateField`, `CoachFilterChip`, `CoachForm`, `CoachLoading`, `ActionRow`, `HomeNotes`). Do not draw
  a second version of one. The form rules are in [docs/UI_DESIGN_STANDARDS.md](docs/UI_DESIGN_STANDARDS.md#forms).
- Labels stay visible and carry the unit. Numbers accept a comma or a point. An empty or unreadable value never becomes zero.
- Refuse only what cannot be true, ask about what is unusual, and never change or delete a stored value because a rule changed.
- Every control has a name and is at least 48 dp high. Colour is never the only sign. Check light, dark and 200% text on a narrow screen;
  let layouts wrap or stack, and never limit text scaling.
- Every page below the tabs has a name in `PageTitle.kt`. Put detail behind "Show more", not important warnings.
- Words from the code never reach the athlete. `PlainWordsTest` keeps a list; add to it.
- A coaching note goes through `NoteLifecycle`: in full once, then quietly, and in full again when its circumstances change.
- Look at real, fresh screenshots of the screens a change touches, at the lowest sufficient [level](docs/TESTING_AND_ASSURANCE.md#looking-and-using-four-levels). A minor change does not need an audit of the whole app.

## Exercise artwork

Before creating or modifying exercise artwork, consult the [development kit](docs/exercise-artwork/reference-library/README.md) and its [workflow](docs/exercise-artwork/reference-library/WORKFLOW.md). Use the linked Bulgarian split squat benchmark and the relevant exercise specification. Review anatomy, technique and visual consistency before integrating accepted guides.

## Exercise catalogue, instructions and muscle maps — permanent standard (0.24)

Every built-in exercise must follow [docs/EXERCISE_DEVELOPMENT_STANDARDS.md](docs/EXERCISE_DEVELOPMENT_STANDARDS.md):

- a permanent, never-renamed ID, accurate name, classification and equipment metadata;
- a complete structured guide (overview, equipment, setup, numbered steps, exercise-specific cues
  and mistakes, breathing, relevant safety); logging guidance is generated from the counting rules;
- accurate primary and secondary anatomical targets on the single shared Body Muscles (Apache-2.0)
  model; no per-exercise muscle images, no activation percentages, deep muscles as notes only;
- approved movement artwork via the reference library, with provenance;
- agreement between artwork, written steps and anatomical targets.

Anatomical targets and coaching `BodyArea` groups are separate: never change coaching groups,
volume or recovery behaviour without an owner decision; record differences in
`docs/strength-mobility-0.24/legacy-classification-differences.csv`. Custom exercises need no guide
and must never receive invented targets. `BuiltInGuideCompletenessTest` enforces the standard.

## Diagnostics — permanent standard (0.26.1)

When you add or change a feature, record its outcomes through the shared `Diagnostics` facade (`sharedDomain/.../domain/diagnostics/`).

- **Where:** at subsystem boundaries only. Record one event per operation outcome. Record skips together with their reason, and failures together with the stage that failed.
- **What context may hold:** counts, enums, booleans and durations only.
- **What context must never hold:** health records, record IDs, provider cursors, coordinates, names, notes, URLs or credentials.
- **What not to claim:** an outcome that was not observed.

The full rules and field reference are in [docs/health-connect-diagnostics-0.26.1/DIAGNOSTIC_ARCHITECTURE.md](docs/health-connect-diagnostics-0.26.1/DIAGNOSTIC_ARCHITECTURE.md).

## AI development sessions — permanent owner rules (24 November 2026)

These rules apply to every Claude (and other AI assistant) development session on Race Day Dreams,
now and in future. Normal GitHub Actions CI execution is not affected.

- Work in **one** development session only. Never start, spawn or launch another development
  session, parallel agent, sub-agent or background development worker.
- Work on **one** implementation piece at a time, and actively develop **one** implementation PR at a
  time. Parked PRs (for example documentation PR #50) are not being actively developed.
- Never start overlapping monitoring sessions. One session may schedule its own CI check-ins.
- When work is split into approved pieces, stop after each piece, report, and wait for the owner's
  explicit approval before starting the next.
- Never merge a PR without the owner's explicit approval for that merge.
- Never interfere with a branch actively being developed by Codex or another developer.
- Keep pushes to a minimum, and do not manually trigger expensive workflows unless necessary.

## Research before coaching — permanent owner rule (24 December 2026)

For any new coaching discipline: research the training method, write evidence-informed policies, record the limits, and only then
generate workouts.

- Every significant coaching rule needs a source or a written reason. Say which it is: evidence, coaching convention or our own judgement.
- Never claim that a generated workout is scientifically proven because its principles are supported.
- Do not repeat research that is still covered by a maintained document. Conditioning: `docs/conditioning-0.34/18A-RESEARCH-AND-POLICY.md`.
  Strength goals: `docs/strength-goals-0.33/17A-RESEARCH-AND-ARCHITECTURE.md`.
  Several sports and races together: `docs/hybrid-coaching-0.37/23B-RESEARCH-AND-POLICY.md`.

### Coaching across sports (0.37)

- One set of planners. Extend `RaceSeasonPlanner`, `OriginalTrainingPlanGenerator`, `ProgrammeGeneration` and `HybridCoordination`; never add
  a second generator, a readiness score or one number for all training.
- The app recommends, the athlete decides. A note may offer a change, which must be undoable and touch only the chosen session.
- Every "planned or done" figure goes through `PlanSchedule`: a day counts against the plan in force that day.
- After a change to generation, run `SeasonAssurance037Test` with `SEASON_CHECK=1`, compare it with `docs/hybrid-coaching-0.37/data/after`, and
  report results that got worse as clearly as those that improved.
- When a migration changes an existing table, rehearse the signed update from the published version before starting the full checks.
  `scripts/upgrade-snapshot.py match-schema` refuses kinds of change it does not know, and publication would stop there.

## Progress updates — standing owner preference

Keep the owner informed throughout implementation, including when resuming work.

- Start with a brief implementation plan. After each major task or checkpoint, say what is
  complete and what remains.
- Before a longer build or test suite, say what it will validate. When it finishes, summarise
  the results and any failures.
- Report blockers and changes of approach promptly, including how they affect the work.
- During lengthy work, give a short update about every 10–15 minutes where supported.
  Focus on what has changed so the owner can follow progress without reading tool output.

## Release notes

All GitHub releases — the rolling `development` release and permanent version tags —
must use the same user-facing structure generated by `scripts/release-notes.py`.

When changing `versionName` or preparing release-worthy changes:

1. Create or update `docs/RELEASE_<major>_<minor>_<patch>.md` from
   `docs/RELEASE_NOTES_TEMPLATE.md`.
2. The H1 must exactly be `# Race Day Dreams <versionName>`.
3. Maintain these core sections in this order: `What's new`, `Improvements`, `Fixes`,
   `Known limitations`, followed by relevant privacy, verification and history sections.
4. Do not add `Download`, `Installation and first launch`, pre-release status or
   `Build information`; the renderer injects those so asset names, SHA files and CI
   evidence stay tied to the actual build.
5. Write for testers, not from raw commit history. Do not claim tests, device validation,
   privacy properties or fixes that the shipped code does not support.
6. Run `python3 scripts/test-release-notes.py` before committing release-note or
   release-workflow changes.

**Every release-worthy merge to `main` needs a version bump.** Any merge that changes the
published Android APK must raise `versionCode` and `versionName` in `app/build.gradle`, keep
`iosApp/Info.plist` (`CFBundleShortVersionString` / `CFBundleVersion`) consistent, rename the
versioned CI artifact names in `.github/workflows/android.yml`, and add the matching
`docs/RELEASE_<major>_<minor>_<patch>.md`. The in-app updater never offers an equal versionCode,
and the publish job (`scripts/development-assets.py --update-manifest`) refuses to publish
different APK contents under the versionCode that is already live (audit D-1).

**Only the non-debuggable `release` build type is published** (audit D-3). The debug build exists
for instrumentation only; the publish job re-signs the release APK and
`scripts/assert-not-debuggable.sh` refuses a debuggable APK before and after signing.

The intended published order is:

`title + summary` → `status` → `Download` → `Installation and first launch` →
`What's new` → `Improvements` → `Fixes` → `Known limitations` → maintained supporting
sections → `Build information`.

CI deliberately fails if the maintained release note does not match this contract.

### Documentation and showcase, every release (permanent, 0.31.1)

Match the effort to the change:

| Release | README and pictures |
| --- | --- |
| Bug fix | Only what the fix made wrong |
| Feature release | The features, limits and pictures it changed |
| Major milestone | Read the whole README as a new visitor would |

- **Say only what the published build does.** Never present planned work, experimental iPhone widgets or an
  untested device as finished. Name platform limits next to the feature.
- **Pictures are real captures** from the app with believable invented history. An empty screen is never a main
  picture. Record the source and commit ([docs/SCREENSHOTS.md](docs/SCREENSHOTS.md)). Off-device widget sheets are
  always called design previews.
- **Numbers come from the app.** The exercise count is checked against the catalogue's own test.
- **After publishing,** read back the live release: every download and checksum, the version, exact APK and IPA sizes
  and the change from the last release, with the reason for any real growth.
- **Release notes** separate what was tested in the publishing run from evidence reused from an earlier commit.
- Keep the roadmap and known limitations in step with what shipped.

`test-showcase.py`, `test-release-notes.py` and `development-assets.py --verify-sizes` check links, pictures, counts,
downloads and sizes. Judgement about the words stays with the author.
