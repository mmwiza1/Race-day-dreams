# GPS presentation checkpoint · 0.45

Draft [#141](https://github.com/mmwiza1/Race-day-dreams/pull/141) against 599c5ba, 0.44.0-test1 build 62. No version change. [Design](README.md).

| Scope | Review path | Implementation and remaining proof |
|---|---|---|
| A | approved.png and before.png | Approved study and baseline app capture kept separately. Production resources untouched. |
| B | RecordedRouteCard, PreparedRunAnalysis | Theme-independent canvas, exclusive tints and independent markers. Default to pace where supported. One geographic scale for both axes. Rendering subdivision chooses recorded vertices, preserving prepared edge boundaries. |
| C | RunAnalysis.RouteTint, RecordedRouteCard.Profile | Values from existing measurement windows, 5th/95th percentile limits, interpolated palette, matching distance bars. Tap either surface to select a section. Step controls, selection readout and range semantics. Active time is the end fix's active clock. Differentiate the segment's average from a point measurement. |
| D | RoutePresentation.comparison, RouteStory | Same equal groups of complete km as existing story. Hide group comparison for pauses or breaks. Use neutral language below 5 s or 1% of opening time, whichever is greater. This is an editorial threshold. No inference about fitness. |
| E | AnalysisCards, SharedRunDetailSections, RunAnalysisCards | Shared chart stroke and type, split selection check and coordinated pace accents. Virtual course explanation. Existing navigation, journey mapping and other chart scales retained. |
| F | Diff against 599c5ba | Screen and analysis presentation only. No map SDK or new shipped assets. No recording, permissions, backups, health imports, PB, load or GPS policy work. #54 and REL-04 stay open. |
| G | RecordedRouteTest, RunAnalysis040Test, GpsRunDetailTest, CoachingScreenshotTest, RunningWorkoutPersistenceTests | Keep mathematical circle and two-lap fixtures. New Android synthetic demonstration follows an irregular 6.2 km path via RunMetricsEngine and the real store. iPhone recorded-run smoke uses the existing short simulator walk. |
| H | CONTINUE_CODEX, F15/S080 | Keep the PR draft. No release authorisation, no Campaign 002. |

## Integration notes

Use the shared components in sharedUi/commonMain on both platforms. Keep the route and virtual assignment on separate pager keys. Chart position indexes the exact edge that supplies the map colour. Gaps contain no edges. A missing reading produces a neutral edge and an empty chart interval. Overlapping tracks can obscure earlier colours. Select the quieter pass through its distance on the chart or step through consecutive sections. Endpoint symbols combine when too close to label separately.

The benchmark uses an invented run title and time. Use the actual source and moving or elapsed basis. No synthetic labels in the product. When using miles the scale, chart, summary and markers follow the preference. The historical story comparison basis remains explicitly complete kilometres. Avoids inventing mile splits from rounded kilometre totals. Aggregate-only HR cannot locate effort. A corrected distance or limited evidence suppresses the original distance layers. Plain mode has no linked chart. Profile controls add height compared with the approved picture to provide non-gesture operation. Check digital contrast and crowded badges on small handsets. Gap, pause, overlapping tracks and inaccessible readings require text review too.

For the 0.45 integrator, rerun only the relevant gates pending in the evidence log, review actual devices at both font sizes, verify GPX export and navigation after the taller card, and retain the original GPS issue boundaries. Refresh the public screenshot from the approved release capture process only. Keep this reference outside packaging. Do not publish or merge from this branch.

[Visual comparison and local validation](EVIDENCE.md)
