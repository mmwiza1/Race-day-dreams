package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ConditioningCoach.Style
import org.racedaydreams.domain.strength.GymProgramme.Experience
import org.racedaydreams.domain.strength.GymProgramme.Goal
import org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot
import org.racedaydreams.domain.strength.GymWorkoutDefinition.SlotRule
import org.racedaydreams.domain.time.*

/** 0.41 G: every way of training is made by the coach, fits its time, and keeps its rules. */
class WorkoutFormats041Test {
    private val at =
        Instants.ofEpochSecond(CalendarDates.of(2026, 12, 30).toEpochDay() * 86400 + 10 * 3600)
    private val start = CalendarDates.of(2027, 1, 4)
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))
    private val park =
        setOf(ExerciseMetadata.Equipment.PULL_UP_BAR, ExerciseMetadata.Equipment.LONG_BAND)
    private val days = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    private fun inputs(
        races: Set<LocalDate> = emptySet(),
        runs: Set<LocalDate> = emptySet(),
        protected: Set<String> = emptySet(),
    ) =
        ConditioningProgramme.Inputs(
            at,
            CalendarDates.of(2026, 12, 30),
            races = races,
            demandingRuns = runs,
            protectedIds = protected,
        )

    private fun programme(
        week: TrainingWeek,
        minutes: Int = 45,
        goal: Goal = Goal.GENERAL,
        level: Experience = Experience.INTERMEDIATE,
        equipment: Set<ExerciseMetadata.Equipment> = gym,
        weeks: Int = 8,
    ): StrengthProgramme =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Formats",
                    StrengthProgramme.Settings(
                        goal,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        level,
                        days.toSet(),
                        3,
                        minutes,
                        equipment,
                        week,
                    ),
                    start,
                    weeks,
                    null,
                    PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                )
            )

    private fun on(day: DayOfWeek, format: WorkoutFormat) =
        TrainingWeek(mapOf(day to TrainingDay(format = format)))

    private fun main(workout: GymWorkoutDefinition) =
        workout.structure()!!.blocks.first { it.purpose == WorkoutBlock.Purpose.CONDITIONING }

    @Test
    fun everyFormatFitsItsTimeForEveryLevelAndPlace() {
        val wrong = mutableListOf<String>()
        val made = mutableMapOf<WorkoutFormat, Int>()
        for (format in WorkoutFormat.entries) for (minutes in listOf(15, 25, 45, 60)) for (level in
            Experience.entries) for (kit in listOf(gym, park, emptySet())) for (goal in
            listOf(Goal.GENERAL, Goal.STRENGTH, Goal.MUSCLE)) {
            val label = "$format $minutes $level ${kit.size} $goal"
            val plain = programme(on(DayOfWeek.FRIDAY, format), minutes, goal, level, kit, 4)
            val result = ConditioningProgramme.formats(plain, inputs())
            if (result.changed > 0) made[format] = (made[format] ?: 0) + 1
            for ((before, after) in plain.workouts().zip(result.programme.workouts())) {
                if (before.date().getDayOfWeek() != DayOfWeek.FRIDAY && before != after)
                    wrong += "other day $label"
                if (after.estimatedMinutes() > minutes)
                    wrong += "time $label ${after.estimatedMinutes()}"
                val needs = after.definition().slots().map { it.exercise().id() }
                if (
                    needs.any {
                        ExerciseMetadataCatalog.find(it)?.equipment()?.availableWith(kit) == false
                    }
                )
                    wrong += "equipment $label $needs"
                if (format.style != null && before != after) {
                    val kind = main(after.definition()).kind
                    val expected =
                        if (format == WorkoutFormat.FOR_TIME && level == Experience.BEGINNER)
                            WorkoutBlock.Kind.ROUNDS
                        else format.style!!.kind
                    if (kind != expected) wrong += "kind $label $kind"
                }
            }
        }
        assertEquals(emptyList(), wrong)
        for (format in WorkoutFormat.entries - WorkoutFormat.SETS) assertTrue(
            (made[format] ?: 0) >= 20,
            "$format was made ${made[format]} times",
        )
    }

    @Test
    fun aParkWithBandsAndABarGetsItsOwnWorkoutIn25Minutes() {
        val result =
            ConditioningProgramme.formats(
                    programme(
                        TrainingWeek(formats = setOf(WorkoutFormat.AMRAP)),
                        25,
                        equipment = park,
                    ),
                    inputs(),
                )
                .programme
        val structured = result.workouts().filter { it.definition().structure() != null }
        assertTrue(structured.isNotEmpty())
        for (workout in structured) {
            assertEquals(WorkoutBlock.Kind.AMRAP, main(workout.definition()).kind)
            assertTrue(workout.estimatedMinutes() <= 25)
        }
        // The first week keeps an ordinary strength day.
        assertTrue(result.workouts().take(3).any { it.definition().structure() == null })
    }

    @Test
    fun aConditioningDayKeepsItsExercisesForFourWeeksAndTakesOneStep() {
        val result =
            ConditioningProgramme.formats(
                    programme(on(DayOfWeek.FRIDAY, WorkoutFormat.CIRCUIT)),
                    inputs(),
                )
                .programme
        val fridays =
            result
                .workouts()
                .filter { it.date().getDayOfWeek() == DayOfWeek.FRIDAY }
                .map { it.definition() }
        fun ids(d: GymWorkoutDefinition) = d.slots().map { it.exercise().id() }
        assertEquals(ids(fridays[0]), ids(fridays[3]))
        assertNotEquals(ids(fridays[0]), ids(fridays[4]))
        assertEquals(fridays[0].slots(), fridays[1].slots())
        assertEquals(fridays[2].slots(), fridays[3].slots())
        assertNotEquals(fridays[1].slots(), fridays[2].slots())
        // One thing only: more repetitions, with the same rounds and rest.
        assertEquals(fridays[1].structure(), fridays[2].structure())
        val pairs = fridays[1].slots().zip(fridays[2].slots())
        for ((a, b) in pairs) assertTrue(
            (b.target()!!.maximumReps() ?: 0) >= (a.target()!!.maximumReps() ?: 0)
        )
    }

    @Test
    fun racesGoalLiftsAndDoneWorkoutsStay() {
        val plain = programme(on(DayOfWeek.FRIDAY, WorkoutFormat.EMOM))
        val fridays = plain.workouts().filter { it.date().getDayOfWeek() == DayOfWeek.FRIDAY }
        val race = fridays[1].date().plusDays(1)
        val result =
            ConditioningProgramme.formats(
                plain,
                inputs(races = setOf(race), protected = setOf(fridays[0].id()!!)),
            )
        val after = result.programme.workouts().associateBy { it.id() }
        for (index in 0..1) assertEquals(fridays[index], after[fridays[index].id()])
        assertNotEquals(fridays[4], after[fridays[4].id()])
        assertTrue(result.kept > 0)
        assertTrue(result.programme.tradeoffs().any { "ordinary strength" in it })
    }

    @Test
    fun aFinisherKeepsTheStrengthExercisesAndALadderChangesOneLift() {
        val plain = programme(on(DayOfWeek.MONDAY, WorkoutFormat.FINISHER), 60, Goal.STRENGTH)
        val monday =
            ConditioningProgramme.formats(plain, inputs()).programme.workouts()[0].definition()
        val blocks = monday.structure()!!.blocks
        assertEquals(
            listOf(WorkoutBlock.Kind.SETS, WorkoutBlock.Kind.TIMED),
            blocks.map { it.kind },
        )
        assertTrue(blocks[1].optional)
        assertEquals(
            plain.workouts()[0].definition().slots()[0].exercise(),
            monday.slots()[0].exercise(),
        )
        val before = programme(on(DayOfWeek.MONDAY, WorkoutFormat.PYRAMID), 60, Goal.STRENGTH)
        val dated = ConditioningProgramme.formats(before, inputs()).programme.workouts()[0]
        val pyramid = dated.definition()
        val left = before.workouts()[0].definition().slots().drop(pyramid.slots().size)
        assertTrue(left.size <= 2 && pyramid.slots().size >= 4)
        for (slot in left) assertTrue(slot.exercise().name()!! in dated.notes()!!)
        val changed =
            before.workouts()[0].definition().slots().zip(pyramid.slots()).filter { (a, b) ->
                a != b
            }
        val (stepped, shorter) = changed.partition { it.second.target()!!.ladder().isNotEmpty() }
        assertEquals(
            listOf(8, 6, 4, 6, 8),
            stepped.single().second.target()!!.ladder().map { it.repetitions },
        )
        // Its longer sets take time from small exercises, never from the other way round.
        for ((a, b) in shorter) {
            assertTrue(ProgrammeTime.accessory(a.exercise().id()!!))
            assertTrue(b.target()!!.sets() in 2 until a.target()!!.sets())
        }
    }

    private fun slot(id: String, exercise: String, rule: SlotRule? = null) =
        Slot(id, ExerciseCatalog.definition(exercise)!!.exercise(), null, null, rule = rule)

    /** The 30 December rule: one exercise stops after three sets, the others go on. */
    @Test
    fun aSetLimitHoldsWhenTheClockGivesTheTurns() {
        val slots =
            listOf(
                slot("row", "goblet-squat"),
                slot("cuban", "dumbbell-bench-press", SlotRule(3)),
                slot("bike", "air-bike", SlotRule(null, false, "machine")),
                slot("ski", "ski-erg", SlotRule(null, false, "machine")),
            )
        val block =
            WorkoutBlock(
                "b",
                "Block 1",
                WorkoutBlock.Kind.EMOM,
                slotIds = slots.map { it.id()!! },
                rounds = 14,
                workSeconds = 60,
                alternating = true,
            )
        val turns = (0 until 14).map { WorkoutBlocks.turn(block, slots, it) }
        assertEquals(3, turns.count { it == listOf("cuban") })
        assertEquals(listOf("row"), turns[9])
        assertEquals(listOf("bike", "ski"), turns[10])
        assertEquals(listOf("row"), turns[11])
        val clock = BlockClock.at(block, 10 * 60_000L + 5_000, 0, slots)
        assertEquals(listOf("bike", "ski"), clock.choices)
        // Every exercise finished: free time, never a repeated turn.
        val all = slots.take(2).map { it.copy(rule = SlotRule(2)) }
        val short = block.copy(slotIds = listOf("row", "cuban"))
        assertEquals(emptyList(), WorkoutBlocks.turn(short, all, 4))
        assertNull(BlockClock.at(short, 5 * 60_000L, 0, all).slotId)
        // Without rules nothing changes.
        val free = slots.map { it.copy(rule = null) }
        assertEquals(
            (0 until 14).map { listOf(block.slotIds[it % 4]) },
            (0 until 14).map { WorkoutBlocks.turn(block, free, it) },
        )
    }

    @Test
    fun forTimeHasATimeToStopAtAndTheSameMinuteLeavesRest() {
        for (level in Experience.entries) for (minutes in listOf(20, 45)) {
            val race =
                ConditioningCoach.suggest(
                    "w",
                    at,
                    ConditioningCoach.Request(
                        minutes,
                        setOf("full gym"),
                        level,
                        style = Style.FOR_TIME,
                    ),
                )
            for (block in
                race.definition().structure()!!.blocks.filter {
                    it.kind == WorkoutBlock.Kind.FOR_TIME
                }) {
                val own = race.definition().slots().filter { it.id() in block.slotIds }
                val likely = WorkoutDuration.blockSeconds(block.copy(seconds = null), own)
                assertTrue(block.seconds!! >= likely && block.seconds!! <= likely * 4 / 3 + 30)
            }
            val together =
                ConditioningCoach.suggest(
                        "w",
                        at,
                        ConditioningCoach.Request(
                            minutes,
                            setOf("full gym"),
                            level,
                            style = Style.EMOM_TOGETHER,
                        ),
                    )
                    .definition()
            for (block in
                together.structure()!!.blocks.filter { it.kind == WorkoutBlock.Kind.EMOM }) {
                assertFalse(block.alternating)
                val own = together.slots().filter { it.id() in block.slotIds }
                val one =
                    block.copy(kind = WorkoutBlock.Kind.ROUNDS, rounds = 1, workSeconds = null)
                assertTrue(WorkoutDuration.blockSeconds(one, own) <= 48, "$own")
            }
        }
    }
}
