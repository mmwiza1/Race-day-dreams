package org.racedaydreams.domain.hyrox

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

class HyroxRaceTest {
    private val today = CalendarDates.of(2027, 1, 4)
    private val men = HyroxRace.starting(HyroxDivision.MEN)

    private fun goal(distance: RaceDistance = RaceDistance.HYROX) =
        RaceGoal(distance, "", today.plusDays(84), GoalMode.FINISH, null)

    @Test
    fun aRaceIsHyroxOnlyWithItsDetails() {
        assertFailsWith<IllegalArgumentException> { SeasonRace("a", goal()) }
        assertFailsWith<IllegalArgumentException> {
            SeasonRace("a", goal(RaceDistance.TEN_K), hyrox = men)
        }
        val race = SeasonRace("a", goal(), hyrox = men)
        assertNull(race.withGoal(goal(RaceDistance.TEN_K)).hyrox)
        assertFailsWith<IllegalArgumentException> {
            race.copy(hyrox = men.copy(result = HyroxResult(5000)))
        }
    }

    @Test
    fun aHyroxTimeIsNeverAPace() {
        assertFailsWith<IllegalArgumentException> {
            PacePolicy.targetPace(5400, RaceDistance.HYROX, UnitSystem.METRIC)
        }
        assertFalse(RaceDistance.HYROX.isRunningRace())
        assertFalse(RaceDistance.HYROX in RaceDistance.running())
        assertEquals(7, PostRaceRecovery.window(RaceDistance.HYROX)!!.noHardDays)
    }

    @Test
    fun resultsKeepMissingPartsMissing() {
        val runs = (1..8).associateWith { 300L }
        val stations = HyroxStation.entries.associateWith { 240L }
        assertNull(HyroxResult(5400, runs - 3).totalRunSeconds)
        assertNull(HyroxResult(5400, runs).transitionSeconds)
        assertEquals(1080, HyroxResult(5400, runs, stations).transitionSeconds)
        assertEquals(400, HyroxResult(5400, runs, stations, 400).transitionSeconds)
        assertFailsWith<IllegalArgumentException> { HyroxResult(4000, runs, stations) }
        assertFailsWith<IllegalArgumentException> { HyroxResult(5400, finished = false) }
    }

    @Test
    fun phasesCoverEveryDayOnceAndDropTheEarlyOnesFirst() {
        for (days in 1..260) for (beginner in listOf(true, false)) {
            val race = today.plusDays(days.toLong())
            val spans = HyroxPhases.plan(today, race, beginner)
            assertEquals(today, spans.first().start)
            assertEquals(race.minusDays(1), spans.last().end)
            assertEquals(HyroxPhase.TAPER, spans.last().phase)
            spans.zipWithNext { a, b ->
                assertEquals(a.end.plusDays(1), b.start)
                assertTrue(a.phase < b.phase)
            }
            assertTrue(spans.last().let { it.end.toEpochDay() - it.start.toEpochDay() } < 14)
        }
        fun phases(weeks: Long) =
            HyroxPhases.plan(today, today.plusWeeks(weeks), false).map { it.phase }
        assertEquals(listOf(HyroxPhase.SPECIFIC, HyroxPhase.TAPER), phases(3))
        assertEquals(HyroxPhase.entries.drop(1), phases(6))
        assertEquals(HyroxPhase.entries.toList(), phases(12))
        assertTrue(HyroxPhases.plan(today, today, false).isEmpty())
    }

