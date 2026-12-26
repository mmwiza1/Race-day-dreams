# Read by findings.py. Order of values: id, title, classification, severity, platforms, features, screens, journeys, preconditions,
# steps, expected, actual, evidence, source, cause, impact, remediation, effort, dependencies, confidence, status, known.

f("COACH-01", "A hybrid athlete can be scheduled every day for months without being told there is no rest day", "Coaching quality issue", "Medium", "Both",
  "Hybrid coordination, plan, strength programme", "S010, S020, S012", "J04, J12", "Three gym days and four running days that together fill the week",
  "Choose gym Mon/Wed/Fri and runs Tue/Thu/Sat/Sun; create both plans; read 26 weeks.",
  "At least a clear notice that no full rest day is left, with choices",
  "Training or a race is planned on 127 days in a row, 4 January to 10 May 2027. The only related notice needs a demanding session on every one of the next 7 days, which easy runs never satisfy.",
  "data/season-hybrid.tsv (production planners); rule read in source", "HybridCoordination.kt noEasierDay",
  "The rule counts demanding days and treats an easy run as an easier day; nothing counts days without training.",
  "More tiredness and less recovery for exactly the athlete the app is built for",
  "Count complete rest days across all sports; when none is left in 14 days, say so and offer to drop or merge a session. Keep it advice.", "S", "None", "High",
  "Automatically verified against production architecture")
f("COACH-02", "Running jumps to its highest week of the season less than two weeks before the last race", "Coaching quality issue", "Medium", "Both",
  "Race season planning", "S020, S021", "J12", "A race about four weeks after the previous one",
  "Season with halves on 9, 16 and 30 May and a HYROX on 26 June.",
  "After three races, running returns gradually and stays at or below the earlier peak",
  "Weekly running goes 24.0, 32.3, 43.1 km after the last half marathon. 43.1 km is above the earlier peak of 41.5 km and falls 6 to 12 days before the HYROX.",
  "data/season-hybrid.tsv weeks 22 to 25", "RaceSeasonPlanner.kt, OriginalTrainingPlanGenerator.kt",
  "The block after the bridge is generated with its own volume target; nothing limits it to the season's earlier peak or to the rise from the recovery weeks.",
  "More fatigue shortly before a race. Injury evidence is less clear: a 5,205-runner study links injuries to single runs longer than any in the past 30 days, which does not happen here, more than to weekly totals.", "Limit a post-race block to the earlier peak and to a bounded weekly rise from the bridge weeks; add a season test on week-to-week load.",
  "M", "None", "High", "Automatically verified against production architecture")
f("COACH-03", "Long preparations stop building about half-way", "Coaching quality issue", "Medium", "Both",
  "Running plan generation", "S020, S021", "J01", "25 km a week, four runs, longest run 10 km",
  "Generate 10K, half and marathon plans for 4, 8, 12, 16 and 24 weeks.",
  "A 24-week marathon plan prepares the runner further than a 16-week one",
  "Peak week and longest run are identical at 16 and 24 weeks: 45.2 km and 20.3 km for a marathon, 40.0 km and 16.0 km for a half, and 34.9 km and 13.3 km for a 10K from 12 weeks on.",
  "data/running-horizons.tsv", "OriginalTrainingPlanGenerator.kt volumeCap and longShare",
  "The busiest week is capped at 1.8 times the starting volume once, for the whole plan, and the long run at 45% of it. A plan rebuilt later from a newer baseline can go further, but nothing says so.",
  "A runner who starts early is held at a 20 km long run for a marathon", "Re-base the cap at each phase, or tell the athlete when a rebuild would let the plan grow; keep the weekly rise limits.",
  "M", "None", "High", "Automatically verified against production architecture")
f("COACH-04", "HYROX preparation reaches only 1.2 km of running inside a workout", "Coaching quality issue", "Low", "Both",
  "HYROX programme", "HYROX overview", "J13", "HYROX as a secondary race in a season with half marathons",
  "Same season, first HYROX, three gym days.", "Some practice nearer to alternating eight runs and stations before race day",
  "Runs inside workouts are 800 to 1,200 m; the last two full weeks have 800 m. No part simulation is planned, and the app does not say why.",
  "data/season-hybrid.tsv, column in-workout run", "HyroxProgramme.kt", "The last half marathon, its recovery and the easing rule leave no window for a larger workout.",
  "The athlete may arrive never having practised the race's main demand", "Say in the overview which kind of practice the calendar left out, and offer one longer run-and-station workout.",
  "S", "None", "Medium", "Automatically verified against production architecture")
