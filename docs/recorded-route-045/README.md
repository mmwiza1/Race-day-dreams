# Recorded GPS · 0.45 integration reference

[Approved synthetic design, both themes](approved.png) · [0.44 Android capture](before.png) · [Scope and evidence](RECONCILIATION.md)

The owner approved the combined overview and distance profile. These are distinct kinds of evidence. The mock is a 6 km synthetic run. The previous app capture comes from CoachingScreenshotTest, which used 1,801 sine/cosine fixes. RoutePresentation.fit uses latitude-adjusted longitude, north up and a uniform scale. The near-circle came from the fixture. Preserve all real coordinates and breaks.

## Contract

1. In the existing Run Analysis pager keep the recorded route separate from Dream Route. Retain the route heading and accessible navigation. Show the source, distance, time basis and pace with strong numbers and secondary labels. Never invent a title or measured field.
2. Keep the enclosing Material theme and typography. Use titleMedium for section headings and values, bodyMedium for explanations and label styles for units. Use 16 dp card insets, 8–12 dp internal rhythm, rounded surfaces and at least 48 dp touch targets. Reflow long text instead of shrinking it.
3. Group Route, Pace and Heart rate as exclusive choices. Give km or mi its own switch. Prefer pace when reliable. Use an inset navy #101D30 canvas with white #F1F8FF and muted #B4C6DC text in both themes. Draw a contrasting casing, compact north indicator, mint start circle, checked finish and numbered badges. Prioritise endpoints and omit colliding numbers.
4. Pace runs from #BC96FF through #52BAFF to #35EDB2. Heart rate runs from #9CAAFF through #FF84B3 to #FF9253. Use matching numerical limits, colour and height on the distance profile. Faster or higher is up. Never bridge gaps or attach summary HR to coordinates. Plain mode omits the profile.
5. Use a secondary surface for Route story with a prominent comparison, supporting numbers and fastest complete section. Keep methodology expandable. Avoid physiological interpretations.

Reuse PreparedRunAnalysis, RunAnalysis, RouteRenderGeometry, RoutePresentation, the Compose Canvas and shared Material controls. Both platforms use RunAnalysisCards. Existing standalone charts support independent curves and units. The integrated profile needs edge identity for selection, so reuse the projection and measurement model without a new chart library. No map, network, recording or virtual-course changes.
