package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Target
import org.racedaydreams.domain.strength.StrengthSession.SetEntry
import org.racedaydreams.domain.time.*

/** 0.35: simulations, pacing, time plans and recovery. */
class HyroxRehearsalTest {
    private val today = CalendarDates.of(2027, 3, 1)
    private val details = HyroxRace.starting(HyroxDivision.WOMEN)

    private fun race(
        days: Long,
        hyrox: HyroxRace = details,
        state: RaceState = RaceState.UPCOMING,
        effort: RaceEffort = RaceEffort.UNKNOWN,
    ) =
        SeasonRace(
            "r$days",
            RaceGoal(RaceDistance.HYROX, "City", today.plusDays(days), GoalMode.FINISH, null),
            RacePriority.A,
            state,
            null,
            effort,
            hyrox,
        )

    /** A simulation done live: a run and a station in turn, each with its time. */
    private fun simulation(
        id: String,
        daysAgo: Int,
        stations: List<HyroxStation> = HyroxStation.entries,
        purpose: WorkoutBlock.Purpose = WorkoutBlock.Purpose.FULL_SIMULATION,
        runMetres: Double = 1000.0,
        share: Double = 1.0,
        lighter: HyroxStation? = null,
        outcome: BlockOutcome = BlockOutcome.COMPLETED,
        runSeconds: (Int) -> Long = { 300L + it * 5 },
        stationSeconds: Long = 240,
    ): StrengthSession {
        val slots = mutableListOf<Slot>()
        val sets = mutableListOf<StrengthSession.ExerciseSets>()
        val parts = mutableListOf<BlockPart>()
        var clock = 0L
        fun part(slot: Slot, set: SetEntry, seconds: Long) {
            slots += slot
            sets += StrengthSession.ExerciseSets(slot.exercise(), listOf(set))
            parts +=
                BlockPart(
                    BlockPart.Kind.WORK,
                    slot.id(),
                    0,
                    clock,
                    clock + seconds * 1000,
                    BlockPart.Outcome.COMPLETED,
                    set.id(),
                )
            clock += (seconds + 20) * 1000
        }
        stations.forEachIndexed { index, station ->
            val time = runSeconds(index)
            part(
                Slot(
                    "run$index",
                    RunSegment.exercise,
                    Target(1, null, null, null, runMetres, null, null, null),
                    null,
                ),
                SetEntry(
                    "$id-r$index",
                    0,
                    0.0,
                    null,
                    false,
                    null,
                    runMetres,
                    null,
                    measures = SetMeasures(seconds = time),
                ),
                time,
            )
            val p = details.prescription(station)
            val amount = HyroxSimulations.amount(p, share)
            val base = ExerciseCatalog.definition(station.exerciseId)!!.exercise()
            val exercise =
                if (p.metres != null && ExerciseMeasurements.isMachine(station.exerciseId))
                    ExerciseMeasurements.recordedBy(
                        base,
                        StrengthExercise.MeasurementProfile.DISTANCE,
                    )
                else base
            val kg = (p.loadKg ?: 0.0) * if (station == lighter) .5 else 1.0
            part(
                Slot(
                    "station$index",
                    exercise,
                    if (p.metres == null) Target(1, amount, amount, null, null, null, null, null)
                    else Target(1, null, null, null, amount.toDouble(), null, null, null),
                    null,
                ),
                SetEntry(
                    "$id-s$index",
                    if (p.metres == null) amount else 0,
                    kg,
                    null,
                    false,
                    null,
                    if (p.metres == null) null else amount.toDouble(),
                    null,
                    loadBasis =
                        ExerciseConventions.Load.EACH_IMPLEMENT.takeIf {
                            station == HyroxStation.FARMERS_CARRY
                        },
                    measures =
                        SetMeasures(
                            seconds = stationSeconds,
                            sledIncluded =
                                true.takeIf {
                                    station == HyroxStation.SLED_PUSH ||
                                        station == HyroxStation.SLED_PULL
                                },
                            targetMetres = p.targetMetres,
                        ),
                ),
                stationSeconds,
            )
        }
        val block =
            WorkoutBlock(
                "hyrox",
                "Simulation",
                WorkoutBlock.Kind.FOR_TIME,
                purpose,
                slots.map { it.id() },
                rounds = 1,
            )
        // One row for each exercise, as every saved workout has.
        val rows =
            sets
                .groupBy { it.exercise() }
                .map { (exercise, all) ->
                    StrengthSession.ExerciseSets(exercise, all.flatMap { it.sets() })
                }
        return StrengthSession(
            id,
            Instants.ofEpochSecond((today.toEpochDay() - daysAgo) * 86400 + 36000),
            Offsets.ofTotalSeconds(0),
            Durations.ofSeconds(clock / 1000),
            7.0,
            null,
            rows,
            listOf(
                BlockRecord(
                    block,
                    slots,
                    outcome,
                    clock / 1000.0,
                    1,
                    setIds = sets.flatMap { it.sets() }.map { it.id()!! },
                    segments = parts,
                )
            ),
        )
    }

