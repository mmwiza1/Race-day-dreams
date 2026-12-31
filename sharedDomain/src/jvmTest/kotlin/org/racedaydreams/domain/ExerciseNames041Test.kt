package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.strength.*

/** 0.41 K1: what gyms call an exercise finds it, first, and different movements stay apart. */
class ExerciseNames041Test {
    private val all = ExerciseCatalog.exercises()

    private fun find(words: String, own: Map<String, List<String>> = emptyMap()) =
        ExerciseSearch.find(all, words, own = own)

    private fun first(words: String) = find(words).rows.firstOrNull()?.id()

    @Test
    fun oneNameNeverLeadsToTwoExercises() {
        val owners = mutableMapOf<List<String>, MutableSet<String>>()
        for (exercise in all) {
            val names =
                listOf(exercise.name()) +
                    ExerciseCatalog.definition(exercise.id())!!.aliases() +
                    ExerciseOtherNames.of(exercise.id())
            for (name in names) owners.getOrPut(ExerciseWords.read(name)) { mutableSetOf() } +=
                exercise.id()!!
        }
        assertEquals(emptyMap(), owners.filterValues { it.size > 1 }.toMap())
        assertTrue(ExerciseOtherNames.names.keys.all { ExerciseCatalog.definition(it) != null })
    }

    @Test
    fun everyNameFindsItsExerciseFirst() {
        for (exercise in all) for (name in
            listOf(exercise.name()) +
                ExerciseCatalog.definition(exercise.id())!!.aliases() +
                ExerciseOtherNames.of(exercise.id())) {
            val words = ExerciseWords.read(name)
            // One word out of its own name, "thruster", stands for the whole family.
            if (words.size == 1 && words != ExerciseWords.read(exercise.name())) continue
            val found = find(name)
            assertEquals(exercise.id(), found.rows.first().id(), name)
            assertFalse(found.similar, name)
            assertTrue(found.named > 0, name)
        }
    }

    @Test
    fun gymWordsLeadToTheExercise() {
        val said =
            mapOf(
                "barbell squat" to "back-squat",
                "barbell squats" to "back-squat",
                "db row" to "dumbbell-row",
                "one arm db row" to "dumbbell-row",
                "bent over rows" to "barbell-row",
                "rdls" to "romanian-deadlift",
                "single leg romanian deadlift" to "single-leg-rdl",
                "one legged rdl" to "single-leg-rdl",
                "ohp" to "overhead-press",
                "strict press" to "overhead-press",
                "press-ups" to "push-up",
                "pullups" to "pull-up",
                "assisted pull ups" to "pull-up",
                "band assisted pull up" to "pull-up",
                "pec flye machine" to "pec-deck",
                "chest flies" to "dumbbell-fly",
                "tricep push down" to "triceps-pressdown",
                "rope push downs" to "rope-pressdown",
                "hamstring curl lying" to "lying-leg-curl",
                "gym ball hamstring curl" to "swiss-ball-leg-curl",
                "stability ball leg curls" to "swiss-ball-leg-curl",
                "nordics" to "nordic-hamstring-curl",
                "farmers walk" to "farmers-carry",
                "farmer’s walks" to "farmers-carry",
                "skipping rope" to "jump-rope-single-under",
                "jump rope" to "jump-rope-single-under",
                "ab rollouts" to "ab-wheel",
                "trap bar deadlifts" to "trap-bar-deadlift",
                "hex bar dead lift" to "trap-bar-deadlift",
                "skull crushers" to "skull-crusher",
                "kb swings" to "kettlebell-swing",
                "med ball slams" to "medicine-ball-slam",
                "stairmaster" to "stair-climber",
                "calf raise standing" to "standing-calf-raise",
                "face pulls" to "face-pull",
                "bss" to "split-squat",
            )
        for ((words, id) in said) assertEquals(id, first(words), words)
    }

    /** The five names from the owner's own sessions, decided one by one. */
    @Test
    fun namesFromRealSessions() {
        assertEquals("chest-supported-row", first("dumbbell incline row"))
        assertEquals("plank-dumbbell-pull-through", first("dumbbell plank pull-through"))
        val marches = find("kettlebell marches")
        assertEquals("suitcase-march", marches.rows.first().id())
        assertTrue(marches.rows.take(marches.named).any { it.id() == "overhead-march" })
        // 0.43: it is now an exercise itself; the two near it follow as related.
        val plate = find("plate squat thrust")
        assertEquals("plate-squat-thrust", plate.rows.first().id())
        assertEquals(1, plate.named)
        assertTrue(
            plate.rows.map { it.id() }.containsAll(listOf("squat-thrust", "plate-squat-to-press"))
        )
        // Really missing: nothing is offered in its place.
        assertTrue(find("cuban rotations").rows.isEmpty())
    }

    @Test
    fun namedComesBeforeRelated() {
        val rows = find("dumbbell row")
        assertEquals("dumbbell-row", rows.rows.first().id())
        val related = rows.rows.drop(rows.relatedFrom!!).map { it.id() }
        assertTrue("chest-supported-row" !in related, "it is called a dumbbell row too")
        val chest = find("chest")
        assertTrue(chest.named > 0 && chest.relatedFrom!! > 0)
        assertNull(find("").relatedFrom)
        // A sumo deadlift is not a Romanian one, whatever the shared word.
        assertFalse(find("romanian deadlift").rows.take(3).any { it.id() == "sumo-deadlift" })
    }

    @Test
    fun ownNamesFindTheExerciseAndNeverTakeAnother() {
        val own = mapOf("chest-supported-row" to listOf("Coach Sam's row"))
        assertTrue(find("sams row").rows.none { it.id() == "chest-supported-row" })
        val found = find("coach sams rows", own)
        assertEquals("chest-supported-row", found.rows.first().id())
        assertEquals("Chest-Supported Row", found.rows.first().name())
        assertEquals(
            "deadlift",
            ExerciseSearch.takenBy(all, "back-squat", "deadlifts", emptyMap())?.id(),
        )
        assertEquals(
            "chest-supported-row",
            ExerciseSearch.takenBy(all, "row", "coach sams row", own)?.id(),
        )
        assertNull(ExerciseSearch.takenBy(all, "chest-supported-row", "Coach Sam's row", own))
    }

    @Test
    fun slipsAreForgivenButNeverMixedIn() {
        assertTrue(find("dumbell squat").similar)
        assertTrue(find("dumbell squat").rows.isNotEmpty())
        assertEquals("bench-press", first("bench pres"))
        assertEquals(
            "bulgarian",
            find("bulgarain split squat").rows.first().name().lowercase().take(9),
        )
        assertTrue(find("purple elephant").rows.isEmpty())
    }

    @Test
    fun searchIsQuick() {
        find("warm up")
        val words = listOf("d", "du", "dumb", "dumbbell row", "dumbell lunge", "cuban rotation", "")
        val started = System.nanoTime()
        repeat(20) { for (word in words) find(word) }
        val each = (System.nanoTime() - started) / 1_000_000.0 / (20 * words.size)
        assertTrue(each < 25, "$each ms")
    }
}