f("DATA-01", "The planned-distance percentage counts runs from before the plan existed", "Confirmed defect", "Low", "Both",
  "Running progress", "S060", "J04", "A plan started or rebuilt after runs were recorded in the same week",
  "Restore a history with two runs this week; create a plan on Saturday; open Progress.",
  "Distance compared only with days the plan covers, or no percentage in the first week",
  "\"14.5 km of 17.2 km planned this week · 84%\" although none of the planned 17.2 km had been run",
  "Screenshot prog-2", "RunningWeek.kt PlannedDistance; DashboardAnalytics.plannedWeek",
  "All recorded running since Monday is divided by the planned runs left in a plan that began mid-week.",
  "A wrong impression that the week is nearly finished", "Count recorded distance from the plan's start date, or hide the percentage in a part week.",
  "S", "None", "High", "Interactively verified")
f("UI-01", "Some exercise pictures show shoes with marks that closely resemble a real brand's logo", "Confirmed defect", "Medium", "Both",
  "Exercise guides", "Exercise detail", "J17", "None", "Open Machine Row, Decline Bench Press, Banded Glute Bridge or Banded Row and look at the shoes.",
  "Original artwork with no third-party marks", "Four pictures have a clear curved tick on the shoe. Two more, Machine Chest Press and Split Jerk, have stripes or a letter shape worth checking. Several others have fainter shapes.",
  "data/illustration-review.csv; every one of 541 pictures viewed", "app/src/main/res/drawable-nodpi", "Generated artwork reproduced familiar shoe designs; earlier reviews looked at movement.",
  "A trademark question if the app is distributed widely", "Paint out the marks in the named files and check shoes in the artwork checklist. Take legal advice before a public launch if unsure.",
  "S", "Artwork editing", "High", "Interactively verified")
f("UI-02", "Lying Windshield Wipers shows stray selection brackets round the feet", "Confirmed defect", "Low", "Both",
  "Exercise guides", "Exercise detail", "J17", "None", "Open the exercise's picture.", "A clean picture", "White corner brackets are drawn round both feet in both positions.",
  "data/illustration-review.csv", "guide_lying_windshield_wipers.webp", "Left over from image editing", "Looks unfinished", "Repaint the picture.", "S", "Artwork editing", "High", "Interactively verified")
f("UI-03", "Three pictures leave out part of the movement", "Product improvement opportunity", "Low", "Both",
  "Exercise guides", "Exercise detail", "J17", "None", "Compare the picture with the written steps.", "Both ends of the movement are clear",
  "High Knees raises the same leg twice, Pop Squat does not show the jump, and Landmine Press cuts off the bar's pivot in the second position.",
  "data/illustration-review.csv", "app/src/main/res/drawable-nodpi", "Artwork choice", "A beginner relies on the text", "Correct when artwork is next edited.", "S", "Artwork editing", "High", "Interactively verified")
f("FUNC-01", "HYROX cannot be chosen as the first goal", "Missing capability", "Medium", "Both",
  "Onboarding, HYROX", "S005", "J13", "New installation", "Start the app and choose the race path.", "HYROX offered, since it is a supported competition",
  "The goal list offers 5K to marathon and General Fitness. HYROX is found later, by adding a race.",
  "Screenshots onb-05 to onb-08", "OnboardingView.java; shared goal form", "HYROX was added as a season race, not a profile goal.",
  "An athlete who installs the app for HYROX sees no sign that it is supported", "Offer HYROX in the first step and lead to the race form.", "M", "ARCH-01", "High", "Interactively verified")
f("UX-01", "With a goal and a history but no plan, Home does not offer to create one", "Usability issue", "Medium", "Both",
  "Home", "S010", "J04", "A restored or returning athlete with a goal and no plan", "Restore a backup without a plan; open Home.",
  "A clear next step: create the plan", "Home says \"No run planned… Your day, your choice\". The button is only on the Plan tab.",
  "Screenshot home-restored-1", "SharedHomeScreen.kt", "The empty state assumes rest rather than a missing plan.", "The athlete may think the app has nothing for them",
  "Show \"Create your running plan\" when a goal exists without a plan.", "S", "None", "High", "Interactively verified")
