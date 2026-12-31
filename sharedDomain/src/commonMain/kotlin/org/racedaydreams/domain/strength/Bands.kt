package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/**
 * 0.41: resistance bands. A band has a kind and, on a recorded set, the athlete's own name for it
 * ("red", "medium"). It never has kilograms: makers do not agree on what a colour means, and the
 * pull changes with the stretch.
 */
object Bands {
    private val any = setOf(Equipment.LONG_BAND, Equipment.MINI_BAND, Equipment.TUBE_BAND)
    private val held = setOf(Equipment.LONG_BAND, Equipment.TUBE_BAND)
    private val long = setOf(Equipment.LONG_BAND)
    private val mini = setOf(Equipment.MINI_BAND)

    private val kinds =
        mapOf(
            "banded-row" to held,
            "banded-curl" to held,
            "band-pull-apart" to held,
            "banded-pallof-press" to held,
            "band-thruster" to held,
            "shoulder-pass-through" to long,
            "banded-bird-dog" to long,
            "band-sprint" to long,
            "band-shuffle" to long,
            "anchored-band-flutter-kick" to long,
            "anchored-band-straight-leg-hold" to long,
            "lateral-band-walk" to mini,
            "banded-clamshell" to mini,
            "banded-glute-bridge" to mini,
            "banded-pause-squat" to mini,
            "banded-kettlebell-goblet-squat" to mini,
        )

    /** The kinds of band [id] can be done with; empty when it needs none. */
    @JvmStatic fun suiting(id: String): Set<Equipment> = kinds[id].orEmpty()

    /** True when a band is the resistance, so it is a stronger band that makes it harder. */
    @JvmStatic
    fun resists(id: String): Boolean =
        id in kinds && id != "shoulder-pass-through" && id != "banded-kettlebell-goblet-squat"

    /** Two sets were done with the same band, as far as the athlete said. */
    internal fun name(set: StrengthSession.SetEntry): String? =
        set.setting()?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

    /** Repetitions above which a stronger band is worth more than another repetition. */
    const val ENOUGH = 20

    fun harder(id: String, band: String?): String {
        val anchored =
            ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives().orEmpty().any {
                Equipment.SECURE_BAND_ANCHOR in it
            }
        return "Next, use a stronger band" +
            (if (band != null) " than \"$band\"" else "") +
            (if (anchored) " or stand a little further from the anchor" else "") +
            ", and start again at the lower number of repetitions. Bands have no reliable weight in kilograms, so none is given."
    }

    val all: Set<Equipment> = any
}
