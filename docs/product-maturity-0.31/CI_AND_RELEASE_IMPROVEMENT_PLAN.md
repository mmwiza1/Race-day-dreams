# 0.31 CI and release plan (14E)

Proposals only. In 14A the sole workflow change adds `TestDatabaseTest` to the focused list.

## Release page (required by the owner)

Every release must show, near the top:

| | Android | iPhone |
| --- | --- | --- |
| Download | Direct APK link | Direct IPA link |
| Size | For example 28.6 MB (29,974,647 bytes) | For example 50.9 MB (53,380,371 bytes) |
| Change from the previous release | For example +0.2 MB | Same |
| Version and code | 0.31.0-test1 / 46 | Same |
| Signing | Signed with the release key | Unsigned; must be re-signed |

How: today `release-notes.py` runs before the files are ready. Move it after `development-assets.py`, and pass
it that folder. It reads real sizes from the files, and previous sizes from the live release before it is
replaced. After upload, compare the page with the sizes GitHub reports, and fail if they differ. If the
previous size is not available, leave the change out rather than guess. Tests go in
`test-release-notes.py`.

## Other changes

| Change | Why | Ref |
| --- | --- | --- |
| Read the version from `app/build.gradle` once; use it in artifact names | Eight edits per release today | PA26-021 |
| Retry downloads (Gradle, artifacts) with a short wait; keep one Gradle setup in the publish job | Outside failures stopped two releases | PA26-022 |
| Report "no Mac available" separately from a failed test | Saves reading logs | PA26-022 |
| Skip the workflows for bot runs that have no jobs | Noise | PA26-022 |
| Capture evidence when an Apple UI test stalls | The dark recording stall is unexplained | – |
| Render the release notes in the pull request | A missing heading stopped the 0.30 publication; a test exists since then | – |

## Validation in 14E

1. Version 46, release notes, screenshots.
2. One full CI run on the final commit: Android 28, 35 and 36, optimised build, Apple build and UI tests.
3. Signed upgrade 45 → 46 with the wider data.
4. After the owner's approval: merge with a clean title, publish, download and check every file and the page.
