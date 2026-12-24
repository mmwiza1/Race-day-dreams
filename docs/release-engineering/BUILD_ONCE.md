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

## Measured saving

| | 0.32, built again | 0.33, reused |
| --- | ---: | ---: |
| Linux minutes building again on `main` | 16.5 | 0 |
| Mac minutes building again on `main` | 42.5 | 0 |
| All runner minutes on `main` | 66 | 8 |
| Merge to published | about 46 minutes | 7 minutes |

Both releases also reused their tests. If only one platform changed, only that one is built.

## First real release

0.33.0-test1 / 49 was published from reused files on 24 December 2026 (run 51666056039). Checking and copying the files into the
`main` run was part of an 86-second job. Signing, the signed update, checksums and publication ran as before. Record:
`docs/strength-goals-0.33/PUBLICATION_EVIDENCE.md`.
