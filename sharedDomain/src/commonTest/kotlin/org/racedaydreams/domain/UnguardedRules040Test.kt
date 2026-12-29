package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.health.HealthIntelligence.Metric
import org.racedaydreams.domain.health.HealthIntelligence.Observation
import org.racedaydreams.domain.recovery.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * C1-24: four rules that could be broken on purpose without any unit test noticing. Each test here
 * was seen failing with that fault in place.
 */
class UnguardedRules040Test {
    private val now = Instants.ofEpochSecond(2_000_000_000)
    private val utc = Offsets.ofTotalSeconds(0)
    private val today = CalendarDates.atOffset(now, utc)

    private fun session(
        exercise: StrengthExercise,
        vararg sets: StrengthSession.SetEntry,
        rpe: Double? = null,
    ) =
        StrengthSession(
            "s",
            Instants.ofEpochSecond(now.getEpochSecond() - 86_400),
            utc,
            Durations.ofMinutes(30),
            rpe,
            "",
            listOf(StrengthSession.ExerciseSets(exercise, sets.toList())),
        )

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    @Test
    fun aDropSetNeverRaisesTheEstimatedMaximum() {
        fun estimate(vararg sets: StrengthSession.SetEntry) =
            StrengthRecords.progression(listOf(session(exercise("bench-press"), *sets)), now)
                .filter { it.key()!!.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX }
                .maxOf { it.value() }
        val first = StrengthSession.SetEntry("a", 3, 100.0, null, false)
        val lighter = StrengthSession.SetEntry("b", 10, 90.0, null, false)
        // The lighter set alone is the higher estimate, so the rule decides the answer.
        assertEquals(120.0, estimate(first, lighter), 0.001)
        assertEquals(110.0, estimate(first, lighter.copy(dropSet = true)), 0.001)
    }

    @Test
    fun aDistanceWhereTheClockStoppedIsNotADistanceRecord() {
        val rower =
            ExerciseMeasurements.recordedBy(
                exercise("rowing-machine"),
                StrengthExercise.MeasurementProfile.DURATION,
            )
        fun fastest(metres: Double) =
            StrengthRecords.progression(
                    listOf(
                        session(
                            rower,
                            StrengthSession.SetEntry(
                                "a",
                                0,
                                0.0,
                                null,
                                false,
                                300,
                                null,
                                null,
                                measures = SetMeasures(metres = metres),
                            ),
                        )
                    ),
                    now,
                )
                .count { it.key()!!.kind() == StrengthRecords.Kind.FASTEST_DISTANCE }
        assertEquals(1, fastest(1000.0))
        assertEquals(0, fastest(1037.0))
    }

    @Test
    fun eightOutOfTenIsAHardWorkoutAndSevenIsNot() {
        fun demanding(rpe: Double) =
            TrainingRecovery.review(
                    listOf(
                        session(
                            exercise("bench-press"),
                            StrengthSession.SetEntry("a", 5, 60.0, null, false),
                            rpe = rpe,
                        )
                    ),
                    emptyList(),
                    emptyList(),
                    now,
                    utc,
                )
                .evidence()
                .any { it.kind() == "strength" }
        assertTrue(demanding(8.0))
        assertFalse(demanding(7.0))
    }

    @Test
    fun bedtimesAreOnlyCalledIrregularFromAnHour() {
        fun note(shift: Int): Boolean {
            val nights =
                (1L..34L).map { ago ->
                    val date = today.minusDays(ago - 1)
                    // Earlier, as usual, later, and again; the recent week by [shift].
                    val move = (ago % 3 - 1).toInt() * if (ago > 7) 5 else shift
                    val end = date.toEpochDay() * 86_400 + move * 60
                    Observation(
                        "n$ago",
                        Metric.SLEEP_MINUTES,
                        date,
                        Instants.ofEpochSecond(end - 8 * 3600),
                        Instants.ofEpochSecond(end),
                        480.0,
                        "watch",
                        Instants.ofEpochSecond(end),
                    )
                }
            return RecoverySignals.review(nights, emptyList(), emptyList(), now, today)
                .notes
                .isNotEmpty()
        }
        assertTrue(note(90))
        // Far more than this person's usual five minutes, and still an ordinary week.
        assertFalse(note(40))
    }
}
