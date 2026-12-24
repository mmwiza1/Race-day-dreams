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
