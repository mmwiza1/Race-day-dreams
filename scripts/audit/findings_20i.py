# Checkpoint 20I. Executed by findings.py after findings_data.py, so f() and ALL are in scope.
# change() keeps the earlier value of every field it replaces; new() adds a finding found by using the app.
CHANGES = []
def change(id, reason, **new):
    x = next(x for x in ALL if x["id"] == id)
    for k, v in new.items():
        assert k in FIELDS and x[k] != v, (id, k)
        CHANGES.append(dict(id=id, field=k, before=x[k], after=v, reason=reason)); x[k] = v
SEEN = "Interactively verified"

f("FUNC-04", "On iPhone, a HYROX practice workout can never be started from Practice", "Confirmed defect", "High", "Both", "HYROX", "S049 S124 S117", "J13",
  "A HYROX race is set up", "HYROX > Practice > Review this workout", "The planned workout opens and can be started",
  "iPhone: the builder shows a turning circle for ever; every control and \"Start this workout\" stay switched off. Seen in three separate runs. Android: the first press only answers \"Wait a moment and try again.\"",
  "Pictures hx-review and hx-live (iPhone, runs 51945096031 and 51945668528); hx-review (Android, run 51945096031)",
  "SharedGymNowCoordinator.kt:93; IosScreens.kt:562; SharedGymWorkoutBuilderScreen.kt:90 and 209; GymNowViewModel.kt:59",
  "The gym state starts as loading and only the Gym Now page refreshes it. Practice opens the builder without that refresh. The existing test refreshes first, so it passes.",
  "The main training feature of 0.35 ends in a dead page on iPhone.", "Refresh when the builder opens on both platforms; add a test that starts from Practice with a new coordinator.", "S", "None", "High", SEEN)
f("FUNC-05", "On iPhone, the widget settings are drawn on top of each other and cannot be used", "Confirmed defect", "High", "iPhone", "Widgets", "S202 S203", "J22",
  "None", "Settings > Widgets", "A list of setups, a preview and an editor",
  "All texts, rows and buttons share one spot. The page does not scroll. Only \"Restore standard settings\" can be pressed, so no setup can be made or changed.",
  "Pictures widgets and widget-setup in four iPhone runs", "AppleWidgetScreens.kt:33 and 109; IosShell.kt:747",
  "The page puts its parts straight into a box that stacks them. Android wraps the same parts in a scrolling page.",
  "Widget choice, a feature of 0.31, does not work on iPhone.", "Wrap both pages in the shared scrolling page; add a layout test that presses each row.", "S", "None", "High", SEEN)
f("UX-08", "On iPhone, choosing \"Train for a race\" leads to an empty Plan page and a form set to general fitness", "Usability issue", "High", "iPhone", "Onboarding", "S001 S005 S006 S007 S008 S020", "J01",
  "First start", "Train for a race > Edit goal and routine", "The guided steps Android has: goal, approach, week, verdict",
  "The Plan page says \"Your next chapter\". One long form opens on General Fitness / Zone 2. Race name and date appear only after a distance is picked. There are no steps and no verdict on whether the time is enough. An unsaved form is empty after a restart.",
  "Pictures i-race-landing, i-goalform, start-hybrid (iPhone 17 and iPhone SE)", "AppleRunningPlan.kt:96", "iPhone has its own older form instead of the shared steps.",
  "A new runner's first minute on iPhone does not match their answer.", "Use the shared goal steps on iPhone and carry the first choice into them.", "M", "ARCH-01", "High", SEEN)
f("FUNC-06", "On iPhone, there is no page that lists the sessions of the active strength programme", "Missing capability", "Medium", "iPhone", "Strength programmes", "S140 S146", "J10",
  "An active strength programme", "Strength > Gym programme", "Blocks, dates and sessions, as on Android",
  "The page shows only a line about \"Preserved programme identity\" and \"Stop programming\", above drafts and templates.",
  "Pictures prog-current (iPhone); prog-active (Android)", "SharedAuthoredProgrammeScreens.kt is used only by Android; IosScreens.kt:415", "The shared overview was never connected on iPhone.",
  "An iPhone user cannot read their own programme after activating it, beyond the next session.", "Open the shared overview on iPhone.", "S", "None", "High", SEEN)
