package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.health.HealthExports
import org.racedaydreams.domain.presentation.DashboardAnalytics.Period
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.StrengthExercise.MeasurementProfile
import org.racedaydreams.domain.strength.StrengthRecords.Kind
import org.racedaydreams.domain.strength.StrengthSession.*
import org.racedaydreams.domain.time.*

class ConditioningAnalytics034Test {
    private val first = Instants.ofEpochSecond(1767607200, 0)
    private val today = CalendarDates.of(2026, 1, 25)
    private var next = 0

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private val ski = exercise("ski-erg")

    private fun set(
        reps: Int = 0,
        kg: Double = 0.0,
        seconds: Long? = null,
        metres: Double? = null,
        more: SetMeasures? = null,
    ) = SetEntry("s${++next}", reps, kg, null, false, seconds, metres, null).withMeasures(more)

    private fun session(
        day: Int,
        groups: List<Pair<StrengthExercise, List<SetEntry>>>,
        blocks: List<BlockRecord> = emptyList(),
        minutes: Long = 40,
    ) =
        StrengthSession(
            "w$day",
            Instants.ofEpochSecond(first.getEpochSecond() + day * 86400L, 0),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(minutes),
            null,
            null,
            groups.map { ExerciseSets(it.first, it.second) },
            blocks,
        )

    private fun bests(vararg sessions: StrengthSession) =
        StrengthAchievements.all(
            StrengthRecords.progression(
                sessions.toList(),
                Instants.ofEpochSecond(first.getEpochSecond() + 9999999, 0),
            )
        )

    @Test
    fun onlyTheSameDistanceOrTimeIsCompared() {
        val byDistance = ExerciseMeasurements.recordedBy(ski, MeasurementProfile.DISTANCE)
        fun row(day: Int, metres: Double, seconds: Long) =
            session(
                day,
                listOf(byDistance to listOf(set(metres = metres, more = SetMeasures(seconds)))),
            )
        // Less time over 500 m wins; more time does not; 100 m is another history.
        val found =
            bests(row(0, 500.0, 120), row(1, 500.0, 125), row(2, 100.0, 18), row(3, 500.0, 115))
        val fastest = found.single { it.kind() == Kind.FASTEST_DISTANCE }
        assertEquals("w3", fastest.workoutId())
        assertEquals(115.0, fastest.point.value())
        assertEquals(120.0, fastest.previous)

        fun sprint(day: Int, seconds: Long, metres: Double) =
            session(
                day,
                listOf(ski to listOf(set(seconds = seconds, more = SetMeasures(metres = metres)))),
            )
        val far = bests(sprint(0, 30, 140.0), sprint(1, 60, 270.0), sprint(2, 30, 150.0))
        assertEquals(
            listOf("w2" to 150.0),
            far.filter { it.kind() == Kind.DISTANCE_IN_TIME }
                .map { it.workoutId() to it.point.value() },
        )
        // A distance without a time makes no time record.
        assertTrue(
            StrengthRecords.progression(
                    listOf(session(0, listOf(byDistance to listOf(set(metres = 500.0))))),
                    Instants.ofEpochSecond(first.getEpochSecond() + 999999, 0),
                )
                .none { StrengthRecords.conditioning(it.key()!!.kind()) }
        )
    }

    @Test
    fun carriesCompareLoadOverTheSameDistanceOnly() {
        val carry = exercise("farmers-carry")
        fun row(day: Int, kg: Double, metres: Double) =
            session(day, listOf(carry to listOf(set(kg = kg, metres = metres))))
        val found = bests(row(0, 20.0, 100.0), row(1, 32.0, 20.0), row(2, 24.0, 100.0))
        val heaviest = found.single { it.kind() == Kind.LOAD_FOR_DISTANCE }
        assertEquals(24.0, heaviest.point.value())
        assertEquals(20.0, heaviest.previous)
        assertEquals(100.0, heaviest.point.key()!!.metres())
    }

    @Test
    fun repetitionsCountInTheSameTimeOnly() {
        val jacks = exercise("push-up")
        fun row(day: Int, reps: Int, seconds: Long) =
            session(day, listOf(jacks to listOf(set(reps, more = SetMeasures(seconds)))))
        val found =
            bests(row(0, 30, 30), row(1, 55, 60), row(2, 34, 30)).filter {
                it.kind() == Kind.REPETITIONS_IN_TIME
            }
        assertEquals(listOf(34.0), found.map { it.point.value() })
    }

