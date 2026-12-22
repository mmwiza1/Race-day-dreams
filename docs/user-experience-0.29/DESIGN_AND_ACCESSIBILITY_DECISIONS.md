# 0.29 design and accessibility decisions

- **No new tabs.** Discovery problems were solved with entries on screens people already open.
- **One unfinished-work card.** It reads the existing recording, workout and climbing stores. Home
  only links to each item's own review, so finishing and discarding keep their existing safeguards.
- **Same verdict everywhere.** Onboarding and Home call the Plan screen's `PlanFeasibility`. A
  limited verdict informs; it never blocks saving.
- **Drafts save after each edit** in the existing settings table, so no schema change is needed.
  Saving, or "Start setup again", clears them.
- **Moving pace leads only when a pause was recorded.** The displayed pace always belongs to the
  time beside it.
- **Direct matches beat similar ones.** Similar spellings appear only when nothing matches, and are
  labelled. Short words never match loosely, so a slip cannot suggest a different movement.
- **Stack by fit, not by text size.** `wordsFit` measures the longest word against its column. The
  existing stacking at ×1.5 text and above is kept.
- **Button role on shared tappable surfaces.** Material's clickable `Surface` sets no role, so
  screen readers did not say "button". Fixed once in the shared components.
- **Supporting text is no longer cut to two lines** when text is enlarged at all (it was ×1.5).
- **Touch targets** use the platform guidance of 48 dp on Android and 44 pt on iOS. These are
  recommendations, and automated checks are not a claim of WCAG conformance.
