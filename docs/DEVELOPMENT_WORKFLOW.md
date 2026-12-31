# Efficient Codex development workflow

This is the repository's standing **cost-aware development policy**. Read it once with `AGENTS.md`, then use the specific user request to set scope. This is a working agreement, not permission to change CI or start a release independently.

## Testing, evidence and assurance

The rules are in **[TESTING_AND_ASSURANCE.md](TESTING_AND_ASSURANCE.md)**, and only there. This page covers how to work and how release files are reused.

## Scope tiers

| Tier | Use when | During implementation | Final acceptance |
| --- | --- | --- | --- |
| Small | Copy, one label, README text, isolated spacing or simple documentation | Read affected files + direct dependencies; edit once; run formatting and affected unit/UI tests; check changed layout if relevant | Match the requested deliverable. No automatic version bump, new APK or full emulator matrix unless publishing/merging policy requires it |
| Medium | One screen, a contained UX flow, exercise filter or a limited feature | Focused source inspection, one coherent implementation, affected Android tests/screenshots, build/lint | Required checks for exact PR head and user-authorised delivery; applicable matrix under the risk-based policy |
| Major / high risk | GPS/recording, training calculations, Health Connect, persistence/backup, data deletion, security, concurrency, platform port | Explicit milestones, migration and property tests, focused integration verification | Applicable API 28/35/36 matrix, authentic source-bound captures as applicable, migration/backup and safety gates, post-merge verification |

Choose the lowest safe tier based on actual impact, **not prompt length**. Escalate when investigation discovers real coupling, risky behaviour, data changes or failures; state why.

## Efficient iteration

1. **Recover, don't rediscover:** inspect current branch/status/diff, latest owner request and the concise active `CONTINUE_CODEX.md` handoff. Only open the files touched by the task plus necessary contracts/tests. Do not repeatedly audit the whole repository or regenerate a plan after every small change.
2. **Bound the task:** identify the exact user-visible behaviour, likely files and acceptance criteria. Keep the patch minimal. Split unrelated requests into separate PRs or explicitly staged changes.
3. **Implement once, test locally:** run targeted relevant unit/domain/UI tests and formatter first; run build/lint when source requires it. For a failed Android suite, inspect the failing cases and run those cases to diagnose. Never weaken assertions or hide errors.
4. **Minimise expensive CI triggers:** avoid pushing every experimental edit. Make coherent checkpoints only when useful for recovery or review; a draft PR is not a request for repeat full emulator checks. Once implementation is stable, push a release candidate and require complete checks on its **exact** final head before merging.
5. **Applicable gates once when ready:** select checks according to impact and reuse verified equivalent evidence; rerun only affected or missing checks. Existing enforced CI gates must not be bypassed.
6. **Finish:** owner-authorised release → green applicable source-bound checks → merge PR → verify equivalence and outstanding release-specific checks → verify version-matched published APK and SHA-256. Ordinary documentation/wording work does **not** require a release unless explicitly requested.
7. **Resume efficiently:** if interrupted, record changed files, the smallest next action, pending targeted tests, and *which* completed results are still valid. The one-line resume prompt stays `Read CONTINUE_CODEX.md and continue from the current repo state`.

## Before a pull request is marked ready

A ready pull request starts every check, on Linux and Mac. A minute with this list comes first. It is read by the agent; no script or job belongs to it (owner, 31 December 2026).

- [ ] Every checkpoint of the brief that belongs in the pull request is built. No known fault or correction is waiting.
- [ ] `scripts/before-full-run.sh` passed on this exact source. Tests of changed pages were run here where a computer can run them.
- [ ] `RECONCILIATION.md` has a state and a proof for every line, except what only the full run or publication can give. It has a line for the **rehearsal**.
- [ ] Release notes, version, registers and handover are written, so that no later commit is needed for them.
- [ ] `main` is merged into the branch. Nothing is uncommitted.

**Then in this order, because it decides what GitHub starts:**

1. The last pushed commit still has `[skip ci]`. Mark the pull request ready. Nothing starts.
2. Look that GitHub no longer shows it as a draft.
3. Push the release candidate as a commit **without** `[skip ci]`. One full run starts.

Any ordinary push to a draft starts the shorter draft check, which a full run repeats. In 0.43 the candidate was pushed three seconds *before* the pull request was marked ready: 146 minutes.

**Before each later push to a ready pull request:** collect the corrections of the whole run first. Documents alone go with `[skip ci]`, and never as the last commit before the gate.

## Real-storage journeys (permanent, 0.34.1)

Significant new functionality adds a journey with real production persistence to `CriticalJourneysTest`; see AGENTS.md. Stand-ins are for speed and rare errors, never the
only evidence for a critical path. Run with `./gradlew :sharedUi:testDebugUnitTest --tests '*CriticalJourneys*'`.

## Checking screens and routes

How to meet the standard "Assurance of screens, routes and data" in AGENTS.md at the lowest cost:

| Change | Smallest sufficient check |
| --- | --- |
| Data-changing journey | `CriticalJourneysTest` with real storage; an iPhone storage test when Apple code writes |
| Route | A test that opens it with each kind of data it can meet: planned, finished, unfinished, old programme, missing record |
| Screen | A fresh render on each affected platform at normal and largest text, looked at. Include the platform's own page frame. Take it from the ordinary checks first: [the four levels](TESTING_AND_ASSURANCE.md#looking-and-using-four-levels) |
| Whole journey | A text file for the walkers in `scripts/audit/walks/`, only for affected journeys. `scripts/audit/walks/plan.json` chooses what runs |

