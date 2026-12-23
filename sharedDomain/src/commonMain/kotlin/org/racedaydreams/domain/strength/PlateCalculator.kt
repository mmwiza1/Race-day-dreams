package org.racedaydreams.domain.strength

import kotlin.math.abs
import kotlin.math.round
import org.racedaydreams.domain.body.MassUnit

/** One plate size and how many the lifter has. Weights are hundredths of the chosen unit. */
data class PlateStock(val weight: Int, val count: Int) {
    init {
        require(weight in 1..PlateCalculator.MAX_PLATE) { "Enter a plate weight above zero." }
        require(count in 0..PlateCalculator.MAX_COUNT) {
            "Enter up to ${PlateCalculator.MAX_COUNT} plates of a size."
        }
    }
}

/**
 * The bar and plates available, in one unit. The bar stays unknown until the lifter says what it
 * weighs: no bar weight is ever assumed.
 */
data class PlateSetup(val bar: Int?, val plates: List<PlateStock>) {
    init {
        require(bar == null || bar in 0..PlateCalculator.MAX_BAR) { "Check the bar's weight." }
        require(plates.size <= PlateCalculator.MAX_SIZES) { "Too many plate sizes." }
        require(plates.map { it.weight }.toSet().size == plates.size) { "Repeated plate size." }
    }

    fun with(plate: PlateStock) =
        copy(
            plates =
                (plates.filter { it.weight != plate.weight } + plate).sortedByDescending {
                    it.weight
                }
        )

    fun without(weight: Int) = copy(plates = plates.filter { it.weight != weight })

    companion object {
        /** A common set of plate sizes to start from. The bar is left for the lifter to enter. */
        fun starting(unit: MassUnit) =
            PlateSetup(
                null,
                (if (unit == MassUnit.LB) listOf(4500, 3500, 2500, 1000, 500, 250)
                    else listOf(2500, 2000, 1500, 1000, 500, 250, 125))
                    .map { PlateStock(it, 6) },
            )

        /** Bar weights often found in gyms, offered as shortcuts only. */
        fun commonBars(unit: MassUnit): List<Int> =
            if (unit == MassUnit.LB) listOf(4500, 3500, 2500) else listOf(2000, 1500, 1000)
    }
}

/** The lifter's plates in each unit, kept apart because a gym's plates are marked in one. */
data class PlateSetups(
    val kilograms: PlateSetup = PlateSetup.starting(MassUnit.KG),
    val pounds: PlateSetup = PlateSetup.starting(MassUnit.LB),
) {
    fun of(unit: MassUnit) = if (unit == MassUnit.LB) pounds else kilograms

    fun with(unit: MassUnit, setup: PlateSetup) =
        if (unit == MassUnit.LB) copy(pounds = setup) else copy(kilograms = setup)
}

/**
 * 0.31: which plates to put on each side of a bar. Whole hundredths of the lifter's own unit are
 * used throughout, so nothing is rounded or converted. The same plates always go on both sides.
 */
object PlateCalculator {
    const val MAX_PLATE = 10_000
    const val MAX_BAR = 20_000
    const val MAX_COUNT = 40
    const val MAX_SIZES = 16
    const val MAX_TARGET = 200_000

    /** A load that can be put on the bar. [side] lists the plates of one side, heaviest first. */
    data class Loading(val total: Int, val side: List<Int>)

    data class Answer(
        /** Null when the target cannot be loaded exactly. */
        val exact: Loading?,
        /** The nearest lighter and heavier loads, given only when there is no exact one. */
        val lighter: Loading?,
        val heavier: Loading?,
    )

    /** Hundredths for a typed weight, or null when it has more than two decimal places. */
    fun hundredths(value: Double): Int? {
        val scaled = value * 100
        if (!scaled.isFinite() || abs(scaled) > Int.MAX_VALUE) return null
        val whole = round(scaled)
        return whole.toInt().takeIf { abs(scaled - whole) < 1e-6 }
    }

    fun text(hundredths: Int): String {
        val part = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
        return "${hundredths / 100}" + if (part.isEmpty()) "" else ".$part"
    }

    fun solve(target: Int, bar: Int, plates: List<PlateStock>): Answer {
        require(target in 0..MAX_TARGET) { "Enter a target up to ${text(MAX_TARGET)}." }
        val extra = target - bar
        if (extra < 0) return Answer(null, null, Loading(bar, emptyList()))
        val pairs = plates.filter { it.count >= 2 }.sortedBy { it.weight }
        // Any heavier answer lies within one plate of the target, so nothing beyond is needed.
        val limit = extra / 2 + (pairs.lastOrNull()?.weight ?: 0) + 1
        // Sizes go lightest to heaviest and a tie takes the later one, so 25 + 15 beats 20 + 20.
        // fewest[s]: the smallest number of plates that make s; used[i][s]: how many of size i.
        val fewest = IntArray(limit + 1) { NONE }
        fewest[0] = 0
        val used = pairs.map { ByteArray(limit + 1) }
        pairs.forEachIndexed { index, plate ->
            for (sum in limit downTo plate.weight) for (n in 1..plate.count / 2) {
                val rest = sum - n * plate.weight
                if (rest < 0) break
                if (fewest[rest] != NONE && fewest[rest] + n <= fewest[sum]) {
                    fewest[sum] = fewest[rest] + n
                    used[index][sum] = n.toByte()
                }
            }
        }
        fun loading(sum: Int): Loading {
            var left = sum
            val side = mutableListOf<Int>()
            for (index in pairs.indices.reversed()) {
                val n = used[index][left].toInt()
                repeat(n) { side += pairs[index].weight }
                left -= n * pairs[index].weight
            }
            return Loading(bar + 2 * sum, side.sortedDescending())
        }
        if (extra % 2 == 0 && fewest[extra / 2] != NONE)
            return Answer(loading(extra / 2), null, null)
        val below = (extra / 2 downTo 0).first { fewest[it] != NONE }
        val above = (extra / 2 + 1..limit).firstOrNull { fewest[it] != NONE }
        return Answer(null, loading(below), above?.let(::loading))
    }

    private const val NONE = Int.MAX_VALUE

    private val bars =
        setOf(
            ExerciseMetadata.Equipment.BARBELL,
            ExerciseMetadata.Equipment.EZ_BAR,
            ExerciseMetadata.Equipment.TRAP_BAR,
            ExerciseMetadata.Equipment.SMITH_MACHINE,
        )

    /**
     * Whether the entered load is the whole weight of a bar with plates on both sides. A custom
     * exercise may be one, so it is included; a landmine loads one end only, so it is not.
     */
    fun applies(exerciseId: String, loadBasis: String): Boolean {
        val metadata = ExerciseMetadataCatalog.find(exerciseId)
        if (metadata == null) return ExerciseCatalog.definition(exerciseId) == null
        val basis =
            ExerciseConventions.Load.entries.firstOrNull { it.name == loadBasis }
                ?: ExerciseConventions.load(exerciseId)
        return basis == ExerciseConventions.Load.TOTAL &&
            metadata.equipment().alternatives().any { needed ->
                needed.any { it in bars } && ExerciseMetadata.Equipment.LANDMINE_ANCHOR !in needed
            }
    }
}
