package org.racedaydreams.coach

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.theme.DisciplineAppearance
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.climbing.ClimbOutcome
import org.racedaydreams.domain.climbing.ClimbingGrade
import org.racedaydreams.domain.climbing.ClimbingProblem
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.climbing.GradeSystem
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

/**
 * Owner visual review of Progress over realistic longitudinal records: about seven months of
 * running with a two-week illness gap and a lighter recovery block, six months of strength with
 * steady progression and a setback, and twenty weeks of bouldering with grade progression.
 */
@RunWith(AndroidJUnit4::class)
class ProgressReviewTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.now()
    private val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())

    private fun run(id: String, date: LocalDate, km: Double, secondsPerKm: Int): ActivityRecord {
        val start = date.atTime(7, 15).atZone(ZoneId.systemDefault()).toInstant()
        val moving = (km * secondsPerKm).toLong()
        return ActivityRecord(
            id,
            SourceIdentity("rdd", id, null),
            start,
            start.plusSeconds(moving + 90),
            ZoneOffset.UTC,
            ZoneOffset.UTC,
            km * 1000,
            Duration.ofSeconds(moving),
            null,
            null,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
        )
    }

    /** About seven months of three to four runs a week, improving gradually, with setbacks. */
    private fun runs(): List<ActivityRecord> = buildList {
        for (week in 0 until 30) {
            val start = monday.minusWeeks((29 - week).toLong())
            // Weeks 16–17 back: illness, no running. Weeks 14–15 back: easy return.
            val ago = 29 - week
            if (ago == 16 || ago == 17) continue
            val returning = ago == 14 || ago == 15
            val faster = week * 1 // about a second per km faster each week
            val easy = 372 - faster
            val longKm = if (returning) 8.0 else minOf(10.0 + week * 0.3, 19.0)
            val days = if (returning) listOf(1L, 5L) else listOf(1L, 3L, 6L) + if (week % 3 == 0) listOf(4L) else emptyList()
            for (day in days) {
                val date = start.plusDays(day)
                if (date.isAfter(today)) continue
                val (km, pace) =
                    when (day) {
                        6L -> longKm to (easy + 12)
                        3L -> (6.0 + (week % 4)) to (easy - 38) // tempo
                        else -> (5.0 + (week % 3) * 0.8) to easy
                    }
                add(run("run-$week-$day", date, km, pace))
            }
        }
    }

    private val bench = requireNotNull(ExerciseCatalog.definition("bench-press")).exercise()
    private val squat = requireNotNull(ExerciseCatalog.definition("back-squat")).exercise()
    private val deadlift = requireNotNull(ExerciseCatalog.definition("deadlift")).exercise()
    private val press = requireNotNull(ExerciseCatalog.definition("overhead-press")).exercise()

    private fun gym(id: String, date: LocalDate, blocks: List<Pair<StrengthExercise, List<Pair<Int, Double>>>>) =
        StrengthSession(
            id,
            date.atTime(18, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC,
            Duration.ofMinutes(55),
            null,
            "",
            blocks.map { (exercise, sets) ->
                StrengthSession.ExerciseSets(
                    exercise,
                    sets.mapIndexed { i, (reps, kg) ->
                        StrengthSession.SetEntry("$id-${exercise.id()}-$i", reps, kg, null, false)
                    },
                )
            },
        )

    /** Twice a week for 26 weeks; loads rise steadily, dip after the illness gap, then recover. */
    private fun lifts(): List<StrengthSession> = buildList {
        for (week in 0 until 26) {
            val ago = 25 - week
            if (ago == 16 || ago == 17) continue
            val setback = if (ago in 12..15) -7.5 else 0.0
            val start = monday.minusWeeks(ago.toLong())
            val a = start.plusDays(0)
            val b = start.plusDays(3)
            if (!a.isAfter(today))
                add(
                    gym(
                        "gym-$week-a",
                        a,
                        listOf(
                            bench to List(3) { 5 to 60.0 + week * 0.75 + setback },
                            squat to List(3) { 5 to 80.0 + week * 1.25 + setback },
                        ),
                    )
                )
            if (!b.isAfter(today))
                add(
                    gym(
                        "gym-$week-b",
                        b,
                        listOf(
                            deadlift to List(3) { 5 to 100.0 + week * 1.5 + setback },
                            press to List(3) { 6 to 35.0 + week * 0.4 + setback / 2 },
                        ),
                    )
                )
        }
    }

    /** Weekly bouldering for 20 weeks, the hardest send rising from V4 to V6. */
    private fun climbs(): List<ClimbingSession> = buildList {
        val grade = { label: String -> ClimbingGrade(GradeSystem.V_SCALE, label) }
        for (week in 0 until 20) {
            val ago = 19 - week
            if (ago == 16 || ago == 17) continue
            val date = monday.minusWeeks(ago.toLong()).plusDays(2)
            if (date.isAfter(today)) continue
            val top = 4 + week / 8
            val problems =
                listOf(
                    ClimbingProblem("c$week-1", grade("V${top - 2}"), 1, ClimbOutcome.FLASH),
                    ClimbingProblem("c$week-2", grade("V${top - 1}"), 2, ClimbOutcome.SEND),
                    ClimbingProblem("c$week-3", grade("V${top - 1}"), 1, ClimbOutcome.FLASH),
                    ClimbingProblem("c$week-4", grade("V$top"), 4, ClimbOutcome.SEND),
                    ClimbingProblem("c$week-5", grade("V${top + 1}"), 5, ClimbOutcome.NOT_SENT),
                ) +
                    if (week % 2 == 0)
                        listOf(ClimbingProblem("c$week-6", grade("V$top"), 3, ClimbOutcome.NOT_SENT))
                    else emptyList()
            add(
                ClimbingSession(
                    "climb-$week",
                    date.atTime(18, 30).toInstant(ZoneOffset.UTC),
                    ZoneOffset.UTC,
                    5400,
                    "Local wall",
                    "",
                    problems,
                )
            )
        }
    }

    private fun show(state: CoachUiState, climbing: List<ClimbingSession>) {
        val arguments = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        val large = arguments.getString("largeText") == "true"
        val dark = arguments.getString("part2Evidence") == "dark" || large
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (large) 2f else 1f)
            ) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    DisciplineAppearance(emptyMap(), ColourDiscipline.PROGRESS) {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            SharedProgressDashboard(
                                state,
                                androidHomePresentation(state),
                                { it.atZone(ZoneId.systemDefault()).toLocalDate() },
                                ProgressLink.entries.toList(),
                                {},
                                Instant.now(),
                                {},
                                climbing = climbing,
                                openBouldering = {},
                            ) {}
                        }
                    }
                }
            }
        }
    }

    @Test
    fun progressReviewOverSevenMonthsOfRunningStrengthAndBouldering() {
        val runs = runs()
        val lifts = lifts()
        val climbs = climbs()
        assertTrue(runs.size > 80 && lifts.size > 40 && climbs.size > 15)
        show(
            CoachUiState(
                loading = false,
                primaryFocus = PrimaryFocus.HYBRID,
                activities = runs,
                strengthSessions = lifts,
            ),
            climbs,
        )
        compose.waitForIdle()
        compose.reviewRootCapture(context, "progress-overview")

        compose.onNodeWithTag("progress-tab-RUNNING").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("period-TWELVE_WEEKS").performScrollTo().performClick()
        compose.onNodeWithTag("kpi-Distance").performScrollTo().assertExists()
        compose.onNodeWithTag("period-FOUR_WEEKS").performScrollTo()
        compose.reviewRootCapture(context, "progress-running")
        compose.onNodeWithTag("kpi-Consistency").performScrollTo()
        compose.reviewRootCapture(context, "progress-running-figures")
        compose.onNodeWithTag("period-SIX_MONTHS").performScrollTo().performClick()
        compose.onNodeWithTag("period-FOUR_WEEKS").performScrollTo()
        compose.reviewRootCapture(context, "progress-running-6-months")

        compose.onNodeWithTag("progress-tab-STRENGTH").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("kpi-Working sets").performScrollTo().assertExists()
        compose.onNodeWithTag("range-TWELVE_WEEKS").performScrollTo()
        compose.reviewRootCapture(context, "progress-strength")
        compose.onNodeWithText("Training over time").performScrollTo()
        compose.reviewRootCapture(context, "progress-strength-figures")
        compose.onNodeWithText("Muscle training").performScrollTo()
        compose.reviewRootCapture(context, "progress-strength-muscles")

        compose.onNodeWithTag("progress-tab-BOULDERING").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("progress-bouldering-headline").performScrollTo().assertExists()
        compose.onNodeWithTag("period-FOUR_WEEKS").performScrollTo()
        compose.reviewRootCapture(context, "progress-bouldering")
        // The first frame holds the headline and grade distribution; this one the hardest send by
        // week. (A separate distribution frame duplicated the first at 100% text.)
        compose.onNodeWithText("Open bouldering sessions").performScrollTo()
        compose.reviewRootCapture(context, "progress-bouldering-progression")
    }

    /** 0.31.1: the default view of both tabs, with a plan, partial measurements and PBs. */
    @Test
    fun thisWeekReviewOfRunningAndStrength() {
        fun measured(run: org.racedaydreams.domain.activity.ActivityRecord, i: Int) =
            org.racedaydreams.domain.activity.ActivityRecord(
                run.id(),
                run.source(),
                run.start(),
                run.end(),
                run.startOffset(),
                run.endOffset(),
                run.distanceMetres(),
                run.movingTime(),
                if (i % 3 == 0) null else 142.0 + i % 9,
                if (i % 3 == 0) null else 168.0,
                if (i % 4 == 0) null else 38.0 + i % 40,
                run.cadence(),
                run.rpe(),
                run.notes(),
                run.samples(),
                run.laps(),
                run.plannedWorkoutId(),
                run.shoeId(),
            )
        fun planned(id: String, offset: Long, km: Double) =
            org.racedaydreams.domain.PlannedWorkout(
                id,
                monday.plusDays(offset),
                org.racedaydreams.domain.WorkoutCategory.EASY_RUN,
                km,
                null,
                emptyList(),
                "",
            )
        show(
            CoachUiState(
                loading = false,
                primaryFocus = PrimaryFocus.HYBRID,
                activities = runs().mapIndexed { i, run -> measured(run, i) },
                strengthSessions = lifts(),
                plannedWorkouts =
                    listOf(planned("p1", 1, 8.0), planned("p2", 3, 10.0), planned("p3", 5, 18.0)),
            ),
            climbs(),
        )
        compose.onNodeWithTag("period-THIS_WEEK").assertIsSelected()
        compose.reviewRootCapture(context, "progress-week-overview")
        compose.onNodeWithTag("progress-tab-RUNNING").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("kpi-Distance").performScrollTo().assertExists()
        compose.reviewRootCapture(context, "progress-week-running")
        compose.onNodeWithTag("running-week-chart").performScrollTo()
        compose.reviewRootCapture(context, "progress-week-running-days")
        compose.onNodeWithTag("kpi-Elevation gain").performScrollTo()
        compose.reviewRootCapture(context, "progress-week-running-figures")

        compose.onNodeWithTag("progress-tab-STRENGTH").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("range-WEEK").assertIsSelected()
        compose.onNodeWithTag("kpi-Training time").performScrollTo()
        compose.reviewRootCapture(context, "progress-week-strength")
        compose.onNodeWithTag("range-TWELVE_WEEKS").performScrollTo().performClick()
        compose.onNodeWithTag("figure-Comparable volume").performScrollTo()
        compose.reviewRootCapture(context, "progress-strength-consistency")
        compose.onNodeWithText("Muscle training").performScrollTo()
        compose
            .onAllNodes(hasStateDescription("Exercises hidden"))
            .onFirst()
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag("muscle-exercises").performScrollTo().assertExists()
        compose.reviewRootCapture(context, "progress-strength-region")
    }

    @Test
    fun runningPaceAndItsComparisonUseThePersonsUnits() {
        val profile =
            org.racedaydreams.domain.UserProfile(
                org.racedaydreams.domain.RaceGoal(
                    org.racedaydreams.domain.RaceDistance.GENERAL_FITNESS,
                    "",
                    null,
                    org.racedaydreams.domain.GoalMode.FINISH,
                    null,
                ),
                org.racedaydreams.domain.TrainingPreferences(
                    org.racedaydreams.domain.TrainingStrategy.ZONE_2,
                    java.util.EnumSet.allOf(java.time.DayOfWeek::class.java),
                    3,
                    java.time.DayOfWeek.SUNDAY,
                    java.util.EnumSet.noneOf(java.time.DayOfWeek::class.java),
                    org.racedaydreams.domain.ScheduleType.FLEXIBLE,
                    org.racedaydreams.domain.UnitSystem.IMPERIAL,
                ),
                false,
            )
        show(
            CoachUiState(
                loading = false,
                primaryFocus = PrimaryFocus.RUNNING,
                profile = profile,
                activities = runs(),
            ),
            emptyList(),
        )
        compose.onNodeWithTag("period-TWELVE_WEEKS").performScrollTo().performClick()
        compose.onNodeWithTag("kpi-Average pace").performScrollTo()
        compose.onNodeWithTag("kpi-Average pace").assert(hasText("/mi", substring = true))
        compose.onNodeWithTag("kpi-Average pace").assert(!hasText("/km", substring = true))
        compose.reviewRootCapture(context, "progress-running-imperial")
    }

    @Test
    fun progressReviewForANewPerson() {
        show(CoachUiState(loading = false, primaryFocus = PrimaryFocus.HYBRID), emptyList())
        compose.waitForIdle()
        compose.reviewRootCapture(context, "progress-empty")
    }
}
