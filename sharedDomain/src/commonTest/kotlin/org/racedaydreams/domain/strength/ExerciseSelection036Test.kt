package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.time.*

/** 0.36 22D: substitutes, beginner pulling and goals a plan leaves out (COACH-06, UX-05). */
class ExerciseSelection036Test {
    private val now = Instants.ofEpochSecond(1_796_115_600)
    private val everything = Equipment.entries.toSet()

    private fun choices(
        id: String,
        experience: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        equipment: Set<Equipment> = everything,
        reason: ExerciseSubstitutionEngine.Reason = ExerciseSubstitutionEngine.Reason.ALTERNATIVES,
        excluded: Set<String> = emptySet(),
    ) =
        ExerciseSubstitutionEngine.rank(
            ExerciseSubstitutionEngine.Context(
                ExerciseCatalog.definition(id)!!.exercise(),
                GymProgramme.Goal.GENERAL,
                experience,
                equipment,
                excluded,
                emptySet(),
                emptySet(),
                reason,
            ),
            50,
        )

    private fun programme(
        equipment: Set<Equipment>,
        experience: GymProgramme.Experience = GymProgramme.Experience.BEGINNER,
        goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
    ) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    now,
                    "P",
                    StrengthProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        experience,
                        setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                        2,
                        45,
                        equipment,
                    ),
                    CalendarDates.of(2026, 12, 21),
                    6,
                    null,
                    PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                    goals = goals,
                )
            )

    private fun ids(programme: StrengthProgramme) =
        programme
            .workouts()
            .flatMap { it.definition().slots() }
            .map { it.exercise().id()!! }
            .toSet()

    private fun squatGoal() =
        StrengthGoal(
            "g",
            StrengthGoalKind.LOAD_AND_REPETITIONS,
            StrengthGoalTarget.Performance("back-squat", 100.0, ExerciseConventions.Load.TOTAL, 10),
            StrengthGoal.Priority.PRIMARY,
            now,
            Offsets.ofTotalSeconds(0),
        )

    private fun missing(programme: StrengthProgramme, off: Set<String> = emptySet()) =
        MissingGoal.of(listOf(squatGoal()), ids(programme), programme.settings().equipment(), off)

    @Test
    fun onlyExercisesWithAStatedReasonHaveNoAlternative() {
        val none =
            ExerciseCatalog.selectable(ExerciseCatalog.exercises())
                .map { it.id()!! }
                .filter { PreparationCatalogue026.find(it) == null && choices(it).isEmpty() }
        assertEquals(listOf("cable-internal-rotation"), none)
        none.forEach { assertNotNull(ReviewedAlternatives.whyNone(it)) }
    }

    @Test
    fun partialAlternativesSayWhatIsLostAndCarryNoWeight() {
        for ((id, partials) in ReviewedAlternatives.all()) {
            assertNotNull(ExerciseCatalog.definition(id), id)
            assertEquals(partials.size, partials.map { it.id }.distinct().size)
            val offered = choices(id, GymProgramme.Experience.EXPERIENCED)
            for (partial in partials) {
                assertNotEquals(id, partial.id)
                assertTrue(
                    partial.id in
                        ExerciseCatalog.selectable(ExerciseCatalog.exercises()).map { it.id() },
                    partial.id,
                )
                val row = offered.single { it.exercise().id() == partial.id }
                if (!row.partial) continue
                assertTrue(row.explanation().startsWith("Partial alternative."))
                assertTrue(partial.differs in row.explanation())
                assertTrue("Weights and personal bests do not transfer." in row.explanation())
                assertEquals(
                    row.exercise().measurement() !=
                        ExerciseCatalog.definition(id)!!.exercise().measurement(),
                    row.measurementChanged(),
                )
            }
        }
        // They come after every like-for-like alternative.
        val rope = choices("rope-climb", GymProgramme.Experience.EXPERIENCED).map { it.partial }
        assertEquals(rope.sortedBy { if (it) 1 else 0 }, rope)
    }

    @Test
    fun partialAlternativesRespectLevelEquipmentAndChoices() {
        val beginner = choices("rope-climb", GymProgramme.Experience.BEGINNER)
        assertEquals(listOf("lat-pulldown"), beginner.map { it.exercise().id() })
        assertTrue(choices("rope-climb", equipment = emptySet()).isEmpty())
        assertFalse(
            choices("rope-climb", excluded = setOf("chin-up")).any {
                it.exercise().id() == "chin-up"
            }
        )
        val easier =
            choices("bear-crawl", reason = ExerciseSubstitutionEngine.Reason.EASIER).map {
                it.exercise().id()
            }
        assertTrue("mountain-climber" in easier && "plank-shoulder-tap" !in easier, "$easier")
    }

    @Test
    fun beginnersGetARowTheyCanControlOrAnHonestReason() {
        val rows =
            mapOf(
                GymNowWorkouts.capabilities(setOf("full gym")) to "seated-cable-row",
                setOf(DUMBBELLS, BENCH) to "dumbbell-row",
                setOf(KETTLEBELLS, STABLE_CHAIR) to "dumbbell-row",
                setOf(RESISTANCE_BAND, SECURE_BAND_ANCHOR) to "banded-row",
                GymNowWorkouts.capabilities(setOf("low bar")) to "inverted-row",
            )
        for ((equipment, row) in rows) {
            val ids = ids(programme(equipment))
            assertTrue(row in ids, "$equipment $ids")
            assertTrue(
                ids.filter { id ->
                        ExerciseMetadataCatalog.require(id).roles().any {
                            it == Role.HORIZONTAL_PULL || it == Role.VERTICAL_PULL
                        }
                    }
                    .all {
                        ExerciseMetadataCatalog.require(it)
                            .suitability()
                            .appropriateFor(GymProgramme.Experience.BEGINNER)
                    },
                "$ids",
            )
        }
        // Without a bench the free-standing row is kept, and the easier set-up is named.
        assertTrue(programme(setOf(DUMBBELLS)).tradeoffs().any { "sturdy chair" in it })
        // Nothing to pull on: upper-back work that is never called a row.
        for (equipment in listOf(emptySet(), setOf(RESISTANCE_BAND))) {
            val plan = programme(equipment)
            assertTrue("prone-y-raise" in ids(plan))
            assertTrue(plan.tradeoffs().any { "not equivalent to a row" in it })
            assertFalse(plan.tradeoffs().any { "a pull-up bar" in it })
        }
    }

    @Test
    fun fullPullUpsAreNeverABeginnerFallbackButStayAGoalAndAnIntermediateChoice() {
        val plan = programme(setOf(PULL_UP_BAR))
        assertFalse("pull-up" in ids(plan))
        assertTrue(plan.tradeoffs().any { "full pull-ups are not planned for beginners" in it })
        assertTrue(
            "pull-up" in ids(programme(setOf(PULL_UP_BAR), GymProgramme.Experience.INTERMEDIATE))
        )
        val goal =
            StrengthGoal(
                "p",
                StrengthGoalKind.BODYWEIGHT_REPETITIONS,
                StrengthGoalTarget.Performance("pull-up", repetitions = 5),
                StrengthGoal.Priority.PRIMARY,
                now,
                Offsets.ofTotalSeconds(0),
            )
        val policy =
            StrengthGoalPolicy.of(
                StrengthGoals(listOf(goal)),
                emptyList(),
                now,
                CalendarDates.of(2026, 12, 21),
            )
        assertTrue("pull-up" in ids(programme(setOf(PULL_UP_BAR), goals = policy)))
    }

    @Test
    fun aMissingGoalNamesTheEquipmentAndWhatThePlanDoesInstead() {
        val goal = missing(programme(setOf(DUMBBELLS))).single()
        assertEquals(MissingGoal.Reason.EQUIPMENT, goal.reason)
        assertEquals(setOf(BARBELL, SQUAT_RACK), goal.needs)
        assertEquals(
            "This programme does not train your main goal: Back Squat",
            goal.title("programme"),
        )
        assertEquals(
            "It needs a barbell and a squat rack, which you have not chosen.",
            goal.explanation()[0],
        )
        assertTrue("Goblet Squat" in goal.supporting, "${goal.supporting}")
        assertTrue("do not count towards this goal" in goal.explanation()[1])
    }

    @Test
    fun aMissingGoalClearsWhenThePlanTrainsItAndExplainsOtherCauses() {
        val gym = GymNowWorkouts.capabilities(setOf("full gym"))
        assertEquals(
            emptyList(),
            MissingGoal.of(listOf(squatGoal()), listOf("back-squat"), gym, emptySet()),
        )
        fun reason(id: String, off: Set<String> = emptySet()) =
            MissingGoal.of(
                    listOf(
                        StrengthGoal(
                            "g",
                            StrengthGoalKind.LOAD_AND_REPETITIONS,
                            StrengthGoalTarget.Performance(
                                id,
                                60.0,
                                ExerciseConventions.Load.TOTAL,
                                5,
                            ),
                            StrengthGoal.Priority.SECONDARY,
                            now,
                            Offsets.ofTotalSeconds(0),
                        )
                    ),
                    listOf("plank"),
                    gym,
                    off,
                )
                .single()
        assertEquals(
            MissingGoal.Reason.TURNED_OFF,
            reason("back-squat", setOf("back-squat")).reason,
        )
        assertEquals(MissingGoal.Reason.NO_ROOM, reason("back-squat").reason)
        val own = reason("custom-lift")
        assertEquals(MissingGoal.Reason.OWN_EXERCISE, own.reason)
        assertEquals("Nothing else here trains the same movement.", own.explanation()[1])
    }
}
