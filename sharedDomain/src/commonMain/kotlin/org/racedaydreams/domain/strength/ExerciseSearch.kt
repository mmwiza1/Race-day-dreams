package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable

/**
 * The one search for exercises, on both phones and wherever an exercise is chosen. Personal
 * preferences break ties without burying exact matches.
 *
 * 0.41: names, checked other names and the athlete's own names are read in the same words
 * ([ExerciseWords]). What is called that comes first; what only shares the equipment, the muscles
 * or a part of the name follows as related, and is never presented as the same exercise.
 */
object ExerciseSearch {
    /** What a search found, best first. */
    class Found(
        val rows: List<StrengthExercise>,
        /** How many of [rows], from the first, are really called what was typed. */
        val named: Int,
        /** Nothing matched, so these only have a similar spelling. */
        val similar: Boolean,
    ) {
        /** Something else than the exercise asked for starts here; null when nothing does. */
        val relatedFrom: Int?
            get() = named.takeIf { !similar && it < rows.size }

        fun only(keep: (StrengthExercise) -> Boolean): Found =
            Found(rows.filter(keep), rows.take(named).count(keep), similar)
    }

    private const val EXACT = 0
    private const val EXACT_OTHER = 1
    private const val STARTS = 2
    private const val WORD_STARTS = 3
    private const val CONTAINS = 4
    private const val OTHER_NAME = 5
    /** Everything from here on is related, not named so. */
    private const val WITH_EQUIPMENT = 6
    private const val GROUP = 7
    private const val PART = 8
    private const val NONE = 9

    /** An exercise's names and what else describes it, in the words of [ExerciseWords]. */
    private class Entry(
        val name: List<String>,
        val others: List<List<String>>,
        /** Equipment, muscles and kind of movement. */
        val about: Set<String>,
    ) {
        val text = name.joinToString(" ")
        val otherTexts = others.map { it.joinToString(" ") }
        val names = listOf(name) + others
        val all: Set<String> = names.flatten().toSet() + about
    }

    /** The catalogue never changes while the app runs, so its words are read once. */
    private val catalogue: Map<String, Entry> by lazy {
        ExerciseCatalog.exercises().associate { it.id()!! to read(it, emptyList()) }
    }

    @JvmStatic
    @JvmOverloads
    fun search(
        exercises: List<StrengthExercise>,
        query: String?,
        favourites: Set<String>,
        recent: List<String>,
        archived: Set<String>,
        own: Map<String, List<String>> = emptyMap(),
    ): List<StrengthExercise> = find(exercises, query, favourites, recent, archived, own).rows

    fun find(
        exercises: List<StrengthExercise>,
        query: String?,
        favourites: Set<String> = emptySet(),
        recent: List<String> = emptyList(),
        archived: Set<String> = emptySet(),
        /** The athlete's own names, by exercise. */
        own: Map<String, List<String>> = emptyMap(),
    ): Found {
        val wanted = ExerciseWords.read(query)
        val available =
            exercises.filter { it.id() !in archived }.map { it to entry(it, own[it.id()]) }
        val ranked =
            available
                .map { (exercise, entry) -> exercise to rank(exercise, entry, wanted) }
                .filter { it.second < NONE }
        if (ranked.isEmpty() && wanted.isNotEmpty())
            return similar(available, wanted, favourites).let { Found(it, 0, it.isNotEmpty()) }
        val place = recent.withIndex().reversed().associate { it.value to it.index }
        val rows =
            ranked.sortedWith(
                compareBy<Pair<StrengthExercise, Int>> { it.second }
                    .thenBy { if (it.first.id() in favourites) 0 else 1 }
                    .thenBy { place[it.first.id()] ?: Int.MAX_VALUE }
                    .thenBy { if (it.first.estimateOneRepMax()) 0 else 1 }
                    .thenBy { it.first.name() }
                    .thenBy { it.first.id() }
            )
        return Found(
            Immutable.copyList(rows.map { it.first }),
            rows.count { it.second < WITH_EQUIPMENT },
            false,
        )
    }

