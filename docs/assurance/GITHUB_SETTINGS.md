# Protecting `main`: instructions for the owner

**Approved on 29 December 2026, not applied yet.** An agent tried the same day and GitHub access for agents refused it (HTTP 403), so only the owner can do it. It takes about two minutes.

## Quick way

1. Download [protect-main.json](protect-main.json) (open it, then the download button).
2. On GitHub: **Settings → Rules → Rulesets → New ruleset → Import a ruleset**, and choose the file.
3. Check that it says **Active**, that the bypass list is empty, and that the check is **Release gate** from **GitHub Actions**. **Create**.
4. To try it: open any pull request without a finished gate. Its merge button must be blocked.

## Checked against how we work

| Question | Answer |
| --- | --- |
| Is a second person needed? | No. Required approvals are 0 |
| Can documents still be merged quickly? | Yes. #124 changed documents and a few unit tests: 10 minutes, no emulator, no Mac |
| Can it lock us out for good? | No. The gate always runs in a ready pull request, also when everything else is skipped. If the gate itself breaks, see Emergency below |
| Can it be passed by accident? | No. Nobody is on the bypass list, a draft's check has another name, and the gate must come from GitHub Actions |
| Does publication still work? | Yes. It reads `main` and makes a release and a tag; it never pushes to `main` |
| Older open pull requests | Each has to be brought up to date with `main` and run the gate before it can be merged |

## The same by hand

1. Open the repository on GitHub: **Settings → Rules → Rulesets → New ruleset → New branch ruleset**.
2. **Ruleset name:** `Protect main`. **Enforcement status:** Active.
3. **Bypass list:** leave empty. (For an emergency, see below.)
4. **Target branches → Add target → Include default branch.**
5. Tick **Restrict deletions**.
6. Tick **Block force pushes**.
7. Tick **Require a pull request before merging**. Set **Required approvals** to **0**. You work alone: GitHub does not let you approve your own pull request.
8. Tick **Require status checks to pass**, then **Add checks**, type `Release gate`, and choose the one from **GitHub Actions**.
   - Also tick **Require branches to be up to date before merging**. The evidence then describes what `main` will contain.
   - Add **no other check**. The gate already judges them, and GitHub counts a skipped job as passed.
9. Leave the rest off. **Create**.

Then look once at **Settings → Actions → General**:

- **Workflow permissions:** "Read repository contents and packages permissions". Our workflows ask for more where they need it.
- **Approval for running fork pull request workflows:** "Require approval for all external contributors".

## What it changes

| Situation | Effect |
| --- | --- |
| Documents only | The pull request needs one run of a few minutes. **Its last commit must not contain `[skip ci]`**, or the check never arrives and the merge stays blocked |
| Draft checkpoints | No change. `[skip ci]` is fine. A draft's check has another name and can never satisfy the rule |
| Automatic picture commit | The robot's commit has no check of its own. Pull it, then push the next ordinary commit: finished jobs are reused, so it takes minutes |
| Publication | No change. It runs on `main` after the merge. Tags are not covered by this rule |
| Promotion of files | Better: "up to date" means the files were built from what is merged |
| Workflow changes | A changed job runs again. A workflow error blocks the merge, which is right |
| Agents | They can no longer merge with a red or missing gate, or push to `main` directly |
| `[skip ci]` in a merge title | Still works. It only stops the publishing run |

## Emergency

If the gate itself is broken and `main` must be corrected: **Rulesets → Protect main → Enforcement status → Disabled**, merge the correction, then set it to **Active** again. Write down why in
the pull request. Prefer this to a permanent bypass. An agent must never ask for a bypass to avoid a failing test.

## Later, if you like

- An environment called `release`, limited to `main`, that holds the four signing secrets. `publish-test-release` and `signing-identity.yml` would then have to name it: ask for that change first.
- A tag rule for `v*`.
