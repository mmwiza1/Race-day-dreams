# Outstanding owner acceptance

These checks could not be executed in this audit environment (no emulator, simulator or physical device). None is marked passed. The full device checklists remain in [RELEASE_ACCEPTANCE_0.26.md](../workout-preparation-0.26/RELEASE_ACCEPTANCE_0.26.md#owner-physical-acceptance-checklists-0260-test1--39); this list adds what the audit found should be looked at on a device.

## Carried forward (0.25 and 0.26)

| Item | Source | Status |
|---|---|---|
| Physical TalkBack (Galaxy S24) and VoiceOver (iPhone), 200 % text / Dynamic Type | F26-17, 0.25 acceptance | Not executed |
| Galaxy S24 and iPhone responsiveness with a large history | F26-20 | Desktop only (no regression); device not executed |
| Owner visual approval of the seven 0.26 illustrations and the preparation screens | 0.26 acceptance | Outstanding |
| Owner visual approval of the 0.25 new illustrations and analytics screens | 0.25 acceptance | Outstanding unless the owner has since approved |
| Owner backup restore on the real device data | 0.26 acceptance | Outstanding |

## Added by this audit

| Check | Why | Related |
|---|---|---|
| A real outdoor GPS run with the screen locked for 30+ minutes, then compare distance with a known route | Physical GPS reliability cannot be established from synthetic locations | F-021, F-022 |
| Kill the app during a recorded run (Android and iPhone) and recover | iOS recovery precondition differs | PA26-005 |
| Health Connect: deny, then grant, then revoke permissions; re-import | Provider behaviour only verifiable on device | F-103 |
| Reminders after a reboot | Boot receiver inspected only | F-108, F-112 |
| In-app update from 0.26 to the next build | Inspected only | F-109 |
| BLE heart-rate sensor | Needs hardware | F-041 |
| iOS lock-screen recording accessory | Needs device | F-113 |
| Find bouldering as a first-time user without help | Discoverability judgement | PA26-009 |
| Weekly review screen wording in a real week | Judgement of PA26-029 severity | PA26-029 |
