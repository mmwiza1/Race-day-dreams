# Visual design and accessibility review (E3)

Build: published 0.26.0-test1 / 39 on emulator-5554 (API 28, 1080 × 2280, 440 dpi). Configurations are switched with system settings only; the app is not modified.

| Configuration | How | Screens captured |
|---|---|---|
| Light, 100% text (default) | — | all E1–E4 captures |
| Dark | `cmd uimode night yes` | `e3-dark-{home,plan,calendar,progress,strength}` (+ `-2` scrolled) |
| Large text 130% (largest standard Android setting) | `font_scale 1.3` | `e3-font130-*` |
| Very large text 200% | `font_scale 2.0` | `e3-font200-*` |
| Compact phone, 360 dp wide, 130% text | `wm size 720x1520`, `wm density 320` | `e3-compact-*` |
| Accessibility tree (screen-reader proxy) | `uiautomator dump` | `evidence/a11y/*.xml` |

## Results

**Dark theme: good.** Every tab keeps its discipline colours and contrast. Cards, chips and the bottom bar adapt, and no white panels or unreadable text remain. One exception: the race-readiness card keeps a saturated red container in dark mode, which reads as an error for what is planning advice (same root as UX26-023).

**200% text: very good.** Content reflows without clipping. The Progress "this week" tiles switch to a stacked layout, headers wrap cleanly and buttons grow. The bottom-navigation labels do not scale beyond a cap (standard Material behaviour). The Progress tab row scrolls horizontally ("Streng…" is cut at the edge, which is acceptable for a scrollable tab row).

**130% text and compact width: defects.** The three-column tiles do not stack at this size, so words break mid-word: "2 worko/uts", "1 sessio/n", "Gym programm/e". The dark capture at default text size already shows "2 workout/s" once the value is plural (**UX26-028**, Medium).

**Accessibility tree (TalkBack proxy).**

| Screen | Clickable nodes | Without a label | Under 48 dp |
|---|---|---|---|
| Home | 13 | 0 | 0 |
| Plan | 13 | 0 | 0 |
| Calendar | 7 | 0 | 0 |
| Progress | 7 | 0 | 0 |
| Strength | 7 | 0 | 0 |
| Gym Now hub | 6 | 0 | 1 ("Quick workout", ≈37 dp — **UX26-029**) |
| Gym Now designer | 24 | 0 | 0 (three chips reported small were cut by the scroll edge, not undersized) |
| Settings | 7 | 0 | 0 |

Earlier dumps showed meaningful descriptions for composite items: the 7-day strip announces "Monday 21 December, rest day, nothing scheduled", and the active timer has the content description "Active workout time …". The Monday description is wrong for a gym day (UX26-004).

**Limits.** TalkBack is not installed on the emulator image and cannot be added without Google Play services, so no screen reader was actually driven. Focus order, live-region announcements and gesture navigation remain **unverified** and are listed in OUTSTANDING_OWNER_ACCEPTANCE.md. Colour contrast was judged visually, not measured with a contrast tool.
