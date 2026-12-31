package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.coach.strength.WikiFound
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.lessons.*

/**
 * 0.43, J2: ten people looking for something in the Exercise Wiki, through the same function that
 * fills the page, with the equipment filter of the page.
 */
class ExerciseWiki043Test {
    private val offered = ExerciseCatalog.selectable(ExerciseCatalog.exercises())

    private fun equipment(exercise: StrengthExercise) =
        requireNotNull(ExerciseMetadataCatalog.find(exercise.id())).equipment().alternatives()

    private fun ask(words: String, own: Set<Equipment>? = null) =
        WikiFound.of(offered, words, emptySet(), emptyList(), emptySet(), emptyMap(), null) {
            own == null || equipment(it).any { setup -> own.containsAll(setup) }
        }

    private fun WikiFound.ids(first: Int = 12) = rows.take(first).map { it.id() }

    private fun WikiFound.develops(vararg wanted: TrainingBenefit) {
        assertNotNull(understood)
        assertTrue(rows.isNotEmpty())
        for (row in rows) {
            val lesson = assertNotNull(ExerciseLessons.find(row.id()), row.id())
            assertTrue(wanted.any(lesson::develops), "${row.id()} does not fit")
            assertTrue(why.getValue(row.id()).isNotBlank())
        }
        assertTrue(why.getValue(rows.first().id()).startsWith("Mainly"))
    }

    @Test
    fun aBeginnerImprovesBalanceWithoutEquipment() {
        val found = ask("I want to improve my balance", emptySet())
        found.develops(TrainingBenefit.BALANCE)
        assertTrue(found.rows.all { equipment(it).any { s -> s.isEmpty() } })
    }

    @Test
    fun aRunnerStrengthensHipsAndOneLeg() {
        val hips = ask("stronger hips")
        assertNotNull(hips.understood)
        assertTrue(
            hips.ids(40).any { "hip-thrust" in it || "glute-bridge" in it },
            "${hips.ids(40)}",
        )
        ask("better single-leg control").develops(TrainingBenefit.SINGLE)
        val running = offered.count { SportUse.RUNNING in ExerciseLessons.find(it.id())!!.sports }
        assertTrue(running > 50, "$running")
    }

    @Test
    fun aLifterImprovesTheSquat() {
        val found = ask("improve my squat")
        assertTrue(found.ids(25).count { "squat" in it } >= 5, "${found.ids(25)}")
        val lesson = assertNotNull(ExerciseLessons.find("back-squat"))
        assertNotNull(lesson.harder.words)
        assertTrue(SportUse.STRENGTH in lesson.sports)
    }

    @Test
    fun aClimberFindsGripEndurance() {
        val found = ask("grip endurance")
        found.develops(TrainingBenefit.GRIP_ENDURANCE)
        assertTrue("dead-hang" in found.ids(30), "${found.ids(30)}")
    }

    @Test
    fun aHyroxAthleteFindsLoadedCarries() {
        val found = ask("loaded carry")
        assertTrue(found.ids().any { "carry" in it }, "${found.ids()}")
        val carry = assertNotNull(ExerciseLessons.find("farmers-carry"))
        assertTrue(SportUse.HYROX in carry.sports)
        assertTrue(
            carry.develops(TrainingBenefit.GRIP_ENDURANCE) || carry.develops(TrainingBenefit.GRIP)
        )
    }

    @Test
    fun atHomeWithBandsOnlyBandsAreOffered() {
        val own = setOf(Equipment.RESISTANCE_BAND, Equipment.SECURE_BAND_ANCHOR)
        val found = ask("strengthen my upper back", own)
        assertTrue(found.rows.isNotEmpty())
        assertTrue(found.rows.all { row -> equipment(row).any { own.containsAll(it) } })
        assertTrue(found.rows.any { row -> equipment(row).any { Equipment.RESISTANCE_BAND in it } })
    }

    @Test
    fun inAParkTheBodyIsEnough() {
        val own = setOf(Equipment.PULL_UP_BAR)
        val found = ask("strengthen my core", own)
        assertTrue(found.rows.size >= 10)
        assertTrue(found.rows.all { row -> equipment(row).any { own.containsAll(it) } })
    }

    @Test
    fun anEasierAndAHarderExerciseCanBeOpened() {
        assertEquals("pull-up", ask("easier pull up").ids().first())
        assertTrue("goblet-squat" in ask("progress my goblet squat").ids(3))
        assertTrue(ask("easier zzz").rows.isEmpty())
        val pullUp = assertNotNull(ExerciseLessons.find("pull-up"))
        val easier = assertNotNull(pullUp.easier.exerciseId)
        assertTrue(offered.any { it.id() == easier })
        assertNotEquals("pull-up", easier)
        val goblet = assertNotNull(ExerciseLessons.find("goblet-squat"))
        assertEquals("front-squat", goblet.harder.exerciseId)
        // Every "similar exercise" can be opened, is not the exercise itself and is not repeated.
        for (exercise in offered) {
            val lesson = ExerciseLessons.find(exercise.id())
            val others = articleAlternatives(exercise.id(), lesson).map { it.id }
            assertEquals(others.distinct(), others)
            assertFalse(exercise.id() in others)
            assertFalse(lesson?.easier?.exerciseId in others)
            assertTrue(others.all { other -> offered.any { it.id() == other } }, exercise.id())
        }
    }

    @Test
    fun gymWordsAndMisspellingsStillFindTheExercise() {
        assertTrue("kettlebell-swing" in ask("two kettlebell swing").ids())
        assertTrue("three-point-supported-dumbbell-row" in ask("3 point row").ids())
        assertTrue("kettlebell-goblet-squat" in ask("kettelbell goblet sqaut").ids())
        assertTrue("romanian-deadlift" in ask("RDL").ids())
        // A name wins over a wish, and nothing is answered with invented reasons.
        val name = ask("power clean")
        assertNull(name.understood)
        assertTrue("power-clean" in name.ids(4), "${name.ids()}")
    }

    @Test
    fun aHiddenExerciseStaysHiddenInAWish() {
        val found =
            WikiFound.of(
                offered,
                "improve my balance",
                emptySet(),
                emptyList(),
                setOf("bird-dog"),
                emptyMap(),
                null,
            ) {
                true
            }
        assertFalse("bird-dog" in found.ids(500))
    }
}
