# 22E: creating a programme, and Gym Now

Findings: **UX-03**, **UX-04**, **UI-05** and **UX-11**. The screens are shared, so Android and iPhone changed together.

## Gym Now (UX-03, UX-04)

Before, six choices of equal weight overlapped, and "Start planned workout" was offered even with no programme. Now the likeliest choice leads:

| Situation | Leads | Still one tap away |
|---|---|---|
| A session is planned today and not done | Start today's planned workout | Another planned session, a generated workout, own workout, open workout |
| A programme, nothing left today | Generate a workout | Planned sessions, own workout, open workout |
| No programme | Generate a workout | Own workout, open workout. The planned choice is not shown |

- **"Design a workout for me" and "Quick workout" became one action**, Generate a workout. Time, focus, equipment, kind of workout and goal are on one form.
  Strength, conditioning and both together are choices there, not separate buttons.
- Building, saved structures, favourites, repeating a workout and the exercise library all remain. Nothing legitimate was removed.
- **Fixed on the way:** reloading Gym Now could wipe a suggestion the athlete was still reading.

![Gym Now before and after](images/gym-now-before-after.webp)

## What the app already knows (UX-11)

`SuggestedSetup` fills in the form, and a notice says where each value came from.

1. The current programme's experience, equipment and length.
2. Without one, at least three finished workouts in 180 days: the usual length, equipment every version of a recorded exercise needs, and
   "intermediate" after training in 12 different weeks. "Experienced" is never guessed.
3. Otherwise the ordinary defaults, with no notice.

Everything can be changed, and a change stays with that workout or programme. No saved preference is overwritten. **Limit:** equipment is only suggested when it
is certain. An exercise possible with a dumbbell or a kettlebell suggests neither.

## Preview (UX-11)

"At a glance" opens the preview: weeks, workouts a week, a usual week with minutes, the main exercises, how it builds, goals trained and equipment
really needed. It is read from the dated workouts, so it stays true after an edit. When workouts are clearly shorter than asked, it gives the reason most of
them share, and each workout gives its own.

![Programme creation before and after](images/programme-before-after.webp)

## One word for each action (UI-05)

| Now | Replaces |
|---|---|
| Generate a workout | Design a workout for me, Quick workout |
| Build my own workout | Build a workout |
| Create gym programme, then Plan it for me or Build my own programme | Templates & generation, Generate from my preferences, Design programme |
| Show programme preview, Start this programme | Generate preview, Activate |
| Earlier versions | Programme revision history |
| Log a past workout | Several names for the same form |

Titles, headers, purple strength colour and Back are the same on every page of the flow.

![Dark with large text, and a small phone](images/large-dark-small.webp)

## Evidence

- `SuggestedSetup036Test`: what is suggested, what never is, and the preview's figures.
- `CriticalJourneysTest`: the forms start from what is recorded and never change the programme.
- Android device: `ProgrammeExperience036Test` walks the whole flow in light, dark, dark with large text, and on a small phone. The pictures are its own.
- Real-app walks on both platforms are in the 22F record.

**Not changed:** the wider forms and typography work belongs to 0.38.
