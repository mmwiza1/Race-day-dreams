# 0.31 Product Maturity: final report

1. **Checkpoints.** 14A `8b76a4f07`, 14B `6cb1233de`, 14C.1 `cb00e9c92`, 14C.2 and 14D `2ce8c036d`, 14E candidate
   `c2dc39ead`. All complete.
2. **Merge.** PR #90 as `4e55bf27d`. PR #93 (test evidence rule, no app code) as `1608f3f6b`, the published commit.
3. **Version and links.** 0.31.0-test1 / 46, [Latest Development Build](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development).
4. **Widgets.** Training (dynamic), Today, Race countdown, This week, Week plan and Bouldering, in Stride (default), Clear
   and Agenda. Pages, order, timing and named setups are in Settings, with live previews. WIDGET_IMPLEMENTATION.md.
5. **Pictures.** `widget-previews/` holds off-device drawings, not phone screenshots. Real screens from the Android 15
   emulator are in `docs/screenshots`. No picture shows a widget on a physical phone.
6. **Parity.** iPhone gained the full past-workout form, planned-step review, durability, programme proposals, kept
   diagnostics, and safer Apple Health and recording recovery. Health trends and saving runs to Apple Health are not in
   0.31. PLATFORM_PARITY_MATRIX.md.
7. **iPhone files.** Standard (no widgets) and experimental (with widgets). Both unsigned; installing either needs your own
   signing. APPLE_BUILD_VARIANTS.md.
8. **Quality of life.** Plate calculator, training words, your gym's own climbing grades.
9. **Technical debt.** One live-workout store, one past-workout form, one diagnostic store and one place for the version.
   Remaining items: TECHNICAL_DEBT_REGISTER.md.
10. **CI and release.** Cheap checks first, retried downloads, file sizes on the page, and passed iPhone tests reused after a
    merge. RELEASE_ENGINEERING.md.
11. **Findings.** All seven audit findings assigned to 0.31 are closed in software or mitigated: PA26-022 and PA26-023 are
    mitigated. Four more were fixed in 14E, one a widget fault on Android 9 to 11. FINDINGS_REGISTER.md.
12. **Tests.** 1,039 Android tests on each of Android 9, 15 and 16, 1 skipped by design; 969 on the optimised build. No failures.
13. **iPhone.** Both files compiled, linked and packaged on the published commit. The simulator suite passed on `c2dc39ead`
    and was reused. IOS_TEST_EVIDENCE.md.
14. **Signed update.** 45 → 46 kept all 156 rows and every preference. 21 tables had no test data (TD-11).
15. **Backup.** Format 15, unchanged. Older backups restore. A backup with your gym's own grades needs 0.31.
16. **Performance.** Calendar 61.5 → 14.3 ms. Widget data 0.6 → 23.2 ms, off the screen's thread. Measured on a
    development machine, not a phone. PERFORMANCE_BASELINE.md.
17. **Sizes.** APK 30,455,111 bytes (+1.60%). Standard IPA 54,755,871 (+2.58%). Widget IPA 55,431,799 (new).
18. **Security and libraries.** None added or changed. One low-severity JSON advisory (CVE-2026-135271) is mitigated by a
    depth limit; the full fix needs a Kotlin upgrade.
19. **Published files.** Hashes, versions, certificate, contents and `latest` copies checked after download. PUBLICATION_EVIDENCE.md.
20. **Real devices.** Nothing has been checked on a physical phone. PHYSICAL_DEVICE_ACCEPTANCE.md.
21. **Handover.** `CONTINUE_CODEX.md` is current. Nothing further is authorised.
22. **Differences from the plan.**
    - The iPhone simulator suite was not repeated on `main`, by owner decision.
    - A second merge was needed for that, so the published commit is `1608f3f6b`.
    - Most upgrade test data planned for 14E was not added.
    - Text in widgets grows by less than the phone's setting, so it is not full 200% scaling.
    - One sentence on the release page about the iPhone tests is wrong and needs the owner to edit it: PUBLICATION_EVIDENCE.md.
