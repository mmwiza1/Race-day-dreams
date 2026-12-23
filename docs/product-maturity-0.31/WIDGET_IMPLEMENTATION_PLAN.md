# Widget implementation plan (14C.2, needs approval)

Nothing here starts until the owner chooses a design. Read `WIDGET_DESIGN_PROPOSALS.md` for the look,
`WIDGET_DATA_CONTRACT.md` for the data and `WIDGET_PLATFORM_FEASIBILITY.md` for limits.

| Step | Work | Done when |
| --- | --- | --- |
| 1 | Snapshot version 2, planned-distance function, shared status words (closes TD-10) | Shared tests cover every preview scene, version 1 still reads, figures equal Home, Calendar and analytics |
| 2 | Android Today in the chosen design | Existing placed widgets change in place; emulator pictures match |
| 3 | Race countdown and its choice screen | Cancelled, completed and past races never show |
| 4 | This week | Corrected, deleted, race and implausible runs agree with Progress |
| 5 | Week plan, medium and large | Same marks as the Calendar |
| 6 | iPhone versions from the same snapshot | Type-checked; compiled in 14E |
| 7 | Bouldering, if approved | No invented schedule or target |
| 8 | Picker previews, accessibility, size and redraw time | 200% text, TalkBack labels, light and dark |

Android widget tests to run: `TrainingWidgetIntegrationTest` and shared `TrainingWidgetTest`. Add tests for restore,
races, time zones, a removed widget's choice, and an old snapshot.

**Needs a real phone:** Galaxy launcher sizes, corners and font; TalkBack; midnight refresh under battery limits.
**Needs an iPhone or Mac:** everything visual on iPhone, tinted screens, VoiceOver, free-account signing.

## Carried to 14E from 14B

Apple compile and link; Apple storage and Apple Health tests; Apple simulator regression; the outstanding Android
screenshot test; the intermittent doubled-text analytics test; production-signed upgrade; the kotlinx.serialization
security assessment.
