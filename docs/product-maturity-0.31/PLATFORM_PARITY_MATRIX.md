# 0.31 Android and iPhone parity

Read from the Android routes, `IosRoute.kt` and the shared screens. Everything not listed is the same shared
code or behaves the same. The full feature list is in [docs/PLATFORM_PARITY.md](../PLATFORM_PARITY.md).
iPhone behaviour has been run only in the simulator.

| Difference | Kind | Plan |
| --- | --- | --- |
| Past-workout log: drop sets, copying earlier sets, last weights, changing an exercise, session details | Unintentional gap | Done in 14B |
| Programme adjustment proposals after a run | Unintentional gap | Done in 14B |
| Long-run durability card on a run | Unintentional gap; the shared card exists | Done in 14B |
| Planned-step review on a finished structured run | Unintentional gap | Done in 14B |
| Diagnostic events | Unintentional gap; all are dropped | Done in 14B |
| Health trends: heart-rate variability, resting heart rate, sleep, steps | New wearable metrics | 0.32 |
| Saving recorded runs to Apple Health | Documented exclusion | Not in 0.31: needs write permission, duplicate handling and a real iPhone |
| Widget | Same six widgets and three styles; on iPhone only in the experimental IPA | Signing needs a real iPhone |
| App updates inside the app | Platform restriction: iPhone apps cannot install themselves | None |
| Setting up widgets | Android: per placed widget. iPhone: named setups, iOS 17 | Platform restriction |
| Plate calculator, training words, gym grades | Same shared code on both | Shared tests pass on the simulator; the words also in an on-screen test |
| Onboarding screens differ | Deliberate; same choices | None |
| Run now is part of the Record page | Deliberate | None |
| Background GPS, locked screen, recovery after iOS ends the app | Requires physical-device verification | Owner |
| Apple Health import, heart-rate straps, locked reminders, VoiceOver | Requires physical-device verification | Owner |
| Health Connect on the Galaxy S24 (USER-BUG-001), phone GPS permission, widgets, TalkBack, Android 17 | Requires physical-device verification | Owner |

## 14B outcome

Done: diagnostics, one past-workout form, run detail, Apple Health and recording reliability.
Not done: moving strength programme storage (TD-01). No defect needed it, and it would have changed Android's
saving code for no user benefit in this checkpoint.

None of this needs a paid Apple membership to build. Whether each part works after re-signing with a free
Apple ID needs a real iPhone.
