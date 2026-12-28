# 24D: navigation, wording and history

## What changed

| Finding | Change |
| --- | --- |
| NAV-02 | On Android, every page below the tabs shows its own name, using the iPhone's word for it. The five tabs keep "Race Day Dreams". |
| UX-09 | Messages show only when they apply (below). |
| UX-10 | About 200 messages use the athlete's words instead of the app's internal ones. `PlainWordsTest` keeps the listed words out. |
| UX-12 | Linking a run offers unlinked sessions planned within two days of it, nearest first. Others are behind "Show sessions from other days". |
| Extra | The iPhone's workout history has Android's filters. |

### UX-09: when each message shows

| Message | Shows when |
| --- | --- |
| "Today's demanding running may feel harder" | A demanding run is planned today |
| "Keep my current programme" | The review suggests a lighter week or a change today, and there is a programme |
| "What does this score mean?" | There is a score; otherwise it asks what effort and Run Score mean |
| "View recorded route" (iPhone) | The run was recorded or imported, not typed in |
| "Short warm-up · 0 min" | Never: a warm-up with nothing in it is not offered |

"Keep original plan" already appeared only inside the preview of a change, so it was left alone.

## History filters

Both apps use one set of controls, `WorkoutHistoryFilters`: All, Running or Strength; a strength exercise or
its other name; first and last date; and run type. The rules are Android's: an exercise search shows strength
only, a run type shows runs only, and dates include both ends. The number of matches is shown and announced.

- The iPhone filters the summaries of every run already in memory, so older runs are found and an edit or
  deletion shows at once.
- Android still reads its history a page at a time. Coming back from a workout now returns to the same place.
- The Calendar's own list has no filters, so Calendar and history keep their separate purposes.

## Settings

The nine categories from 0.35.1 are unchanged and still covered by `Parity0351Test` and `SettingsRefinementTest`.