    private fun slot(id: String, exercise: String, reps: Int, kg: Double? = null) =
        GymWorkoutDefinition.Slot(
            id,
            exercise(exercise),
            GymWorkoutDefinition.Target(1, reps, reps, null, null, null, null, kg),
            null,
        )

    private fun amrap(
        day: Int,
        rounds: Int,
        partial: Int? = null,
        outcome: BlockOutcome = BlockOutcome.COMPLETED,
        seconds: Int = 300,
        reps: Int = 10,
        kg: Double = 16.0,
        kind: WorkoutBlock.Kind = WorkoutBlock.Kind.AMRAP,
        elapsed: Double? = 300.0,
        title: String = "Finisher",
    ): StrengthSession {
        val swing = set(reps, kg)
        val push = set(10)
        val bench = set(5, 80.0)
        val slots = listOf(slot("a", "kettlebell-swing", reps, kg), slot("b", "push-up", 10))
        val block =
            WorkoutBlock(
                "x$day",
                title,
                kind,
                WorkoutBlock.Purpose.FINISHER,
                listOf("a", "b"),
                seconds = seconds,
                rounds = if (kind == WorkoutBlock.Kind.FOR_TIME) 3 else null,
            )
        return session(
            day,
            listOf(
                exercise("bench-press") to listOf(bench),
                exercise("kettlebell-swing") to listOf(swing),
                exercise("push-up") to listOf(push),
            ),
            listOf(
                BlockRecord(
                    block,
                    slots,
                    outcome,
                    elapsed,
                    rounds,
                    partial,
                    emptyList(),
                    listOf(swing.id(), push.id()),
                )
            ),
        )
    }

    @Test
    fun onlyIdenticalBlocksShareABest() {
        val rows =
            ConditioningAnalytics.benchmarks(
                listOf(
                    amrap(0, 5, 3),
                    amrap(1, 5, 9, title = "Renamed"),
                    amrap(2, 9, seconds = 600),
                    amrap(3, 9, reps = 5),
                    amrap(4, 9, kg = 8.0),
                    amrap(5, 9, outcome = BlockOutcome.PARTIAL),
                )
            )
        assertEquals(4, rows.size)
        val same = rows.single { it.attempts.size == 3 }
        // A stopped attempt is kept as a result and never becomes a best.
        assertEquals("w1", same.best!!.workoutId)
        assertEquals(listOf(false, true, false), same.attempts.map { it.improvement })
        assertNull(same.attempts.last().value)
    }

    @Test
    fun aCappedOrShortRaceIsNeverTheFastest() {
        fun race(day: Int, rounds: Int, elapsed: Double?, outcome: BlockOutcome) =
            amrap(
                day,
                rounds,
                outcome = outcome,
                elapsed = elapsed,
                kind = WorkoutBlock.Kind.FOR_TIME,
            )
        val only =
            ConditioningAnalytics.benchmarks(
                    listOf(
                        race(0, 3, 250.0, BlockOutcome.COMPLETED),
                        race(1, 2, 100.0, BlockOutcome.COMPLETED),
                        race(2, 2, 90.0, BlockOutcome.CAP_REACHED),
                        race(3, 3, null, BlockOutcome.COMPLETED),
                        race(4, 3, 240.0, BlockOutcome.COMPLETED),
                    )
                )
                .single()
        assertEquals(listOf(250.0, null, null, null, 240.0), only.attempts.map { it.value })
        assertEquals("w4", only.best!!.workoutId)
        assertTrue(only.attempts.last().improvement)
    }

    @Test
    fun aMixedWorkoutIsOneWorkoutAndItsRoundsAreNotStrengthSets() {
        val mixed = amrap(0, 5)
        val facts = StrengthSetFacts.facts(mixed)
        assertEquals(1, facts.count { it.working })
        assertEquals(2, facts.count { it.conditioning })
        val summary = ConditioningAnalytics.summary(mixed)
        assertEquals(2400.0, summary.totalSeconds)
        assertEquals(300.0, summary.conditioningSeconds)
        // Nobody measured work and rest inside the block, so neither is claimed.
        assertNull(summary.activeSeconds)
        assertNull(summary.easySeconds)
        assertEquals(1, summary.workingSets)
        assertEquals(1, HealthExports.strength(listOf(mixed)).size)

        val report = ConditioningAnalytics.report(listOf(mixed, mixed), today, Period.FOUR_WEEKS)
        assertEquals(1, report.sessions.size)
        assertEquals(300.0, report.seconds)
        assertEquals(1, report.weeks.sumOf { it.sessions })
        assertEquals(
            setOf("kettlebell-swing", "push-up"),
            report.stations.map { it.exerciseId }.toSet(),
        )
    }