f("PRIV-01", "On iPhone, the app has no way to delete all its data", "Security or privacy issue", "Medium", "iPhone", "Settings", "S200", "J21",
  "None", "Look for Delete local app data in Settings", "The same control as Android", "It does not exist. The only way is to remove the app.",
  "All iPhone Settings pictures; source", "AppleAppHost.kt:191", "Not built for iPhone.", "Weaker control over personal health and location data than on Android.", "Add the same confirmed deletion on iPhone.", "S", "None", "High", SEEN)
f("PRIV-02", "The Android delete message leaves out much of what is deleted, and nothing says it worked", "Confirmed defect", "Low", "Android", "Settings", "S200", "J21",
  "Data present", "Settings > Delete local app data > Delete", "A full list first and a clear result after",
  "The message names profile, goals, activities, results, shoes and drafts, but not gym workouts, programmes, climbs, weight or health readings, which are deleted too. Afterwards Settings stays open with no message.",
  "Pictures data-delete-ask, deleted, deleted-restart", "CoachActivity.kt:398", "The text was not extended with the features.", "People may lose more than they expected.", "Name every kind of data; colour Delete as a warning; return to the first page.", "S", "None", "High", SEEN)
f("DOC-01", "On iPhone, \"Privacy, safety and licences\" has no safety advice", "Confirmed defect", "Medium", "iPhone", "Settings", "S201", "All",
  "None", "Settings > Privacy, safety and licences", "The fitness guidance and advice to stop with chest pain that Android shows", "Only privacy and licences are shown.",
  "Pictures set-privacy on both platforms", "SettingsScreen.kt:245 is Android only", "The text was written in the Android page.", "Health safety advice is missing where the page promises it.", "Move the text to shared code and show it on both.", "S", "None", "High", SEEN)
f("NAV-06", "The Plan tab ignores an active strength programme when there is no running plan", "Confirmed defect", "Medium", "Both", "Plan", "S020", "J10",
  "Active strength programme, no running plan", "Open Plan", "The week's planned gym sessions", "\"Your next chapter\" and \"Generate my programme\", as if nothing were planned.",
  "Picture plan-active on both platforms", "SharedTrainingPlanScreen.kt:65", "The page looks only for a running plan before it draws the week.", "Strength-only athletes have a tab that seems empty and offers a running plan.", "Draw the week when either kind of programme is active.", "S", "None", "High", SEEN)
f("NAV-07", "Finished workouts open from some lists and not from others", "Usability issue", "Medium", "Both", "Calendar, Plan", "S020 S030 S031 S033", "J09 J16",
  "Recorded runs and strength workouts", "Press a finished workout in Calendar (list, week, day), then in Plan", "Every finished workout opens",
  "In Calendar runs open and strength workouts do not. In Plan it is the reverse. The Calendar list also puts the last 20 strength workouts before all runs, under the heading \"Recorded runs\".",
  "Pictures cal-list, cal-week, plan-made on both platforms", "SharedActivityHistoryScreen.kt:107", "Rows were added for each sport separately.", "People press rows that do nothing and cannot find a workout by date.", "One row component that always opens the workout, in date order, under \"Recorded workouts\".", "S", "NAV-05", "High", SEEN)
f("DATA-02", "Goal pages say effort was not recorded when repetitions in reserve were logged", "Confirmed defect", "Low", "Both", "Strength goals", "S154", "J11",
  "Sets logged with repetitions in reserve", "Strength > Goals > a goal", "The effort, as Progress shows it", "\"Effort: Not recorded. Recording it helps the app judge your next step\", while Progress shows RPE 8 for 27 of 27 sets.",
  "Pictures goal and strength-progress", "SharedStrengthGoals.kt:601; StrengthReport.kt:491", "The page reads one field; coaching reads both.", "The message is untrue. Coaching itself is not affected.", "Use the same effort value as Progress.", "S", "None", "High", SEEN)
f("UI-06", "Saving an empty historical personal best shows a programming message", "Confirmed defect", "Low", "Android", "Personal bests", "S152", "J09",
  "None", "Personal bests > Add historical PB > Save", "\"Choose an exercise.\", as on iPhone", "The raw text \"empty String\" is shown.", "Picture pb-form-invalid on both platforms", "StrengthScreens.kt:193", "The older form shows the exception's own text.", "Looks broken and does not say what to do.", "Use the shared form Android already has the parts for.", "S", "ACC-02", "High", SEEN)
