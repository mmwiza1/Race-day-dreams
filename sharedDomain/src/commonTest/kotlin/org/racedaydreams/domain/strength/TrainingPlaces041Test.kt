package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.time.*

/** 0.41 D: different places in one programme, equipment as it really is, bands and added weight. */
class TrainingPlaces041Test {
    private val at =
        Instants.ofEpochSecond(CalendarDates.of(2026, 12, 30).toEpochDay() * 86400 + 10 * 3600)
    private val start = CalendarDates.of(2027, 1, 4)
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))
    private val home = setOf(Equipment.DUMBBELLS, Equipment.BENCH, Equipment.MINI_BAND)
    private val park =
        setOf(Equipment.PULL_UP_BAR, Equipment.PARALLEL_BARS, Equipment.WEIGHTED_VEST)
    private val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    private fun place(name: String, equipment: Set<Equipment>) =
        TrainingDay().at(TrainingPlace(name.lowercase(), name, TrainingPlace.Kind.OWN, equipment))

    private fun settings(
        equipment: Set<Equipment>,
        week: TrainingWeek? = null,
        experience: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
    ) =
        StrengthProgramme.Settings(
            GymProgramme.Goal.STRENGTH,
            GymProgramme.Priority.STRENGTH_FIRST,
            experience,
            days,
            3,
            45,
            equipment,
            week,
        )

    private fun programme(
        settings: StrengthProgramme.Settings,
        history: List<StrengthSession> = emptyList(),
        goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
    ) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Three places",
                    settings,
                    start,
                    8,
                    null,
                    PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                    goals = goals,
                    history = history,
                )
            )

    private fun ids(workout: StrengthProgramme.Workout) =
        workout.definition().slots().map { it.exercise().id()!! }

    @Test
    fun eachDayUsesOnlyWhatItsPlaceHas() {
        val week =
            TrainingWeek(
                mapOf(
                    DayOfWeek.WEDNESDAY to place("Home", home),
                    DayOfWeek.FRIDAY to place("Park", park),
                )
            )
        val made = programme(settings(gym, week))
        assertEquals(24, made.workouts().size)
        for (workout in made.workouts()) {
            val there =
                when (workout.date().getDayOfWeek()) {
                    DayOfWeek.WEDNESDAY -> home
                    DayOfWeek.FRIDAY -> park
                    else -> gym
                }
            for (id in ids(workout)) assertTrue(
                ExerciseMetadataCatalog.require(id).equipment().availableWith(there),
                "${workout.date()} $id",
            )
        }
        // The purpose of the week goes on: each place trains legs, a push and a pull it can hold.
        for (day in days) {
            val roles =
                made
                    .workouts()
                    .filter { it.date().getDayOfWeek() == day }
                    .flatMap(::ids)
                    .map { ExerciseMetadataCatalog.require(it).primaryRole() }
                    .toSet()
            assertTrue(roles.any { it in setOf(Role.HORIZONTAL_PUSH, Role.VERTICAL_PUSH) }, "$day")
            assertTrue(roles.any { it in setOf(Role.HORIZONTAL_PULL, Role.VERTICAL_PULL) }, "$day")
        }
        assertTrue(made.workouts().any { "Planned for: Park." in it.notes().orEmpty() })
        assertEquals(made.settings().week(), week)
    }

    @Test
    fun aGoalLiftIsPlannedWhereItCanBeDone() {
        val goal =
            StrengthGoalPolicy.of(
                StrengthGoals(
                    listOf(
                        StrengthGoal(
                            "g",
                            StrengthGoalKind.LOAD_AND_REPETITIONS,
                            StrengthGoalTarget.Performance(
                                "back-squat",
                                100.0,
                                ExerciseConventions.Load.TOTAL,
                                10,
                            ),
                            StrengthGoal.Priority.PRIMARY,
                            at,
                            Offsets.ofTotalSeconds(0),
                        )
                    )
                ),
                emptyList(),
                at,
                start,
            )
        // The gym is the last day of the week.
        val week =
            TrainingWeek(
                mapOf(
                    DayOfWeek.MONDAY to place("Park", park),
                    DayOfWeek.WEDNESDAY to place("Home", home),
                )
            )
        val made = programme(settings(gym, week), goals = goal)
        val squats = made.workouts().filter { "back-squat" in ids(it) }
        assertTrue(squats.size >= 7, "${squats.size}")
        assertEquals(setOf(DayOfWeek.FRIDAY), squats.map { it.date().getDayOfWeek() }.toSet())
    }

    @Test
    fun anOverheadBarIsNotARowStation() {
        val row = ExerciseMetadataCatalog.require("inverted-row").equipment()
        assertFalse(row.availableWith(park))
        assertTrue(row.availableWith(setOf(Equipment.SECURE_LOW_BAR)))
        val made = programme(settings(park))
        assertTrue(made.workouts().flatMap(::ids).none { it == "inverted-row" })
        assertTrue(made.workouts().flatMap(::ids).any { it == "pull-up" || it == "chin-up" })
    }

    @Test
    fun theKindOfBandDecidesWhatFits() {
        fun fits(id: String, vararg kit: Equipment) =
            ExerciseMetadataCatalog.require(id).equipment().availableWith(kit.toSet())
        assertTrue(fits("lateral-band-walk", Equipment.MINI_BAND))
        assertFalse(fits("lateral-band-walk", Equipment.TUBE_BAND))
        assertFalse(fits("banded-row", Equipment.LONG_BAND))
        assertTrue(fits("banded-row", Equipment.LONG_BAND, Equipment.SECURE_BAND_ANCHOR))
        assertFalse(fits("banded-row", Equipment.MINI_BAND, Equipment.SECURE_BAND_ANCHOR))
        // What people chose before keeps its meaning.
        assertTrue(fits("lateral-band-walk", Equipment.RESISTANCE_BAND))
        for (id in ExerciseMetadataCatalog.entries().keys) {
            val asks =
                ExerciseMetadataCatalog.require(id).equipment().alternatives().any {
                    Equipment.RESISTANCE_BAND in it
                }
            assertEquals(asks, Bands.suiting(id).isNotEmpty(), id)
        }
    }

    @Test
    fun bandsAreUsedWhereThereAreNoWeights() {
        val band =
            programme(
                settings(
                    setOf(Equipment.LONG_BAND, Equipment.MINI_BAND, Equipment.SECURE_BAND_ANCHOR)
                )
            )
        val used = band.workouts().flatMap(::ids).toSet()
        assertTrue("banded-row" in used, "$used")
        assertTrue("banded-pause-squat" in used, "$used")
        val gymIds = programme(settings(gym)).workouts().flatMap(::ids)
        assertTrue("banded-pause-squat" !in gymIds)
    }

    private fun session(
        id: String,
        day: Long,
        exercise: String,
        sets: List<StrengthSession.SetEntry>,
    ) =
        StrengthSession(
            id,
            later(at, day * 86400),
            Offsets.ofTotalSeconds(0),
            Durations.ofSeconds(1800),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition(exercise)!!.exercise(),
                    sets,
                )
            ),
        )

    private fun sets(id: String, reps: Int, band: String? = null, helped: Boolean = false) =
        (1..3).map {
            StrengthSession.SetEntry.measured(
                    "$id-$it",
                    reps,
                    0.0,
                    8.0,
                    false,
                    null,
                    null,
                    null,
                    if (helped) SetMeasures(assistance = Assistance(Assistance.Kind.BAND)) else null,
                )
                .withDetails(band, false, null, null)
        }

    @Test
    fun weightedPullUpsFollowEasyOnesAndNothingIsCarriedAcross() {
        fun planned(reps: Int, helped: Boolean = false, kit: Set<Equipment> = park) =
            programme(
                    settings(kit, experience = GymProgramme.Experience.EXPERIENCED),
                    listOf(-9L, -4L).map {
                        session("s$it", it, "pull-up", sets("s$it", reps, helped = helped))
                    },
                )
                .workouts()
                .flatMap { it.definition().slots() }
        val easy = planned(11).filter { it.exercise().id() == "weighted-pull-up" }
        assertTrue(easy.isNotEmpty())
        assertTrue(easy.all { it.target()!!.referenceLoadKg() == null })
        for (hard in
            listOf(
                planned(6),
                planned(11, helped = true),
                planned(11, kit = setOf(Equipment.PULL_UP_BAR)),
            )) {
            assertTrue(hard.none { it.exercise().id() == "weighted-pull-up" })
            assertTrue(hard.any { it.exercise().id() == "pull-up" })
        }
        val records =
            StrengthRecords.progression(listOf(session("a", 0, "pull-up", sets("a", 11))), at)
        assertTrue(records.none { "weighted-pull-up" in it.toString() })
    }

    @Test
    fun bandProgressIsPerBandAndHasNoKilograms() {
        val slot =
            GymWorkoutDefinition.Slot(
                "s",
                ExerciseCatalog.definition("banded-row")!!.exercise(),
                GymWorkoutDefinition.Target(
                    3,
                    15,
                    20,
                    null,
                    null,
                    GymWorkoutDefinition.EffortRange(
                        GymWorkoutDefinition.EffortScale.RPE,
                        7.0,
                        8.0,
                    ),
                    60,
                    null,
                ),
                null,
            )
        fun advice(first: String, second: String) =
            StrengthTargetProgression.review(
                slot,
                listOf(
                    session("a", -6, "banded-row", sets("a", 20, first)),
                    session("b", -2, "banded-row", sets("b", 20, second)),
                ),
                at,
            )
        val same = advice("Red", "red")
        assertTrue("stronger band than \"red\"" in same.reason(), same.reason())
        assertFalse(Regex("\\d+(\\.\\d+)? kg").containsMatchIn(same.reason()))
        assertFalse("stronger" in advice("Red", "Black").reason())
    }

    @Test
    fun oneWorkoutCanChangePlaceAndTheProgrammeStays() {
        val made = programme(settings(gym))
        val planned = made.workouts().first()
        val today = TodayWorkout.with(planned.definition(), made.settings(), home)
        assertTrue(today.changes.isNotEmpty())
        assertEquals(planned.definition().id(), today.definition.id())
        assertEquals(planned.definition().revision(), today.definition.revision())
        for (slot in today.definition.slots()) {
            assertTrue(
                ExerciseMetadataCatalog.require(slot.exercise().id())
                    .equipment()
                    .availableWith(home),
                slot.exercise().id(),
            )
        }
        val replaced = today.changes.mapNotNull { it.to }
        assertTrue(replaced.isNotEmpty() && replaced.toSet().size == replaced.size)
        assertEquals(
            today.definition.slots().size,
            today.kept + today.changes.count { it.to != null },
        )
        // Everything fits, so nothing changes.
        val same = TodayWorkout.with(planned.definition(), made.settings(), gym)
        assertEquals(planned.definition(), same.definition)
        assertEquals(emptyList(), same.changes)
        // Nothing possible is said, never filled with something unrelated.
        val squat = planned.definition().slots().first { "squat" in it.exercise().id()!! }
        assertFailsWith<IllegalArgumentException> {
            TodayWorkout.with(
                planned.definition().copy(slots = listOf(squat)),
                made.settings(),
                emptySet(),
                excluded = ExerciseMetadataCatalog.entries().keys,
            )
        }
    }

    @Test
    fun aBeltCarriesAKettlebellButABareBarCarriesNothing() {
        val pull = ExerciseMetadataCatalog.require("weighted-pull-up").equipment()
        val bar = Equipment.PULL_UP_BAR
        assertTrue(pull.availableWith(setOf(bar, Equipment.DIP_BELT, Equipment.KETTLEBELLS)))
        assertTrue(pull.availableWith(setOf(bar, Equipment.WEIGHTED_VEST)))
        assertFalse(pull.availableWith(setOf(bar, Equipment.DIP_BELT)))
        assertFalse(pull.availableWith(setOf(bar, Equipment.KETTLEBELLS)))
    }
}
