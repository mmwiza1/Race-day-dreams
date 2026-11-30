# Checkpoint G.1 · Final visual refinements

Six supporting screens brought into the design system already used by checkpoints A–G. Each
uses the same headers, primary-action style, tonal panels and action rows, and nothing changes
in their behaviour, data or wording that tests rely on.

| Screen | Before | After |
|---|---|---|
| Shoes | Plain heading, small filled button, empty state as loose text | Running "Running kit · Your shoes" header, pill "Add shoes" action with a plus glyph (hidden while the form is open), empty state in a panel, editor in a panel with a bold heading and pill "Save shoes" |
| Run now | Plain heading, guidance card, outlined buttons and two text links | Running header, "No plan needed" hero with Free run as the one prominent action, "Run with a target" and "Saved structures" groups of rows |
| Run Analysis | Score explanations listed before the findings; small "Link to a planned workout…" text link | Findings first (what went well, what differed, what we learned, next step) in body-large text, then the three disclosures; the link is a full-width row |
| Health Connect data sources | Cards with small text links and buttons | Panels with bold headings, pill primary action, full-width outlined secondary, rows for "Manage Health Connect permissions" and weight access (explained instead of shown disabled when Health Connect is unavailable) |
| Diagnostics | Neutral tile, filled button, outlined button and text links | Quiet panel, one pill primary action, full-width outlined secondary, report rows (Android and iOS) |
| Treadmill logging | Outlined button and small filled save button | Outlined pill with the timer glyph, bold form heading, pill "Save treadmill run" in the running accent |

Also:
- **Dream Routes at enlarged text** (font scale ≥ 1.4): the city art becomes its own band and the
  titles sit beneath it on the same light wash, so no text is drawn over the artwork. Normal text
  sizes are unchanged. Evidence: CI gallery `dream-route-large-font`.
- **Recorded route loading**: while a long route is read and fitted, the run detail shows
  "Recorded route · Preparing your route map…" with a progress bar instead of nothing. The
  placeholder uses a different heading from the finished card, so tests and screen readers
  cannot mistake it for the map.

## Evidence

- `before/`: the CI canonical gallery from `0c0ae815` (pre-G.1).
- `after/{light,dark,large}/`: actual Android captures from
  `SupportingScreensReviewTest#reviewRefinedRunningAndSettingsScreens` on the API 28 emulator,
  in light, dark and 200% text (device font scale 2.0). The run is a real treadmill entry saved
  through the form, so Run Analysis is the saved run's own detail. No frame is reused across
  modes (checked by hash).
