# 0.31 Android and iPhone parity

Read from the Android routes, `IosRoute.kt` and the shared screens. Everything not listed is the same shared
code or behaves the same. The full feature list is in [docs/PLATFORM_PARITY.md](../PLATFORM_PARITY.md).
iPhone behaviour has been run only in the simulator.

| Difference | Kind | Plan |
| --- | --- | --- |
| Past-workout log: drop sets, copying earlier sets, last weights, changing an exercise, session details | Unintentional gap | 14B |
| Programme adjustment proposals after a run | Unintentional gap | 14B |
| Long-run durability card on a run | Unintentional gap; the shared card exists | 14B |
| Planned-step review on a finished structured run | Unintentional gap | 14B |
| Diagnostic events | Unintentional gap; all are dropped | 14B |
| Health trends: heart-rate variability, resting heart rate, sleep, steps | Unintentional gap; needs new HealthKit reading | 14B, after the five above |
| Saving recorded runs to Apple Health | Unintentional gap; needs HealthKit write permission | 14B, optional and off until chosen |
| Widget | Signing restriction | 14C |
| App updates inside the app | Platform restriction: iPhone apps cannot install themselves | None |
| Widget configuration, larger widgets | Neither platform has them | 14C |
| Onboarding screens differ | Deliberate; same choices | None |
| Run now is part of the Record page | Deliberate | None |
| Background GPS, locked screen, recovery after iOS ends the app | Requires physical-device verification | Owner |
| Apple Health import, heart-rate straps, locked reminders, VoiceOver | Requires physical-device verification | Owner |
| Health Connect on the Galaxy S24 (USER-BUG-001), phone GPS permission, widgets, TalkBack, Android 17 | Requires physical-device verification | Owner |

## Proposed 14B scope, in order

1. **iPhone diagnostics receiver.** Same journal, limits and allow-list as Android; events added to the
   exported report. First, because it makes every later iPhone problem explainable.
2. **One past-workout form** on both platforms. Move Android's behaviour into shared code, switch Android with
   its own tests unchanged, then iPhone. Closes PA26-018 and PA26-019.
3. **iPhone run detail:** durability card, planned-step review, adjustment proposals.
4. **Strength programme storage** (TD-01), done the way 14A did live workouts.
5. **Health trends on iPhone**, then **saving runs to Apple Health**. If time is short, these move out first:
   both need a real iPhone before they can be accepted.
6. Android reliability: whatever the owner's device reports show.

None needs a paid Apple membership to build. Whether each works after re-signing with a free Apple ID
needs a real iPhone.
