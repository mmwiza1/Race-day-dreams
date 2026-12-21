package org.racedaydreams.domain.strength

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 0.24 Part 7E: search words (A24-07) and entry-label qualifiers (A24-01). */
class Accessibility7eContractTest {
    private val all = ExerciseCatalog.exercises()

    private fun search(q: String) =
        ExerciseSearch.search(all, q, emptySet(), emptyList(), emptySet())

    @Test
    fun equipmentAndBodyAreaWordsFindExercisesBelowNameMatches() {
        val kettlebell = search("kettlebell")
        assertTrue(kettlebell.isNotEmpty())
        val hamstrings = search("hamstrings")
        assertTrue(
            hamstrings.any { it.id() == "romanian-deadlift" || it.name().contains("Deadlift") }
        )
        // Name matches still come first.
        val named = search("curl")
        assertTrue(named.first().name().lowercase().contains("curl"))
    }

    @Test
    fun entryLabelQualifiersFollowConventions() {
        val perSide =
            all.first { ExerciseConventions.count(it.id()) == ExerciseConventions.Count.EACH_SIDE }
        assertEquals("per side", SetDetailsPolicy.repetitionsQualifier(perSide.id()))
        assertNull(SetDetailsPolicy.repetitionsQualifier("custom-anything"))
        val perWeight =
            all.first {
                ExerciseConventions.load(it.id()) == ExerciseConventions.Load.EACH_IMPLEMENT &&
                    !SetDetailsPolicy.loadBasisChoice(it.id()) &&
                    !SetDetailsPolicy.singleImplement(it.id())
            }
        // 0.28 UX26-033: single-implement exercises say "single weight".
        all.firstOrNull {
                ExerciseConventions.load(it.id()) == ExerciseConventions.Load.EACH_IMPLEMENT &&
                    !SetDetailsPolicy.loadBasisChoice(it.id()) &&
                    SetDetailsPolicy.singleImplement(it.id())
            }
            ?.let {
                assertEquals("single weight", SetDetailsPolicy.loadEntryQualifier(it.id(), ""))
            }
        assertEquals("each weight", SetDetailsPolicy.loadEntryQualifier(perWeight.id(), ""))
        val choice = all.firstOrNull { SetDetailsPolicy.loadBasisChoice(it.id()) }
        if (choice != null)
            assertEquals("total", SetDetailsPolicy.loadEntryQualifier(choice.id(), "TOTAL"))
        val totalOnly =
            all.first {
                ExerciseConventions.load(it.id()) == ExerciseConventions.Load.TOTAL &&
                    !SetDetailsPolicy.loadBasisChoice(it.id())
            }
        assertNull(SetDetailsPolicy.loadEntryQualifier(totalOnly.id(), ""))
    }
}
