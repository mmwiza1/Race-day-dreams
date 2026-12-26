# Executive summary

Race Day Dreams 0.35 is a good product with an unusually wide reach. After using both apps it scores **about 76 of 100**; the first part of this audit, mostly on Android, gave 78. The app did not
change: the difference is what the iPhone version showed when it was used for the first time. The strongest parts are keeping data safe, privacy, analytics and explaining its advice.

**No critical problem was found.** No data loss, no security hole and nothing unsafe that needs action today.

## What matters most

1. **Three parts of the iPhone app do not work.** A HYROX practice workout can never be started (FUNC-04). The two widget settings pages draw every line on top of the others (FUNC-05). Choosing a race
   first leads to an empty page and a form set to General Fitness (UX-08).
2. **Gym days open the wrong page.** On Android, Calendar and Plan open an empty form (NAV-01, NAV-05). On iPhone, a finished workout opened from Plan is a blank page.
3. **There are two programme builders, and Android offers the old one first** (FUNC-02, ARCH-02). For the same person they write very different workouts.
4. **Workouts ignore longer times.** A beginner who asks a programme for 45 or 90 minutes gets about 21 either way (COACH-05).
5. **Daily actions are missing on iPhone.** A planned run cannot be moved or skipped (FUNC-07), and the app cannot erase its data (PRIV-01).
6. **It is still unproven on a phone.** Health data, long recordings with a locked screen, battery and screen readers need your hands (REL-01, REL-02).

Long, busy seasons also need better advice: the simulated season had 127 days without a rest day and no word about it (COACH-01).

## What to keep

One coaching engine for both phones; the shared pages behaved the same on both. Plans change only when the athlete accepts. Live workouts, runs and climbs survived the app being closed. Reasons in plain
words. No account, no ads, everything on the device. A five-year history came back whole from a backup.

## What to do next

First a repair release: every link opens what it names, and nothing the app offers is unusable. Then a release that gives iPhone the actions only Android has. After that, one programme builder that keeps to
the time asked for. **No new sport or big feature is recommended until those are done.**

Meanwhile, the short phone checks in [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md) would answer the biggest open questions.