    @Test
    fun onlyTheWholeRaceIsAFullSimulation() {
        fun outcome(session: StrengthSession) = HyroxSimulations.completed(session, details)!!
        val whole = outcome(simulation("a", 5))
        assertEquals(emptyList(), whole.differences)
        assertEquals(HyroxSimulations.Outcome.STANDARD, whole.outcome)
        for (session in
            listOf(
                simulation("b", 5, runMetres = 800.0),
                simulation("c", 5, share = .5),
                simulation("d", 5, lighter = HyroxStation.SLED_PUSH),
            )) {
            val row = outcome(session)
            assertEquals(HyroxSimulations.Outcome.MODIFIED, row.outcome)
            assertTrue(row.differences.isNotEmpty())
        }
        assertEquals(
            HyroxSimulations.Outcome.PART,
            outcome(
                    simulation(
                        "e",
                        5,
                        HyroxStation.entries.take(4),
                        WorkoutBlock.Purpose.PART_SIMULATION,
                    )
                )
                .outcome,
        )
        assertEquals(
            HyroxSimulations.Outcome.UNFINISHED,
            outcome(simulation("f", 5, outcome = BlockOutcome.PARTIAL)).outcome,
        )
        // Never a race result: nothing here can put one into the season.
        assertNull(race(20).hyrox!!.result)
    }

    @Test
    fun aWholeSimulationIsNeverSuggested() {
        fun fits(days: Long, vararg sessions: StrengthSession, hyrox: HyroxRace = details) =
            HyroxSimulations.fits(
                HyroxSimulations.Situation(today, race(days, hyrox), sessions.toList())
            )
        val many = (1..5).map { simulation("m$it", 20 + it * 3) }.toTypedArray()
        for (days in listOf(3L, 9L, 25L, 80L)) for (rows in listOf(emptyArray(), many)) {
            val all = fits(days, *rows)
            assertEquals(1, all.count { it.suggested })
            assertTrue(
                all.single { it.suggested }.type.ordinal <= HyroxSimulations.Type.PART.ordinal
            )
        }
        fun cautions(type: HyroxSimulations.Type, days: Long) =
            fits(days, *many).single { it.type == type }.cautions
        assertTrue(cautions(HyroxSimulations.Type.PART, 25).isEmpty())
        assertTrue(cautions(HyroxSimulations.Type.PART, 9).isNotEmpty())
        assertTrue(cautions(HyroxSimulations.Type.FULL, 25).any { "first race" in it })
        val tired =
            HyroxSimulations.fits(
                HyroxSimulations.Situation(today, race(40), many.toList(), tired = true)
            )
        assertEquals(HyroxSimulations.Type.PRACTICE, tired.single { it.suggested }.type)
    }

