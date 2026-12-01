# 0.20 coaching correctness · Handover

## State

- **Branch:** `feature/0.20-coaching-correctness`, from main `b3c13c32` (published 0.19.0-test1 / 32).
- **Part 2 (running programme correctness):** done. See [PART_2_IMPLEMENTATION.md](PART_2_IMPLEMENTATION.md).
- **Part 3 (programme quality and coaching intelligence):** follows on this same branch after the
  owner approves Part 2.
- **Release:** none yet. After both parts are approved: run the existing release CI, bump to
  0.20.0-test1 with version code 33 (32 is used), squash-merge into main and publish through the
  normal signed development release.

## Part 2 summary

- **Scheduling:** quality days are scheduled across week boundaries. The Monday / Sunday-long-run
  defect gave 0 sessions in 26 weeks; it now gives 19. Weeks without a possible session say why.
- **Returning runners:**
  - they restart at 60%, 50% or 35% of earlier volume after breaks of 2–4, 4–8 or 8+ weeks, then
    rebuild with the existing bounded growth;
  - recent complete weeks raise the restart, but a single comeback run does not;
  - a recently reviewed manual baseline is respected;
  - in the audit case the first full week drops from 63 km / 21 km long to 38 km / 13 km.
- **Short breaks:** a break of even 9 days no longer removes every structured session from the
  whole plan.
- **0.19 recording quality:** partial and time-only runs count as running, never as inactivity, and
  their missing distance is never zero. Reconciled duplicates count once. This is tested; no
  generator change was needed.

## Commits

- `47aee1e6`: scheduler and generator fixes (scheduling, returning-runner restart).
- `2245bb54`: readiness across short breaks, wording and regression tests.
- The documentation commit that adds this file.

## Verification

- **Shared and domain tests:**
  - `:sharedDomain:jvmTest`: 674 passed;
  - `:domain:test`: all suites passed;
  - `:sharedUi:testDebugUnitTest` passed;
  - `:app:compileDebugKotlin` passed;
  - format check passed.
- **iOS:** the new shared tests need Kotlin/Native (macOS). One focused manual run of "Shared
  Android and iOS checks" is triggered on the documentation commit; its result is recorded below.

## Next

- Owner review of Part 2, including the policy decisions in section 8 of the implementation record.
- Do not start Part 3, bump the version, merge or publish without approval.
