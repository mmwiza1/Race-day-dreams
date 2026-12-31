package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * 0.24 Part 7D: which optional set details apply to an exercise, and how a new set is stamped with
 * the conventions it was entered under. Sets saved before 0.24 carry no basis and are always shown
 * "as recorded"; nothing here changes a stored value or a calculation.
 */
object SetDetailsPolicy {
    @JvmStatic
    fun distancePerDirection(id: String?): Boolean =
        ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_DIRECTION &&
            ExerciseCatalog.definition(id)?.exercise()?.measurement()?.usesDistance() == true

    private val handHeld =
        setOf(ExerciseMetadata.Equipment.DUMBBELLS, ExerciseMetadata.Equipment.KETTLEBELLS)
    private val settingGroups =
        setOf(
            ExerciseMetadata.EquipmentGroup.RESISTANCE_BANDS,
            ExerciseMetadata.EquipmentGroup.MACHINES,
            ExerciseMetadata.EquipmentGroup.CABLES,
        )
    private val counterweighted = setOf("counterbalance-pistol-squat")

    private fun alternatives(id: String?): List<Set<ExerciseMetadata.Equipment>>? =
        ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives()

    /**
     * True when a band colour, machine setting or counterweight may be written on a set. Custom
     * exercises may always carry one, because their equipment is unknown.
     */
    @JvmStatic
    fun settingApplies(id: String?): Boolean {
        val options = alternatives(id) ?: return ExerciseCatalog.definition(id) == null
        return id in counterweighted ||
            options.any { set -> set.any { it.group() in settingGroups } }
    }

    /** The label for the optional setting field. */
    @JvmStatic
    fun settingLabel(id: String?): String =
        when {
            id in counterweighted -> "Counterweight (not counted as load)"
            RopeEquipment.isSpecialistExercise(id) -> "Q-Rope setting (optional)"
            else -> "Band or machine setting (optional)"
        }

    /**
     * True when the exercise can be loaded either with a hand-held pair or with a single bar,
     * machine or other implement, so each set must say which it was.
     */
    @JvmStatic
    fun loadBasisChoice(id: String?): Boolean {
        if (ExerciseConfigurations.of(id).isNotEmpty()) return false
        val options = alternatives(id) ?: return false
        if (ExerciseConventions.load(id) == ExerciseConventions.Load.NONE) return false
        val pair = options.any { set -> set.any { it in handHeld } }
        val single =
            options.any { set ->
                set.none { it in handHeld } &&
                    set.any {
                        it.group() != ExerciseMetadata.EquipmentGroup.OTHER ||
                            it == ExerciseMetadata.Equipment.WEIGHTED_VEST ||
                            it == ExerciseMetadata.Equipment.WEIGHT_PLATE ||
                            it == ExerciseMetadata.Equipment.SANDBAG
                    }
            }
        return pair && single
    }

    /**
     * Stamps a newly entered set with the conventions it was entered under. [chosenLoad] is the
     * user's choice for a mixed-equipment exercise; otherwise the catalogue convention applies.
     * Custom exercises get no basis, because the app cannot know it.
     */
    @JvmStatic
    @JvmOverloads
    fun stamp(
        exerciseId: String?,
        set: StrengthSession.SetEntry,
        setting: String?,
        dropSet: Boolean,
        chosenLoad: ExerciseConventions.Load?,
        configuration: String? = null,
    ): StrengthSession.SetEntry {
        val options = ExerciseConfigurations.of(exerciseId)
        val equipment =
            ExerciseConfigurations.find(exerciseId, configuration) ?: options.singleOrNull()
        require(options.isEmpty() || equipment != null) { "Choose an equipment configuration." }
        val count = ExerciseConventions.count(exerciseId)
        val catalogueLoad = ExerciseConventions.load(exerciseId)
        val load =
            if (set.kilograms() <= 0.0 || catalogueLoad == null) null
            else if (equipment != null) equipment.load
            else if (loadBasisChoice(exerciseId)) chosenLoad ?: catalogueLoad
            else catalogueLoad.takeIf { it != ExerciseConventions.Load.NONE }
        return set.withDetails(
                setting?.trim()?.takeIf { it.isNotEmpty() && settingApplies(exerciseId) },
                dropSet && !set.warmUp(),
                count,
                load,
            )
            .withConfiguration(
                if (equipment != null) ExerciseConfigurations.stored(exerciseId, equipment.id)
                else set.configuration()
            )
    }

    /** Edits keep the recorded count, load and equipment unless the user changes a known choice. */
    @JvmStatic
    fun edit(
        exerciseId: String?,
        replacement: StrengthSession.SetEntry,
        original: StrengthSession.SetEntry,
        setting: String?,
        dropSet: Boolean,
        chosenLoad: ExerciseConventions.Load?,
        configuration: String?,
    ): StrengthSession.SetEntry {
        if (
            ExerciseConfigurations.stored(exerciseId, configuration) !=
                ExerciseConfigurations.stored(exerciseId, original.configuration())
        ) {
            return stamp(exerciseId, replacement, setting, dropSet, chosenLoad, configuration)
        }
        val load =
            original
                .loadBasis()
                ?.let { basis -> if (loadBasisChoice(exerciseId)) chosenLoad ?: basis else basis }
                ?.takeIf { replacement.kilograms() > 0 }
        return replacement
            .withDetails(
                setting?.trim()?.takeIf { it.isNotEmpty() && settingApplies(exerciseId) },
                dropSet && !replacement.warmUp(),
                original.countBasis(),
                load,
            )
            .withConfiguration(original.configuration())
    }