    @Test
    fun anOwnSimulationKeepsItsOrderAndSaysThatItIsModified() {
        fun build(setup: HyroxSimulations.Setup, kind: HyroxSessions.Kind) =
            HyroxSessions.build(
                "w",
                1,
                Instants.ofEpochSecond(today.toEpochDay() * 86400),
                HyroxSessions.Request(
                    kind,
                    details,
                    HyroxPhase.SPECIFIC,
                    45,
                    today,
                    HyroxAssessment.of(details, emptyList(), today),
                    GymNowWorkouts.capabilities(setOf("full gym")),
                    setup = setup,
                ),
            )!!
        val half =
            build(HyroxSimulations.Setup(HyroxStation.entries, 500, .5), HyroxSessions.Kind.FULL)
        assertEquals("HYROX modified simulation", half.definition.title())
        assertEquals(HyroxStation.entries, half.stations)
        assertTrue(
            half.definition
                .slots()
                .filter { RunSegment.matches(it.exercise().id()) }
                .all { it.target()!!.metres() == 500.0 }
        )
        assertEquals(
            50,
            half.definition
                .slots()
                .single { it.exercise().id() == "wall-ball" }
                .target()!!
                .minimumReps(),
        )
        val three = listOf(HyroxStation.SKI, HyroxStation.ROW, HyroxStation.WALL_BALL)
        val part = build(HyroxSimulations.Setup(three), HyroxSessions.Kind.PART)
        assertEquals("HYROX part simulation", part.definition.title())
        assertEquals(three, part.stations)
        assertFailsWith<IllegalArgumentException> { HyroxSimulations.Setup(three.reversed()) }
    }

    @Test
    fun aTargetIsDividedExactlyAndNeverPresentedAsAPrediction() {
        val inputs = HyroxTimePlan.Inputs(today, details, emptyList())
        for (target in listOf(2400L, 5399L, 5400L, 7201L, 10800L)) {
            val plan = HyroxTimePlan.allocate(target, inputs).plan!!
            assertEquals(target, plan.parts.sumOf { it.seconds })
            assertEquals(17, plan.parts.size)
            assertEquals(HyroxTimePlan.Basis.STUDY, plan.basis)
            assertTrue(plan.parts.all { it.seconds > 0 && it.low < it.high && it.recorded == null })
        }
        val nothing = HyroxTimePlan.outlook(inputs)
        assertNull(nothing.estimate)
        assertEquals(2, nothing.missing.size)
        assertNull(HyroxTimePlan.allocate(60, inputs).plan)
        val doubles = HyroxRace.starting(HyroxDivision.DOUBLES_WOMEN)
        val shared = HyroxTimePlan.allocate(5400, HyroxTimePlan.Inputs(today, doubles, emptyList()))
        assertNull(shared.plan)
        assertNotNull(shared.why)
    }

    @Test
    fun ownResultsReplaceTheStudyAndCarryAnEstimate() {
        val one = simulation("a", 10)
        val inputs = HyroxTimePlan.Inputs(today, details, listOf(one))
        val times = HyroxTimePlan.recorded(inputs)
        assertTrue(times.size >= 7, "$times")
        val plan = HyroxTimePlan.allocate(5400, inputs).plan!!
        assertEquals(HyroxTimePlan.Basis.OWN, plan.basis)
        assertEquals(5400, plan.parts.sumOf { it.seconds })
        assertEquals(240, plan.parts.first { it.station == HyroxStation.SKI }.recorded)
        val estimate = HyroxTimePlan.outlook(inputs).estimate!!
        assertTrue(estimate.low < estimate.high)
        // Old work says nothing about today.
        assertNull(
            HyroxTimePlan.outlook(
                    HyroxTimePlan.Inputs(today, details, listOf(simulation("old", 200)))
                )
                .estimate
        )
        // Shorter or lighter work never stands in for the race's.
        assertTrue(
            HyroxTimePlan.recorded(
                    HyroxTimePlan.Inputs(today, details, listOf(simulation("h", 10, share = .5)))
                )
                .isEmpty()
        )
    }

