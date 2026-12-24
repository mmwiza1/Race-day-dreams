# Efficient Codex development workflow

This is the repository's standing **cost-aware development policy**. Read it once with `AGENTS.md`, then use the specific user request to set scope. This is a working agreement, not permission to change CI or start a release independently.

## Risk-based validation and evidence reuse — permanent owner policy (23 December 2026)

**Test the code, not the branch.** Applies to all platforms, shared modules, coaching simulations, database, accessibility and screenshot checks, and all future work. This supersedes earlier blanket full-matrix and repeated post-merge testing instructions.

- Assess affected functionality and dependencies before choosing tests; document required, reused and not-applicable checks with reasons. Run native iOS simulator tests only when iOS functionality changes, including shared behaviour or relevant native/build/resource changes. Android-only, documentation and artwork-only changes do not require iOS simulator tests if impact assessment establishes no iOS behavioural change. Catalogue changes using unchanged supported functionality need relevant catalogue/rendering checks, not an automatic simulator suite.
- Run applicable final regression gates once before merge. Reuse successful evidence across commits and merges only after verifying equivalence of relevant source, resources, dependencies/lockfiles, build and test configuration, test inputs and relevant environment assumptions. Record tested SHA, run/job links, scope, outcomes and equivalence comparison against the release SHA. A different SHA alone is not a reason to repeat tests. Missing, incomplete, stale or incompatible evidence requires affected checks to run.
- Retry only failed or infrastructure-cancelled jobs where possible; preserve unaffected successful evidence. Investigate genuine failures and retest fixes; never hide failures, weaken assertions, mislabel skipped checks as passed or bypass branch protection.
- Keep release-specific checks: actual merged source identity, version and artifact provenance, required platform builds, production signing/non-debuggable checks, applicable signed upgrade/migration/backup checks, checksums, release notes and published asset/alias verification. Reuse build artifacts only with verified provenance and compatibility. Physical-device acceptance remains distinct.
- Maintain an evidence ledger in release handovers: check, applicability, tested SHA/run, result, reuse justification, remaining checks and limitations. Use Linux for suitable platform-independent checks. Do not trigger redundant full CI solely because a merge occurred.
- Existing workflow gates remain enforced until a separately validated workflow change implements this policy safely. Do not disable required checks or claim automation has changed merely because documentation has changed.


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

## CI architecture (existing automation; broader risk-based migration pending)

Implemented in PR #23 after the shared Android/iOS migration (PR #24) merged:

- **Draft PR:** formatting, the focused shared gate in `multiplatform.yml` (shared JVM/domain
  suites, schema/backup checks, Android compile/lint, focused API 35 emulator classes) and iOS
  compilation (shared Native tests, framework link, simulator app build). The iOS launch and
  XCUITest suite runs on a draft only when it changes native iOS code (`iosApp/`, `*/src/ios*`,
  `*/src/apple*`, `*/src/native*`, the startup verifier or this workflow) or carries the
  `ios-ui-tests` label. Changes to native iOS behaviour should run those simulator tests during
  development; a shared label or spacing tweak does not need the whole iOS UI suite. No full
  emulator matrix and no canonical screenshot commit. A green draft is never merge approval.
- **Ready PR (every new commit):** the unfiltered API 28/35/36 matrix with source-bound
  screenshots, exercise-guidance completeness, formatting, the Apple simulator job, the unsigned
  iosArm64 device build and, for same-repository PRs, the canonical screenshot commit.
- **Merged `main` and `v*` tags:** `android.yml` runs the full Android matrix (which must match the
  committed canonical screenshot fingerprint) and calls `multiplatform.yml` in the SAME run for the
  Apple simulator/UI suite, the unsigned iPhone build and a universal unsigned simulator app. Only
  when every job passes does the existing gated publisher release, from that one commit: the APK,
  `Race-Day-Dreams-<version>-ios-simulator.zip`, `-iphoneos-unsigned.zip`, `-unsigned.ipa`, their `latest-*`
  aliases, `.sha256` files and a build-info file. Each iOS ZIP must carry the run's commit, bundle
  version and build number. Versioned files upload first and `latest-*` aliases last; superseded or
  failed runs never publish. iOS builds are unsigned developer/test artifacts; `v*` tag releases
  stay Android-only and no signed, TestFlight or App Store distribution exists.
- **Fail closed:** skipped draft jobs are not approval; exact-head checks, artifact identity and
  publication safeguards are unchanged. A head commit containing `[skip ci]` suppresses even the
  `ready_for_review` run, so never leave one as the head before a ready transition or final gate.

## Reusing test evidence

Permanent owner policy from 0.31: **a merge alone does not invalidate a passed test.**

A result still counts when all of these are true:

1. The test ran in full and passed on a known commit of this repository.
2. Application code, dependencies, build and test configuration and relevant resources are the same.
3. It covers what the release needs. Anything new or untested is tested.

If something relevant differs, name it and run the tests that cover it.

**Automatic on `main` (0.31, 0.31.1).** `scripts/test-evidence.py` looks at pull request runs in this repository from the
last 14 days. It reuses a suite only if every required job and test step passed, and every file that differs from `main`
is on a short list that cannot affect that suite. A new kind of file counts as a difference. Any doubt runs the suite.

| Suite | Covers | Files that may differ |
| --- | --- | --- |
| `ios` | iPhone Native tests, simulator start and on-screen tests | Documents, `android.yml` |
| `android` | Android 9, 15 and 16, optimised release, shared Kotlin, coaching simulations, database, backup and screenshots | Documents, iPhone-only source |

- `scripts/release-notes.py` counts as a document: it writes the release page only, and its own test runs every time.
- `THIRD_PARTY.md` is shown in the app, so it counts as source. Workflow files are compared job by job.
- **14 days:** GitHub updates its runner and emulator images under the same name. Two weeks is longer than any release
  has waited to merge and short enough to notice such a change. After that, everything runs again.
- Version tags, ready pull requests and manual runs never reuse evidence.

**Never reused:** building the published Android and iPhone files, the non-debuggable check, signing, the in-place upgrade
on this commit's build, the signed upgrade from the published app, checksums and reading back the downloads.

**What drafts run** is decided by risk, as described under CI architecture: the on-screen iOS suite runs when native iOS
code changes or the `ios-ui-tests` label is set. A ready release candidate always runs it in full.

## Prompts

Aim for a short request, not a repeating master specification:

> Read AGENTS.md and CONTINUE_CODEX.md. This is a [small/medium/major] change: [specific behaviour and location]. Inspect only relevant files, preserve contracts, implement the smallest correct patch, run targeted tests while developing, then follow the required final CI/merge policy for this deliverable. Do not expand scope or launch a release unless requested.

One feature = one task. Link to the maintained rules instead of copying them into every prompt.
