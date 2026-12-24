# Build once, verify and promote

Since December 2026 a release on `main` reuses the files its pull request already built, when they are provably the same.
The rules are in [DEVELOPMENT_WORKFLOW.md](../DEVELOPMENT_WORKFLOW.md#reusing-release-files). This page records the measurements.

## Before: the 0.32 release (run 51568509322)

| Job on `main` | Minutes | Runner | After this change |
| --- | --- | --- | --- |
| Checks and evidence (`release-ready`) | 0.6 | Linux | Also finds, downloads and checks the files |
| Android build and upgrade test | 16.5 | Linux | Skipped when the APK is reused |
| iPhone and Simulator builds | 42.5 | Intel Mac | Skipped when the files are reused |
| Instructions, formatting, iPhone test evidence | 4.0 | Linux | Unchanged |
| Sign, signed upgrade, publish and check | 2.8 | Linux | Unchanged |

The first Mac attempt of that release hung and was repeated. The table counts only the attempt that passed.

## Rehearsal on pull request #100 (run 51595861794, 24 December 2026)

The real decision, download and checks ran on GitHub without publishing.

- Files built from `af7d0b9f3`, in runs 51583109903 (Android) and 51583109899 (iPhone). Both runs passed in full.
- Compared with `ea8f03de2`, which adds only new screenshots: 535 files differ, all in `docs/screenshots`.
- Both platforms were accepted. Finding, downloading and checking everything took 28 seconds.
- The same search refused the 0.32 files, because the build rules had changed since.

## Expected saving for each release

| | 0.32 | Expected |
| --- | --- | --- |
| Linux minutes building again on `main` | 16.5 | 0 |
| Mac minutes building again on `main` | 42.5 | 0 |
| Merge to published, when nothing fails | about 46 minutes | about 7 to 8 minutes |

"Expected" adds the measured job times and allows about a minute to copy the files into the `main` run, which has not been
measured yet. It applies when both platforms are reused; the tests must also be reused, as they were in 0.32. If only one
platform changed, only that one is built. Replace these numbers with real ones after the next release.

## Not proven yet

The copy into the `main` run and a publication from reused files first happen in the next release. If anything goes wrong
before publishing, the current downloads stay in place.