    @Test
    fun aComparableRaceGivesItsPatternAndAnotherDivisionDoesNot() {
        val result =
            HyroxResult(
                5600,
                (1..8).associateWith { 340L + it * 10 },
                HyroxStation.entries.associateWith { 220L + it.ordinal * 15 },
            )
        val raced = race(-60, details.copy(result = result), RaceState.COMPLETED)
        val plan =
            HyroxTimePlan.allocate(
                    5300,
                    HyroxTimePlan.Inputs(today, details, emptyList(), listOf(raced)),
                )
                .plan!!
        assertEquals(HyroxTimePlan.Basis.RACE, plan.basis)
        assertEquals(5300, plan.parts.sumOf { it.seconds })
        val runs = plan.parts.filter { it.kind == HyroxTimePlan.Kind.RUN }.map { it.seconds }
        assertEquals(runs.sorted(), runs)
        val pro = HyroxRace.starting(HyroxDivision.WOMEN_PRO)
        val other = HyroxTimePlan.Inputs(today, pro, emptyList(), listOf(raced))
        assertEquals(HyroxTimePlan.Basis.STUDY, HyroxTimePlan.allocate(5300, other).plan!!.basis)
        assertNull(HyroxTimePlan.outlook(other).estimate)
        // A race with parts missing is not a pattern.
        val gaps = raced.copy(hyrox = details.copy(result = HyroxResult(5600)))
        assertEquals(
            HyroxTimePlan.Basis.STUDY,
            HyroxTimePlan.allocate(
                    5300,
                    HyroxTimePlan.Inputs(today, details, emptyList(), listOf(gaps)),
                )
                .plan!!
                .basis,
        )
    }

    @Test
    fun freshAndTiredRunsAreComparedOnlyWhenThereAreEnough() {
        val one = simulation("a", 20, HyroxStation.entries.take(4))
        assertNull(HyroxPacing.difference(listOf(one), today))
        val two = simulation("b", 6, HyroxStation.entries.take(4))
        val found = HyroxPacing.difference(listOf(one, two), today)!!
        assertEquals(6, found.runs)
        assertEquals(10.0, found.typical, .01)
        assertEquals(5.0 to 15.0, found.least to found.most)
        // The same workout twice is still one workout.
        assertNull(HyroxPacing.difference(listOf(one, one), today))
        assertNull(HyroxPacing.difference(listOf(one, two), today.plusDays(200)))
    }

    @Test
    fun recoveryFollowsTheRaceAndTheAthlete() {
        fun guide(daysAgo: Long, effort: RaceEffort, tired: Boolean = false) =
            HyroxRecovery.after(
                RaceSeason(listOf(race(-daysAgo, details, RaceState.COMPLETED, effort))),
                today,
                tired,
            )
        val easy = HyroxRecovery.Stage.EASY
        val back = HyroxRecovery.Stage.RETURN
        val done = HyroxRecovery.Stage.DONE
        assertEquals(easy, guide(5, RaceEffort.HARD)!!.stage)
        assertEquals(back, guide(6, RaceEffort.HARD)!!.stage)
        assertEquals(done, guide(8, RaceEffort.HARD)!!.stage)
        assertEquals(easy, guide(7, RaceEffort.VERY_HARD)!!.stage)
        assertEquals(back, guide(10, RaceEffort.VERY_HARD)!!.stage)
        // An easy race is still more than an hour of work, so the days are not cut.
        assertEquals(easy, guide(5, RaceEffort.EASY)!!.stage)
        assertEquals(back, guide(12, RaceEffort.HARD, tired = true)!!.stage)
        assertNull(guide(30, RaceEffort.HARD))
        assertNull(HyroxRecovery.after(RaceSeason(listOf(race(-3))), today, false))
    }

    private val asOf = Instants.ofEpochSecond((today.toEpochDay() + 2) * 86400)

