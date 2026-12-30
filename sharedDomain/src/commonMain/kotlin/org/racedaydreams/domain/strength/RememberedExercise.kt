package org.racedaydreams.domain.strength

/**
 * 0.42: an exercise that was done, with only what the athlete still knows. Because something is
 * missing it is never a set: it makes no best, volume, progress or finished target.
 */
data class RememberedExercise(
    val exercise: StrengthExercise,
    val sets: Int? = null,
    val repetitions: Int? = null,
    val kilograms: Double? = null,
    val note: String = "",
) {
    init {
        require(sets == null || sets in 1..100) { "Write 1 to 100 sets, or leave it empty." }
        require(repetitions == null || repetitions in 1..10_000) {
            "Write 1 to 10,000 repetitions, or leave it empty."
        }
        require(kilograms == null || kilograms.isFinite() && kilograms > 0 && kilograms <= 2000) {
            "Write a weight above 0 kg, or leave it empty."
        }
        require(note.length <= 200) { "A note can have 200 characters." }
    }
}
