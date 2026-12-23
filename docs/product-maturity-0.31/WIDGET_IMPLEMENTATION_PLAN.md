# Widget implementation plan (14C.2, done)

Built; see `WIDGET_IMPLEMENTATION.md`. Kept for the reasoning. Read `WIDGET_DESIGN_PROPOSALS.md` for the look, `WIDGET_DYNAMIC_DESIGN.md` for modes and Settings,
`WIDGET_DATA_CONTRACT.md` for the data and `WIDGET_PLATFORM_FEASIBILITY.md` for limits.

| Step | Work | Size | Done when |
| --- | --- | --- | --- |
| 1 | Snapshot version 2, planned distance, shared status words (closes TD-10) | Medium | Shared tests cover every preview scene, version 1 still reads, figures equal Home, Calendar and analytics |
| 2 | Shared page rules and setup model, from `Policy.kt` | Small | Prototype tests pass in the shared module; damaged and newer setups are safe |
| 3 | Android Today in Stride, then Clear and Agenda | Medium | Existing placed widgets change in place; emulator pictures match the baseline |
| 4 | Race countdown, This week, Week plan, Bouldering | Large | Same figures and marks as the app; no invented schedule |
| 5 | Dynamic frame: arrows, hold, rotation, Smart | Medium | One alarm at most; a removed widget leaves nothing behind |
| 6 | Settings → Widgets with the live preview | Large | Preview equals the placed widget; every invalid choice is blocked; backup and restore tested |
| 7 | iPhone: Stride, setups, arrows, rotation | Large | Type-checked; compiled in 14E |
| 8 | iPhone Clear and Agenda | Medium | After the first Apple build |
| 9 | Picker previews, accessibility, size and redraw time | Medium | 200% text, TalkBack labels, light and dark |

Steps 1 to 4 are useful without 5 and 6, so work can stop there safely.

Android widget tests to run: `TrainingWidgetIntegrationTest` and shared `TrainingWidgetTest`. Add tests for restore,
races, time zones, a removed widget's choice, an old snapshot, holding a page over midnight, and two widgets with different setups.

**Needs a real phone:** Galaxy launcher sizes, corners and font; TalkBack; midnight refresh under battery limits.
**Needs an iPhone or Mac:** everything visual on iPhone, tinted screens, VoiceOver, free-account signing.

## Carried to 14E from 14B

Apple compile and link; Apple storage and Apple Health tests; Apple simulator regression; the outstanding Android
screenshot test; the intermittent doubled-text analytics test; production-signed upgrade; the kotlinx.serialization
security assessment.
