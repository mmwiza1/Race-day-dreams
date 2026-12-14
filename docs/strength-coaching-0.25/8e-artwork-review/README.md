# Part 8E.3 owner artwork review

**Owner visual acceptance is open.** These comparisons use the exact WebP payloads staged in
draft PR #67, alongside the approved Bulgarian split squat benchmark. Full-size sheets show
1200 × 800 pixels per image. Card sheets show each image at 328 × 219 pixels. The sheets are
asset comparisons. In-app layout and accessibility still require platform verification.

Codex rechecked movement phases, hardware and grip, body proportions, support points,
guide-to-image associations and readability. Specific integration decisions include a stable
seat for seated stretches, both hip-thrust supports, floor contact in the elevated bridge,
the overhead equipment-specific grip and stance switch in the jump combination. The pose
in Walking Knee Hug shows the optional heel rise, which the guide explains. The house
benchmark, existing guide associations and Bird Dog are unchanged.

| Group | Images | Full-size sheet | Card-size sheet |
| --- | ---: | --- | --- |
| Gym | 2 | [Full](gym-full-size.webp) | [Card](gym-card-size.webp) |
| Mobility 1 | 7 | [Full](mobility-01-full-size.webp) | [Card](mobility-01-card-size.webp) |
| Mobility 2 | 7 | [Full](mobility-02-full-size.webp) | [Card](mobility-02-card-size.webp) |
| Mobility 3 | 7 | [Full](mobility-03-full-size.webp) | [Card](mobility-03-card-size.webp) |
| Mobility 4 | 7 | [Full](mobility-04-full-size.webp) | [Card](mobility-04-card-size.webp) |
| Mobility 5 | 7 | [Full](mobility-05-full-size.webp) | [Card](mobility-05-card-size.webp) |
| Mobility 6 | 7 | [Full](mobility-06-full-size.webp) | [Card](mobility-06-card-size.webp) |
| Mobility 7 | 7 | [Full](mobility-07-full-size.webp) | [Card](mobility-07-card-size.webp) |
| Q-Rope upper body | 5 | [Full](q-rope-upper-01-full-size.webp) | [Card](q-rope-upper-01-card-size.webp) |
| Q-Rope lower body | 2 | [Full](q-rope-lower-01-full-size.webp) | [Card](q-rope-lower-01-card-size.webp) |
| Q-Rope core and conditioning | 1 | [Full](q-rope-core-conditioning-01-full-size.webp) | [Card](q-rope-core-conditioning-01-card-size.webp) |
| Floor exercise and rows | 3 | [Full](gym-variations-floor-and-rows-full-size.webp) | [Card](gym-variations-floor-and-rows-card-size.webp) |
| Overhead March equipment | 5 | [Full](gym-variations-overhead-march-full-size.webp) | [Card](gym-variations-overhead-march-card-size.webp) |
| Jump combination | 1 | [Full](gym-variations-jump-combination-full-size.webp) | [Card](gym-variations-jump-combination-card-size.webp) |

All 68 files are original project contributions transferred byte-for-byte from the preparation
checkpoint. The production provenance inventory records byte counts, SHA-256, and source links.
Native masters and rejected experiments remain in draft PR #68. This directory holds only the
development review sheets. The app and iOS resource folder exclude it.

[Preparation review register](https://github.com/mmwiza1/Race-day-dreams/blob/a5e82f6fe20935e7ca27760680c39670363bd9de/docs/exercise-preparation-0.25/artwork-review.json) ·
[Production provenance](../../exercise-artwork/asset-provenance.json) ·
[Implementation record](../PART_8E_IMPLEMENTATION.md)

## Rendered picker

Two API 28 emulator tests passed at 360 dp width. The captures show the actual Compose picker
and resource loader on the Android test host. The light image uses normal text. The dark image
uses 200% text. Both show a readable selection, matching art and the corresponding load
instructions. Actual TalkBack, VoiceOver, Dynamic Type and full-screen logging remain device checks.
[Light and weight plate](overhead-march-plate-light.png) ·
[Dark at 200% and two kettlebells](overhead-march-pair-dark-200.png)

## Device checks

- Open Overhead March in the Exercise Library and follow each of its five guide options.
  Confirm the picture and equipment instructions change together.
- In a live or planned workout and in a past workout, choose a configuration and enter load
  and reps for both sides. Edit the set and confirm the saved choice is still shown.
- Compare a single dumbbell with a pair or plate in Records. The load conventions and
  histories stay distinct. An older set without a configuration shows “Configuration not recorded.”
- On a compact screen with enlarged text, check that the picker and guide are reachable and the
  chosen label is announced accurately. Repeat in light and dark themes with TalkBack or VoiceOver.
- Review the contact sheets for all 68 illustrations, including rope mounting and clearance, both
  elevated hip-thrust supports, the floor contact in the elevated bridge and the jump lead switch.
