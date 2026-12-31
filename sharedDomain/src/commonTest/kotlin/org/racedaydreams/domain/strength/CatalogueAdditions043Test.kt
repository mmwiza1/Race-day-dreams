package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.preparation.WarmUpSetPlanner
import org.racedaydreams.domain.strength.lessons.ExerciseLessons
import org.racedaydreams.domain.time.*

/** 0.43: six exercises from the owner's gym sessions, and the swing with two kettlebells. */
class CatalogueAdditions043Test {
    private val day = Instants.ofEpochSecond(1798000000)
    private val swing = ExerciseCatalog.definition("kettlebell-swing")!!.exercise()

    private fun set(id: String, kg: Double, reps: Int) =
        StrengthSession.SetEntry(id, reps, kg, null, false)

    private fun session(
        id: String,
        exercise: StrengthExercise,
        sets: List<StrengthSession.SetEntry>,
        days: Long = 0,
    ) =
        StrengthSession(
            id,
            Instants.ofEpochSecond(1798000000 + days * 86400L),
            Offsets.ofTotalSeconds(0),
            Durations.ofSeconds(1800),
            null,
            null,
            listOf(StrengthSession.ExerciseSets(exercise, sets)),
        )

    private fun load(session: StrengthSession) =
        StrengthSetFacts.facts(session).sumOf { it.externalLoadKg ?: 0.0 }

    @Test
    fun eachNewExerciseIsCompleteAndNeverChosenAutomatically() {
        assertEquals(6, CatalogueAdditions043.ids().size)
        assertEquals(CatalogueAdditions043.ids(), CatalogueAdditions043.retained.keys)
        val names = ExerciseCatalog.definitions().map { it.exercise().name() }.toSet()
        for (entry in CatalogueAdditions043.entries) {
            val guide = assertNotNull(ExerciseInstructionCatalog.find(entry.id), entry.id)
            assertTrue(guide.overview().length > 60, entry.id)
            assertEquals(3, guide.mistakes().size, entry.id)
            assertTrue(TechniqueIllustrations.forExercise(entry.id)!!.phases().size >= 2, entry.id)
            assertNotNull(MuscleTargetCatalog.find(entry.id), entry.id)
            val others = TechniqueGuide.forExercise(entry.id)!!.alternatives().orEmpty()
            assertTrue(others.isNotEmpty() && names.containsAll(others), "${entry.id}: $others")
            assertNotNull(ExerciseLessons.find(entry.id), entry.id)
        }
        val offered = ExerciseCatalog.selectable(ExerciseCatalog.exercises())
        for ((words, id) in
            listOf(
                "banded goblet squat" to "banded-kettlebell-goblet-squat",
                "three point row" to "three-point-supported-dumbbell-row",
                "barbell split squat" to "barbell-split-squat",
                "landmine clean and press" to "landmine-clean-press",
                "double kb clean" to "double-kettlebell-clean",
                "double kb swing" to "kettlebell-swing",
                "two kettlebell swing" to "kettlebell-swing",
            )) assertEquals(id, ExerciseSearch.find(offered, words).rows.first().id(), words)
    }

    @Test
    fun loadsAndSidesOfTheNewExercisesAreCounted() {
        fun total(id: String, kg: Double, reps: Int): Pair<Int?, Double> {
            val exercise = ExerciseCatalog.definition(id)!!.exercise()
            val done = SetDetailsPolicy.stamp(id, set("s", kg, reps), null, false, null)
            val facts = StrengthSetFacts.facts(session("w", exercise, listOf(done)))
            return facts.single().completedRepetitions to facts.single().externalLoadKg!!
        }
        assertEquals(5 to 120.0, total("double-kettlebell-clean", 12.0, 5))
        assertEquals(8 to 128.0, total("banded-kettlebell-goblet-squat", 16.0, 8))
        assertEquals(16 to 320.0, total("three-point-supported-dumbbell-row", 20.0, 8))
        assertEquals(12 to 480.0, total("barbell-split-squat", 40.0, 6))
        assertEquals(10 to 100.0, total("plate-squat-thrust", 10.0, 10))
        assertEquals(10 to 250.0, total("landmine-clean-press", 25.0, 5))
    }

