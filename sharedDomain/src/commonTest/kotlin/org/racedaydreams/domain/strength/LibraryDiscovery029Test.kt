package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.support.RunningRoutines

/** 0.29 12B: search forgiveness (UX26-018) and plain mobility wording (UX26-027, UX26-023). */
class LibraryDiscovery029Test {
    private val all = ExerciseCatalog.exercises()

    private fun search(query: String) =
        ExerciseSearch.search(all, query, emptySet(), emptyList(), emptySet())

    private fun first(query: String) = search(query).firstOrNull()?.name().orEmpty()

    @Test
    fun aTypingSlipStillFindsTheMovement() {
        assertTrue(search("squatt").isNotEmpty())
        assertTrue(search("squatt").all { row -> named(row, "squat") })
        assertTrue("deadlift" in first("deadlfit").lowercase())
        assertTrue("romanian" in first("romainian deadlift").lowercase())
        assertTrue(ExerciseSearch.approximate(all, "squatt"))
    }

    @Test
    fun directMatchesAreNeverMixedWithSimilarNames() {
        for (query in listOf("squat", "rdl", "row", "chest", "kettlebell", "curl")) {
            assertFalse(ExerciseSearch.approximate(all, query), query)
            assertTrue(search(query).isNotEmpty(), query)
        }
        assertTrue(search("RDL").any { it.name() == "Romanian Deadlift" })
    }

    @Test
    fun wordOrderDoesNotMatter() {
        assertTrue(search("press bench").any { "Bench Press" in it.name() })
    }

    @Test
    fun shortOrUnrelatedWordsFindNothingRatherThanAWrongMovement() {
        for (query in listOf("rwo", "zzzz", "swimming pool", "xsquat")) {
            assertEquals(emptyList(), search(query), query)
            assertTrue(ExerciseSearch.approximate(all, query) || query.isBlank())
        }
        assertFalse(ExerciseSearch.approximate(all, "  "))
    }

    @Test
    fun hiddenExercisesStayHiddenInSimilarResults() {
        val hidden = search("squatt").first().id()
        assertTrue(
            ExerciseSearch.search(all, "squatt", emptySet(), emptyList(), setOf(hidden)).none {
                it.id() == hidden
            }
        )
    }

    /** Catalogue lint: a summary describes the movement; it is not a filled-in template. */
    @Test
    fun noGuideSummaryUsesTheGeneratedTemplate() {
        val summaries =
            all.mapNotNull { e ->
                ExerciseInstructionCatalog.find(e.id())?.let { e to it.overview() }
            }
        assertTrue(summaries.size > 300)
        for ((exercise, summary) in summaries) {
            assertFalse("uses controlled range to" in summary, exercise.name())
            assertFalse(Regex("^.+ uses .+ to practise ").containsMatchIn(summary), exercise.name())
        }
        val mobility = summaries.filter { it.first.id() in MOBILITY }
        assertEquals(MOBILITY.size, mobility.size)
        assertEquals(mobility.size, mobility.map { it.second }.toSet().size)
    }

    @Test
    fun generalMobilityRoutinesAreNotNamedForOneSport() {
        val names = RunningRoutines.all().associate { it.id() to it.title() }
        assertEquals("5-minute mobility", names["mobility-five"])
        assertEquals("10-minute mobility", names["mobility-ten"])
        assertEquals("Easy-run preparation", names["warm-easy"])
    }

    private fun named(exercise: StrengthExercise, word: String) =
        word in exercise.name().lowercase() ||
            ExerciseCatalog.definition(exercise.id())?.aliases().orEmpty().any {
                word in it.lowercase()
            }

    private companion object {
        val MOBILITY =
            setOf("pigeon-stretch", "couch-stretch", "deep-squat-hold", "adductor-rockback")
    }
}
