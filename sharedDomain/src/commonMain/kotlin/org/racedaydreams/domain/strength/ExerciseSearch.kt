package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable

/** Original relevance order. Personal preferences break ties without burying exact matches. */
object ExerciseSearch {
    @JvmStatic
    fun search(
        exercises: List<StrengthExercise>,
        query: String?,
        favourites: Set<String>,
        recent: List<String>,
        archived: Set<String>,
    ): List<StrengthExercise> {
        val q = normal(query)
        val available = exercises.filter { it.id() !in archived }
        val found = available.filter { rank(it, q) < 7 }
        if (found.isEmpty() && q.isNotEmpty()) return similar(available, q, favourites)
        return Immutable.copyList(
            found.sortedWith(
                compareBy<StrengthExercise> { rank(it, q) }
                    .thenBy { if (it.id() in favourites) 0 else 1 }
                    .thenBy {
                        recent.indexOf(it.id()).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE
                    }
                    .thenBy { if (it.estimateOneRepMax()) 0 else 1 }
                    .thenBy { it.name() }
                    .thenBy { it.id() }
            )
        )
    }

    /**
     * True when nothing matches [query] directly, so any results are similar spellings. A direct
     * match always wins: similar names are never mixed in with it (0.29, UX26-018).
     */
    @JvmStatic
    fun approximate(exercises: List<StrengthExercise>, query: String?): Boolean {
        val q = normal(query)
        return q.isNotEmpty() && exercises.none { rank(it, q) < 7 }
    }

    /** Names and aliases in which every query word is present, allowing a typing slip. */
    private fun similar(
        exercises: List<StrengthExercise>,
        query: String,
        favourites: Set<String>,
    ): List<StrengthExercise> {
        val wanted = words(query)
        if (wanted.isEmpty()) return emptyList()
        val close =
            exercises.mapNotNull { exercise -> slips(exercise, wanted)?.let { exercise to it } }
        return Immutable.copyList(
            close
                .ifEmpty { nearest(exercises, wanted) }
                .sortedWith(
                    compareBy<Pair<StrengthExercise, Int>> { it.second }
                        .thenBy { if (it.first.id() in favourites) 0 else 1 }
                        .thenBy { if (it.first.estimateOneRepMax()) 0 else 1 }
                        .thenBy { it.first.name() }
                        .thenBy { it.first.id() }
                )
                .map { it.first }
        )
    }

    /**
     * When no name has every word: those that share the most, and more than half of them, so
     * "assisted pull up" still leads to the pull-ups (0.40, C1-14).
     */
    private fun nearest(
        exercises: List<StrengthExercise>,
        query: List<String>,
    ): List<Pair<StrengthExercise, Int>> {
        val wanted = query.filter { it !in JOINING }
        if (wanted.size < 2) return emptyList()
        val missing =
            exercises.map { exercise ->
                exercise to
                    names(exercise).minOf { name ->
                        val present = words(normal(name))
                        wanted.count { word -> present.none { it.startsWith(word) } }
                    }
            }
        val fewest = missing.minOfOrNull { it.second } ?: return emptyList()
        return if (fewest * 2 >= wanted.size) emptyList()
        else missing.filter { it.second == fewest }
    }

    private fun names(exercise: StrengthExercise): List<String> =
        listOf(exercise.name()) + ExerciseCatalog.definition(exercise.id())?.aliases().orEmpty()

    /** Fewest slips needed for any one of the exercise's names, or null when none is close. */
    private fun slips(exercise: StrengthExercise, wanted: List<String>): Int? {
        return names(exercise)
            .mapNotNull { name ->
                val present = words(normal(name))
                var total = 0
                for (word in wanted) total +=
                    present.mapNotNull { distance(word, it) }.minOrNull() ?: return@mapNotNull null
                total
            }
            .minOrNull()
    }

    private fun words(text: String): List<String> =
        text.split(' ', '-', '/', '(', ')', ',').filter { it.isNotEmpty() }

    /**
     * Typing slips between a query word and a name word, or null when too far apart. Short words
     * must match exactly and the first letter must agree, so "row" never finds "raise" and a slip
     * cannot turn one movement into another. A partly typed word is compared with the same length
     * of the name.
     */
    private fun distance(query: String, word: String): Int? {
        if (word.startsWith(query)) return 0
        val allowed =
            when {
                query.length < 4 -> return null
                query.length < 8 -> 1
                else -> 2
            }
        if (query[0] != word[0]) return null
        return listOf(word, word.take(query.length))
            .minOf { edits(query, it) }
            .takeIf { it <= allowed }
    }

    /** Insertions, deletions, substitutions and swaps of neighbouring letters. */
    private fun edits(a: String, b: String): Int {
        val d = Array(a.length + 1) { i -> IntArray(b.length + 1) { j -> if (i == 0) j else i } }
        for (i in 1..a.length) for (j in 1..b.length) {
            val same = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + same)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1])
                d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }

    private fun normal(value: String?): String =
        value
            ?.trim { it <= ' ' }
            ?.lowercase()
            ?.replace('’', '\'')
            // "push up", "push-up" and "press-up" are one name (0.40, C1-14).
            ?.replace('-', ' ')
            ?.replace(PRESS_UP, "push up") ?: ""

    private val PRESS_UP = Regex("\\b(press ups?|pushups?|push ups)\\b")
    private val JOINING = setOf("and", "to", "with", "the", "a", "of", "&", "+")

    /** Every word typed starts a word of one of the exercise's names, in any order. */
    private fun wordsFound(names: List<String>, query: String): Boolean {
        val wanted = words(query).filter { it !in JOINING }
        return wanted.size > 1 &&
            names.any { name ->
                val present = words(normal(name))
                wanted.all { word -> present.any { it.startsWith(word) } }
            }
    }

    private fun rank(exercise: StrengthExercise, query: String): Int {
        val name = normal(exercise.name())
        if (query.isEmpty() || name == query) return 0
        if (name.startsWith(query)) return 1
        // Java's original [\\s-]+ uses ASCII whitespace, not Native ICU's wider \\s set.
        if (name.split(' ', '-', '\t', '\n', '\u000B', '\u000C', '\r').any { it.startsWith(query) })
            return 2
        if (name.contains(query)) return 3
        val definition = ExerciseCatalog.definition(exercise.id())
        if (definition != null) {
            if (
                query in setOf("qrope", "q rope") &&
                    exercise.id() in RopeEquipment.compatibleGenericIds
            )
                return 6
            // An exact alias outranks one that merely contains the query (0.24).
            if (definition.aliases().any { normal(it) == query }) return 4
            if (definition.aliases().any { normal(it).contains(query) }) return 5
            if (wordsFound(definition.aliases() + exercise.name(), query)) return 5
            if (normal(definition.category()).contains(query)) return 6
            // A24-07: equipment and main body-area words, below every name and alias match.
            if (query.length >= 3 && normal(definition.equipment()).contains(query)) return 6
            val areas = ExerciseMetadataCatalog.find(exercise.id())?.primaryAreas().orEmpty()
            if (query.length >= 3 && areas.any { normal(it.label()).contains(query) }) return 6
        }
        return 7
    }
}
