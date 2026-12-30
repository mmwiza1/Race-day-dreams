package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot
import org.racedaydreams.domain.strength.GymWorkoutDefinition.SlotRule
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Target
import org.racedaydreams.domain.time.*

/** 0.41 C: help, most in a time, a time to finish in, and exercises with their own rules. */
class FlexibleMeasurements041Test {
    private val at = Instant.parse("2026-12-30T10:00:00Z")

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun set(id: String, reps: Int, also: SetMeasures? = null, kg: Double = 0.0) =
        StrengthSession.SetEntry.measured(id, reps, kg, 8.0, false, null, null, null, also)

    private fun session(id: String, day: Long, exercise: String, set: StrengthSession.SetEntry) =
        StrengthSession(
            id,
            at.plusSeconds(day * 86400),
            ZoneOffset.UTC,
            Durations.ofSeconds(1800),
            null,
            "",
            listOf(StrengthSession.ExerciseSets(exercise(exercise), listOf(set))),
        )

    private val green = Assistance(Assistance.Kind.BAND, band = "Green")

    @Test
    fun helpIsOnlyForBodyweightExercisesAndNeverBesideWeight() {
        assertTrue(
            ExerciseMeasurements.Extra.ASSISTANCE in ExerciseMeasurements.extras(exercise("pull-up"))
        )
        for (id in listOf("weighted-pull-up", "bench-press", "plank")) {
            assertFalse(
                ExerciseMeasurements.Extra.ASSISTANCE in ExerciseMeasurements.extras(exercise(id)),
                id,
            )
            if (id != "plank")
                assertFailsWith<IllegalArgumentException>(id) {
                    StrengthSession.ExerciseSets(
                        exercise(id),
                        listOf(set("s", 5, SetMeasures(assistance = green), 10.0)),
                    )
                }
        }
        assertFailsWith<IllegalArgumentException> {
            Assistance(Assistance.Kind.BAND, kilograms = 20.0)
        }
    }

    @Test
    fun eachKindOfHelpHasItsOwnBestAndNoneIsABestWithoutHelp() {
        val sessions =
            listOf(
                session("a", 0, "pull-up", set("a", 4)),
                session("b", 1, "pull-up", set("b", 12, SetMeasures(assistance = green))),
                session(
                    "c",
                    2,
                    "pull-up",
                    set("c", 13, SetMeasures(assistance = green.copy(band = "green"))),
                ),
                session(
                    "d",
                    3,
                    "pull-up",
                    set("d", 20, SetMeasures(assistance = Assistance(Assistance.Kind.BAND))),
                ),
                session(
                    "e",
                    4,
                    "pull-up",
                    set(
                        "e",
                        9,
                        SetMeasures(assistance = Assistance(Assistance.Kind.MACHINE, 20.0)),
                    ),
                ),
            )
        val best =
            StrengthRecords.best(
                    StrengthRecords.progression(sessions, at.plusSeconds(99 * 86400))
                )
                .filter { it.key()!!.kind() == StrengthRecords.Kind.BODYWEIGHT_REPETITIONS }
                .associate { it.key()!!.assistance()?.words() to it.value() }
        assertEquals(
            mapOf(null to 4.0, "with band: green" to 13.0, "with 20 kg of help" to 9.0),
            best,
        )
        val snapshot = StrengthAnalyticsEngine.snapshot(sessions, at.plusSeconds(99 * 86400))
        val today = LocalDate.of(2027, 1, 10)
        fun view(variant: String?) =
            ExerciseAnalytics.build(snapshot, "pull-up", exercise("pull-up"), variant, today)
        val plain = view(null)
        assertEquals("Without help", plain.selected!!.label)
        assertEquals(1, plain.sessions.size)
        val helped = plain.variants.first { it.label == "With band: green" }
        assertEquals(2, view(helped.id).sessions.size)
        assertEquals(listOf(13.0), view(helped.id).best.map { it.value() })
    }

    @Test
    fun helpedSetsAreNotEvidenceForTheExerciseWithoutHelp() {
        assertTrue(StrengthProgressionAdvisor.evidence(exercise("pull-up"), set("s", 8)))
        assertFalse(
            StrengthProgressionAdvisor.evidence(
                exercise("pull-up"),
                set("s", 8, SetMeasures(assistance = green)),
            )
        )
    }

    @Test
    fun aRoundWorkloadAgainstTheClockCanBeAFastestTime() {
        fun fastest(id: String, reps: Int, kg: Double = 0.0) =
            StrengthRecords.progression(
                    listOf(session("s", 0, id, set("s", reps, SetMeasures(seconds = 200), kg))),
                    at.plusSeconds(9999),
                )
                .filter { it.key()!!.kind() == StrengthRecords.Kind.FASTEST_REPETITIONS }
                .map { it.value() }
        assertEquals(listOf(200.0), fastest("push-up", 50))
        assertEquals(emptyList(), fastest("push-up", 47), "where the clock stopped")
        assertEquals(emptyList(), fastest("bench-press", 50, 20.0), "never hurry a loaded lift")
    }

