# 0.24 Part 7F — release checklist

Parts 7C–7E accepted at fbc73644. Target 0.24.0-test1 / 37. See the [verification record](PART_7F_VERIFICATION.md) for actual results.

1. **Version** — bump to 0.24.0-test1 / 37 with release notes (catalogue 311, mobility, set
   details, iOS parity, accessibility; F24-33 row label effect).
2. **Full CI, once, on the final head** — Android API 28/35/36, optimised Android, Apple shared,
   iOS UI tests, device build, formatting and guidance checks, canonical screenshots. No
   carried-over Apple exception.
3. **iOS compile** — first compile of the 7D iOS changes (F24-36); `IosNavigationCoordinatorTest`
   expects 36 routes.
4. **Android instrumented tests** — including `GymSetDetailsJsonTest`, `StrengthRecordsScreenTest`
   and the label-matching suites (see ACCESSIBILITY_RESULTS.md).
5. **Cross-platform regression** — owner's 5 December session logged on both platforms; backups
   round-trip between versions; historical workouts, PBs and custom exercises unchanged.
6. **Screenshots** — real app captures: exercise detail (light, dark, 200%), muscle map with
   stretch stripes, Gym Now set options, iOS Log workout, Edit/Delete and PBs.
7. **Device accessibility** — TalkBack and VoiceOver passes (A24-R1, A24-R2), recorded as V or P.
8. **Size** — measure the APK against 0.23 (22,912,796 bytes). Estimates only: muscle map and
   guide data +40–60 KB; the 56 new illustrations about +2.4 MB (7B.2 estimate). All packaged
   guide artwork now totals 14,447,774 bytes (verified locally).
9. **Packaging** — development artwork, reference library and review files absent from APK and
   Apple archives; bird dog byte-identical to main.
10. **Signed upgrade** — authentic production-signed 0.23 → 0.24 upgrade with data preservation,
    before publication.
11. **Release identity and signing** — certificate pin, package name, version code, checksums.
12. **Merge readiness** — owner approval; squash-merge PR #66; post-merge main checks.
13. **Publish** the development build only after all of the above.
