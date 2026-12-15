# Outstanding owner acceptance

This interactive review ran on an Android API 28 **emulator** with software rendering. The checks below need a physical device, real-world conditions or the owner's judgement. **None is marked passed.** The full device checklists remain in [RELEASE_ACCEPTANCE_0.26.md](../workout-preparation-0.26/RELEASE_ACCEPTANCE_0.26.md) and the previous audit's [OUTSTANDING_OWNER_ACCEPTANCE.md](../post-0.26-product-assurance/OUTSTANDING_OWNER_ACCEPTANCE.md); everything there still stands.

## Carried forward (unchanged)

| Item | Source | Status after this review |
|---|---|---|
| Physical TalkBack (Galaxy S24) and VoiceOver (iPhone) | F26-17 | Not executed. TalkBack is absent from the emulator image; only the accessibility tree was reviewed |
| 200% text / Dynamic Type on device | F26-17 | Font scale 2.0 checked on the emulator (E3); device not executed |
| Galaxy S24 and iPhone responsiveness with a large history | F26-20 | Not executed. Emulator timing is not evidence |
| Owner visual approval of 0.25/0.26 illustrations and screens | 0.25/0.26 acceptance | Outstanding. 52 guides were inspected on screen here (see guide review) |
| Owner backup restore on real device data | 0.26 acceptance | Outstanding. A same-device restore of synthetic data passed on the emulator |
| Real outdoor GPS run with the screen locked for 30+ minutes | PA26 audit | Outstanding. Synthetic injection passed for clean fixes only |
| Kill during recording on iPhone | PA26-005 | Outstanding. Android kill/recover passed on the emulator |
| Health Connect permission grant/deny/revoke and import | F-103 | Outstanding. No provider on the emulator image |
| Reminders after reboot; in-app update; BLE HR; iOS lock-screen accessory | F-108/109/041/113 | Outstanding |

## Added by this review

| Check | Why | Related |
|---|---|---|
| **Start a planned and a generated strength workout with Preparation = Standard on the Galaxy S24 and the iPhone. Is the Preparation section shown, with suggested warm-up sets for Back Squat?** | Strength preparation never rendered on the emulator (3/3). It must be confirmed on a real device before deciding severity and urgency | UX26-001 |
| Record a short test run and try to remove it | Confirm there is no delete path on device, and how much it matters to the owner | UX26-002 |
| Onboard a new hybrid profile with gym days and open the Plan's "Strength routine" | Judge the placeholder behaviour | UX26-004 |
| Power off the phone mid-workout and mid-run; check whether Home shows anything | Resurfacing judgement | UX26-005 |
| Read a run detail for an ordinary 5 km run | Judge length and density | UX26-006 |
| Android 13+ notification-permission prompt and predictive back | Only API 28 was available | EMULATOR_ENVIRONMENT |
| Compact device (≈ 360 dp wide) at the largest font | Emulator width/density simulation only | E3 |
| Poor GPS accuracy, tunnel/underpass gaps, stationary drift at a crossing | Cannot be injected on the emulator | GPS |
| Competitor hands-on comparison (optional) | No competitor was used hands-on; standings are desk research | COMPETITIVE_MARKET_REVIEW |