f("ARCH-01", "Android sets goals with an old Java view while iPhone uses the shared form", "Architectural debt", "Medium", "Both",
  "Onboarding, goal editing", "S005, S006, S007, S008", "J01", "None", "Compare the goal screens on both platforms.", "One shared form",
  "Android embeds a 1,208-line Java view with its own look, dates and validation.", "Screenshots onb-05 to onb-12", "OnboardingView.java; GoalFormScreen.kt",
  "Left from before the shared interface", "Double work, a dated look and a risk of different rules", "Use the shared form on Android and delete the Java view.", "L", "None", "High", "Interactively verified")
f("FUNC-02", "On Android, \"Create programme\" on the Strength tab opens the old six-week generator", "Confirmed defect", "High", "Android",
  "Strength programmes, HYROX, conditioning", "Strength tab, Gym programme", "J09, J13", "No gym programme yet",
  "Strength tab, Create programme, Create a gym programme.",
  "The current programme maker, as from Home and Calendar and as on iPhone",
  "A page offers \"Build or review programmes\" and \"Create a gym programme\" without saying how they differ. The second is the older generator: six weeks only, no HYROX stations, no conditioning, and no view of the race calendar. Home and Calendar open the newer one.",
  "Screenshots tmpl-1, wiz-1 to wiz-4", "GymProgrammeScreens.kt; StrengthCoordinator.previewGenerated; StrengthNavigation.kt \"gym\"",
  "Two generators exist. The Strength tab still links to the page of the first one; iPhone links only to the second.",
  "An athlete with a HYROX or several races can end up with a programme that ignores them, depending on which button they pressed",
  "Send every \"create\" button to the current generator. Keep old programmes readable, then retire the old generator.", "M", "ARCH-02", "High", "Interactively verified")
f("ARCH-02", "Two programme generators and two programme types are both live", "Architectural debt", "High", "Both",
  "Strength programmes", "Gym programme, builder, calendar, Home", "J09", "None", "Read the source.", "One generator, one stored programme type, one editor",
  "GymProgrammeGenerator (965 lines) and StrengthProgrammeGenerator (763 lines) have separate models, storage, editors and screens. Every screen that shows a planned session handles both, and mistakes such as FUNC-02 and NAV-01 follow.",
  "Source; line counts in ARCHITECTURE.md", "GymProgrammeGenerator.kt, StrengthProgrammeGenerator.kt, CoachUiState.kt",
  "The second was added beside the first and never replaced it.", "Defects return in one path after being fixed in the other; every new feature costs twice or misses one path",
  "Convert old programmes into the current type once, keep the originals for history, and delete the old generator and its screens.", "L", "Data migration and backup tests", "High", "Source inspected only", "Known debt, wider effect newly shown")
f("UX-02", "The weekly review says \"0 of 0 planned runs\" and \"Still learning\" after a normal training week", "Usability issue", "Low", "Both",
  "Weekly review", "Weekly review", "J20", "A week of recorded runs before a plan existed", "Open Progress, Weekly coaching review.",
  "A review of the four runs done, or a plain statement that there was no plan that week",
  "\"Still learning your training\", \"0 of 0 planned runs completed\", \"More recorded training will help\" although 35.1 km and 104 earlier runs are recorded.",
  "Screenshot weekly-1", "WeeklyReviewData.kt headline; SharedWeeklyReviewContent.kt:73", "The headline counts completed planned runs, not recorded ones.",
  "The athlete doubts that the app has their data", "When no run was planned, say \"No plan that week\" and describe the recorded training.", "S", "None", "High", "Interactively verified")
f("UX-03", "The same action has many names", "Usability issue", "Medium", "Both", "Strength, programmes", "Home, Strength, Calendar, Plan", "J08, J09, J10", "None",
  "Compare the buttons that record a past gym workout or make a programme.", "One name for one action", "Seven labels for recording a past gym workout and six for making a programme. \"Gym\", \"strength\", \"workout\" and \"session\" are mixed.",
  "ENTRY_POINTS.md", "SharedHomeScreen.kt, SharedStrengthTodayScreen.kt, StrengthInsights.kt, SharedActivityCalendarScreen.kt, SharedTrainingPlanScreen.kt",
  "Labels were written release by release.", "Athletes cannot tell whether two buttons do the same thing", "Agree a short word list and apply it everywhere; keep the shortcuts.", "S", "None", "High", "Interactively verified")