    @Test
    fun progressNamesWhatIsUnknownAndCountsOnlyWhatWasDone() {
        val empty =
            HyroxProgress.overview(race(60), emptyList(), null, emptySet(), today, null, asOf)
        assertEquals(HyroxStation.entries, empty.missing)
        assertEquals(0 to 0, empty.recorded to empty.raceWork)
        assertNull(empty.phase)
        assertNull(empty.difference)
        assertEquals(3, empty.priorities.size)
        // Today is a Monday, so a workout yesterday belongs to last week.
        val one = simulation("a", 1)
        val two = simulation("b", 9, HyroxStation.entries.take(4))
        val seen =
            HyroxProgress.overview(
                race(60),
                listOf(one, two, one),
                null,
                emptySet(),
                today,
                30.0,
                asOf,
            )
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 1, 0), seen.weeks.map { it.workouts })
        assertEquals(8, seen.weeks[6].stations)
        assertEquals(8000.0, seen.weeks[6].runMetres)
        assertEquals(8 to 8, seen.recorded to seen.raceWork)
        assertEquals(2, seen.simulations.size)
        assertEquals(6 + 4 + 0, seen.difference!!.runs)
        // In race week nothing new is asked for.
        val last = HyroxProgress.overview(race(3), emptyList(), null, emptySet(), today, null, asOf)
        assertEquals(1, last.priorities.size)
        val past = HyroxProgress.overview(race(-3), listOf(one), null, emptySet(), today, 1.0, asOf)
        assertEquals(emptyList(), past.priorities)
    }

    @Test
    fun aTrendComparesOnlyTheSameWork() {
        fun trend(vararg sessions: StrengthSession) =
            HyroxProgress.trend(
                HyroxAssessment.of(details, sessions.toList(), today).first {
                    it.station == HyroxStation.SLED_PUSH
                }
            )
        val before = simulation("a", 20)
        assertNull(trend(before))
        val faster = trend(before, simulation("b", 5, stationSeconds = 225))!!
        assertEquals("50 m: 0:15 faster than the time before" to true, faster.text to faster.better)
        assertNull(trend(before, simulation("b", 5, stationSeconds = 200, share = .5)))
        assertNull(
            trend(
                before,
                simulation("b", 5, stationSeconds = 200, lighter = HyroxStation.SLED_PUSH),
            )
        )
    }

    @Test
    fun aTypedResultIsKeptExactlyAndNothingIsInvented() {
        assertEquals(272, HyroxResults.parse(" 4:32 ", "Run 1"))
        assertEquals(5107, HyroxResults.parse("1:25:07", "Finish"))
        assertNull(HyroxResults.parse("  ", "Run 1"))
        for (wrong in
            listOf("4", "4:7", "4:75", "-1:20", "1:75:00", "a:10", "4:32:10:1")) assertFailsWith<
            IllegalArgumentException
        >(
            wrong
        ) {
            HyroxResults.parse(wrong, "Run 1")
        }
        val entry =
            HyroxResults.Entry(
                "1:25:07",
                List(8) { if (it < 3) "5:0$it" else "" },
                List(8) { if (it == 1) "3:40" else "" },
                notes = " Cold hall ",
            )
        val result = entry.result()
        assertEquals(mapOf(1 to 300L, 2 to 301L, 3 to 302L), result.runSeconds)
        assertEquals(mapOf(HyroxStation.SLED_PUSH to 220L), result.stationSeconds)
        assertNull(result.totalRunSeconds)
        assertNull(result.transitionSeconds)
        assertEquals(entry.copy(notes = "Cold hall"), HyroxResults.Entry.of(result))
        // Without hours it would be read as a race of 85 minutes: "85:07" is accepted, "25:07" too.
        assertFailsWith<IllegalArgumentException> { HyroxResults.Entry("4:32").result() }
        assertFailsWith<IllegalArgumentException> { HyroxResults.Entry().result() }
        val stopped = HyroxResults.Entry("1:25:07", finished = false).result()
        assertNull(stopped.finishSeconds)
        assertFalse(stopped.finished)
    }

    @Test
    fun aResultIsComparedWithTheTargetAndOnlyWithTheSameRace() {
        fun done(days: Long, division: HyroxDivision, finish: Long, target: Long?, runs: Long) =
            race(days, state = RaceState.COMPLETED)
                .copy(
                    id = "$days",
                    goal =
                        RaceGoal(
                            RaceDistance.HYROX,
                            "Race $days",
                            today.plusDays(days),
                            if (target == null) GoalMode.FINISH else GoalMode.TARGET_TIME,
                            target?.let(Durations::ofSeconds),
                        ),
                    hyrox =
                        HyroxRace.starting(division)
                            .copy(
                                result =
                                    HyroxResult(
                                        finish,
                                        (1..8).associateWith { runs + if (it > 5) 30 else 0 },
                                        HyroxStation.entries.associateWith { 240L },
                                    )
                            ),
                )
        val before = done(-90, HyroxDivision.WOMEN, 6000, null, 360)
        val pro = done(-60, HyroxDivision.WOMEN_PRO, 5000, null, 300)
        val now = done(-2, HyroxDivision.WOMEN, 5700, 5400, 330)
        val seen = HyroxResults.analyse(now, listOf(before, pro, now), emptyList())!!
        assertEquals(before, seen.previous)
        assertEquals(16, seen.rows.size)
        assertEquals(330L * 8 + 90, seen.running)
        assertEquals(5700 - (330L * 8 + 90) - 1920, seen.transitions)
        assertEquals(360L, seen.rows.first().previous)
        assertTrue(seen.findings.first().startsWith("5:00 slower than your target"))
        assertTrue(seen.findings.any { "5:00 faster than Race -90" in it })
        assertTrue(seen.findings.any { "last three runs were 0:30 slower" in it })
        // The plan is made from what was known before, never from this result.
        assertEquals(HyroxTimePlan.Basis.RACE, seen.plan!!.basis)
        assertEquals(5400L, seen.plan.parts.sumOf { it.seconds })
        assertNull(HyroxResults.analyse(race(20), emptyList(), emptyList()))
        val partial =
            now.copy(hyrox = now.hyrox!!.copy(result = HyroxResult(5700, mapOf(1 to 300L))))
        val little = HyroxResults.analyse(partial, listOf(partial), emptyList())!!
        assertNull(little.running)
        assertNull(little.stations)
        assertNull(little.transitions)
        assertTrue(little.findings.any { it.startsWith("15 parts have no time") })
    }

    @Test
    fun everyKindOfPracticeCanBeReviewed() {
        val situation = HyroxSimulations.Situation(today, race(60))
        val gym = GymNowWorkouts.capabilities(setOf("full gym"))
        fun build(type: HyroxSimulations.Type, setup: HyroxSimulations.Setup? = null) =
            HyroxSimulations.build(type, setup, 60, situation, gym, emptySet(), "id", asOf)
                .definition
        fun stations(definition: GymWorkoutDefinition) =
            definition.slots().mapNotNull { HyroxStation.of(it.exercise().id()) }
        for (type in
            listOf(HyroxSimulations.Type.PRACTICE, HyroxSimulations.Type.SHORT)) assertTrue(
            stations(build(type)).isNotEmpty(),
            type.name,
        )
        val chosen = listOf(HyroxStation.SKI, HyroxStation.ROW)
        val part = build(HyroxSimulations.Type.PART, HyroxSimulations.Setup(chosen, 400, .5))
        assertEquals(chosen, stations(part))
        assertEquals(
            listOf(400.0, 500.0, 400.0, 500.0),
            part.slots().map { it.target()!!.metres() },
        )
        val full = build(HyroxSimulations.Type.FULL)
        assertEquals(HyroxStation.entries.toList(), stations(full))
        assertEquals(
            WorkoutBlock.Purpose.FULL_SIMULATION,
            full.structure()!!.blocks.single { it.purpose.hyrox }.purpose,
        )
        assertFailsWith<IllegalArgumentException> { build(HyroxSimulations.Type.PART) }
    }
}
