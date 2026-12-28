# 24F: Coaching notes that do not repeat themselves

Only the presentation changed. `HybridCoordination.review`, the check-in guidance and every other
coaching rule decide exactly what they decided in 0.37.

## Why notes repeated

Home showed the first note of the week in full until it was accepted or kept. A weekly note, such as
"No rest day in two weeks", has no end date, so an athlete who neither accepted nor kept it saw the
same card every morning: 156 mornings running in the marathon replay. Answering "Keep as planned" hid a
note for good, even if the main race came close or the athlete became tired. It could not be undone.

## What happens now

`NoteLifecycle` (shared, one place) gives each note a standing for the day:

| Standing | When | Home shows |
|---|---|---|
| New | Never seen, or not seen for 28 days | Full card, "New" |
| Something has changed | A race within 14 days, a changed race, or a tired check-in has come into it since it was read | Full card, "Something has changed" |
| On the day | A note about training near a race, on that day | Full card |
| Still open | Unanswered for 7 days (no rest day) or 14 days (others) | Full card, "Still open" |
| Open | Read, unanswered, nothing new | One quiet line that opens the card in place |
| Kept | "Keep as planned" | Nothing; listed on the Check in page with "Ask me again" |

- One card in full at a time. A note already read can no longer hide one that has not been.
- "Not now" makes a card quiet at once without deciding anything.
- A kept note returns only for a tired check-in or the main race within 14 days. Keeping it again
  covers those circumstances too.
- A moved workout already makes a different note, so it is new.
- Circumstances that pass (a race done, feeling better) are not news.
- Accepted changes, and their undo, are as before.
- Feeling unwell or in pain is not one of these notes and is never made quiet.

What was read is stored in the setting `coaching.seen.notes`, so it survives a restart and is in the
backup. A damaged line is ignored: the note is simply new again. Answers given in 0.37 stand.

## Replay

`NotePresentation038Test` replays the 0.37 seasons morning by morning with the same rules. "0.37" is
the number of mornings with a full card for an athlete who never answers.

| Season | Different notes | 0.37 full | 0.38 full | New | Changed | On the day | Reminders | Quiet mornings |
|---|--:|--:|--:|--:|--:|--:|--:|--:|
| Three halves, balanced, 60 min | 10 | 158 | 40 | 11 | 4 | 9 | 16 | 118 |
| Three halves, balanced, 45 min | 4 | 145 | 28 | 5 | 4 | 3 | 16 | 117 |
| Three halves, running first, 60 min | 6 | 150 | 32 | 7 | 4 | 5 | 16 | 118 |
| Three halves, strength first, 60 min | 8 | 148 | 55 | 13 | 9 | 3 | 30 | 93 |
| Three halves, interrupted, 60 min | 9 | 155 | 38 | 10 | 4 | 8 | 16 | 117 |
| Experienced runner, marathon | 1 | 156 | 23 | 1 | 1 | 0 | 21 | 133 |
| Strength-first hybrid, 10K | 1 | 78 | 12 | 1 | 1 | 0 | 10 | 66 |
| Climbing and strength | 2 | 37 | 8 | 2 | 0 | 0 | 6 | 29 |
| Marathon with two earlier races | 1 | 3 | 2 | 1 | 0 | 1 | 0 | 1 |
| **All** | **42** | **1030** | **238** | **51** | **27** | **29** | **131** | **792** |

The other 9 seasons have no notes in either version.

An athlete who keeps every note as planned saw 42 cards in 0.37 and sees 50 now: the extra 8 are kept notes that
return because the main race is within 14 days.

Notes lost: 0. Notes about training near a race that were never shown in full: 0. Both are asserted.

The replay has no tired check-ins and never accepts a change. Those are covered by `NoteLifecycleTest`
and `Hybrid030Test`. It simulates plans, not people: it counts cards, and does not show that athletes
prefer them.

## Tests

- `NoteLifecycleTest`: full once, same all day, on the day, reminder, moved workout, changed race,
  tiredness, kept, 0.37 answers, one at a time, "Not now", ask again, damaged storage, plain words.
- `Hybrid030Test.aNoteIsFullOnceAndItsAnswersSurviveARestartAndABackup`: real storage and real backup.
- `HybridCoaching037ScreenTest`: the card, "Not now", the quiet line and opening it, in light, dark,
  narrow and large text.

## Left for 0.40 (coaching policy, not presentation)

- Whether the default week should include a rest day, which causes most of these notes.
- Strength-first weeks that put demanding legs beside key runs.
- HYROX progression in the weeks after a race.
- Demand that adds up over several weeks.
