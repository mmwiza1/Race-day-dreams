package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea

/**
 * 0.41: the muscles an athlete wants to favour or to spare. Only main muscles count: an exercise
 * that merely uses a muscle in support neither covers a favourite nor breaks a wish to spare it.
 */
object MuscleWishes {
    /** Ready choices for a day. Each is a plain set of muscles, so nothing else is stored. */
    enum class Preset(val label: String, internal val template: String, val areas: Set<BodyArea>) {
        FULL("Whole body", "Full body", BodyArea.entries.toSet()),
        UPPER("Upper body", "Upper", upper),
        LOWER("Lower body", "Lower", StrengthGoalPolicy.lowerAreas),
        PUSH("Push", "Push", setOf(BodyArea.CHEST, BodyArea.SHOULDERS, BodyArea.TRICEPS)),
        PULL(
            "Pull",
            "Pull",
            setOf(BodyArea.UPPER_BACK, BodyArea.LATS, BodyArea.BICEPS, BodyArea.FOREARMS),
        ),
    }

    fun preset(areas: Set<BodyArea>): Preset? = Preset.entries.firstOrNull { it.areas == areas }

    /** The muscles that deserve extra work; a whole ready choice only decides the session. */
    internal fun emphasis(areas: Set<BodyArea>): Set<BodyArea> =
        if (preset(areas) != null) emptySet() else areas

    /** The kind of session that can hold every one of [areas]. */
    internal fun template(areas: Set<BodyArea>): String =
        (preset(areas)
                ?: Preset.LOWER.takeIf { it.areas.containsAll(areas) }
                ?: Preset.PUSH.takeIf { it.areas.containsAll(areas) }
                ?: Preset.PULL.takeIf { it.areas.containsAll(areas) }
                ?: Preset.UPPER.takeIf { it.areas.containsAll(areas) }
                ?: Preset.FULL)
            .template

    /** What a session of [usual] kind becomes when the muscles it is about are spared. */
    internal fun without(usual: String, spare: Set<BodyArea>): String =
        when {
            usual == "Lower" && spare.containsAll(bigLeg) -> "Upper"
            usual != "Lower" && usual != "Full body" && spare.containsAll(bigUpper) -> "Lower"
            else -> usual
        }

    fun title(areas: Set<BodyArea>): String =
        preset(areas)?.label
            ?: areas
                .sorted()
                .map { it.label() }
                .let { names ->
                    if (names.size <= 3) names.joinToString(" + ")
                    else names.take(3).joinToString(" + ") + " and more"
                }

    fun words(areas: Set<BodyArea>): String =
        (preset(areas)?.label ?: areas.sorted().joinToString { it.label() }).lowercase()

    /** True when [id] trains a spared muscle as a main muscle. */
    internal fun spared(id: String?, spare: Set<BodyArea>): Boolean =
        spare.isNotEmpty() &&
            ExerciseMetadataCatalog.find(id)?.primaryAreas().orEmpty().any { it in spare }

    /** The main muscles of a workout, and those that only help; no muscle is in both. */
    fun coverage(definition: GymWorkoutDefinition): Pair<List<BodyArea>, List<BodyArea>> {
        val known =
            definition.slots().mapNotNull { ExerciseMetadataCatalog.find(it.exercise().id()) }
        val main = known.flatMap { it.primaryAreas() }.toSet()
        return main.sorted() to (known.flatMap { it.secondaryAreas() }.toSet() - main).sorted()
    }

    /** True when no training day may train [id] directly. */
    fun sparedAlways(id: String, settings: StrengthProgramme.Settings): Boolean =
        settings.days().all { spared(id, settings.on(it).spare()) }

    /** Every exercise with a spared muscle as a main one, for coaches that take a list. */
    fun exercises(spare: Set<BodyArea>): Set<String> =
        if (spare.isEmpty()) emptySet()
        else
            ExerciseCatalog.definitions()
                .mapNotNull { it.exercise().id() }
                .filter { spared(it, spare) }
                .toSet()

    fun spareNote(spare: Set<BodyArea>): String =
        "No exercise has ${words(spare)} as a main muscle, as you asked. Other exercises can still use it a little, so this is not a rest for an injury."

    private val upper: Set<BodyArea>
        get() =
            setOf(
                BodyArea.CHEST,
                BodyArea.UPPER_BACK,
                BodyArea.LATS,
                BodyArea.SHOULDERS,
                BodyArea.BICEPS,
                BodyArea.TRICEPS,
                BodyArea.FOREARMS,
            )

    private val bigLeg = setOf(BodyArea.QUADS, BodyArea.HAMSTRINGS, BodyArea.GLUTES)
    private val bigUpper =
        setOf(BodyArea.CHEST, BodyArea.SHOULDERS, BodyArea.UPPER_BACK, BodyArea.LATS)
}