    @Test
    fun mostInATimeAndATimeToFinishInReadPlainlyAndAreTimed() {
        val most = Target(2, null, null, null, null, null, 60, null, mostInSeconds = 40)
        assertEquals(
            "most reps in 40 seconds",
            StrengthPrescriptionText.task(most, "push-up"),
        )
        val within = Target(1, 100, 100, null, null, null, null, null, withinSeconds = 300)
        assertTrue("within 5 minutes" in StrengthPrescriptionText.task(within, "push-up"))
        assertTrue(
            StrengthPrescriptionText.instructions(Slot("s", exercise("push-up"), within, null))
                .any { "Finish within 5 minutes" in it }
        )
        val short = WorkoutDuration.estimatedMinutes(listOf(Slot("s", exercise("push-up"), most, null)))
        val long =
            WorkoutDuration.estimatedMinutes(
                listOf(
                    Slot("s", exercise("push-up"), most.copy(mostInSeconds = 240), null)
                )
            )
        assertTrue(long >= short + 5, "$short $long")
        val advice =
            StrengthTargetProgression.review(Slot("s", exercise("push-up"), most, null), emptyList(), at)
        assertEquals(StrengthProgressionAdvisor.Action.HOLD, advice.action())
        assertNull(advice.proposedTarget())
    }

    @Test
    fun aLimitAChoiceAndAnOptionalExerciseShapeTheRound() {
        val one = Target(1, 10, 10, null, null, null, null, null)
        fun slot(id: String, exercise: String, rule: SlotRule? = null) =
            Slot(id, exercise(exercise), one, null, rule)
        val slots =
            listOf(
                slot("a", "push-up", SlotRule(maximumSets = 2)),
                slot("b", "bodyweight-squat", SlotRule(oneOf = "Legs")),
                slot("c", "reverse-lunge", SlotRule(oneOf = "Legs")),
                slot("d", "pull-up", SlotRule(optional = true)),
            )
        val block =
            WorkoutBlock(
                "block",
                "Pod",
                WorkoutBlock.Kind.TIMED,
                slotIds = slots.map { it.id() },
                seconds = 840,
            )
        val sets = mutableListOf<GymExecutionSet>()
        fun did(id: String) {
            sets +=
                GymExecutionSet(
                    id,
                    slots.first { it.id() == id }.exercise(),
                    set("set-${sets.size}", 10),
                )
        }
        fun next() = WorkoutBlocks.nextStation(block, sets, slots)
        assertEquals("a", next())
        did("a")
        did("c")
        assertEquals("d", next(), "lunges did the work of the choice")
        assertEquals(1, WorkoutBlocks.recordedRounds(block, sets, slots), "optional holds nothing")
        did("a")
        did("c")
        did("c")
        assertEquals(3, WorkoutBlocks.recordedRounds(block, sets, slots), "the limit was reached")
        assertEquals(
            listOf("c", "d"),
            WorkoutBlocks.due(block, slots, sets).filterNot { it.finished }.map { it.slotId },
        )
        assertFalse(GymExecution.unfinishedSlots(slots, sets, 1))
    }

    @Test
    fun gettingReadyLeadsIntoTheExerciseFromTheMomentItEnded() {
        fun clock(ms: Long, epoch: String = "boot") = GymRestTimer.Clock(epoch, ms)
        val ready =
            GymRestTimer.start("w", "t", 10, clock(0), GymRestTimer.Purpose.READY, "slot")
        val late = ready.afterReady("u", 40, clock(15_000))
        assertEquals(GymRestTimer.Purpose.EXERCISE, late.purpose())
        assertEquals(35, late.secondsRemaining())
        assertEquals("slot", late.slotId())
        assertEquals(40, ready.afterReady("u", 40, clock(4_000)).secondsRemaining(), "start now")
        assertEquals(
            0,
            ready.afterReady("u", 40, clock(4_000, "other")).elapsedMillis(),
            "a restart invents no time",
        )
        val up =
            GymRestTimer.start("w", "t", 10, clock(0), GymRestTimer.Purpose.READY_STOPWATCH, "slot")
                .afterReady("u", 40, clock(10_000))
        assertEquals(GymRestTimer.Purpose.STOPWATCH, up.purpose())
        assertEquals(7_000, up.pause(clock(17_000)).elapsedMillis())
        assertFailsWith<IllegalArgumentException> { up.afterReady("v", 1, clock(1)) }
    }
}
