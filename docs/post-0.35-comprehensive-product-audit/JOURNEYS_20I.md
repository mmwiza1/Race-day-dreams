# Journeys walked in checkpoint 20I

Made by `scripts/audit/journeys_20i.py`. An automatic walker pressed the published app on an Android 15 emulator and an iPhone 17 simulator, and every picture was looked at. Goals, starting points and choices
of J01 to J28 are in [JOURNEYS.md](JOURNEYS.md). N01 to N06 are six workflows the first list left out. "Presses" leaves out scrolling and typing.

| Result | Android, J01–J28 | iPhone, J01–J28 | Android, new | iPhone, new |
| --- | ---: | ---: | ---: | ---: |
| Finished | 18 | 10 | 5 | 5 |
| Finished, with a fault | 3 | 4 | 0 | 0 |
| Partly walked | 4 | 7 | 1 | 1 |
| Could not be finished | 0 | 3 | 0 | 0 |
| Earlier evidence only | 3 | 3 | 0 | 0 |
| Not possible here | 0 | 1 | 0 | 0 |

| Journey | Screens | Android | iPhone | Presses | Kept after a restart | When something is wrong | Back | Still missing | Findings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **J01** New runner sets up and gets a plan | S001 → S002 → S003 → S005 → S006 → S007 → S008 → S010 | Finished | Finished, with a fault | Android 7 with defaults, iPhone 5 and a long form | Plan on Home after a restart on both | A day conflict is explained; a race needs a date | Set-up steps go back one at a time (Android) | – | UX-08 UX-07 |
| **J02** New strength athlete starts without running questions | S001 → S010 → S110 → S111 | Finished | Finished, with a fault | 2 to Gym now | Yes | None special | Works | iPhone Plan tab still talks about running | NAV-06 |
| **J03** New climber records a first session | S001 → S170 → S171 → S172 → S173 → S174 | Finished | Finished | 6 | Session in history | An empty session says what to add | Works | – | UX-09 |
| **J04** Hybrid athlete restores a history and builds a plan | S196 → S197 → S010 → S020 | Finished | Partly walked | 8 with the file page | Yes; 102 runs, 78 workouts, 13 climbs | A file that is not a backup is refused (tests) | Works | iPhone: data was put in place directly, because Apple's file page cannot be driven here | UX-02 |
| **J05** Record a GPS run and review it | S060 → S062 → S063 → S064 → S065 → S067 → S069 → S080 → S081 | Finished | Finished | Android 8, iPhone 8 | A run cut short was offered again | Under 100 m, 0 km and a refused location (Android) all explained | Back keeps the recording | Simulated positions; long runs and a locked screen need a phone | REL-02 |
| **J06** Log a treadmill run | S060 → S068 → S069 → S080 | Partly walked | Partly walked | 3 to the form | By tests | Impossible values refused (tests) | Works | Form opened and read on both, not saved: the walker looked for a label that is worded differently | – |
| **J07** Gym Now: design, start, finish, see it in Progress | S110 → S111 → S112 → S114 → S121 → S090 | Finished | Finished | 5 to a started workout, 2 for each set | Workout, sets and best kept | Finish is off until a set is saved, without saying why | Page offers to resume | – | COACH-05 UI-07 ACC-05 |
| **J08** Build a timed workout, do it, reuse it | S124 → S125 → S126 → S115 → S116 → S127 | Finished | Partly walked | 8 to a started block | Favourite kept (Android) | Missing numbers explained beside Save | Leaving keeps the draft | iPhone: live block and favourite seen, end of the block not | UX-09 |
| **J09** Log a past workout, edit it, delete it | S130 → S131 → S132 → S133 | Partly walked | Partly walked | 4 to a saved exercise | Draft kept on iPhone, asked about on Android | A set is needed; explained | Differs by platform | Logging walked on both; opening a workout and the delete question on Android. The change itself rests on the storage tests of 20C | NAV-05 NAV-07 UX-03 |
| **J10** Create a strength programme and activate it | S140 → S141 → S142 → S143 → S145 → S146 | Finished, with a fault | Finished, with a fault | 8 | Yes, on Home, Strength and Calendar | Nothing starts until accepted | Works | – | FUNC-02 NAV-01 NAV-06 FUNC-06 COACH-05 UX-11 |
| **J11** Set a strength goal and see it change the programme | S153 → S154 → S155 → S156 → S142 | Finished | Partly walked | 3 to the form | Goal paused, resumed and archived | Unlikely dates explained (tests) | Works | iPhone: goal page used, form not opened | DATA-02 |
| **J12** Enter three half marathons and a HYROX | S040 → S041 → S043 → S020 | Finished | Finished | 4 a race, plus typing | Yes | No date is refused; races too close are explained | Works | – | UX-06 UI-08 |
| **J13** HYROX preparation from set-up to pacing | S045 → S046 → S047 → S048 → S049 → S050 → S117 | Finished, with a fault | Could not be finished | 6 | Answers kept | First press refused on Android | Works | iPhone: the practice workout can never be started | FUNC-04 FUNC-01 COACH-04 |
| **J14** HYROX result | S051 → S047 | Earlier evidence only | Earlier evidence only | None | By tests | Contradictory times refused (tests) | Not walked | Needs a race in the past, which the made-up athlete does not have; real-storage journey test rerun in 20C | – |
| **J15** Check in when tired and accept a change | S010 → S011 → S014 | Finished | Finished | 4 | Answer counts for three days | Unwell or in pain: rest and care (tests) | Works | – | UX-09 |
| **J16** Weekly review | S012 → S013 | Finished, with a fault | Finished, with a fault | 2 | Not needed | None | Works | Says 'still learning' after years of runs | UX-02 |
| **J17** Find an exercise and learn it | S160 → S161 → S162 → S163 → S164 → S165 | Finished | Finished | 3 | Exclusion and custom exercise kept | A name is needed; explained | iPhone has two ways back | – | UI-07 |
| **J18** Bouldering session with a project | S170 → S176 → S177 → S178 → S171 | Finished | Finished | 6 | Yes | None special | Works | Project saved; attempts over several days rest on tests | – |
| **J19** Move and skip sessions | S023 → S032 → S147 | Finished | Could not be finished | 4 | Yes | Clashes are pointed out | Works | iPhone has no way to do it for runs | FUNC-07 |
| **J20** Interrupted workout is recovered | S067 → S114 → S010 | Finished | Finished | 2 | Set and time kept after the app was closed | Discard asks first | Works | – | NAV-08 |
| **J21** Back up, erase, restore | S196 → S197 → S200 | Finished | Not possible here | 4 and the file page | Counts match, five years included | Cancel changes nothing | Works | iPhone: Apple's file page cannot be driven, and there is no erase | PRIV-01 PRIV-02 |
| **J22** Widget is set up and matches the app | S202 → S203 → S204 → S210 | Finished | Could not be finished | 10 | Style kept | Placeholder when empty (tests) | Works | iPhone settings pages unreadable; placing one needs a signed build | FUNC-05 |
| **J23** Update from the previous version | S010 | Earlier evidence only | Earlier evidence only | None | 257 rows and all settings | Not applicable | Not applicable | Android: signed update in run 51860018931. iPhone: storage tests | – |
| **J24** Health data connected, denied and revoked | S192 → S220 → S102 → S103 | Partly walked | Partly walked | 3 | Readings kept | Works without any data | Works | Made-up readings shown. Real Health Connect and Apple Health need a phone | REL-01 |
| **J25** Returning after a break | S010 → S012 → S020 | Earlier evidence only | Earlier evidence only | None | By tests | By tests | Not walked | Simulated in 20E; not walked | – |
| **J26** Large text and small screen | S010 → S020 → S030 → S090 → S110 → S190 | Finished | Finished | None | Not applicable | No lost action found | Works | Screen readers need a phone | ACC-01 ACC-05 ACC-06 UI-08 |
| **J27** Diagnostics exported and reviewed | S196 → S198 | Partly walked | Partly walked | 4 | Not needed | Review comes first | Works | Review opened; the file was not sent anywhere | – |
| **J28** Season of several years stays usable | S010 → S030 → S090 | Finished | Finished | None | 1,038 runs, 780 workouts, 130 climbs | None seen | Works | Speed needs a phone | UX-02 |
| **N01** Remove a race and see the season change | S040 → S043 | Finished | Finished | 5 | Yes | Offers cancelling instead | Works | – | – |
| **N02** Correct a run | S080 → S081 | Finished | Finished | 5 | Both figures kept | 0 is refused | Works | – | – |
| **N03** Give a run its shoes and link it to the plan | S083 → S085 | Finished | Finished | 4 each | Yes | Offers sessions days away | Works | – | UX-12 |
| **N04** Write my own programme | S144 → S143 | Partly walked | Partly walked | 9 to the first exercise | Draft kept | Missing parts listed | Works | Not activated | UX-10 |
| **N05** Leave out an exercise | S165 | Finished | Finished | 6 | Yes | Asks why | Works | – | – |
| **N06** Move an extra workout out of the programme | S146 → S148 → S121 | Finished | Finished | 9 | Yes | Explains what counts | Works | – | – |
