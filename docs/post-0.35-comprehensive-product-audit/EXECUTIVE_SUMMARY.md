# Executive summary

Race Day Dreams 0.35 is a good product with an unusually wide reach. It scores **about 78 of 100**. Its strongest parts are keeping data safe, privacy, analytics and
explaining its advice. Its weakest is finding your way through strength training, where the pieces were built at different times.

**No critical problem was found.** No data loss, no security hole and nothing unsafe that needs action today.

## What matters most

1. **Calendar and Plan open the wrong page for gym days on Android.** A planned workout, and a finished one, both open an empty form for logging a past workout (NAV-01, NAV-05).
2. **There are two programme builders, and "Create programme" on the Android Strength tab opens the old one.** It writes six weeks and ignores HYROX and your other races.
   The better one is five taps away (FUNC-02, ARCH-02).
3. **Workouts ignore longer times.** Ask for 45 or 90 minutes as a beginner and you get about 21 either way. Experienced athletes get at most 55 (COACH-05).
4. **Long, busy seasons need better advice.** In the simulated season with three half marathons and a HYROX, all four races were handled, but there were 127 days without a
   rest day and no warning, and the biggest running week came less than two weeks before the last race (COACH-01, COACH-02).
5. **It is still unproven on a phone.** Health Connect on the Galaxy S24, long recordings with a locked screen, battery and screen readers need your hands (REL-01, REL-02).

## What to keep

One coaching engine for both phones. Plans change only when the athlete accepts. Reasons in plain words. No account, no ads, everything on the device. Four synthetic histories,
up to five years, came back whole from a backup.

## What to do next

Start with a small release that makes every link open the right page. Then merge the two programme builders and fix workout length in one larger release. Season coaching, shared
forms and code clean-up follow. **No new sport or big feature is recommended until those are done.** Simpler will help athletes more than larger.

Meanwhile, the eleven short phone checks in [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md) would answer the biggest open questions.
