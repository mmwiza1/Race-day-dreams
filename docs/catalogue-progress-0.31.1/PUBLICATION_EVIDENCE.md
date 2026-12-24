# 0.31.1-test1 / 47: publication evidence

Published 24 December 2026, 02:56 UTC, as **Latest Development Build**. No stable tag was made.

- Merge: PR #96, `91bb10a61d8eb20df1f8ba214557a305843553c1`
- Publishing run: [51480573256](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51480573256), attempt 2

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15, 16; shared code; simulations; backup; optimised release | **Reused:** 51467688216 on `3279ea289` | Passed. 1,021 tests each on 9 and 16, 1 skipped by design |
| iPhone Native tests and 36 on-screen tests | **Reused:** 51467688120 on `3279ea289` | Passed |
| Same source as merged | Publishing run, both evidence checks | Matched. Only documents, screenshots and release scripts differ |
| Release build, lint, in-place upgrade with test keys | Publishing run | Passed |
| Exercise guides, formatting, release scripts | Publishing run | Passed |
| iPhone builds, standard and with widgets | Publishing run, attempt 2 | Passed |
| Signed update from the published 0.31.0, 46 to 47 | Publishing run | Passed. All 183 rows and every preference kept; database version 21 unchanged |

**Attempt 1** built and checked both iPhone files, then GitHub timed out finishing the second upload
(`Failed to FinalizeArtifact: ETIMEDOUT`). Only that job was run again, once. Nothing had been published.

## Published files, downloaded and checked again

All ten published checksums match. The versioned and `latest` copies are identical. The APK is version 47, signed with the
release certificate `e7af758a…fd929d`. Both IPAs are intact and say 0.31.1 / 47; only the experimental one contains the
widget. The update manifest names this APK, size and checksum. The four pictures on the release page load.

| File | Bytes | 0.31.0 | Change | SHA-256 |
| --- | ---: | ---: | ---: | --- |
| APK | 36,944,345 | 30,455,111 | +6,489,234 (21.3%) | `9359bd2cbfc9949fb25d4462b11d5c4177fd4b9bd8274429535e2d11e1e6006d` |
| Standard unsigned IPA | 61,401,533 | 54,755,871 | +6,645,662 (12.1%) | `649f6c49ba1e339bd767347ca33b54af533359a01a0294f02ee935777977f557` |
| Experimental widget IPA | 62,094,581 | 55,431,799 | +6,662,782 (12.0%) | `4330b561cec1e432352191dad37be8e7f6e5040de38fa7e5bc2007c845bb34e0` |

The 164 new pictures are 6,228,906 bytes, 96% of the APK increase. Most of the rest is code and guide text.

## Release time

| | 0.31.0 | 0.31.1 |
| --- | ---: | ---: |
| Android job time on `main` | 162 min (3 jobs) | 16 min (1 job) |
| Whole run | 63 min | 102 min with the repeated upload; the first attempt was on course for about 57 |

Reuse saves machine time, but the release is still about an hour because iPhone packaging alone takes 42 to 53 minutes.

## Not proved here

Nothing was tested on a physical phone. USER-BUG-001 stays open. iPhone builds are unsigned.