f("UI-07", "Fixed links and doubled controls crowd the iPhone gym pages", "Usability issue", "Medium", "iPhone", "Gym Now, exercises", "S111 S114 S124 S128 S162", "J07 J17",
  "None", "Strength > Gym now; start a workout; scroll", "The workout uses the page",
  "Five links stay fixed at the top of Gym now, the builder and the live workout: about 125 points, 200 on an iPhone SE. Boxes scroll under them. Exercise pages have two back controls, and the last tab reads \"Progres\". The exercise picker writes each name twice.",
  "Pictures gymnow, live, build, start-gym (iPhone SE), ex-overview, choose-exercise", "AppleStrengthProgrammes.kt:117", "The iPhone page adds its own link row above shared pages that already have headers.", "Less than two thirds of the page is left for logging sets.", "Remove the link row from working pages; keep one back control; show muscle and equipment in the picker.", "S", "None", "High", SEEN)
f("UI-08", "Choice chips touch each other when they wrap, and some words break in the middle", "Usability issue", "Low", "Both", "Forms", "S011 S041 S064 S124 S171", "J15",
  "None", "Open the check-in, the race form or a paused run", "Clear gaps and whole words",
  "Rows of chips have no space between them. Radio circles touch their labels. \"Pace unavailable\" and \"Bouldering session\" break inside a word.",
  "Pictures race-form, checkin, run-paused, climb-live-empty", "Several FlowRow uses without vertical spacing", "Spacing is set at each place.", "Looks unfinished; easier to press the wrong chip.", "One chip group and one value box with the spacing built in.", "S", "None", "High", SEEN)
f("UX-09", "Messages and buttons appear when there is nothing to act on", "Usability issue", "Low", "Both", "Home, recovery, run detail", "S010 S012 S080 S157", "J05 J16",
  "Normal history", "Read Home, Weekly review, Recovery and a run entered by hand", "Only what applies",
  "\"Today's demanding running may feel harder\" on an easy day or a day without a run; \"Keep my current programme\" and \"Keep original plan\" with neither; \"What does this score mean?\" with no score; \"View recorded route\" on a run entered by hand; \"Short warm-up, 0 min\".",
  "Pictures home-planned, weekly, gym-recovery, run-detail, open-live", "SharedHomeScreen.kt:470; SharedTrainingRecoveryContent.kt:86; AppleHistoryScreen.kt:217", "Texts are not tied to the state they describe.", "Advice becomes easier to ignore.", "Show each only when its condition holds.", "S", "None", "High", SEEN)
f("UX-10", "Internal words reach the athlete", "Usability issue", "Low", "Both", "All", "S080 S091 S140 S141 S161", "All",
  "None", "Read programme, personal best, run detail and storage pages", "Plain words",
  "\"Preserved programme identity\", \"Validate and replace\", \"canonical catalogue\", \"Generate saved preview\", \"0 capabilities\", \"retained PB\", \"Evidence channels\", \"removal provenance\", \"Splits have not been invented\".",
  "Pictures prog-current, custom, running-pbs, run-detail, storage", "Shared screen texts", "Design terms were used as labels.", "Harder to understand for new users.", "Replace them using one word list.", "S", "UX-03", "High", SEEN)
f("UX-11", "Programme forms ignore what the app already knows", "Usability issue", "Medium", "Both", "Strength programmes", "S111 S141", "J10",
  "78 recorded strength workouts with a barbell", "Create a programme, or Design a workout", "Level and equipment suggested from history",
  "The programme form starts at Beginner with no equipment. Gym Now starts with body weight only. Nothing says why.", "Pictures gen-form, old-form, design", "GymProgramme.kt; builder defaults", "Fixed defaults.", "An experienced athlete who presses on gets a beginner's 14-minute body-weight workout.", "Suggest level and equipment from recent workouts, and show that they were suggested.", "S", "ARCH-02", "High", SEEN)
