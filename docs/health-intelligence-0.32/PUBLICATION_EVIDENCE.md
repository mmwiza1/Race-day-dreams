# 0.32.0-test1 / 48: publication evidence

Published 24 December 2026, 11:59 UTC, as **Latest Development Build**. No stable tag was made.

- Merge: PR #98, `7be957244e71f7aa78d46713217e6531a3191df4`. Its files are identical to the PR's last commit `c0d2215b7`
- Publishing run: [51568509322](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51568509322), attempt 2

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16; shared code; simulations; backup; optimised release | **Reused:** [51545985637](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51545985637) on `0d34ed85a` | Passed. 1,027 tests on each version |
| iPhone Native tests and 36 on-screen tests | **Reused:** [51545985761](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51545985761) on `0d34ed85a` | Passed |
| Same source as merged | Publishing run, both evidence checks | Matched. After `0d34ed85a` only screenshots changed |
| Release build, lint, in-place upgrade with test keys | Publishing run | Passed |
| Exercise guides, formatting, release scripts | Publishing run | Passed |
| iPhone builds, standard and with widgets | Publishing run, attempt 2 | Passed |
| Signed update from the published 0.31.1, 47 to 48 | Publishing run | Passed. All 184 rows and every preference kept; database 21 to 22 adds three empty tables |

## Failures on the way

- **Older tests were out of date.** The new screen test was missing from the focused list, and three existing checks still
  expected a renamed Settings row, a renamed Progress heading and 45 iPhone pages (now 47). The tests were corrected. One label
  in the app changed: Settings now says "Health and recovery", as Progress does.
- **The iPhone simulator job was cancelled unstarted** in the PR run: GitHub had no Mac for 15 minutes. Run again once; passed.
- **Attempt 1 of the publishing run stopped answering** in the iPhone job's set-up, 21 minutes into a step limited to 10. It was
  cancelled and only the unfinished jobs were run again, once. Nothing had been published.

## Published files, downloaded and checked again

All ten published checksums match. The versioned and `latest` copies are identical. The APK is version 48, signed with the
release certificate `e7af758a…fd929d`. Both IPAs are intact and say 0.32.0 / 48; only the experimental one contains the
widget. The update manifest names this APK, size and checksum. The four pictures on the release page load.

| File | Bytes | 0.31.1 | Change | SHA-256 |
| --- | ---: | ---: | ---: | --- |
| APK | 37,075,417 | 36,944,345 | +131,072 (0.4%) | `493635afa81debc53c256ac0493728fc86a82d578199209ff68fef6c42515607` |
| Standard unsigned IPA | 61,918,556 | 61,401,533 | +517,023 (0.8%) | `e2e701553b762855975b4e563b89d77a466d319a9b86a92a963d6c2969fce18e` |
| Experimental widget IPA | 62,616,466 | 62,094,581 | +521,885 (0.8%) | `b34e283c3769cf11cf05c76a9151d6970215cac1405b8b00001ff8a2aa392ab6` |

The increase is code: 0.32 adds no dependency and no pictures to the app. On a development computer, 4,000 readings took 202 ms
to import and 57 ms to read, and added 1.5 MB to the database. A phone will be slower; that has not been measured.

## Not proved here

Nothing was tested on a physical phone: Health Connect with Samsung Health, Apple Health, battery use and Android 17 are open.
USER-BUG-001 stays open. iPhone builds are unsigned.
