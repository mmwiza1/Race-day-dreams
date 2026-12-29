# Activity Analysis (0.40, Checkpoint G)

What a recorded run shows, why, and what was left for later. Built once for Android and iPhone.

![Design, light](images/activity-analysis-design-light.webp)
![Design, dark](images/activity-analysis-design-dark.webp)

These are the designs drawn before the code. Their figures are made up, and the course drawing on the
Dream Route card is a stand-in for the app's own artwork.

## What was there

Android and iPhone each had their own page. Android drew the route, splits and Dream Route one under
another; iPhone hid the route and splits behind text buttons and had no distance markers, pause marks or
elevation. Long explanations stood between the figures. Everything needed for charts was already kept: each
sample holds time, distance, heart rate and height, and each recorded position holds its own heart rate.
No new data, database change or network use was needed, so the full running redesign fits in 0.40.

## What is there now

- **Headline figures stay on the page**: distance, time, average pace, average and highest heart rate.
- **Cards**: Splits, Pace, Heart rate, Elevation, Route, Dream Route. Move by named chip, by swipe or by
  the two buttons underneath. A card exists only when the run has something for it. One card alone has no chips.
- **Splits**: fastest and slowest named in words. Tap one for its time, heart rate, climb and cadence.
- **Charts**: both axes labelled with units, round values, one readable place that touch or a screen reader can move.
- **Route**: plain, by pace, or by heart rate; start, finish, pauses and distance markers; no street map.
- **Dream Route**: the existing course, artwork and landmarks, moved out of a closed section. Its text says it is
  an equivalent section of a course, not where the person ran. It works for any run with a distance, so
  treadmill runs have it too. iPhone now also gives one to imported and treadmill runs, as Android did.

## Rules the drawings keep

| Rule | How |
|---|---|
| No line across a pause or gap | Each continuous stretch is its own line |
| Pace is not over-read | Averaged over 200 m; a shorter stretch has no pace |
| One stop does not flatten the chart | Beyond two and a half times the middle pace is drawn at the edge, and said |
| Heart-rate colour only when it is reliable | At least 80% of positions must hold their own reading |
| Colour never means noise | No pace colouring when the run varies by under 10 s/km; no heart-rate colouring under 4 bpm |
| Colour is not the only sign | A stronger step is also a thicker line; the legend gives both end values |
| Colours readable in light and dark | Four steps of one hue, checked for order and contrast on each background |
| Phone heights only when accurate | At least 80% within 10 m; total climb is not given, because GPS error would add to it |
| A corrected distance is not contradicted | Markers, pace and paces by kilometre from the old GPS are hidden, and the page says why |
| An incomplete recording is not pace evidence | No splits, pace chart or pace colouring; the route is still shown |

`RunAnalysis` in `sharedDomain` holds these rules and `RunAnalysis040Test` checks them.

## Using it for other sports

`AnalysisCards` takes any list of named cards, and `AnalysisLineChart` any measurement against distance.
Neither knows about running. Strength, conditioning, bouldering, HYROX and health keep their present pages in 0.40.

## Not in 0.40

- A Dream Route that adds up over many runs.
- Charts against time instead of distance.
- Total climb, which needs a pressure sensor or map heights to be honest.