f("UX-04", "Gym Now offers four ways to begin a workout before anything useful is shown", "Usability issue", "Low", "Both", "Gym Now", "Gym Now", "J08", "None",
  "Open Gym Now.", "The likeliest choice first, with similar ones joined", "Start open workout, Start planned workout, Design a workout for me, Quick workout, Build a workout, favourites and repeat. \"Design a workout for me\" and \"Quick workout\" sound the same.",
  "Screenshots gymnow-1 to gymnow-3", "SharedGymNowScreen.kt", "Each release added its own entry.", "A slower start in the gym", "Join the two generated choices, and hide the planned choice when no programme exists.", "S", "None", "High", "Interactively verified")
f("COACH-05", "Programmes largely ignore longer session lengths", "Coaching quality issue", "High", "Both",
  "Strength programmes", "Programme wizard, preview", "J10", "Asking for 45 minutes or more",
  "Generate a 12-week programme, three days a week, for 20, 45, 60 and 90 minutes, three levels and three equipment sets.",
  "Workouts close to the time asked for, or a clear statement that they will be shorter",
  "Mean planned time in minutes when 45, 60 or 90 are asked for: beginners 21 to 23 every time; intermediates 41 to 49; experienced 42 to 55. In the app, 45 minutes gave workouts of 14 and 15 minutes.",
  "data/programme-duration.tsv; screenshot gprev-3", "StrengthProgrammeGenerator.kt lines 168 to 270",
  "The number of exercises is fixed by level and goal. The time asked for can only remove sets; nothing adds work, warm-up or optional exercises to fill it.",
  "The first programme looks broken to a beginner who asked for 45 minutes, and an experienced athlete is under-served",
  "Fill towards the asked time within safe weekly sets for the level (more exercises, warm-up, longer rest, optional conditioning), and say plainly when the app chooses to stay shorter.",
  "M", "ARCH-02", "High", "Automatically verified against production architecture")
f("UX-05", "A goal lift that cannot be programmed is mentioned only behind \"Why this programme?\"", "Usability issue", "Medium", "Both",
  "Strength goals, programmes", "Programme preview", "J11", "A squat goal and no barbell chosen in the form",
  "Generate a preview without opening the equipment list.", "A visible warning before activation, and equipment already filled in from what the athlete has used",
  "The form starts at \"Available equipment · 0 capabilities\" although the history is full of barbell work. The preview then leaves out Back Squat; the note is inside a closed section.",
  "Screenshots pref-4, gprev-1 to gprev-3, gprev-why", "SharedStrengthGenerationScreen.kt", "Equipment is not carried over from recorded training, and trade-offs are treated as detail.",
  "An athlete can activate 12 weeks that never train their goal", "Suggest equipment from recent workouts, and show a missing goal lift at the top of the preview with one button to fix it. Rename \"capabilities\".", "S", "None", "High", "Interactively verified")
f("ACC-01", "Goal set-up rows on Android are slightly under the 48 dp touch size", "Accessibility issue", "Low", "Android", "Onboarding", "S005, S006", "J01", "None",
  "Measure clickable rows in the captured page trees.", "At least 48 dp", "The goal, approach and race rows are 46 dp high. Other measured controls meet the size, apart from rows cut off by the page edge.",
  "Page trees of onb-05 to onb-08; 938 controls on 100 captured pages measured", "OnboardingView.java", "The old Java view sets its own padding.", "Slightly harder to hit", "Goes away with ARCH-01.", "S", "ARCH-01", "High", "Interactively verified")
f("NAV-01", "Opening a planned gym workout from Calendar gives an empty past-workout form", "Confirmed defect", "High", "Android",
  "Calendar, Plan, strength programmes", "S033, S130, S146", "J10, J19", "A programme from the current generator is active",
  "Calendar, Month, Monday 28 December, tap \"Full body 1 · programmed strength · Planned\".",
  "The planned workout, with its exercises and Start",
  "The \"Log strength workout\" form opens, dated today and showing Back Squat, which is not in the programme. The planned exercises and Start are not offered.",
  "Screenshots cal-day and nav01-result", "app/.../navigation/RunningNavigation.kt lines 202 to 206 and 238 to 239",
  "Android looks for the session only in the old generator's programme. That is empty when a current programme is active, so it falls back to the form. The iPhone route checks both. Calendar was walked; Plan uses the same source and was read only.",
  "An athlete cannot start their plan from the calendar, and may log the wrong workout on the wrong day",
  "Use one shared route for planned strength on both platforms, look in both programmes, and add a test for each. Fall back to the form only for a past day with no plan.",
  "S", "None", "High", "Interactively verified")
