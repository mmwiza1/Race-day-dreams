# Prioritised remediation plan (proposal only)

Nothing here has been implemented. No version number is assigned. The owner will combine this with real-world feedback before any work is authorised. Finding details: [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md).

Complexity: S (≤ 1 day incl. tests), M (2–4 days), L (≥ 1 week). "Device" means physical-device validation is needed before the item can be accepted.

## Group 1 — Essential fixes

| # | Remediation | Findings | User benefit | Cx | Dependencies | Regression risk | Validation | Device |
|---|---|---|---|---|---|---|---|---|
| 1.1 | Respect a recently completed race when a plan is regenerated: recovery days first, no quality and a capped long run inside the window | PA26-025 | Removes the one High-severity coaching defect; safe race series | M | none (PA26-007 later) | Medium: plan generator is central | New post-race regeneration tests for each distance; R2 journey; full Coaching suite (29,763 checks) | No |
| 1.2 | Allocate phases backwards from the race when regenerating mid-block | PA26-026 | Marathoners keep race-pace work after changing days or target | M | 1.1 (same generator) | Medium | Regenerate at weeks 4/8/12 matrix; R3 journey vs control | No |
| 1.3 | Equipment-aware progression increments, with rep progression where no load step exists, and an accurate reason | PA26-027 | Light-load and home lifters see progress | S–M | `LoadIncrements` setting | Low–Medium: advisor feeds Today and programmes | Advisor table at 2–20 kg; S1 journey shows increases | No |
| 1.4 | Show the estimated length in the Gym Now preview, and give the real reason when a session is shorter than requested (or raise the caps for longer requests) | PA26-001, PA26-002 | Users know how long the session will take | S (wording) / M (caps) | Owner decision on caps | Low (wording) / Medium (caps) | Duration matrices; S3 journey | No |

## Group 2 — Quality-of-life improvements

| # | Remediation | Findings | Benefit | Cx | Deps | Risk | Validation | Device |
|---|---|---|---|---|---|---|---|---|
| 2.1 | Gym Now replacement: include measurement-changing alternatives with the existing label | PA26-028 | Home users can swap exercises | S | – | Low | S1 replacement diagnostics | No |
| 2.2 | Make Q-Rope and rower chips influence Gym Now or explain them | PA26-003 | Equipment choice matters | S | – | Low | Gym Now content sweep | No |
| 2.3 | Mention bouldering in the starting path and Strength entry | PA26-009 | Climbers find the feature | S | – | Low | Shared UI test; screenshots | No |
| 2.4 | Complete backup in Android Settings | PA26-016 | Same place on both platforms | S | – | Low | Android instrumentation | Yes (quick) |
| 2.5 | Weekly review headline wording when no change is advised | PA26-029 | No contradictory message | S | – | Low | Presentation contract test | No |
| 2.6 | Merge or relabel the two prefill actions | PA26-020 | Clearer logging | S | 5.1 if done together | Low | UI test | No |

## Group 3 — Coaching and analytical improvements

| # | Remediation | Findings | Benefit | Cx | Deps | Risk | Validation | Device |
|---|---|---|---|---|---|---|---|---|
| 3.1 | Offer "repeat last week" after 7–13 day breaks | PA26-030 | Safer return after a short break | S | – | Low | Gap 7/10/14 scenarios | No |
| 3.2 | Cap long-run share at low frequency | PA26-011 | Better distributed weeks | S | – | Medium | Plan matrix | No |
| 3.3 | Review quality-session rules across frequencies | PA26-012 | Consistent progression | S–M | owner policy decision | Medium | Plan matrix | No |
| 3.4 | e1RM continuity across legacy twins | PA26-006 | One trend per movement | S | – | Low | Analytics fixture | No |
| 3.5 | Confirm, then apply, plausibility to imported weekly totals | PA26-017 | Correct weekly distance | S | evidence first | Low | Implausible import fixture | No |

## Group 4 — Optional feature gaps

| # | Feature | Findings | Benefit | Cx | Notes |
|---|---|---|---|---|---|
| 4.1 | Secondary races (tune-ups, series) | PA26-007 | Multi-race planning | L | Data model change; builds on 1.1 |
| 4.2 | Climbing in Calendar and Home; later in recovery | PA26-008 | Hybrid athletes see one week | M (display) / L (recovery) | Display first |
| 4.3 | Climbing projects across sessions | PA26-010 | Experienced climbers | M | Minimum: "previously tried" so sends are not flashes |
| 4.4 | iOS ports: adjustment proposals, Health Intelligence, writing runs to Health | PA26-023 | Parity | M–L | Device needed |
| 4.5 | More bodyweight/Q-Rope upper and arms exercises | PA26-004 | Fuller short sessions | M | Catalogue work, artwork pipeline |

## Group 5 — Technical debt and maintenance

| # | Item | Findings | Cx | Risk | Device |
|---|---|---|---|---|---|
| 5.1 | Move Android past-workout log and gym execution persistence onto the shared implementations; add the missing actions for iOS | PA26-018, PA26-019 | L | Medium–High (logging path) | Yes |
| 5.2 | iOS time-only recording recovery | PA26-005 | S | Low | Yes (iPhone) |
| 5.3 | Backup content checksum; warn on unknown keys | PA26-015 | S | Low | No |
| 5.4 | Inject a clock into the preparation panel test | PA26-024 | S | None | No |
| 5.5 | Single version source in `android.yml`; cache tool jars, retry with backoff, skip bot commits | PA26-021, PA26-022 | S | Low (CI only) | No |
| 5.6 | Replace `docs/PLATFORM_PARITY.md` with the audit matrix; renumber reused F26-17 | PA26-013, PA26-014 | S | None | No |

## Suggested consolidation into one maintenance release

A single maintenance release could contain **all of Group 1, Group 2, items 3.1 and 3.4, and items 5.2–5.6**. All are small or medium, sit in shared code with existing tests, and need no data-model change. One comprehensive CI cycle plus the usual signed upgrade would validate them. Physical checks would be limited to 2.4 and 5.2 plus the outstanding owner acceptance list.

Keep separate: 4.1 (data model), 5.1 (large logging migration), 3.3 (needs an owner policy decision) and the remaining Group 4 features.
