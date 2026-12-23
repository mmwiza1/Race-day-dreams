# 0.31.0-test1 / 46: Product Maturity

Make Race Day Dreams more dependable and easier to maintain, not larger. One branch,
`feature/0.31-product-maturity`; one draft PR, [#90](https://github.com/mmwiza1/Race-day-dreams/pull/90).
**The owner approved 14C.2, 14D and 14E together, with publication once every release condition passes.**

| Checkpoint | Work | State |
| --- | --- | --- |
| 14A | Architecture, debt, test isolation, upgrade data, baselines | Approved |
| 14B | iPhone parity, diagnostics, reliability: CHECKPOINT_14B_REPORT.md | Approved; Apple build and tests pass |
| 14C.1 | Widget research and design, with the dynamic widget and Settings supplement: CHECKPOINT_14C1_REPORT.md | Approved |
| 14C.2 | Widgets: WIDGET_IMPLEMENTATION.md, WIDGET_CONFIGURATION.md | Done; Android and Apple runs pass |
| 14D | Plate calculator, glossary, colour grades: QUALITY_OF_LIFE_PROPOSALS.md | Done; Android and Apple runs pass |
| 14E | CI, release page, full validation, publication: RELEASE_ENGINEERING.md | Release candidate `c2dc39ead` passed every check; merge and publication follow |

**Not in 0.31:** the catalogue and artwork in PR #87, SkiErg and conditioning analytics, wearables (0.32),
cloud sync, accounts, social features, payments and a full redesign.

**Rules:** no version change, full CI, merge or publication before 14E is approved. No database change without
a written reason first; 14A and 14B made none (schema 21, backup format 15).

**0.32 investigation backlog:** health trends on iPhone, and saving runs to Apple Health (write permission, duplicates
with other apps, needs a real iPhone).