f("NAV-02", "Every page is titled \"Race Day Dreams\"", "Usability issue", "Low", "Both", "Navigation", "Most sub-pages", "All", "None",
  "Open any sub-page and read the top bar.", "The page's own name in the bar", "The bar says \"Race Day Dreams\" on all captured pages. The page's name is inside the scrolling content, so it disappears.",
  "All captured page trees", "Shared app bar", "The bar was designed for the five tabs.", "Harder to know where you are, for screen-reader users above all", "Show the page name in the bar on sub-pages.", "S", "None", "High", "Interactively verified")
f("NAV-03", "Calendar opens on past training, not the coming days", "Usability issue", "Low", "Both", "Calendar", "S030", "J19", "First opening",
  "Open Calendar.", "Today and what is planned next", "The first view is a list of recorded training, titled \"Recorded runs · list view\" while it also lists gym work. Planned days need Week or Month.",
  "Screenshots cal-a, cal-month", "SharedActivityCalendarScreen.kt", "The list view began as a run history.", "The plan seems missing", "Open on Week, or start the list at today. Correct the title.", "S", "None", "High", "Interactively verified")
f("NAV-04", "\"Open session\" on the Strength tab opens the whole programme, not the session", "Usability issue", "Medium", "Android",
  "Strength tab", "S110, S140, S146", "J10", "An active programme", "Strength, tap \"Open session\" under \"Next strength session\".",
  "The next session, with its exercises and Start", "The Gym programme page opens at the top: revision, trade-offs and blocks. The athlete must scroll and find the session again.",
  "Screenshots str-prog-1, sess-1, sess-2", "StrengthInsights.kt line 626", "The card links to the programme page", "Two or more extra steps before each planned workout", "Link straight to the session.", "S", "NAV-01", "High", "Interactively verified")
f("ACC-02", "Form errors are not marked on the field", "Accessibility issue", "Medium", "Both",
  "All forms", "S003, S041, S100, S124 to S126, S130, S155, S161", "J09, J11, J26", "None", "Search production code for fields that mark an error.",
  "The field in error is marked and its message is read with it",
  "Of 40 text fields in shared and Android code, one uses the error state. Elsewhere the message is separate text, or the save button simply stays off.",
  "Source search on the baseline", "sharedUi/src/commonMain and app/src/main", "No shared form field exists, so each form does its own.",
  "A screen-reader user is not told which field is wrong", "One shared field with label, unit, supporting text and error state; move forms to it in stages.", "M", "None", "High", "Source inspected only")
f("NAV-05", "Opening a recorded gym workout from Plan gives an empty form for that day", "Confirmed defect", "Medium", "Android",
  "Plan", "S020, S130, S133", "J09, J16", "A gym workout recorded this week", "Plan, This week, tap \"Strength · 55 min · Recorded · View strength\".",
  "The recorded workout", "\"Planned strength · 21 December 2026. Log what you actually did\" with an empty Back Squat form", "Screenshots plan-1, plan-2",
  "app/.../navigation/RunningNavigation.kt lines 238 to 239", "The route has only a date, so it cannot tell a recorded day from a planned one.",
  "The workout seems lost, and saving the form would record it twice", "Pass the workout's identity; open its detail page.", "S", "NAV-01", "High", "Interactively verified")
f("UX-06", "Home counts down to a B race before the main race", "Usability issue", "Low", "Both", "Home, races", "S010", "J12", "Several races with priorities",
  "Enter a B race on 9 May and the main race on 16 May; open Home.", "The main race first, or both", "The large countdown shows the B race; the main race is a small line below.", "Screenshots home-1, home-plan-3", "SharedHomeScreen.kt",
  "The nearest race is chosen, whatever its importance", "The season's focus is unclear", "Count down to the main race and name the next one.", "S", "None", "Medium", "Interactively verified")
f("UX-07", "Wording on easy and first runs does not match the run", "Usability issue", "Low", "Both", "Running plan", "S010, S023", "J01", "A generated plan",
  "Open an easy run with strides, and a new runner's first long run.", "Words that fit the run", "An easy run says \"Take care with today's intensity\". A 0.4 km part contains six 20-second strides with walking back. A first \"Long run\" is 15 minutes.",
  "Screenshots planned-1, planned-3, empty-home-1", "Shared workout presentation", "One label for each kind of run, whatever its size", "Small loss of trust in the coach", "Show the warning only on hard days; describe strides by count; call a short first run by its purpose.", "S", "None", "High", "Interactively verified")
