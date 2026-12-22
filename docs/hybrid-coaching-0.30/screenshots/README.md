# 0.30 screenshot index

**Provenance:** real rendering of the debug build on the Android API 28 emulator (`rdd28`, x86_64,
software CPU emulation, no dynamic colour), captured on 22 December 2026 by the instrumented tests and
pulled with adb. Data is synthetic. These are not physical-device or iOS renders.

- **Screen:** the whole device screen, from `HybridCoaching030Test` running the real app and database.
- **Component:** the shared composable at 411 dp, from `HybridCoaching030LayoutTest`, with a season
  planned by the real planner. The frame does not include the tab bar.

| File | Kind | Finding | Shows |
| --- | --- | --- | --- |
| `02-home-intended-strength-day` | Screen | UX26-004 | Home with a run and a chosen strength day, and a way to create a programme |
| `03-check-in` | Screen | UX26-031 | How do you feel? |
| `04-check-in-suggestions` | Screen | UX26-031 | Choices offered; nothing has changed yet |
| `05-check-in-accepted` | Screen | UX26-031 | The accepted change, with Undo |
| `06-home-after-change` | Screen | UX26-031 | Home after a restart, naming the change |
| `07-races` | Screen | PA26-007 | Your races, scrolled to the main race and a later one |
| `08-race-conflict` | Screen | PA26-007 | A race inside another's recovery, explained |
| `09-edit-race-priority` | Screen | PA26-007 | Editing a race and its priority |
| `10-new-project` | Screen | PA26-010 | Creating a climbing project |
| `11-home-climbing-day` | Screen | PA26-008 | A planned climb on Home |
| `12-flash-by-default` | Screen | UX26-025 | One successful try starts as a flash |
| `13-send-of-a-known-project` | Screen | UX26-025 | A project tried before cannot be a flash |
| `14-project-history` | Screen | PA26-010 | Attempts and sessions of a sent project |
| `15-calendar-three-sports` | Screen | PA26-008 | Calendar week with running, strength and climbing |
| `16-plan-race-week` | Component | PA26-007 | Plan with three races, the week of the first |
| `17-plan-recovery-between-races` | Component | PA26-007 | The easy week after that race |
| `18-races-dark-130-text` | Component | PA26-007 | Your races in dark at ×1.3 text |
| `20-change-kept-after-a-new-programme` | Screen | Final review | An accepted change kept after a rebuild, explained |
| `21-change-undone` | Screen | Final review | The same page after Undo |
| `19-strength-day-without-programme` | Component | UX26-004 | The Strength page on a chosen strength day |