f("UX-12", "A past run can be linked to a planned session on an unrelated day", "Usability issue", "Low", "Both", "Run detail", "S085", "J05",
  "Unlinked planned runs in the last weeks", "Run detail > link to plan", "Sessions near the run's date", "Any of the last 14 unlinked sessions is offered, including one two days after the run.", "Picture run-link", "SharedRunDetailSections.kt:307", "The list is taken from today, not from the run.", "Wrong links distort plan completion.", "Offer sessions within a day or two of the run first.", "S", "None", "High", SEEN)
f("UI-09", "The iPhone Plan page repeats \"Optional movement support\" 14 times", "Usability issue", "Low", "iPhone", "Plan", "S020", "J01",
  "A running plan", "Open Plan and scroll", "One card, as on Android", "Fourteen links fill more than two screens before Programme details.", "Picture plan-made on both platforms", "iPhone plan page", "Links are drawn for each session.", "Important controls are far down.", "Use the Android card.", "S", "None", "High", SEEN)
f("UI-10", "iPhone shows dates, pace and distance in several styles", "Usability issue", "Low", "iPhone", "All", "S030 S080 S092 S141", "All",
  "None", "Compare Home, Calendar list, a date button and run detail", "One style", "\"26 Dec 2026\", \"Dec 26, 2026\", \"21/11/2026\" and \"26/12/2026\"; pace as 0:05:49/km and 5:49/km; 14.52 km where Android shows 14.5.", "Pictures home-new, cal-list, run-detail, trends, prog-wizard", "Separate formatters", "Each page formats for itself.", "Looks inconsistent; dates can be misread.", "One formatter for each kind of value.", "S", "None", "High", SEEN)

f("FUNC-07", "On iPhone, a planned run cannot be moved, skipped or logged by hand", "Missing capability", "Medium", "iPhone", "Running plan", "S023 S024 S147", "J06 J19",
  "A running plan", "Home > View workout", "\"Move or skip this session\", a form for what was done, and linking, as on Android", "The page has only Start, preparation and the steps. Both steps of an easy run are called \"Run\".",
  "Pictures workout and choose-run (iPhone); workout and record-run (Android)", "SharedPlannedWorkoutScreen.kt is used only by Android; nothing in iosMain calls changeWorkout()", "iPhone has its own, shorter page.",
  "Missing a day cannot be put right on iPhone, so the plan stays wrong.", "Use the shared page on iPhone.", "S", "None", "High", SEEN)
f("NAV-08", "The Strength tab does not mention an unfinished workout", "Usability issue", "Low", "Both", "Strength", "S110 S114", "J20",
  "A workout started and the app closed", "Open the Strength tab", "A way back to the workout", "Only Home shows \"Unfinished workout\". Strength shows its normal page.",
  "Pictures recover-home and recover-strength on both platforms", "Strength page", "The card was built for Home only.", "Someone who opens Strength may think the workout is lost.", "Show the same card on Strength.", "S", "None", "High", SEEN)
f("ACC-05", "On Android, the boxes for weight and repetitions have no name for a screen reader while empty", "Accessibility issue", "Medium", "Android", "Strength logging", "S114 S130", "J07 J09 J26",
  "A live or past workout", "Read the page's accessibility tree", "\"Weight\" and \"Repetitions\"", "The box is reported without text or description, and Android's own tool marks it as not accessible. When filled, only the number is there.",
  "Tree in the last6 walk log, run 51948764204; picture live-empty-tap", "StrengthSetTable.kt, CellField", "Android gets the name as text, which the box's own empty value replaces. iPhone gets a description and is correct.",
  "Someone using TalkBack cannot tell which box is which. TalkBack itself was not run.", "Give the box a description on Android too, and check it with TalkBack.", "S", "None", "High", SEEN)
f("ACC-06", "On iPhone, many rows are read as plain text beside a button without a name", "Accessibility issue", "Medium", "iPhone", "Settings, Strength, Progress, Home", "S010 S090 S110 S190", "J26",
  "None", "Run Apple's accessibility audit and read the page tree", "Each row is one named button", "Apple's audit reports elements without a description on 104 of 569 audited pictures. In Settings, Widgets and Training words appear as text, with a separate button that has no name.",
  "data/a11y-20i.json; tree of the settings picture", "SharedActionGroups.kt:56", "The row joins its texts inside the button instead of on it, so iPhone sees two things.",
  "VoiceOver users hear text that does not sound pressable. VoiceOver itself was not run.", "Join the texts on the button itself; test the tree on iPhone.", "S", "None", "Medium", SEEN)

