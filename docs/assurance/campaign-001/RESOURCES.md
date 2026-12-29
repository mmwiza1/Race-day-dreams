# Machines, and evidence used again

## Used

| | Linux | Mac |
| --- | ---: | ---: |
| Jobs that ran | 72 | 20 |
| Minutes | 1,204 | 571 |
| of these, in jobs that finished | 948 | 510 |

27 further requests **never got a machine** (GitHub had no Mac free). They cost no minutes, count as no evidence, and were asked for again. Every job, once: [runs.csv](data/runs.csv). Pushes used `[skip ci]`; no release check ran for this campaign.

For comparison, the checks of the last three releases: 0.37 292 Linux and 181 Mac minutes, 0.38 470 and 326, 0.39 461 and 287.

**Waste.** One long iPhone job was lost after 49 minutes when GitHub lost its machine. Several walks were repeated because the script, not the app, was wrong: an older button name, or a keyboard over a button. Shorter jobs, used at the end, limit both.

## Used again instead of run again

| Evidence | From | Why it still counts |
| --- | --- | --- |
| All automated suites, Android 9, 15 and 16, both iPhone jobs | Run 52511149099 | Same commit as the published version |
| The published Android file | Release 0.39.0-test1 | The very file; checksum compared before each walk |
| The iPhone simulator app | Run 52511149099 | Built from the same commit. No walk built the app again |
| Signed update 56 to 57 | Run 52527016406 | Same files |
| Android walk `r39` | Run 52524451265 | Same file |

An iPhone walk of an earlier commit (52491834087) was **not** counted.

## Kept, and not kept

The report, the lists and a small choice of pictures are in the repository. All 3,676 pictures are listed in [pictures.csv](data/pictures.csv) with their run; GitHub keeps the files for 90 days. The chosen ones: [screenshots.csv](data/screenshots.csv).
