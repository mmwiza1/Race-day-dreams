# 14. Risks and limits

## Risks of the recommended option

| Risk | How likely, how bad | Protection |
| --- | --- | --- |
| The safe list is wrong and a needed check is reused or left out | Low; high | Only files proved unrelated are listed; unknown means run; script tests; a shadow release; every release runs every suite |
| Android 15 first hides other faults until later, which adds a try | Medium; low | iPhone compile runs in the fast job. The Mac label can start iPhone tests at the same time |
| A picture fault on Android 9 or 16 | Low; low | Other screen and widget tests stay on every version; the full tour returns for theme and version changes and in campaigns |
| Workflow logic becomes too clever for one person to check | Medium; medium | Three small stages, one safe list, one gate, one switch back |
| A gate that always passes | Low; very high | It is tested with bad cases before it is trusted, and again in each campaign |
| "We do campaigns now" becomes a reason to test less | Medium; high | A campaign never replaces a release check; category 0 |
| Campaigns are put off for ever | Medium; medium | Deferrals are written down, with a date and the risk |
| Kept results hide an unreliable test | Medium; medium | A pass after a failure on the same code stays in the register |

## Limits of this review

- The history covers 13 releases in one week of work by one team. Patterns can change.
- Savings are projections from a replay, not a trial. No workflow was changed or run.
- "Would have been caught by" is a judgement. The iPhone compile on Linux is the one idea that I tried, and only for `sharedDomain`. `sharedStorage` and `sharedUi` need more work there,
  because of the SQLite binding.
- The kinds of device test were sorted by name and content, and timed in one run.
- I could not read the Actions, environment or retention settings.
- No test was judged useless. Three candidates need more evidence first: how much `CoachingScreenshotTest` finds on Android 9 and 16; which of the 37 iPhone tests overlap (two of the
  three recording tests, the light and dark tours); and the universal simulator app, which costs 24 Intel Mac minutes and may have no users.
- The inventory's "changed since" is by feature, and later walks are not yet merged into it.
