# 0.29 usability measurements

Counts are taps and scrolls to reach the named point, from a normal start on the named screen. They
are interaction counts, not timings: emulator speed says nothing about human task time or device
performance.

| Task | Before | After | Evidence |
| --- | --- | --- | --- |
| Paused 0.6 km run, page height | 6.5 screens | 2.6 screens | Same synthetic manual run, same API 28 emulator (1080 × 1920), measured from the scroll range on the 0.28 source and on 0.29 |
| Strength → exercise library | Scroll, More detail, Exercises | 1 tap | 0.28 source and audit; `UserExperience029Test` |
| Gym Now → exercise library | Not available | 1 tap, no workout started | `UserExperience029Test` |
| First launch → bouldering | No starting choice | 1 tap | Audit PA26-009; `UserExperience029Test` |
| Home → treadmill form | Inside the recorder, below "Recording and privacy" | 2 taps | Audit R1 (7 taps in total to save, including the form); `UserExperience029Test` |
| Home → unfinished climb | Not shown on Home | 1 tap | Audit UX26-005; `UserExperience029Test` |
| Settings → complete backup | Not in Settings; only on the recording screen | 2 taps from Settings | Audit PA26-016; `UserExperience029Test` |
| Setup answers kept after closing the app | None | All typed baseline answers | `UserExperience029Test`, relaunching after each field |
| Beginner warm-up choices that do the same thing | 3 | 1 | Domain and layout tests |
| "On track" headline beside a recommended change | Possible | Removed | Domain `UserExperience029Test` |

**About the run height.** The interactive audit reported "about 20 screen-heights" for a 0.6 km run.
That was a GPS recording with route, splits and durability sections, so it is not comparable with
the manual run above. The comparison below uses a GPS recording.

## One GPS run, before and after

The same synthetic 3.1 km recording (route, heart rate, one two-minute pause) on the 0.28 source and on
0.29, same API 28 emulator at 540 × 1200, `GpsRunDetailTest`. Positions are in screens from the top.
Images: `19-` and `20-gps-run-detail`.

| | 0.28 | 0.29 |
| --- | --- | --- |
| Page height | 6.7 screens | 4.0 screens |
| First time and pace shown | Elapsed, 6:32/km | Moving, 5:54/km; elapsed on its own line below |
| Heart rate | 0.57 | 0.56 |
| Route | 0.80 | 0.74 |
| Splits | 4.78 | 1.96 |
| Shoe and notes | 6.22, open | 3.75, one tap to open |
| Technical source | 2.37 | In "Manage and source", one tap |

**Word splitting.** `UserExperience029LayoutTest` checks every visible word at 320, 360 and 411 dp and
text ×1, ×1.3, ×1.6 and ×2 for the Strength header, and at four of those combinations for the weekly
figures. No split words remain in those components. Other screens were not measured.

## Performance spot checks

Shared code on a development computer's JVM, not a phone; use them only to spot a large regression.

| Operation | Median |
| --- | --- |
| Library search over 382 exercises | 0.6 ms (1.25 ms with a typing error) |
| Reading a one-hour GPS run (3,600 points) | 13.7 ms (95th percentile 19.9 ms) |
