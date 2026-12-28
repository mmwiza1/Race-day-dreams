# 24A — Research

Read on 2026-12-28 through public web pages and search summaries. **No competitor's app was opened or tested.** Sources are
separated by what kind of claim they can support.

## Official platform standards

| Source | What it says | What it means here |
| --- | --- | --- |
| [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps) | Touch targets of 48 dp (well-established guidance, not re-read today); describe each control | Keep 48 dp |
| [Android: validate input](https://developer.android.com/develop/ui/compose/quick-guides/content/validate-input) and [semantics](https://developer.android.com/develop/ui/compose/semantics) | Mark the field as wrong and give the reason to the screen reader | One field does both |
| [Apple: accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility) | 44 × 44 pt by default; text to 200% or more | 48 dp covers both |

No Apple page on checking a typed value was found, so the iPhone behaviour follows WCAG and NN/g.

## Accessibility requirements

| Source | What it says | What it means here |
| --- | --- | --- |
| [WCAG 2.2](https://www.w3.org/WAI/WCAG22/quickref/) with [WCAG2Mobile](https://www.w3.org/TR/wcag2mobile-22/) | Errors identified in text; labels that stay; information not asked for twice; contrast 4.5:1 | Pass marks 1, 2 and 6 |
| [Target size](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html) | 24 × 24 CSS px at least | The platform sizes are stricter and win |

WCAG2Mobile is guidance on applying WCAG to apps, not a separate standard.

## Usability research

| Source | What it says | What it means here |
| --- | --- | --- |
| NN/g: [placeholders](https://www.nngroup.com/articles/form-design-placeholders/) | A hint inside the box is not a label | Labels always stay |
| NN/g: [errors in forms](https://www.nngroup.com/articles/errors-forms-design-guidelines/) | Put the error beside the field, and do not flag it before the person has finished | Check on Save, clear on edit |
| NN/g: [mobile input](https://www.nngroup.com/articles/mobile-input-checklist/) | Right keyboard, sensible defaults, pick rather than type | Pickers for dates |
| NN/g: [validations and notifications](https://www.nngroup.com/articles/indicators-validations-notifications/) | Match the interruption to its importance | Quiet second showing |
| [Ancker 2017](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC5387195/) | Clinicians accepted 30% fewer reminders with each extra one per patient visit, and 10% fewer for each 5-point rise in repeats | Repeats have a cost. These were clinicians, not athletes, so the size of the effect is not carried over |

## What other apps do (their own help pages only)

| Source | Convention |
| --- | --- |
| [Hevy](https://help.hevyapp.com/hc/en-us/articles/36011896355479) | The previous set is shown beside the new one. This app already does that |

The post-0.35 audit compared Strava, Garmin, Samsung Health, Strong, Runna, Fitbod, TrainingPeaks and the climbing and HYROX apps from
public material ([COMPETITORS.md](../post-0.35-comprehensive-product-audit/COMPETITORS.md)). It was reused, not repeated. Help pages
on Strava's and Garmin's history filters were not found, so nothing is claimed about them.

## This product's own decisions

- Weights from 30 to 300 kg are saved without a question unless they are far from the last one. The range is ours. It is wide so that
  few adults are ever asked, and a question never becomes a refusal.
- An unanswered coaching note becomes quiet after its first day. The research supports fewer repeats, not this exact timing.
- High Knees shows its second position from the other side, so both legs can be seen leading.
