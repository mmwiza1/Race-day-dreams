# 0.25.0-test1 / 38 — Part 8H release acceptance

Prepared at the end of 8G (`4aec9ad9`, draft PR #67). Updated during 8H: the pre-merge CI evidence is in `PART_8H_VALIDATION.md`, validated application source `ac491c48`. Merge and publication evidence is appended there. **Final status: published and verified, with physical-device and owner acceptance outstanding** (main `76c8db99`, run 49199505938).

## 1. Findings disposition

"Blocker" means it must pass or be explicitly accepted by the owner before merge.

| ID | Original problem | Status | Regression evidence | Remaining validation | Blocker? | Proposed disposition |
|---|---|---|---|---|---|---|
| F25-01 | Gym Now rope option rejected | Resolved 8B | contract test | CI | No | Close at 8H CI |
| F25-02–06 | PB keys, setting-only records, two PB engines, volume basis, drop sets | Resolved 8C | 8C engine tests | CI | No | Close at 8H CI |
| F25-07, 08, 17, 18 | Recovery signal, rule drift, classification triage, adductor exposure | Resolved 8B | 8B tests, `classification-changes.csv` | CI | No | Close |
| F25-09–12, 14–16 | Generator coverage, suitability, duration, 20 min, hybrid, race week, Gym Now ordering | Resolved 8D | simulation baseline | CI | No | Close |
| F25-13 | Missed sessions not handled | Resolved 8G (advice, never moves sessions) | `Missed8GTest` | S24 check (below) | No | Close after owner check |
| F25-19 | Intermittent Gym Now visibility assertion | Implemented, validation outstanding | 11/11 passes: API 28/35/36 on `52f10090`; API 28/35/35-optimised/36 on `ac491c48` and on main `76c8db99` | Reach 20 consecutive passes (each full cycle adds 4) | No (test-only defect, no user impact) | Keep open until 20 passes |
| F25-20 | No iOS historical PB entry | Implemented; Apple CI passed | Apple shared attempt 2 (job 151324523300): Kotlin/Native tests, framework link, 25 XCTests | iPhone check | No | Physical iPhone check outstanding |
| F25-21 | iOS past-workout draft in memory only | Implemented; Apple CI passed | `HistoricalLogDraftTest`, Apple shared tests | iPhone: force-quit and restore | No | Physical iPhone check outstanding |
| F25-22 | No physical accessibility validation | Checklist ready | — | S24 TalkBack/large text; iPhone VoiceOver/Dynamic Type | **Yes** (owner) | Owner signs the checklist |
| F25-23 | Two progression advisors; effort required | Resolved 8G | `Progression8GTest` | CI | No | Close |
| F25-24 | No exercise/coverage analytics | Resolved in draft 8F | 8F tests, 37 screenshots | Owner visual review | **Yes** (owner) | Owner accepts the analytics screens |
| F25-25 | Implement count unknown | Resolved 8C | tests | CI | No | Close |
| F25-26 | Repeated six-week week | Decided; adaptive lighter week 8G | `Generation025Test` | — | No | Accepted design |
| F25-27 | Bodyweight programmes lack pulls | Mitigated 8G; limitation accepted | baseline P6b | — | No | Accepted limitation |
| F25-28 | Home dumbbell press never offered | Resolved 8G | `Generation8GTest` | CI | No | Close |
| F25-29, 30 | Configuration picker, Q-Rope | Implemented 8E.3 | catalogue tests | S24: five Overhead March configurations; Q-Rope logging | **Yes** | Close on owner check |
| F25-31 | History PB badge used old rule | Resolved 8G | `Hardening8GTest` | CI | No | Close |
| F25-32 | 8F/8G iOS code not compiled | Resolved and verified | Apple shared and apple-device green on `ac491c48` (run 49179203742) | — | No | Closed |
| F25-33 | Snapshot on UI thread | Resolved 8G (background build above 600 sets) | `SnapshotCacheTest`, benchmarks | S24 responsiveness with large history | No (owner judgement) | Close on S24 check |
| F25-35 | iOS common-code compile defect (`@JvmOverloads` without import) | Resolved and verified | `d87e40bf`; metadata compile; full Apple build green on `ac491c48` | — | No | Closed |
| F25-34 | Tab row scroll offset | Accepted | — | — | No | Accepted cosmetic |
| Artwork | 68 new 8E illustrations | Awaiting owner | review package `8e-artwork-review/` | Owner visual approval | **Yes** | Owner approves or lists rejections |

| Signed upgrade 0.24 → 0.25 | In-place upgrade with data preserved | Resolved and verified | `SIGNED_UPGRADE PASSED 37 -> 38`, uid and first install kept, 45 rows, integrity ok, 0 FK violations | On-device S24 upgrade (owner) | No | Closed for CI; owner check below |
| Published artifact | Identity and equivalence | Resolved and verified | Independent download: SHA-256 `024575d2…`, v3 signer equals the pin, versioned = latest | — | No | Closed |

## 2. Automated acceptance (8H, CI or Mac)

1. Version 0.25.0-test1 / 38 in a single commit; release notes updated.
2. One full CI run on the final source head:
   - Android API 28/35/36;
   - optimised Android;
   - Apple shared;
   - iOS UI;
   - device build;
   - canonical screenshots.

   It must be green, with no 0.23-style exception unless the owner grants one explicitly.
3. `GymNowScreenTest` passes on all three APIs (F25-19), with three repeated passes on API 35.
4. iOS: `IosNavigationCoordinatorTest` passes with 38 routes. The framework links with the 8F/8G routes.
5. Catalogue and artwork integrity:
   - catalogue count and guide completeness tests;
   - artwork association checks;
   - production bird dog byte-identical to main;
   - no development assets in the APK.
6. APK size measured and compared with 0.24.0-test1 (37).
7. Signed upgrade from the published 0.24 APK on a real device or emulator before publication:
   - workouts, PBs, historical PBs, programmes, equipment preferences, favourites and drafts preserved;
   - backup created on 0.24 restores on 0.25.
8. Release identity: signing certificate pin matches, package name and version code are correct, and the published artifact checksum matches CI.

## 3. Owner checklist — Samsung Galaxy S24 (Android)

Install the 8H release-candidate APK over the published 0.24 build. Do not uninstall first.

**Upgrade and data**

- [ ] Existing workouts, PBs, historical PBs, saved programmes and equipment choices are all present after upgrade.
- [ ] Settings → backup, then restore: the counts are the same.

**Analytics**

- [ ] With your real history, the Strength tab, Progress → Strength and an exercise's Progress tab open without a visible stall (spinner acceptable, under about 1 s).
- [ ] Switching Progress periods (This week … All) is smooth.
- [ ] The PB count on Today equals Strength and Progress. A workout-history "New personal best" badge appears only on workouts that were PBs at the time.
- [ ] Edit a recent workout's load down, then delete a workout. The PB counts and badges update and the deleted workout does not reappear.

**Coaching**

- [ ] Skip a planned strength session, then open Today next day. You see one "Missed session" card with a suggested day or "skip it" advice, and the plan itself is unchanged.
- [ ] Gym Now → Arms, full gym: the first exercises are curls and triceps extensions.
- [ ] Generate a 20-minute and a 30-minute programme. The sessions look realistic and include a pull.

**Equipment**

- [ ] Overhead March: log one set with each of the five configurations (single DB, double DB, single KB, double KB, plate). Each shows its own artwork, and the histories are separate.
- [ ] Q-Rope: select Q-Rope equipment, log a Q-Rope exercise with a resistance setting. The setting is shown as a label, not kilograms.

**Accessibility (F25-22)**

- [ ] TalkBack: Today, Strength dashboard, Gym Now (log a set), exercise detail (muscle map is read as text), Progress chart summary. Every control is announced with a meaningful label, and the order is logical.
- [ ] System font size at maximum plus display size large: no clipped buttons or overlapped text on those screens.
- [ ] Dark mode: Strength dashboard and Progress are readable.

**Visual approval**

- [ ] 68 new illustrations (review package).
- [ ] 37 analytics screenshots (`8f-screenshots/`).

## 4. Checks requiring an iPhone or Apple development environment

- [x] Xcode build and Apple CI jobs pass (F25-32): verified in CI run 49179203742, attempt 2.
- [ ] PBs & progression → full PB history opens **Historical PBs**. Add, edit and delete an entry (with confirmation). A future date is refused.
- [ ] Log a past workout, add an exercise with sets, then force-quit the app. Reopen Log workout: entries are restored, and "Discard unsaved entries" works. After Finish workout, the draft is gone.
- [ ] Overhead March configuration picker in Gym Now and Log workout.
- [ ] VoiceOver on the same screens as the TalkBack list. Dynamic Type at the largest accessibility size.
- [ ] Exercise Progress deep link from the Strength dashboard opens the Progress tab.
