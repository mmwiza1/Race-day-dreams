package org.racedaydreams.coach

import android.content.Context
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.*
import java.util.EnumSet
import org.junit.*
import org.junit.runner.RunWith
import org.racedaydreams.data.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.reminders.EveningReminders

/** Real form/navigation tests: fixtures seed intentions only, actions create actual app records. */
@RunWith(AndroidJUnit4::class)
class CoachingInteractionTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context:Context get()=ApplicationProvider.getApplicationContext()
    private var scenario:ActivityScenario<CoachActivity>?=null
    private lateinit var profile:UserProfile
    @Before fun setup(){
        EveningReminders(context,FeatureStore(context)).cancelAllScheduled();SqliteUserPreferencesRepository(context).clear()
        profile=UserProfile(RaceGoal(RaceDistance.GENERAL_FITNESS,"",null,GoalMode.FINISH,null),TrainingPreferences(TrainingStrategy.ZONE_2,
            EnumSet.allOf(DayOfWeek::class.java),3,DayOfWeek.SUNDAY,EnumSet.noneOf(DayOfWeek::class.java),ScheduleType.FLEXIBLE,UnitSystem.METRIC),false)
        SqliteUserPreferencesRepository(context).save(profile)
        FeatureStore(context).putSetting("baseline.reviewed","true")
    }
    @After fun cleanup(){scenario?.close();EveningReminders(context,FeatureStore(context)).cancelAllScheduled();SqliteUserPreferencesRepository(context).clear()}
    @Test fun savedDisciplineColoursAreLoadedAfterRelaunch() {
        fun openAppearance() {
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithTag("settings-appearance").performScrollTo().performClick()
        }
        launch()
        openAppearance()
        compose.onNodeWithText("Teal").performScrollTo().performClick()
        compose.waitUntil(15_000) { FeatureStore(context).getSetting("appearance.accent.running") == "TEAL" }
        compose.onNodeWithText("Gym / Strength").performScrollTo().performClick()
        compose.onNodeWithText("Amber").performScrollTo().performClick()
        compose.waitUntil(15_000) { FeatureStore(context).getSetting("appearance.accent.strength") == "AMBER" }
        compose.onNodeWithText("Progress").performScrollTo().performClick()
        compose.onNodeWithText("Default (green)").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Plum").performScrollTo().performClick()
        compose.waitUntil(15_000) { FeatureStore(context).getSetting("appearance.accent.progress") == "PLUM" }
        scenario?.close()
        launch()
        openAppearance()
        compose.onNodeWithText("Teal").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Gym / Strength").performScrollTo().performClick()
        compose.onNodeWithText("Amber").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Default (violet)").performScrollTo().performClick()
        compose.waitUntil(15_000) { FeatureStore(context).getSetting("appearance.accent.strength") == null }
        compose.onNodeWithText("Progress").performScrollTo().performClick()
        compose.onNodeWithText("Plum").performScrollTo().assertIsSelected()
        Assert.assertEquals("TEAL", FeatureStore(context).getSetting("appearance.accent.running"))
    }

    @Test fun historicalDraftKeepsMultipleExercisesUntilWorkoutFinishes() {
        launch()
        compose.onNodeWithText("Strength").performClick()
        compose.onNodeWithText("Log a past workout").performScrollTo().performClick()
        compose.onNodeWithText("Log a past workout").performScrollTo().performClick()
        fun press(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
        fun choose(action: String, name: String) {
            press(action)
            compose.onNodeWithTag("exercise-search").performTextReplacement(name)
            compose.onNode(hasText(name) and hasClickAction() and !hasSetTextAction())
                .performScrollTo().performClick()
        }
        choose("Change exercise", "Rope Pressdown")
        enter("Weight (kg)", "20")
        enter("Reps", "8")
        press("Add set")
        press("Save exercise")
        compose.onNodeWithText("Save exercise").assertIsNotEnabled()
        Assert.assertTrue(CoachingStore(context).strength().isEmpty())
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Back").assertIsDisplayed().performClick()
        compose.onNodeWithText("Discard this workout draft?").assertIsDisplayed()
        compose.onNodeWithText("Keep editing").performClick()
        press("Hide workout form")
        press("Log a past workout")
        compose.onNodeWithContentDescription("Actions for Rope Pressdown").performScrollTo().assertIsDisplayed()
        choose("Add another exercise", "Ski Ergometer")
        enter("Duration (seconds or m:ss)", "30")
        press("Add set")
        // The Duration field still holds the keyboard; close it so the dialog and the resized form
        // settle before the summary is checked (the optimised build raced the keyboard here).
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        press("Finish workout")
        compose.onNodeWithText("Include exercise").assertIsDisplayed().performClick()
        scrolledIntoView("2 exercises · 2 sets")
        scrolledIntoView("Saved exercises")
        compose.reviewRootCapture(context, "historical-multi-exercise")
        press("Finish workout")
        compose.waitUntil(20_000) { CoachingStore(context).strength().size == 1 }
        val exercises = CoachingStore(context).strength().single().exercises()
        Assert.assertEquals(listOf("Rope Pressdown", "Ski Ergometer"), exercises.map { it.exercise().name() })
        Assert.assertEquals(8, exercises[0].sets().single().reps())
        Assert.assertEquals(30L, exercises[1].sets().single().durationSeconds())
    }

    @Test fun runnerCanGenerateOneCurrentProgrammeWithoutHealthData(){
        launch();compose.onNodeWithText("Plan").performClick();await("Generate my programme")
        compose.onNodeWithText("Generate my programme").performScrollTo().performClick()
        compose.waitUntil(20000){CoachingStore(context).current()!=null}
        val current=CoachingStore(context).current()!!
        Assert.assertTrue(current.plan().workouts().isNotEmpty())
        Assert.assertEquals(1,CoachingStore(context).versions().size)
        Assert.assertTrue(current.plan().workouts().all{it.distanceKm()==null&&it.duration()!=null})
        Assert.assertEquals(profile.raceGoal(),SqliteUserPreferencesRepository(context).load().get().raceGoal())
        await("Programme details")
        compose.onNodeWithText("Programme details").performScrollTo().performClick()
        await("Rebuild remaining programme…")
        compose.onNodeWithText("Rebuild remaining programme…").performScrollTo().performClick()
        await("Keep current plan");compose.onNodeWithText("Keep current plan").performClick()
        Assert.assertEquals(current,CoachingStore(context).current())
    }
    @Test fun plannedTreadmillEntryKeepsItsPrescriptionAndNoRouteEvidence() {
        seedToday()
        launch()
        await("Start with Live Coach")
        compose.reviewRootCapture(context, "piece4-today")
        compose.onNodeWithText("Start with Live Coach").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "piece4-today-action")
        compose.onNodeWithText("Plan").performClick()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithContentDescription("View workout and purpose").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("View workout and purpose").performScrollTo().performClick()
        await("Start with Live Coach")
        compose.reviewRootCapture(context, "piece4-planned-workout")
        compose.onNodeWithText("Start with Live Coach").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "piece4-planned-workout-action")
        await("Record actual run")
        compose.onNodeWithText("Record actual run").performScrollTo().performClick()
        compose.onNodeWithText("Indoor treadmill run").performScrollTo().performClick()
        enter("Actual distance (km)", "5")
        enter("Duration", "31:20")
        // A completed run must end before now, so a fixed early start time fails shortly after
        // midnight (main run on f3360449 at 00:10). Start an hour ago instead, on yesterday's date
        // when that hour falls before midnight.
        val start = java.time.LocalDateTime.now().minusHours(1).withSecond(0).withNano(0)
        if (start.toLocalDate() != LocalDate.now()) choosePastDate("Start date")
        enter("Start time (HH:mm, local)", start.toLocalTime().toString())
        compose.onNodeWithText("Save treadmill run").performScrollTo().performClick()
        compose.waitUntil(20_000) { FeatureStore(context).activitySummaries().size == 1 }
        val result = FeatureStore(context).activitySummaries().single()
        Assert.assertEquals(org.racedaydreams.domain.activity.RunEnvironment.TREADMILL, result.environment())
        Assert.assertEquals("manual", result.source().provider())
        Assert.assertEquals("today-workout", result.plannedWorkoutId())
        Assert.assertEquals(Duration.ofSeconds(1880), result.elapsedTime())
        Assert.assertTrue(result.samples().isEmpty())
        Assert.assertTrue(result.laps().isEmpty())
        Assert.assertNull(result.movingTime())
        Assert.assertEquals(5.0, CoachingStore(context).current()!!.plan().workouts().single().distanceKm()!!, 0.0)
        Assert.assertEquals("test-version", CoachingStore(context).responses().single().planVersionId())
        await("Recorded summary")
        compose.onNodeWithText("Recorded summary").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "piece4-run-summary")
        compose.onNodeWithText("Elapsed average pace").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "piece4-run-metrics")
    }

    @Test fun actualRunFormPreservesPrescriptionAndShowsPurposeScore(){
        seedToday();recordActualRun("Actual distance (km)","5")
        await("10/10 — Good execution")
        Assert.assertEquals(5.0,CoachingStore(context).current()!!.plan().workouts()[0].distanceKm()!!,0.00001)
        Assert.assertEquals("today-workout",FeatureStore(context).activities()[0].plannedWorkoutId())
        Assert.assertEquals("test-version",CoachingStore(context).responses()[0].planVersionId())
    }
    @OptIn(ExperimentalMaterial3Api::class)
    @Test fun strengthFormPersistsOrderedSetsAndPbEvidence(){
        launch();compose.onNodeWithText("Strength").performClick();await("Log a past workout")
        compose.onNodeWithText("Log a past workout").performScrollTo().performClick();await("Log a past workout")
        compose.onNodeWithText("Log a past workout").performClick()
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        compose.onNodeWithText("Session date: ${friendlyDate(today)}").performScrollTo()
            .assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        await("Choose date")
        if (yesterday.month != today.month)
            compose.onNodeWithContentDescription("Change to previous month").performClick()
        val accessibleDate = requireNotNull(DatePickerDefaults.dateFormatter().formatDate(
            yesterday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            java.util.Locale.getDefault(),
            forContentDescription = true,
        ))
        capturePart2(context, "historical-date-picker")
        compose.onNode(hasText(accessibleDate) and hasClickAction() and hasAnyAncestor(isDialog()))
            .assertIsDisplayed().assertIsEnabled().performClick()
        compose.onNodeWithText("Choose date").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Session date: ${friendlyDate(yesterday)}").assertExists()
        compose.onNodeWithText("Start time (HH:mm, local)").assertDoesNotExist()
        compose.onNodeWithText("Session details (optional)").performScrollTo().performClick()
        enter("Duration (minutes)","50");enter("Session RPE 0–10 (optional)","7")
        enter("Weight (kg)","80");enter("Reps","5")
        compose.onNodeWithText("Warm-up and effort (optional)").performScrollTo().performClick()
        enter("Set RPE 0–10 (optional)","7")
        compose.onNodeWithText("Add set").performScrollTo().performClick()
        enter("Weight (kg)","90");enter("Set RPE 0–10 (optional)","8")
        compose.onNodeWithText("Add set").performScrollTo().performClick()
        compose.onNodeWithTag("strength-set-draft-2").performScrollTo()
            .assert(hasContentDescription("Load (kg) 90 total"))
        compose.onNodeWithText("Save exercise").performScrollTo().performClick()
        compose.onNodeWithText("Finish workout").performScrollTo().performClick()
        compose.waitUntil(20000){CoachingStore(context).strength().size==1}
        val session=CoachingStore(context).strength().single()
        Assert.assertEquals(LocalDate.now().minusDays(1), session.startedAt().atOffset(session.offset()).toLocalDate())
        Assert.assertEquals(Duration.ofMinutes(50), session.duration())
        Assert.assertEquals(7.0, session.rpe()!!, 0.0)
        val sets=session.exercises().single().sets()
        Assert.assertEquals(80.0,sets[0].kilograms(),0.00001);Assert.assertEquals(90.0,sets[1].kilograms(),0.00001)
        Assert.assertTrue(org.racedaydreams.domain.strength.StrengthAnalytics.progression(CoachingStore(context).strength()).any{it.category()=="Load × 5"&&it.kilograms()==90.0})
    }
    @Test
    fun dateOnlyWorkoutCopiesDraftSetsAndSavesDistinctActuals() {
        val original = org.racedaydreams.domain.strength.StrengthSession(
            "yesterday", LocalDate.now().minusDays(1).atTime(12, 0)
                .atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault().rules.getOffset(Instant.now()), Duration.ofMinutes(30),
            null, "", listOf(org.racedaydreams.domain.strength.StrengthSession.ExerciseSets(
                requireNotNull(org.racedaydreams.domain.strength.ExerciseCatalog.definition("back-squat")).exercise(),
                listOf(
                    org.racedaydreams.domain.strength.StrengthSession.SetEntry("original-set", 5, 80.0, null, false),
                    org.racedaydreams.domain.strength.StrengthSession.SetEntry("original-set-2", 5, 80.0, null, false),
                    org.racedaydreams.domain.strength.StrengthSession.SetEntry("original-set-3", 4, 82.5, null, false),
                ),
            )),
        )
        CoachingStore(context).saveStrength(original)
        launch()
        compose.onNodeWithText("Strength").performClick()
        await("Log a past workout")
        compose.onNodeWithText("Log a past workout").performScrollTo().performClick()
        await("Log a past workout")
        compose.onNodeWithText("Log a past workout").performClick()

        val reuse = compose.onNodeWithText("Copy all sets from last time")
        if (context.resources.configuration.fontScale >= 1.5f) reuse.performScrollTo()
        reuse.assertIsDisplayed()
        compose.onNodeWithText("Back Squat").assertExists()
        compose.onNodeWithText("Last time").assertExists()
        compose.onNodeWithText("Session details (optional)").assertExists()
        compose.onNodeWithText("Duration (minutes)").assertDoesNotExist()
        compose.reviewRootCapture(context, "historical-entry")
        compose.onNodeWithText("Add set").performScrollTo().performClick()
        compose.onNodeWithText("Enter a number for each set measurement.").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "strength-entry-error")
        compose.onNodeWithText("Fill in last working weight and reps").performScrollTo().performClick()
        compose.onNodeWithTag("strength-set-draft-1").assertDoesNotExist()
        compose.onNodeWithText("Clear set entry").performScrollTo().performClick()
        reuse.performScrollTo().performClick()
        compose.onNodeWithTag("draft-strength-sets").assertExists()
        compose.onNodeWithText("Copied from last time. Keep only the sets you actually did.").assertExists()
        compose.onNodeWithTag("strength-set-draft-1").performScrollTo().assertIsDisplayed()
            .assert(hasContentDescription("Load (kg) 80") and hasContentDescription("Reps 5"))
        compose.reviewRootCapture(context, "historical-draft")
        compose.onNodeWithText("Duplicate previous set").performScrollTo().performClick()
        val setsBeforeSave = CoachingStore(context).strength().single()
        Assert.assertEquals(original, setsBeforeSave)
        compose.onNodeWithText("Save exercise").performScrollTo().performClick()
        compose.onNodeWithText("Finish workout").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "historical-save")
        compose.onNodeWithText("Finish workout").performClick()
        compose.waitUntil(20_000) { CoachingStore(context).strength().size == 2 }
        await("Workout saved")
        compose.onNodeWithText("Workout saved").performScrollTo().assertIsDisplayed()
        compose.reviewRootCapture(context, "historical-completion")
        val logged = CoachingStore(context).strength().first()
        Assert.assertEquals(LocalDate.now(), logged.startedAt().atOffset(logged.offset()).toLocalDate())
        Assert.assertFalse(logged.hasRecordedDuration())
        Assert.assertNull(logged.rpe())
        val newSets = logged.exercises().single().sets()
        Assert.assertEquals(listOf(80.0, 80.0, 82.5, 82.5), newSets.map { it.kilograms() })
        Assert.assertEquals(listOf(5, 5, 4, 4), newSets.map { it.reps() })
        Assert.assertEquals(4, newSets.map { it.id() }.toSet().size)
        Assert.assertTrue(newSets.none { it.id() in original.exercises().single().sets().map { old -> old.id() } })
        Assert.assertEquals(original, CoachingStore(context).strength().last())

    }

    @Test fun imperialActualDistanceConvertsOnceWithoutChangingPrescription(){
        val t=profile.preferences()
        profile=UserProfile(profile.raceGoal(),TrainingPreferences(t.strategy(),t.runningDays(),t.runsPerWeek(),t.longRunDay(),t.gymDays(),t.scheduleType(),UnitSystem.IMPERIAL),false)
        SqliteUserPreferencesRepository(context).save(profile)
        seedToday();recordActualRun("Actual distance (miles)","1")
        Assert.assertEquals(1609.344,FeatureStore(context).activities()[0].distanceMetres()!!,0.00001)
        Assert.assertEquals(5.0,CoachingStore(context).current()!!.plan().workouts()[0].distanceKm()!!,0.00001)
    }
    private fun recordActualRun(distanceLabel:String,distance:String){
        launch();compose.onNodeWithText("Plan").performClick();compose.waitUntil(20000){compose.onAllNodesWithContentDescription("View workout and purpose").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithContentDescription("View workout and purpose").performScrollTo().performClick();await("Record actual run")
        compose.onNodeWithText("Record actual run").performScrollTo().performClick()
        enter(distanceLabel,distance);enter("Actual duration (mm:ss or h:mm:ss)","32:30")
        choosePastDate("Start date")
        enter("Start time (HH:mm, local)","00:01")
        enter("RPE 0–10 (optional)","3")
        compose.onNodeWithText("Save actual run").performScrollTo().performClick()
        compose.waitUntil(20000){FeatureStore(context).activities().size==1}
        await("Run Score and feedback")
        compose.onNodeWithText("Run Score and feedback").performScrollTo()
    }
    private fun seedToday(){
        val today=LocalDate.now()
        val workout=PlannedWorkout("today-workout",today,WorkoutCategory.EASY_RUN,5.0,null,
            listOf(WorkoutSegment(WorkoutSegment.Kind.RUN,5.0,null,null,null,null,3.0,"Conversational effort")),"Test-only prescription for the real completion form")
        CoachingStore(context).saveCurrent(PlanVersion("test-version","test-plan",1,Instant.now(),"Runner-requested fixture",profile,"Test-only intentions",
            TrainingPlan("test-plan",today,today.plusWeeks(8),emptyList(),listOf(workout))))
    }
    private fun launch(){scenario=ActivityScenario.launch(CoachActivity::class.java);await("Today")}
    /** Scrolls to [text] and requires it on screen, retrying while a dialog or keyboard transition settles. */
    private fun scrolledIntoView(text:String){
        compose.waitUntil(10_000){
            compose.onNodeWithText(text).performScrollTo()
            runCatching{compose.onNodeWithText(text).assertIsDisplayed()}.isSuccess
        }
    }
    private fun await(text:String){compose.waitUntil(20000){compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()};compose.waitForIdle()}
    private fun choosePastDate(label:String){
        compose.onNodeWithText("$label: ${friendlyDate(LocalDate.now())}").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Switch to text input mode").performClick()
        val pattern=android.text.format.DateFormat.getDateFormatOrder(context).joinToString(""){when(it){'M'->"MM";'d'->"dd";else->"yyyy"}}
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextReplacement(LocalDate.now().minusDays(1).format(java.time.format.DateTimeFormatter.ofPattern(pattern)))
        compose.onNodeWithText("Choose date").performClick();compose.waitForIdle()
    }
    private fun enter(label:String,value:String){compose.onNodeWithText(label).performScrollTo().performTextReplacement(value)}
}