f("DATA-03", "On Android, any positive body weight is accepted, and a measurement is deleted without a question", "Usability issue", "Low", "Android", "Body weight", "S100", "J24",
  "None", "Add 900 kg; press Delete beside a measurement", "A check for unlikely values and a question before deleting, as elsewhere in the app", "The form only refuses zero, negative numbers and text. Delete acts at once.",
  "Read in the source; not pressed, because the walker did not reach the form", "ReviewAndWeightScreens.kt:84 and :87", "An older page from before the shared form rules.",
  "A slip spoils the weight chart and the healthy range until it is noticed.", "Ask when a weight is far from the last one or outside 30 to 300 kg; ask before deleting.", "S", "None", "Medium", "Source inspected only")

RUNS = "Checkpoint 20I used the app itself"
change("UX-02", RUNS + ": Home shows the same untrue message after 26 weeks and after five years of training, on both platforms.", severity="Medium",
  title="Home and the weekly review say \"Still learning your training\" however much is recorded, unless there is a running plan",
  screens="Home, Weekly review", evidence="Screenshot weekly-1; 20I pictures weekly, years-home and home-active on both platforms",
  source="HomeCoachingSummary.kt:27; WeeklyReviewData.kt:30")
change("ARCH-02", RUNS + ": the same person and answers were given to both builders on Android.", status="Interactively verified",
  evidence="Line counts in ARCHITECTURE.md; 20I pictures old-preview and prog-exercise: the older builder gives 6 to 7 exercises with 2 to 3 sets, the current one 4 exercises with 1 set (14 minutes), for the same beginner, body weight, 45 minutes")
change("FUNC-02", RUNS + ": two more entry points open the older builder.", screens="S010, S020, S110, S140",
  actual="Gym programme offers \"Build or review programmes\" and \"Create a gym programme\" without saying how they differ. The second is the older generator: six weeks, no stations, no conditioning. For a strength-only athlete, the main button on Home and the whole Plan tab also lead to it. iPhone always uses the current generator.",
  evidence="Screenshots tmpl-1, wiz-1 to wiz-4; 20I pictures start-gym, plan-empty, old-form, old-preview")
change("COACH-05", RUNS + ": Gym Now shows the same limit as programmes.", screens="Programme wizard, preview, Gym Now (S112)",
  evidence="data/programme-duration.tsv; 20I pictures: Gym Now with body weight, asked 20/30/45/60/75 minutes, gave about 17/27/31/33/33; with a full gym, asked 45/60/75, gave 44/45/45. A 60-minute HYROX practice gave 24. The page says how much was asked but not why it is shorter. 90 cannot be chosen.",
  status="Interactively verified")
change("ACC-04", RUNS + ": two more tabs are cut on iPhone.", actual="\"Month\" reads \"Mont\" and the \"Strength\" tab of Progress reads \"Strengt\" at the largest text. On iPhone the exercise tab \"Progress\" reads \"Progres\" at normal size, and the Progress tabs run off the edge at larger text with no hint of more.")
change("NAV-05", RUNS + ": the same link fails on iPhone in a different way.", platforms="Both", title="Opening a recorded gym workout from Plan gives an empty form on Android and a blank page on iPhone",
  actual="Android: \"Planned strength, 21 December 2026. Log what you actually did\" with an empty Back Squat form. iPhone: a page with only \"Planned strength\" and the date.",
  evidence="Screenshots plan-1, plan-2; 20I picture gym-detail on both platforms (runs 51948764204)")
RUNQ = "20I run 51951362213, iPhone: Gym now > Start planned workout lists every session with its date and exercises."
change("FUNC-06", RUNQ, severity="Low", title="On iPhone, the programme page does not show the programme's sessions; they are only under Gym now",
  classification="Usability issue", actual="Strength > Gym programme shows only \"Preserved programme identity\" and \"Stop programming\". The list exists at Gym now > Start planned workout, without blocks or weeks.",
  impact="The programme looks empty on the page named after it.")
