# After 0.35: a full product audit

Planned by the owner as separate work. **Not started and not authorised yet.**

## Suggested scope

1. **Journeys, not features.** New runner, half marathon runner who lifts, gym-only user, climber, first HYROX, and someone returning after a break.
2. **Too much choice.** Strength, conditioning, HYROX, preparation and mobility all start workouts. Can a new user find the right one?
3. **Two programme builders.** Decide which stays and how the other's programmes move over.
4. **Coaching together.** Check weeks with a race, a strength goal, climbing and conditioning at once, against real records from the owner.
5. **Real phones.** Every open item in `TEST_BUILD.md`, most of all Health Connect on the Samsung phone, long locked workouts and battery use.
6. **Accessibility** with TalkBack and VoiceOver on phones.
7. **Wording.** One name per thing, for example "SkiErg" on the HYROX page and "Ski Ergometer" during a workout.
8. **Size and speed** with several years of data on an older phone.

## Where to start

- Screens: `docs/screenshots` (made by every full Android run), `docs/hyrox-0.35/screenshots` and `docs/conditioning-0.34/screenshots`.
- Routes: `sharedUi/src/commonMain/kotlin/org/racedaydreams/coach/HostNavigation.kt`, and the routes checked by `FeatureNavigationTest`.
- Differences between phones: `docs/PLATFORM_PARITY.md`. Earlier audits: draft pull requests 72 and 73.

## HYROX screens

| Screen | Opened from |
| --- | --- |
| Race form with category, training and distances | Your races, "Add a race" |
| Overview, stations, pacing, practice, result, race day | The race's card in Your races, and Progress |
| "Add HYROX workouts" | Strength, programme preview |
| Runs and stations, one part at a time | Any HYROX workout or simulation |
| "Next HYROX session" and "HYROX this week" | Widget setup, when a HYROX race is ahead |