f("UI-04", "Dates are entered in three different ways", "Usability issue", "Low", "Android", "Forms", "S009, S041, S141", "J10, J12", "None", "Set a date in onboarding, in a new race and in a programme.",
  "The same date picker", "Onboarding opens a calendar. A race date was typed as year-month-day in the 0.35 picture. The programme start is typed as day/month/year.", "Screenshots onb-08, pref-1; earlier picture hyrox-0.35/10-race-goal", "Several forms", "Each form was made separately", "Avoidable typing and mistakes", "Use one shared date field with a picker.", "S", "ACC-02", "Medium", "Partially verified")
f("UI-05", "Page headers and main buttons differ on strength pages", "Usability issue", "Low", "Both", "Strength programmes, live workout", "S114, S127, S140, S144", "J07, J10", "None", "Compare the programme and workout pages.",
  "One header and one button colour", "Several pages show the bar's arrow and a second \"Back\" link. The main button is teal on the active programme and on favourites, and purple elsewhere. One block name starts in lower case.", "Screenshots gen-1, bld-1, gprev-1, sess-1", "Shared strength screens", "Pages from different releases", "Looks unfinished", "One page header and one primary button per sport.", "S", "ARCH-02", "High", "Interactively verified")
f("ACC-03", "Restoring a backup shows a bar without words", "Accessibility issue", "Low", "Android", "Backup", "S197", "J21", "A large backup", "Restore a five-year backup.", "\"Restoring your backup\" in text, announced", "A thin moving line at the top; the buttons turn grey.", "Screenshot restore-result", "Settings, data section", "Progress has no label", "It can look stuck", "Add text and an announcement.", "S", "None", "Medium", "Interactively verified")
f("INT-01", "Runs inside mixed workouts have no GPS", "Missing capability", "Medium", "Both", "Mixed workouts, HYROX", "S117", "J13", "None", "Do a run part outdoors.", "Optional measured distance", "The run is timed and its distance is the target or what the athlete types.", "Baseline source and 0.35 documentation", "GymExecutionEngine, RunRecordingService",
  "The run recorder and the live workout are separate, each with its own state and recovery", "Paces after a station rest on typed distances", "Possible later: let a run part borrow the recorder's distance only, leaving the workout in charge. Needs battery and locked-screen proof on a phone first.", "L", "Phone checks", "High", "Source inspected only", "Known")
f("COACH-06", "Few pulling choices for beginners without equipment, and 22 exercises without a substitute", "Coaching quality issue", "Medium", "Both", "Catalogue, Gym Now", "S112, S113, S160", "J07, J17", "Bodyweight only", "Check the catalogue for beginner pulls and for substitutes.",
  "A pull in every full-body plan, and a swap for each exercise", "A bodyweight beginner's day has Alternating Superman where a pull should be. 22 of 511 selectable exercises offer no substitute.", "data/exercise-catalogue.tsv; screenshot str-prog-2", "Exercise catalogue", "Pulling needs something to hold", "Unbalanced training for home beginners", "Add a towel or table row, a band row and a prone pull, and fill the 22 gaps.", "S", "None", "High", "Automatically verified against production architecture", "Known")
f("REL-01", "Health connections have not been proven on phones", "Physical-device validation requirement", "High", "Both", "Health", "S102, S192", "J24", "A phone with Health Connect or Apple Health", "Import runs, sleep and weight; deny, allow and remove access.", "Correct imports without duplicates",
  "USER-BUG-001 (imports failing on the owner's Galaxy S24) stays open. Later fixes passed only tests with stand-in providers. Apple Health also needs a signed build.", "Existing tests; no phone in this audit", "sharedHealth", "No device here", "The most personal data path is unproven", "Do checks 2 to 6 of the device checklist and keep a diagnostics file.", "S", "Owner's phone", "High", "Blocked by environment or device limitations", "Known")
