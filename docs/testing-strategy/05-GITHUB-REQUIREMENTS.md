# 5. What GitHub requires

Read-only checks on 28 December 2026. No setting was changed.

| Question | Answer | How it was checked |
| --- | --- | --- |
| Is `main` protected? | **No** | Branch protection: "Branch not protected" |
| Are there rulesets? | **None** | Repository rulesets and rules for `main`: empty |
| Are tags protected? | **No** | No tag protection |
| Which status checks must pass before a merge? | **None** | Follows from the above |
| Are published releases locked? | **No** | Immutable releases: off |
| Public or private? | Public | Repository details |

**GitHub would allow a merge with every check red, a force-push to `main`, or its deletion.** `AGENTS.md` says never to bypass branch protection, but there is none. Our
discipline and the publishing job are the only safeguards. Publishing is well guarded. Merging is not.

## Six different things

| Layer | What it demands today |
| --- | --- |
| GitHub's platform | Valid workflows, machine limits, job time limits |
| Branch protection and rulesets | Nothing |
| Required checks | None |
| Gates in our workflows | Publishing needs every job, or proof from the pull request |
| Our own policy | No merge with a failed check or without the owner; batching; one pull request |
| Optional | Walks, simulations, rehearsal |

## Skipped jobs: the trap

From GitHub's documentation on [required checks](https://docs.github.com/en/pull-requests/how-tos/merge-and-close-pull-requests/troubleshooting-required-status-checks):

- A **job** skipped by its `if` reports **success**. So does a job skipped because the job before it failed, and it may not block the merge.
- A **workflow** skipped by a path filter or `[skip ci]` stays **pending** and blocks the merge for ever.

So making each existing job "required" would be unsafe, because a wrongly skipped Android job would count as passed. Path filters on whole workflows would leave documents
unable to merge.

## One gate

I recommend one final job, `release-gate`, that always runs (`if: always()`) and is the only required check.

1. A first job decides what the change needs and writes the list, with a reason for each check left out.
2. The gate reads the list and asks GitHub what really happened to each job.
3. Each needed check must be **passed in this run**, or **proved** by an earlier job that the evidence script accepts.
4. A check left out must carry the reason "not affected" from step 1. The gate works that reason out again itself.
5. Anything else fails: skipped, cancelled, missing, unknown, expired.

The gate must see both workflows. The simplest way is for `android.yml` to call `multiplatform.yml` on pull requests, as it already does on `main`.

## Before `main` can be protected

- **Our picture commit breaks required checks.** The robot's commit becomes the newest commit of the pull request, and it has no checks. The pull request could then never merge.
  Pictures must be offered as a file and committed before the last run, or the gate must report on that commit after proving that only pictures changed.
- **Evidence pull requests use `[skip ci]`.** With a required check they could not merge. They would need the short run (about 2 minutes) instead.
- As the only person on the project, do not require a second reviewer: you could not merge your own work.

Protection should therefore be the last step.

## What I could not check

This session is refused these pages. Please look at:

| Where | What to look for |
| --- | --- |
| Settings → Actions → General | Which actions may run; **approval for workflows from outside contributors**; the default workflow permission (read-only is best); how long files are kept |
| Settings → Secrets and variables → Actions | The four `RDD_ANDROID_…` secrets and nothing unexpected |
| Settings → Environments | Whether any exist. A `release` environment could limit the signing key to `main` |
| Settings → Billing → Usage | That Actions shows no charge |
| Settings → Rules, and Branches | That they are empty, as seen here |

## Security notes

- The signing key is used only by the publishing job and by `signing-identity.yml`, which runs on `main`. No workflow uses `pull_request_target`. Good.
- Actions are named by a version tag such as `@v4`. The owner of an action can move a tag. Naming them by commit is safer, above all `android-emulator-runner`, which is not
  GitHub's own, and every action in the publishing job.
