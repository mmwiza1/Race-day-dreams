package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.strength.lessons.*

/** 0.43: finding exercises by what somebody wants to be able to do. */
class CapabilitySearchTest {
    private val offered = ExerciseCatalog.selectable(ExerciseCatalog.exercises())

    private fun ask(words: String) = assertNotNull(CapabilitySearch.find(offered, words), words)

    private fun main(words: String) = ask(words).matches.filter { it.main }.map { it.exercise.id() }

    @Test
    fun theTwelveQuestionsFindFittingExercisesAndNothingAbsurd() {
        val expected =
            listOf(
                Triple("improve my balance", "Balance", "bodyweight-single-leg-balance-reach"),
                Triple("strengthen my hips", "Strength for the hips", "hip-thrust"),
                Triple("improve running stability", "Stability for running", "clamshell"),
                Triple("develop grip endurance", "Grip endurance", "dead-hang"),
                Triple(
                    "improve ankle mobility",
                    "Mobility for the ankles",
                    "half-kneeling-ankle-rock",
                ),
                Triple("strengthen my core", "A stronger, steadier core", "dead-bug"),
                Triple("improve shoulder stability", "Stability for the shoulders", "wall-slide"),
                Triple("develop explosive power", "Power", "squat-jump"),
                Triple("improve single-leg strength", "Unilateral strength", "step-up"),
                Triple("strengthen my upper back", "Strength for the upper back", "machine-row"),
                Triple("improve muscular endurance", "Muscular endurance", "wall-sit"),
                Triple("improve coordination", "Coordination", "a-march"),
            )
        val problems = mutableListOf<String>()
        for ((words, title, id) in expected) {
            val found = ask(words)
            if (found.title != title) problems += "$words: ${found.title}"
            if (!found.asked) problems += "$words: not read as a question"
            val ids = main(words)
            if (ids.size < 5) problems += "$words: only $ids"
            if (id !in ids && ExerciseCatalog.definition(id) != null)
                problems += "$words: no $id in ${ids.take(30)}"
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n", "\n"))
        assertTrue("bench-press" !in main("improve ankle mobility"))
        assertTrue("half-kneeling-hip-flexor-stretch" !in main("strengthen my hips"))
        assertTrue("barbell-curl" !in main("strengthen my core"))
    }

    @Test
    fun mainBenefitsComeFirstAndEveryResultSaysWhy() {
        for (words in listOf("improve my balance", "strengthen my hips", "develop power")) {
            val found = ask(words)
            val firstSupporting = found.matches.indexOfFirst { !it.main }
            if (firstSupporting >= 0)
                assertTrue(found.matches.drop(firstSupporting).none { it.main }, words)
            assertTrue(found.matches.all { it.why.isNotBlank() && it.why.none(Char::isDigit) })
        }
    }

    @Test
    fun theAskedBodyPartComesBeforeExercisesThatOnlyUseIt() {
        val hips = ask("strengthen my hips").matches.map { it.exercise.id() }
        assertTrue(hips.indexOf("glute-bridge") in 0 until hips.indexOf("reverse-crunch"))
    }

    @Test
    fun filtersAreAppliedBeforeTheQuestion() {
        val bodyweight =
            offered.filter { it.mode() == StrengthExercise.Mode.BODYWEIGHT }.map { it.id() }
        val found =
            CapabilitySearch.find(offered.filter { it.id() in bodyweight }, "improve my balance")
        assertTrue(assertNotNull(found).matches.isNotEmpty())
        assertTrue(found.matches.all { it.exercise.id() in bodyweight })
        assertTrue(assertNotNull(CapabilitySearch.find(emptyList(), "balance")).matches.isEmpty())
    }

    @Test
    fun ordinaryNamesAreNotReadAsQuestions() {
        for (words in listOf("bench press", "squat", "hip thrust", "row", "", "zzz")) assertNull(
            CapabilitySearch.find(offered, words),
            words,
        )
    }

    @Test
    fun everyBenefitCanBeBrowsed() {
        for (benefit in TrainingBenefit.entries) {
            val found = CapabilitySearch.developing(offered, benefit)
            assertTrue(found.count { it.main } >= 3, "${benefit.label}: ${found.count { it.main }}")
        }
    }
}
