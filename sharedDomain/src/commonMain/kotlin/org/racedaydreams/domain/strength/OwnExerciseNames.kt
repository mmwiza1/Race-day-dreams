package org.racedaydreams.domain.strength

/**
 * 0.41: what the athlete calls an exercise themselves. A name only helps to find the exercise: its
 * workouts, records and its name in the app stay the same.
 */
object OwnExerciseNames {
    const val LENGTH = 60
    const val LIMIT = 10

    /** Without spare spaces and without the same name twice. */
    fun tidy(names: List<String>): List<String> =
        names
            .map { name ->
                name.split(' ', '\n', '\t').filter { it.isNotEmpty() }.joinToString(" ")
            }
            .filter { it.isNotEmpty() }
            .distinctBy(ExerciseWords::read)

    /** Why [name] cannot be added to [exercise], or null when it can. */
    fun problem(
        exercises: List<StrengthExercise>,
        exercise: StrengthExercise,
        name: String,
        own: Map<String, List<String>>,
    ): String? {
        val id = exercise.id()!!
        val mine = own[id].orEmpty()
        val taken = ExerciseSearch.takenBy(exercises, id, name, own)
        return when {
            ExerciseWords.read(name).isEmpty() -> "Enter a name."
            name.trim().length > LENGTH -> "Use at most $LENGTH characters."
            mine.any { ExerciseWords.read(it) == ExerciseWords.read(name) } ->
                "You already added this name."
            ExerciseSearch.isNameOf(exercise, name) -> "Search already finds it by this name."
            taken != null -> "${taken.name()} already has this name."
            mine.size >= LIMIT -> "You have $LIMIT names for this exercise. Remove one first."
            else -> null
        }
    }
}