    /**
     * True when nothing matches [query] directly, so any results are similar spellings. A direct
     * match always wins: similar names are never mixed in with it (0.29, UX26-018).
     */
    @JvmStatic
    @JvmOverloads
    fun approximate(
        exercises: List<StrengthExercise>,
        query: String?,
        own: Map<String, List<String>> = emptyMap(),
    ): Boolean {
        val wanted = ExerciseWords.read(query)
        return wanted.isNotEmpty() &&
            exercises.none { rank(it, entry(it, own[it.id()]), wanted) < NONE }
    }

    /**
     * The exercise other than [id] that already goes by [name], or null. An own name may not take
     * the name of another exercise, because one name must lead to one history.
     */
    fun takenBy(
        exercises: List<StrengthExercise>,
        id: String,
        name: String,
        own: Map<String, List<String>>,
    ): StrengthExercise? {
        val wanted = ExerciseWords.read(name)
        return exercises.firstOrNull { it.id() != id && wanted in entry(it, own[it.id()]).names }
    }

    /** Whether [name] already finds [exercise] by name, so adding it would change nothing. */
    fun isNameOf(exercise: StrengthExercise, name: String): Boolean =
        ExerciseWords.read(name) in entry(exercise, null).names

    private fun entry(exercise: StrengthExercise, own: List<String>?): Entry {
        val known =
            catalogue[exercise.id()]?.takeIf {
                ExerciseCatalog.definition(exercise.id())?.exercise()?.name() == exercise.name()
            }
        return if (known == null) read(exercise, own.orEmpty())
        else if (own.isNullOrEmpty()) known
        else
            Entry(
                known.name,
                known.others + own.map(ExerciseWords::read).filter { it.isNotEmpty() },
                known.about,
            )
    }

    private fun read(exercise: StrengthExercise, own: List<String>): Entry {
        val definition = ExerciseCatalog.definition(exercise.id())
        val metadata = ExerciseMetadataCatalog.find(exercise.id())
        val about = buildList {
            definition?.let {
                add(it.category())
                add(it.equipment())
            }
            metadata?.roles()?.forEach { add(it.label()) }
            metadata?.primaryAreas()?.forEach {
                add(it.label())
                MUSCLE_WORDS[it]?.let(::add)
            }
            // Equipment by its own name, so "kettlebell" also finds what lists only a choice. A
            // squat rack does not make a bench press a squat.
            metadata?.equipment()?.alternatives()?.flatten()?.forEach {
                val words = it.name.lowercase().split('_')
                if (words.none(MOVEMENTS::contains)) add(words.joinToString(" "))
            }
            if (exercise.id() in RopeEquipment.compatibleGenericIds) add("q rope")
        }
        return Entry(
            ExerciseWords.read(exercise.name()),
            (definition?.aliases().orEmpty() + ExerciseOtherNames.of(exercise.id()) + own)
                .map(ExerciseWords::read)
                .filter { it.isNotEmpty() },
            about.flatMap(ExerciseWords::read).filter { it !in ExerciseWords.joining }.toSet(),
        )
    }

    private val MOVEMENTS =
        setOf(
            "squat",
            "pull",
            "pulldown",
            "press",
            "dip",
            "curl",
            "extension",
            "kickback",
            "hyper",
            "row",
            "rowing",
            "calf",
            "leg",
            "hip",
            "glute",
        )

    private val MUSCLE_WORDS =
        mapOf(
            ExerciseMetadata.BodyArea.TRUNK to "abs core abdominal stomach",
            ExerciseMetadata.BodyArea.CHEST to "pecs pectoral",
            ExerciseMetadata.BodyArea.SHOULDERS to "delts deltoid",
            ExerciseMetadata.BodyArea.HIP_ADDUCTORS to "adductors groin",
            ExerciseMetadata.BodyArea.LOWER_LEG to "shin",
        )