    private fun session(id: String, exercise: String, vararg sets: StrengthSession.SetEntry) =
        StrengthSession(
            id,
            Instants.ofEpochSecond(today.minusDays(3).toEpochDay() * 86400 + 36000),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            7.0,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition(exercise)!!.exercise(),
                    sets.toList(),
                )
            ),
        )

    private fun sled(id: String, kg: Double, metres: Double, included: Boolean?) =
        StrengthSession.SetEntry(
            id,
            0,
            kg,
            null,
            false,
            null,
            metres,
            null,
            measures = SetMeasures(seconds = 120, sledIncluded = included),
        )

    @Test
    fun aSledWithoutItsConventionIsNotARaceLoad() {
        fun push(set: StrengthSession.SetEntry) =
            HyroxAssessment.of(men, listOf(session("s", "sled-push", set)), today).first {
                it.station == HyroxStation.SLED_PUSH
            }
        assertTrue(push(sled("a", 152.0, 50.0, true)).raceWorkDone)
        assertFalse(push(sled("a", 152.0, 50.0, false)).raceWorkDone)
        val unknown = push(sled("a", 152.0, 50.0, null))
        assertFalse(unknown.raceWorkDone)
        assertNotNull(unknown.efforts.single().loadProblem)
        assertFalse(push(sled("a", 152.0, 25.0, true)).raceWorkDone)
    }

    @Test
    fun aSubstituteIsNotAStationAndUnknownIsNotZero() {
        val dragged = session("s", "sled-pull", sled("a", 103.0, 50.0, true))
        val stations =
            HyroxAssessment.of(
                men.copy(confidence = mapOf(HyroxStation.ROW to StationConfidence.PRACTISED)),
                listOf(dragged),
                today,
            )
        assertEquals(8, stations.size)
        assertEquals(
            listOf(HyroxStation.ROW),
            stations.filter { it.state != HyroxAssessment.State.NOT_ASSESSED }.map { it.station },
        )
        assertTrue(stations.all { it.efforts.isEmpty() })
    }

    private fun assess(
        race: HyroxRace = men,
        weeks: Long = 12,
        change: HyroxFeasibility.Inputs.() -> HyroxFeasibility.Inputs = { this },
    ) =
        HyroxFeasibility.assess(
            race,
            HyroxAssessment.of(race, emptyList(), today),
            HyroxFeasibility.Inputs(
                    today,
                    today.plusWeeks(weeks),
                    weeklyKm = 25.0,
                    longestRunKm = 10.0,
                    runsPerWeek = 3,
                )
                .change(),
        )

    @Test
    fun feasibilitySaysWhatIsKnownAndPromisesNothing() {
        assertEquals(HyroxFeasibility.State.COMPLETION, assess().state)
        assertEquals(HyroxFeasibility.State.LIMITED, assess(weeks = 3).state)
        assertEquals(HyroxFeasibility.State.LIMITED, assess { copy(weeklyKm = 5.0) }.state)
        assertEquals(HyroxFeasibility.State.INSUFFICIENT, assess { copy(weeklyKm = null) }.state)
        assertEquals(
            HyroxFeasibility.State.INSUFFICIENT,
            assess { copy(targetSeconds = 4800) }.state,
        )
        assertEquals(
            HyroxFeasibility.State.AMBITIOUS,
            assess { copy(targetSeconds = 4200, estimate = 5000L..5600L) }.state,
        )
        assertEquals(
            HyroxFeasibility.State.PERFORMANCE,
            assess { copy(targetSeconds = 5200, estimate = 5000L..5600L) }.state,
        )
        val all =
            listOf(assess(), assess(weeks = 2), assess { copy(targetSeconds = 4800) }).flatMap { a
                ->
                a.findings.map { it.text } + a.suggestions + a.summary
            }
        for (text in all) for (word in listOf("%", "probab", "guarantee", "readiness")) assertFalse(
            word in text.lowercase(),
            text,
        )
    }

    @Test
    fun missingEquipmentGoalsAndCloseRacesAreExplained() {
        val a =
            assess(men.copy(equipment = men.equipment - HyroxStation.SLED_PUSH)) {
                copy(
                    strengthGoals = listOf("Back squat 100 kg × 10"),
                    otherRaces = listOf("Spring Half" to -10L, "Autumn 10K" to 90L),
                )
            }
        fun text(topic: HyroxFeasibility.Topic) =
            a.findings.filter { it.topic == topic }.joinToString { it.text }
        assertTrue("sled push" in text(HyroxFeasibility.Topic.EQUIPMENT))
        assertTrue("stays a goal" in text(HyroxFeasibility.Topic.STRENGTH))
        assertTrue("10 days before" in text(HyroxFeasibility.Topic.RACES))
        assertFalse("Autumn" in text(HyroxFeasibility.Topic.RACES))
    }
}