    @Test
    fun earlierSwingsKeepTheirMeaningAndTwoBellsCountTwice() {
        val old = SetDetailsPolicy.stamp("kettlebell-swing", set("o", 12.0, 5), null, false, null)
        assertNull(old.configuration())
        assertEquals(60.0, load(session("old", swing, listOf(old))))
        fun with(id: String?, kg: Double = 12.0) =
            SetDetailsPolicy.stamp("kettlebell-swing", set("n", kg, 5), null, false, null, id)
        // Choosing "One kettlebell" is the same thing, so it is the same history.
        assertNull(with("single-kettlebell").configuration())
        assertEquals("double-kettlebell", with("double-kettlebell").configuration())
        assertEquals(120.0, load(session("two", swing, listOf(with("double-kettlebell")))))
        assertNull(ExerciseConfigurations.historyLabel("kettlebell-swing", null))
        assertEquals(
            "Two kettlebells",
            ExerciseConfigurations.historyLabel("kettlebell-swing", "double-kettlebell"),
        )
        assertFalse(ExerciseConfigurations.mustChoose("kettlebell-swing"))
        assertTrue(ExerciseConfigurations.mustChoose("overhead-march"))
    }

    @Test
    fun recordsAndAnalysisKeepOneBellAndTwoApart() {
        val one =
            session(
                "a",
                swing,
                listOf(
                    SetDetailsPolicy.stamp(
                        "kettlebell-swing",
                        set("a1", 24.0, 10),
                        null,
                        false,
                        null,
                    )
                ),
            )
        val two =
            session(
                "b",
                swing,
                listOf(
                    SetDetailsPolicy.stamp(
                        "kettlebell-swing",
                        set("b1", 16.0, 10),
                        null,
                        false,
                        null,
                        "double-kettlebell",
                    )
                ),
                3,
            )
        val later = Instants.ofEpochSecond(1798000000 + 5 * 86400L)
        val alone = StrengthRecords.best(StrengthRecords.progression(listOf(one), later))
        val both = StrengthRecords.best(StrengthRecords.progression(listOf(one, two), later))
        // Nothing done with one bell is changed or beaten by two lighter ones.
        assertEquals(
            alone.map { it.key() to it.value() },
            both
                .filter { it.key()!!.configuration() == null }
                .map { it.key() to it.value() },
        )
        assertTrue(both.any { it.key()!!.configuration() == "double-kettlebell" })
        assertTrue(
            both
                .filter { it.key()!!.configuration() == "double-kettlebell" }
                .all { "Two kettlebells" in StrengthRecords.qualifiers(it.key()!!) }
        )
        assertTrue(alone.all { "One kettlebell" !in StrengthRecords.qualifiers(it.key()!!) })
    }

    @Test
    fun warmUpsForTwoBellsNeverUseTheWeightOfOne() {
        val old =
            session(
                "a",
                swing,
                listOf(
                    SetDetailsPolicy.stamp(
                        "kettlebell-swing",
                        set("a1", 32.0, 10),
                        null,
                        false,
                        null,
                    ),
                    SetDetailsPolicy.stamp(
                        "kettlebell-swing",
                        set("a2", 32.0, 10),
                        null,
                        false,
                        null,
                    ),
                ),
            )
        val now = Instants.ofEpochSecond(1798000000 + 2 * 86400L)
        assertNull(
            WarmUpSetPlanner.recentComparable(swing, "double-kettlebell", listOf(old), now)
        )
        assertTrue(WarmUpSetPlanner.numericCandidate("banded-kettlebell-goblet-squat"))
        assertNotNull(WarmUpSetPlanner.recentComparable(swing, null, listOf(old), now))
    }
}