    /**
     * Words added to a load entry label (A24-01): "each weight" when the load is per hand-held
     * weight, "total" only when the person chose total on a mixed-equipment exercise, otherwise
     * null so ordinary labels are unchanged. [chosen] is the form's load-basis choice.
     */
    @JvmStatic
    @JvmOverloads
    fun loadEntryQualifier(
        exerciseId: String?,
        chosen: String,
        configuration: String? = null,
    ): String? {
        ExerciseConfigurations.find(exerciseId, configuration)?.let {
            return if (it.load == ExerciseConventions.Load.TOTAL) "total"
            else if (it.implements == 2) "each weight" else "single weight"
        }
        if (ExerciseConfigurations.of(exerciseId).isNotEmpty()) return null
        val catalogue = ExerciseConventions.load(exerciseId) ?: return null
        val choice = loadBasisChoice(exerciseId)
        val basis =
            if (choice)
                ExerciseConventions.Load.entries.firstOrNull { it.name == chosen } ?: catalogue
            else catalogue
        return when (basis) {
            ExerciseConventions.Load.EACH_IMPLEMENT ->
                if (singleImplement(exerciseId)) "single weight" else "each weight"
            ExerciseConventions.Load.TOTAL -> if (choice) "total" else null
            else -> null
        }
    }

    /** "per side" or "per direction" for repetition entry labels (A24-01); null otherwise. */
    @JvmStatic
    fun repetitionsQualifier(exerciseId: String?): String? =
        when (ExerciseConventions.count(exerciseId)) {
            ExerciseConventions.Count.EACH_SIDE -> "per side"
            ExerciseConventions.Count.EACH_DIRECTION -> "per direction"
            else -> null
        }

    /**
     * "each" or "total" for a set entered with a known basis; empty for older sets. 0.28 UX26-033:
     * with [exerciseId], a per-implement load on a one-weight exercise (a goblet squat, a
     * single-arm row) reads "10 kg", not "10 kg each". Stored values and volume are unchanged.
     */
    @JvmStatic
    @JvmOverloads
    fun loadSuffix(set: StrengthSession.SetEntry, exerciseId: String? = null): String =
        when (set.loadBasis()) {
            ExerciseConventions.Load.EACH_IMPLEMENT ->
                if (exerciseId != null && singleImplement(exerciseId, set.configuration())) ""
                else " each"
            ExerciseConventions.Load.TOTAL -> " total"
            else -> ""
        }

    /** True when one implement is used per repetition (0.28 UX26-033). */
    @JvmStatic
    fun singleImplement(exerciseId: String?, configuration: String? = null): Boolean =
        StrengthSetFacts.implementsPerRepetition(exerciseId, configuration) == 1

    /** "/side" or "/direction" for a set entered with a known count basis; empty otherwise. */
    @JvmStatic
    fun countSuffix(set: StrengthSession.SetEntry): String =
        when (set.countBasis()) {
            ExerciseConventions.Count.EACH_SIDE -> "/side"
            ExerciseConventions.Count.EACH_DIRECTION -> "/direction"
            else -> ""
        }

    /** Readable extras for a saved set, such as "Drop set · Red band"; null when none. */
    @JvmStatic
    @JvmOverloads
    fun extras(set: StrengthSession.SetEntry, exerciseId: String? = null): String? =
        listOfNotNull(
                "Drop set".takeIf { set.dropSet() },
                set.setting(),
                ExerciseConfigurations.historyLabel(exerciseId, set.configuration()),
                set.measures()?.let { measures(set, it) },
            )
            .joinToString(" · ")
            .ifEmpty { null }

    /** 0.34: the other measurements of an effort, never repeating its main one. */
    private fun measures(set: StrengthSession.SetEntry, also: SetMeasures): String? =
        listOfNotNull(
                also.seconds?.let { StrengthMeasurementPolicy.duration(it) },
                also.metres?.let {
                    "${org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)} m"
                },
                also.repetitions?.let { "$it reps" },
                also.calories
                    ?.takeIf { set.mainCalories() == null }
                    ?.let { "$it cal on the machine" },
                also.targetMetres?.let {
                    "${org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)} m target"
                },
                also.distanceSource?.let { it.label.lowercase().replace("gps", "GPS") },
                also.assistance?.words(),
                also.sledIncluded?.let { if (it) "sled included" else "added weight only" },
            )
            .joinToString(" · ")
            .ifEmpty { null }

    /** True for endless rope machine exercises, whose reps are total hand-over-hand pulls. */
    @JvmStatic
    fun countsPulls(id: String?): Boolean =
        (alternatives(id)?.any { ExerciseMetadata.Equipment.ENDLESS_ROPE_MACHINE in it } == true ||
            id in RopeEquipment.handDrawIds) &&
            ExerciseCatalog.definition(id)?.exercise()?.measurement()?.usesReps() == true

    /** Entry heading for the count column, e.g. "Reps/side" or "Pulls". */
    @JvmStatic
    fun countHeading(id: String?): String =
        if (countsPulls(id)) {
            if (
                id in RopeEquipment.handDrawIds &&
                    ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE
            )
                "Pulls/side"
            else "Pulls"
        } else
            when (ExerciseConventions.count(id)) {
                ExerciseConventions.Count.EACH_SIDE -> "Reps/side"
                ExerciseConventions.Count.EACH_DIRECTION -> "Reps/direction"
                else -> "Reps"
            }
}
