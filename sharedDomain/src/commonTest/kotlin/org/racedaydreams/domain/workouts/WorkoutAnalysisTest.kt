package org.racedaydreams.domain.workouts

import kotlin.test.*
import org.racedaydreams.domain.coaching.GymPattern
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.TrainingRecovery
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.42: what an imported workout may and may not say. */
class WorkoutAnalysisTest {
    private val start = Instants.ofEpochSecond(1798567200L)
    private val utc = Offsets.ofTotalSeconds(0)
    private val bench = ExerciseCatalog.definition("bench-press")!!.exercise()

    private fun session(
        effort: Double? = null,
        remembered: List<RememberedExercise> = emptyList(),
        sets: Int = 0,
    ) =
        StrengthSession(
            ImportedWorkouts.id("hc", "a"),
            start,
            utc,
            Durations.ofMinutes(60),
            effort,
            "",
            if (sets == 0) emptyList()
            else
                listOf(
                    StrengthSession.ExerciseSets(
                        bench,
                        (1..sets).map { StrengthSession.SetEntry("s$it", 8, 60.0, null, false) },
                    )
                ),
            emptyList(),
            remembered,
        )

    private fun import(kind: ImportedKind, focus: WorkoutFocus? = null) =
        ImportedWorkout(
            ImportedWorkouts.id("hc", "a"),
            "hc",
            "a",
            "org.example",
            null,
            kind,
            "X",
            null,
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + 3600),
            0,
            answers = ImportedAnswers(focus = focus),
        )

    @Test
    fun aSilenceInTheReadingsStaysAGap() {
        val heart = listOf(0, 10, 20, 30, 600, 610, 620).map { HeartSample(it, 100 + it / 10) }
        val curve = assertNotNull(WorkoutAnalysis.heartRate(heart))
        assertTrue(curve.hasGaps)
        assertEquals(listOf(4, 3), curve.stretches.map { it.size })
        // A watch that measures every five minutes is slow, not silent.
        val slow = (0..6).map { HeartSample(it * 300, 110) }
        assertFalse(WorkoutAnalysis.heartRate(slow)!!.hasGaps)
        assertNull(WorkoutAnalysis.heartRate(heart.take(1)))
        assertNull(WorkoutAnalysis.heartRate(emptyList()))
    }

    @Test
    fun onlyPartsTheWatchTimedGetAHeartRate() {
        val heart = (0..10).map { HeartSample(it * 10, 100) }
        val parts = listOf(SourcePart("Squat", 0, 50, 10), SourcePart("Rest", 101, 160))
        val timed = WorkoutAnalysis.parts(WorkoutMeasures(heart = heart, parts = parts))
        assertEquals(100.0, timed[0].averageHeartRate)
        assertNull(timed[1].averageHeartRate, "Too few readings is unknown, not zero")
        assertTrue(WorkoutAnalysis.parts(WorkoutMeasures(heart = heart)).isEmpty())
    }

    @Test
    fun detailIsOnlyWhatWasEntered() {
        assertEquals(WorkoutDetail.NONE, WorkoutDetail.of(session()))
        assertEquals(
            WorkoutDetail.SOME,
            WorkoutDetail.of(session(remembered = listOf(RememberedExercise(bench)))),
        )
        assertEquals(WorkoutDetail.FULL, WorkoutDetail.of(session(sets = 3)))
        assertTrue(WorkoutAnalysis.muscles(session()).isEmpty())
    }

    @Test
    fun unknownExercisesAreNeitherHeavyLegWorkNorRest() {
        fun demands(effort: Double?, item: ImportedWorkout? = null) =
            HybridCoordination.strength(session(effort), item).demands
        assertEquals(setOf(Demand.GENERAL), demands(null))
        assertEquals(emptySet(), demands(3.0))
        assertEquals(setOf(Demand.GENERAL), demands(8.0))
        assertEquals(
            setOf(Demand.GENERAL, Demand.LOWER_BODY),
            demands(8.0, import(ImportedKind.STRENGTH, WorkoutFocus.LOWER)),
        )
        assertEquals(
            setOf(Demand.GENERAL, Demand.HIGH_INTENSITY),
            demands(8.0, import(ImportedKind.INTERVALS)),
        )
        val context = StrengthAnalytics.context(session(8.0))
        assertNull(context.region())
        assertNull(context.lowerBody())
        val days = setOf(DayOfWeek.TUESDAY)
        val monday = CalendarDates.atOffset(start, utc).plusDays(6)
        assertTrue(GymPattern.from(listOf(session()), monday, days).lightDays.isEmpty())
    }

    @Test
    fun recoveryUsesTheEffortAndSaysWhenItIsUnknown() {
        val later = Instants.ofEpochSecond(start.getEpochSecond() + 20 * 3600)
        fun review(effort: Double?) =
            TrainingRecovery.review(listOf(session(effort)), emptyList(), emptyList(), later, utc)
        assertNotEquals(review(null), review(9.0))
        assertNotEquals(
            TrainingRecovery.review(emptyList(), emptyList(), emptyList(), later, utc),
            review(null),
        )
    }

    @Test
    fun aPlannedSessionIsSuggestedOnlyWhenItIsNearAndOpen() {
        val target =
            GymWorkoutDefinition.Target(
                2,
                6,
                8,
                null,
                null,
                GymWorkoutDefinition.EffortRange(GymWorkoutDefinition.EffortScale.RPE, 6.0, 8.0),
                120,
                null,
            )
        val slots = listOf(GymWorkoutDefinition.Slot("bench", bench, target, null))
        val day = CalendarDates.atOffset(start, utc)
        fun workout(id: String, days: Long) =
            StrengthProgramme.Workout(
                id,
                day.plusDays(days),
                StrengthWorkoutBudget.workoutMinutes(slots),
                GymWorkoutDefinition(id, 1, start, "Upper", slots),
                "Original",
            )
        val programme =
            StrengthProgramme(
                "p",
                2,
                1,
                start,
                "Weeks",
                StrengthProgramme.Origin.GENERATED,
                null,
                StrengthProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Experience.INTERMEDIATE,
                    setOf(DayOfWeek.TUESDAY),
                    1,
                    45,
                    GymNowWorkouts.capabilities(setOf("full gym")),
                ),
                listOf(
                    StrengthProgramme.Block(
                        "block",
                        StrengthProgramme.Phase.DEVELOPMENT,
                        "Main",
                        day.minusDays(7),
                        6,
                        listOf(workout("yesterday", -1), workout("same", 0), workout("far", 5)),
                        "Main training",
                    )
                ),
                day.minusDays(7),
                "Accepted",
                emptyList(),
            )
        val item = import(ImportedKind.STRENGTH)
        fun ids(done: Set<String>) =
            ImportedPlanMatch.suggestions(item, programme, done).map { it.workout.id() }
        assertEquals(listOf("same", "yesterday"), ids(emptySet()))
        assertEquals(listOf("yesterday"), ids(setOf("same")))
    }
}