internal fun capturePart2(context: Context, name: String) {
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val label = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("part2Evidence")
        if (label !in setOf("light", "dark")) return
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        java.io.File(context.filesDir, "$name-$label.png").outputStream().use {
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
    }

/**
 * Review evidence from the topmost Compose root (a dialog when one is open). It avoids a
 * whole-device screenshot, which stalls slow software emulators.
 */
internal fun androidx.compose.ui.test.junit4.ComposeTestRule.reviewRootCapture(context: Context, name: String) {
    val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
    val label = arguments.getString("part2Evidence") ?: return
    if (label !in setOf("light", "dark")) return
    val suffix = if (arguments.getString("largeText") == "true") "large" else label
    // Dialogs open in their own window, which takes the device font scale rather than a
    // test's density override, so 200% evidence needs the device itself at 200%.
    if (suffix == "large")
        check(context.resources.configuration.fontScale >= 1.5f) {
            "200% evidence requires the device font scale at 2.0 so dialogs scale too"
        }
    waitForIdle()
    val dialogs = onAllNodes(isDialog())
    val target =
        if (dialogs.fetchSemanticsNodes().isNotEmpty()) dialogs.onLast() else onAllNodes(isRoot()).onLast()
    val bitmap = target.captureToImage().asAndroidBitmap()
    java.io.File(context.filesDir, "$name-$suffix.png").outputStream().use {
        check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
    }
}
