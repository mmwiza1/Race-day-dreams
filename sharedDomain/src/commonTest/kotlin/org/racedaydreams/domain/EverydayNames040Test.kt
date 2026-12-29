package org.racedaydreams.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseSearch

/** 0.40, C1-14: the names people use find the exercise, and different movements stay apart. */
class EverydayNames040Test {
    private val all = ExerciseCatalog.exercises()

    private fun search(words: String) =
        ExerciseSearch.search(all, words, emptySet(), emptyList(), emptySet()).map { it.name() }

    @Test
    fun squatAndPressIsTheDumbbellThruster() {
        for (words in
            listOf(
                "dumbbell squat and press",
                "dumbbell squat press",
                "squat and press",
                "squat to press",
            )) assertTrue("Dumbbell Thruster" in search(words), "$words: ${search(words)}")
        assertEquals("Dumbbell Thruster", search("dumbbell squat and press").first())
    }

    @Test
    fun differentMovementsKeepTheirOwnEntries() {
        val names = all.map { it.name() }
        for (name in
            listOf(
                "Dumbbell Thruster",
                "Barbell Thruster",
                "Goblet Squat",
                "Dumbbell Shoulder Press",
            )) assertEquals(1, names.count { it == name }, name)
        // An exact name never brings the others with it.
        assertEquals("Goblet Squat", search("goblet squat").first())
        assertFalse("Dumbbell Thruster" in search("goblet squat"))
    }

    @Test
    fun pressUpAndPushUpAreOneWord() {
        for (words in listOf("press up", "press-up", "push up", "push-up", "pushup")) assertEquals(
            "Push-Up",
            search(words).first(),
            words,
        )
        assertEquals(search("push-up"), search("press up"))
    }

    @Test
    fun wordsMayComeInAnyOrder() {
        assertTrue("Banded Pause Squat" in search("squat banded"))
        assertFalse(ExerciseSearch.approximate(all, "squat banded"))
    }

    @Test
    fun whatIsNotInTheCatalogueLeadsToTheNearest() {
        for (words in listOf("assisted pull up", "band pull up")) {
            assertTrue(search(words).any { "Pull-Up" in it }, "$words: ${search(words)}")
        }
        assertTrue(search("purple elephant").isEmpty())
    }
}
