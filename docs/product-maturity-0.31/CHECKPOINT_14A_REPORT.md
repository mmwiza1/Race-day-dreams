# 0.31 checkpoint 14A report

Draft PR [#90](https://github.com/mmwiza1/Race-day-dreams/pull/90), branch `feature/0.31-product-maturity`, from
`main` at `24f510c7d`. 23 December 2026. Version (0.30.0-test1 / 45), schema (21) and backup format (15)
unchanged. No release CI, merge or publication.

## Done

| Work | Result |
| --- | --- |
| Live workout storage and session matching | One shared implementation on both platforms; about 750 duplicate Java lines removed. Half of PA26-018 |
| Test isolation | 23 Android test files no longer delete the database under a late reader; the race has its own test |
| Upgrade data | 53 of 74 tables seeded, each other one has a reason, and an unlisted table fails the check |
| Calendar | A month's entries: 61.5 ms to 16.7 ms on the same machine |
| PA26-013, PA26-014 | Parity page rewritten; reused finding number separated |

## Found

- iPhone drops every shared diagnostic event (PM31-02). First item for 14B.
- No race-season defect, and no second source of truth other than the storage fixed here. Android's second
  backup reader remains (TD-02).
- No dependency needs an urgent change. The check was limited: see TECHNICAL_DEBT_REGISTER.md.

## Tests

| Check | Result |
| --- | --- |
| Shared JVM tests | 1,831 passed (domain 989, storage 736, UI 106) |
| Java suites, schema, CI gate, upgrade snapshot, release notes, artwork, formatting | Passed |
| Android emulator, API 28 | 278 tests in 39 classes passed: storage, backup, strength, calendar, plan, Home |
| iPhone main sources, all four modules, and domain tests | Type-checked on Linux; not run |
| Upgrade from the published 0.30 APK to this code numbered 46 | Passed: 156 rows, every preference and 4 diagnostic events kept, no foreign-key error. 0.30's own check had 68 rows |
| `verify-android-upgrade.sh` | Seed, coverage, update, read-back, and both refusals passed. Its last step failed: see below |

**Corrected during testing:** wrong column names in the new isolation test; the manifest first said best
efforts were not seeded, and the check itself caught that; a timing test reused a storage identity.

**Upgrade limits.** Both upgrade runs used throwaway keys. This emulator is slower than Android's 10-second
start limit, so the last step of `verify-android-upgrade.sh` stopped with "did not start", as it did in 0.30.
The upgrade from the published APK used a local copy of the script that accepts a slow start but still requires
the window, a live process and identical data. The release script is unchanged.

**Not run:** the full Android suite, API 35 and 36, Xcode, the iPhone simulator, storage and UI iPhone tests,
the production-signed upgrade, and any physical device.

## Remaining

Finding by finding: FINDINGS_REGISTER.md. Debt: TECHNICAL_DEBT_REGISTER.md. Proposed 14B to 14E:
IMPLEMENTATION_PLAN.md and the documents it links.