    private fun rank(exercise: StrengthExercise, entry: Entry, wanted: List<String>): Int {
        if (wanted.isEmpty()) return EXACT
        val query = wanted.joinToString(" ")
        if (entry.text == query) return EXACT
        // "Thruster" is the family's word, not another name of the dumbbell one alone.
        if (query in entry.otherTexts && (wanted.size > 1 || query !in entry.name))
            return EXACT_OTHER
        val main = wanted.filter { it !in ExerciseWords.joining }
        // The same words in another order are still the whole name.
        if (main.size > 1 && entry.names.any { sameWords(it, main) }) return EXACT_OTHER
        if (entry.text.startsWith(query)) return STARTS
        if (entry.name.any { it.startsWith(query) } || " $query" in entry.text) return WORD_STARTS
        if (entry.text.contains(query)) return CONTAINS
        if (entry.otherTexts.any { it.contains(query) }) return OTHER_NAME
        if (main.isEmpty()) return NONE
        if (main.size > 1 && entry.names.any { name -> main.all { startsIn(name, it) } })
            return OTHER_NAME
        if (main.size == 1)
            return if (query.length >= 3 && startsIn(entry.about, query)) GROUP else NONE
        // Movement and equipment together, such as "dumbbell row" for a chest-supported row.
        if (main.all { startsIn(entry.all, it) })
            return if (main.all { startsIn(entry.about, it) }) GROUP else WITH_EQUIPMENT
        // "Plate squat thrust" is not in the catalogue, but the squat thrust is close to it.
        val parts = entry.name.filter { it !in ExerciseWords.joining }
        return if (parts.size > 1 && main.containsAll(parts)) PART else NONE
    }

    private fun sameWords(name: List<String>, main: List<String>): Boolean {
        val words = name.filter { it !in ExerciseWords.joining }
        return words.size == main.size && words.sorted() == main.sorted()
    }

    private fun startsIn(words: Collection<String>, wanted: String) =
        words.any { it.startsWith(wanted) }

    /** Names in which every query word is present, allowing a typing slip. */
    private fun similar(
        exercises: List<Pair<StrengthExercise, Entry>>,
        wanted: List<String>,
        favourites: Set<String>,
    ): List<StrengthExercise> {
        val close =
            exercises.mapNotNull { (exercise, entry) ->
                slips(entry, wanted)?.let { exercise to it }
            }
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
     * When no name has every word: those that share the most, and more than half of them (0.40,
     * C1-14).
     */
    private fun nearest(
        exercises: List<Pair<StrengthExercise, Entry>>,
        query: List<String>,
    ): List<Pair<StrengthExercise, Int>> {
        val wanted = query.filter { it !in ExerciseWords.joining }
        if (wanted.size < 2) return emptyList()
        val missing =
            exercises.map { (exercise, entry) ->
                exercise to entry.names.minOf { name -> wanted.count { !startsIn(name, it) } }
            }
        val fewest = missing.minOfOrNull { it.second } ?: return emptyList()
        return if (fewest * 2 >= wanted.size) emptyList()
        else missing.filter { it.second == fewest }
    }

    /** Fewest slips needed for any one of the exercise's names, or null when none is close. */
    private fun slips(entry: Entry, wanted: List<String>): Int? =
        entry.names.mapNotNull { slips(it, wanted) }.minOrNull()
            // "Dumbell squat": the equipment may be misspelled too, but a name counts for more.
            ?: wanted.takeIf { it.size > 1 }?.let { slips(entry.all, it) }?.let { it + 10 }

    private fun slips(present: Collection<String>, wanted: List<String>): Int? {
        var total = 0
        for (word in wanted) total +=
            present.mapNotNull { distance(word, it) }.minOrNull() ?: return null
        return total
    }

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
}