Record in the handover which kind of evidence each check is. The walkers start with `audit-walks.yml` and are not a release gate.

### Raw test output

Walk pictures, logs, downloads and build files stay **outside the repository**, for example in the session's scratch folder. GitHub keeps them 90 days. Only three things are committed: the index of the pictures with their
origin, the pictures a report shows, and the results. `.gitignore` stops the usual names. `test-test-evidence.py` refuses the rest, and any file over 5 MB. Run it before a push with `[skip ci]`, because then nothing
else will. Look at `git status` before `git add -A`.

## Which workflow does what

What runs, when an earlier result counts, and how the gate decides: [TESTING_AND_ASSURANCE.md](TESTING_AND_ASSURANCE.md#what-runs-and-when).

| File | Role |
| --- | --- |
| `android.yml` | The one run for ready pull requests, `main` and tags: plan, quick checks, Android, iPhone, gate, publication |
| `multiplatform.yml` | The iPhone jobs, called by `android.yml`. By itself: draft checks and manual starts |
| `audit-walks.yml` | Walks through the running app, started by hand |
| `signing-identity.yml` | The owner's check of the signing key |

- `test-evidence.py` holds the list of jobs, their required steps and the files that cannot affect them. `validation-plan.py` decides, `release-gate.py` judges, `release-artifacts.py` promotes
  files, `ci-report.py` counts. Each has a test script that runs in every plan.
- **Changing a step's name or job** means changing its entry in `test-evidence.py`. A test fails otherwise.
- **A new top-level folder** must be classified there. Until then everything runs, and nothing is reused across it.
- On a draft, the label `ios-ui-tests` adds the iPhone on-screen tests.
- A head commit with `[skip ci]` also suppresses the `ready_for_review` run. Never leave one as the head before a final check.
- Version tags publish Android only. iPhone files are unsigned; there is no TestFlight or App Store distribution.

## Reusing release files

Permanent owner policy from December 2026: **build once, verify and promote.** A merge alone is not a reason to rebuild an
equivalent file.

On `main`, `scripts/release-artifacts.py` decides for each platform separately. Files are reused only when all of this holds:

| Check | What must be true |
| --- | --- |
| Trusted origin | A finished pull request run of `android.yml`, on a branch here, never a fork, 14 days old at most |
| Same rules | Both workflow files are identical on `main`, so no other job could have replaced a file |
| Passed | The job that built the files passed, and each of its listed steps really ran. The gate separately requires every test |
| Equivalent | No source, resource, dependency, build file, version or signing file differs. Unknown files count as a difference |
| Intact | Each file is present once, not expired, and its bytes match the digest GitHub recorded |
| Honest | The commit and version inside each file are the ones that run built |

| Platform | Reused together | Files that may differ |
| --- | --- | --- |
| Android | APK, its R8 mapping and the upgrade test data | Documents, iPhone-only source, tests |
| iPhone | Standard IPA, widget IPA and iPhone ZIP | Documents, Android-only code, tests |

If any check fails, only that platform is built again. Any lookup or download problem also means "build again".

**Who holds the key.** Only `publish-test-release` can sign and publish, and it runs only on `main` and version tags. The job
that looks for files has read access and no secrets. It copies the checked files into the `main` run, so the signing job never
opens another run. Before signing, that job checks every commit and version again.

**Which commit.** Each file keeps the commit it was built from; nothing rewrites it. Ready pull requests build their real head
commit, not GitHub's temporary merge commit. The release page and the build information file name both: the build commit and its
run, and the release commit. `commit` in the update manifest is the build commit, because it describes the APK.

**Always on `main`:** version and release note checks, instruction checks, signing, the non-debuggable check, the signed upgrade
from the published app, package contents, sizes, checksums and the live download check. Version tags always build.

**Before a release merge:**

1. Merge `main` into the branch first. If `main` moved in a way that matters, everything is built again.
2. Let the ready pull request pass. A later commit that changes only documents or screenshots is fine, also before the picture commit has arrived.
   The gate's line "Release pictures" must be passed or not needed. Pull before you go on: the pictures come as a commit of their own.
3. Run the rehearsal and write its run number in `RECONCILIATION.md`; without it, do not merge. Start **Shared Android and iOS checks** on the branch with `rehearse_promotion`. It makes the real decision
   and publishes nothing.
4. Merge with a clean title and no CI-skip marker.

After a failure in `main`, re-run only the failed jobs. The promoted files stay in that run.

**Time saved.** In the 0.32 release, `main` spent 42 minutes on a Mac and 16 on Linux building files the pull request had already
built. See [the measurements](release-engineering/BUILD_ONCE.md).

## Prompts

Aim for a short request, not a repeating master specification:

> Read AGENTS.md and CONTINUE_CODEX.md. This is a [small/medium/major] change: [specific behaviour and location]. Inspect only relevant files, preserve contracts, implement the smallest correct patch, run targeted tests while developing, then follow the required final CI/merge policy for this deliverable. Do not expand scope or launch a release unless requested.

One feature = one task. Link to the maintained rules instead of copying them into every prompt.