    @Test
    fun ordinaryStrengthHasNoConditioningAndMachinesKeepTheirPlace() {
        val plain = session(0, listOf(exercise("bench-press") to listOf(set(5, 80.0))))
        assertFalse(ConditioningAnalytics.any(listOf(plain)))
        val machine =
            session(
                1,
                listOf(
                    ski to
                        listOf(set(seconds = 30, more = SetMeasures(metres = 150.0, calories = 9)))
                ),
            )
        assertTrue(ConditioningAnalytics.any(listOf(machine)))
        assertEquals(30.0, ConditioningAnalytics.summary(machine).conditioningSeconds)
        val station =
            ConditioningAnalytics.report(listOf(machine), today, Period.FOUR_WEEKS)
                .stations
                .single()
        assertEquals(9, station.machineCalories)
        assertEquals(150.0, station.metres)
        // As before 0.34: a machine effort in an ordinary workout is still one of its sets.
        assertEquals(1, StrengthSetFacts.facts(machine).count { it.working })
    }

    @Test
    fun answeredIntervalsGiveWorkAndEasyTime() {
        val effort = set(seconds = 30)
        val block =
            WorkoutBlock(
                "i",
                "Intervals",
                WorkoutBlock.Kind.INTERVALS,
                slotIds = listOf("a"),
                rounds = 5,
                workSeconds = 30,
                restSeconds = 60,
            )
        val slot =
            GymWorkoutDefinition.Slot(
                "a",
                ski,
                GymWorkoutDefinition.Target(1, null, null, 30, null, null, null, null),
                null,
            )
        val record =
            BlockRecord(
                block,
                listOf(slot),
                BlockOutcome.PARTIAL,
                390.0,
                null,
                null,
                listOf(
                    IntervalResult(0, IntervalResult.Outcome.COMPLETED),
                    IntervalResult(1, IntervalResult.Outcome.COMPLETED),
                    IntervalResult(2, IntervalResult.Outcome.SKIPPED),
                ),
                listOf(effort.id()),
            )
        val summary =
            ConditioningAnalytics.summary(session(0, listOf(ski to listOf(effort)), listOf(record)))
        assertEquals(60.0, summary.activeSeconds)
        assertEquals(120.0, summary.easySeconds)
        assertEquals(390.0, summary.conditioningSeconds)
    }

    @Test
    fun ropesAndJumpsHaveOnlyTheRecordsOfOneExactTime() {
        val jacks = exercise("jumping-jack")
        val timed = jacks.measurement().usesDuration()
        fun row(day: Int, reps: Int) =
            session(
                day,
                listOf(
                    jacks to
                        listOf(
                            if (timed) set(seconds = 30, more = SetMeasures(repetitions = reps))
                            else set(reps, more = SetMeasures(30))
                        )
                ),
            )
        val points =
            StrengthRecords.progression(
                listOf(row(0, 30), row(1, 34)),
                Instants.ofEpochSecond(first.getEpochSecond() + 999999, 0),
            )
        assertEquals(setOf(Kind.REPETITIONS_IN_TIME), points.map { it.key()!!.kind() }.toSet())
        assertEquals(listOf(30.0, 34.0), points.map { it.value() })
        assertTrue(ConditioningAnalytics.any(listOf(row(0, 30))))
    }

    @Test
    fun aFinisherNeverChangesTheStrengthEvidence() {
        val mixed = amrap(0, 5)
        val kept = ConditioningAnalytics.strengthOnly(listOf(mixed)).single()
        assertEquals(listOf("bench-press"), kept.exercises().map { it.exercise().id() })
        val plain = session(1, listOf(exercise("bench-press") to listOf(set(5, 80.0))))
        assertSame(plain, ConditioningAnalytics.strengthOnly(listOf(plain)).single())
        val week =
            StrengthVolume.weekly(
                listOf(mixed),
                CalendarDates.of(2026, 1, 5),
                1,
                Instants.ofEpochSecond(first.getEpochSecond() + 99999, 0),
            )
        assertEquals(1, week.single().workingSets())
    }
}
