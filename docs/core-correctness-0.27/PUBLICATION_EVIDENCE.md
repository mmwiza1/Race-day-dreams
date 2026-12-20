# 0.27.0-test1 / 42 — publication evidence

Published 2026-12-20 as the Latest Development Build (`development` pre-release).

## Source and pipeline

- PR #79 squash-merged to `main` as `6aea576d`. Its squash message inherited `[skip ci]` from the
  checkpoint commits, so the push pipeline was skipped. Docs checkpoint #80 (`32ddb0fc1`) was merged
  with an explicit message and ran the full `main` pipeline.
- Publishing run: https://github.com/mmwiza1/Race-day-dreams/actions/runs/50681465771 — formatting,
  guidance-completeness, build API 28/35/36, apple-device, apple-shared (first attempt) and
  publish-test-release all passed.
- Ready-PR matrix on `ccbd7f868` passed in full. `apple-shared` needed three attempts there; the first
  two each failed a different single iOS UI test (`testInteractionTourLight`,
  `testFavouriteSurvivesRelaunchWithoutLocationPermission`) outside the 0.27 changes. The third
  attempt and the `main` run both passed cleanly.

## Published artifacts (downloaded and checked independently)

| Item | Value |
| --- | --- |
| APK | `Race-Day-Dreams-0.27.0-test1.apk`, 29,712,503 bytes (0.26.2: 29,679,735; +32,768) |
| APK SHA-256 | `6580022f06e028da454070e0733105d39fa411beb74d96e88d703582da373ba0` (matches `.sha256`, manifest and build info) |
| Package / version | `org.racedaydreams`, versionCode 42, versionName 0.27.0-test1, minSdk 28 |
| Signing certificate SHA-256 | `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d` (apksigner; same as 0.26.2 / 41 and the pinned value) |
| Debuggable | no (`aapt2` manifest has no `debuggable`; CI `DEBUGGABLE_CHECK debuggable=false`) |
| Latest aliases | `latest-test.apk`, `latest-unsigned.ipa`, `latest-iphoneos-unsigned.zip`, `latest-ios-simulator.zip`, `latest-build-info.txt` byte-identical to the versioned files |
| iOS | unsigned `.ipa` `4b19e2cc…e84e74e`, iphoneos zip `10bfecaa…addcc2`, simulator zip `36c0c09b…c54cb8` (iOS 0.27.0 / build 42) |
| Update manifest | `Race-Day-Dreams-latest-update.json`: versionCode 42, apkSha256, apkBytes, certificate and commit `32ddb0fc1` all consistent |

## Signed upgrade 41 → 42 (CI, publish-test-release)

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a…929d; versionCode 41 -> 42
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-20 22:38:57 kept
UPGRADE_COMPARE preserved: all 45 existing rows and every preference kept
SIGNED_UPGRADE PASSED 41 -> 42
```

## Still open (owner)

- Physical-device checklist in `ACCEPTANCE_CHECKLISTS.md`.
- USER-BUG-001, Android 17, widget device acceptance, iOS widget distribution.
- Apple CI UI-test reliability (technical debt, recorded at 0.23).