f("REL-02", "Recording, timers, notifications, widgets and battery have not been proven on phones", "Physical-device validation requirement", "High", "Both", "Recording, live workouts, widgets", "S064, S114, S204, S210, S221, S222", "J05, J07, J20, J22", "A phone", "Follow the device checklist.", "Correct behaviour with the screen locked and the app in the background",
  "Emulator and simulator runs pass. Samsung battery rules, calls, long runs and Android 17 are untested.", "Runs 51845454344 and 51845454330", "Platform code", "No device here", "A lost long run is the worst failure this app could have", "Do checks 7, 8 and 12 to 16 of the device checklist.", "M", "Owner's phone", "High", "Blocked by environment or device limitations", "Known")
f("REL-03", "Three tests or runs fail now and then for unknown reasons", "Probable defect requiring further verification", "Medium", "Both", "Release checks", "None", "J05", "None", "Look at past release runs.", "Same result each time",
  "Android 15 representativeRunIsCaptured, the iPhone recording test and one Compose crash on Android 9 have each failed and then passed unchanged.", "Release records for 0.33 to 0.35", "GpsRunDetailTest and iPhone UI tests", "Unknown; timing on slow test machines is likely", "Slower releases, and a real fault could hide", "Capture logs and a screen recording at the next failure; do not mute the tests.", "M", "None", "Medium", "Verified using applicable prior evidence", "Known")
f("ARCH-03", "Some storage rules exist twice, in Java and in shared code", "Architectural debt", "Medium", "Android", "Strength programmes, backup", "None", "J10, J21", "None", "Compare Android repositories with shared storage.", "One implementation",
  "Strength programme storage and backup checking still have Java versions beside the shared ones. 13,025 lines of Java remain.", "ARCHITECTURE.md; register items TD-01 to TD-04", "app/.../data", "The move to shared code is unfinished", "Each storage change is made and tested twice", "Move one repository at a time, behind the existing upgrade fixture.", "L", "None", "High", "Source inspected only", "Known")
f("ARCH-04", "The Gym Now coordinator does too much", "Architectural debt", "Medium", "Both", "Gym Now, live workouts", "S111 to S122", "J07, J08", "None", "Measure the file.", "Separate parts for choosing, running and saving", "2,824 lines and 156 functions, 109 of them public", "Line and function count on the baseline", "SharedGymNowCoordinator.kt", "Each release added to it", "Changes are slow to review and easy to get wrong", "Split into suggestion, live workout and templates, with no change in behaviour.", "M", "None", "High", "Source inspected only")
f("ARCH-05", "Unused entry points remain", "Architectural debt", "Low", "Android", "None", "S134, S223", "None", "None", "Search for callers.", "No dead pages", "The old MainActivity is never started and the strength/history route is never called. About 40 functions are unused.", "Source search; register item TD-07", "app/.../ui/MainActivity", "Left from earlier designs", "Noise for maintainers", "Remove after one release with a check.", "S", "None", "High", "Source inspected only", "Known")
f("SEC-01", "The serialization library has a low-rated known weakness", "Security or privacy issue", "Low", "Both", "Backup", "None", "J21", "None", "Check versions against public advisories.", "No known advisories", "kotlinx.serialization 1.7.3 is named in CVE-2026-135271 (3.7, low). The fix needs Kotlin 2.4. The Android release list check found nothing else.", "data/dependency-vulnerabilities.csv; 0.31 register", "gradle/libs.versions.toml", "Waiting for a compiler upgrade", "Low: files come from the athlete", "Upgrade Kotlin and the library together in a maintenance release.", "M", "None", "Medium", "Verified using applicable prior evidence", "Known")
f("FUNC-03", "No watch app, workout videos or store listing", "Missing capability", "Informational", "Both", "Product", "None", "None", "None", "Compare with other products.", "A decision by the owner", "Rivals offer these; this app does not. The iPhone build is unsigned.", "COMPETITORS.md", "None", "Scope so far", "Limits who can use the app", "Decide after the fixes below; none is needed for the owner's own training.", "L", "Owner decision", "High", "Source inspected only", "Known")
f("ACC-04", "Two labels are cut off at the largest text size", "Accessibility issue", "Low", "Both", "Calendar, Progress", "S030, S032, S090", "J26", "Text at 200%", "Open Calendar, Month, and Progress.",
  "Whole words, or a row that wraps", "\"Month\" reads \"Mont\" and the \"Strength\" tab of Progress reads \"Strengt\" at the edge.", "Screenshots big-cal-1, big-prog-1", "Shared segmented control and tab row", "Fixed widths", "Small; the words can be guessed and are read out in full", "Let the row scroll or stack at large text.", "S", "None", "High", "Interactively verified")
