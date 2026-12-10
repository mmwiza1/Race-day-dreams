package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic

/**
 * 0.24 Part 7D: which optional set details apply to an exercise, and how a new set is stamped with
 * the conventions it was entered under. Sets saved before 0.24 carry no basis and are always shown
 * "as recorded"; nothing here changes a stored value or a calculation.
 */
object SetDetailsPolicy {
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
        if (id in counterweighted) "Counterweight (not counted as load)"
        else "Band or machine setting (optional)"

    /**
     * True when the exercise can be loaded either with a hand-held pair or with a single bar,
     * machine or other implement, so each set must say which it was.
     */
    @JvmStatic
    fun loadBasisChoice(id: String?): Boolean {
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
    fun stamp(
        exerciseId: String?,
        set: StrengthSession.SetEntry,
        setting: String?,
        dropSet: Boolean,
        chosenLoad: ExerciseConventions.Load?,
    ): StrengthSession.SetEntry {
        val count = ExerciseConventions.count(exerciseId)
        val catalogueLoad = ExerciseConventions.load(exerciseId)
        val load =
            if (set.kilograms() <= 0.0 || catalogueLoad == null) null
            else if (loadBasisChoice(exerciseId)) chosenLoad ?: catalogueLoad
            else catalogueLoad.takeIf { it != ExerciseConventions.Load.NONE }
        return set.withDetails(
            setting?.trim()?.takeIf { it.isNotEmpty() && settingApplies(exerciseId) },
            dropSet && !set.warmUp(),
            count,
            load,
        )
    }

    /**
     * Words added to a load entry label (A24-01): "each weight" when the load is per hand-held
     * weight, "total" only when the person chose total on a mixed-equipment exercise, otherwise
     * null so ordinary labels are unchanged. [chosen] is the form's load-basis choice.
     */
    @JvmStatic
    fun loadEntryQualifier(exerciseId: String?, chosen: String): String? {
        val catalogue = ExerciseConventions.load(exerciseId) ?: return null
        val choice = loadBasisChoice(exerciseId)
        val basis =
            if (choice)
                ExerciseConventions.Load.entries.firstOrNull { it.name == chosen } ?: catalogue
            else catalogue
        return when (basis) {
            ExerciseConventions.Load.EACH_IMPLEMENT -> "each weight"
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

    /** "each" or "total" for a set entered with a known basis; empty for older sets. */
    @JvmStatic
    fun loadSuffix(set: StrengthSession.SetEntry): String =
        when (set.loadBasis()) {
            ExerciseConventions.Load.EACH_IMPLEMENT -> " each"
            ExerciseConventions.Load.TOTAL -> " total"
            else -> ""
        }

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
    fun extras(set: StrengthSession.SetEntry): String? =
        listOfNotNull("Drop set".takeIf { set.dropSet() }, set.setting())
            .joinToString(" · ")
            .ifEmpty { null }

    /** True for endless rope machine exercises, whose reps are total hand-over-hand pulls. */
    @JvmStatic
    fun countsPulls(id: String?): Boolean =
        alternatives(id)?.any { ExerciseMetadata.Equipment.ENDLESS_ROPE_MACHINE in it } == true &&
            ExerciseCatalog.definition(id)?.exercise()?.measurement()?.usesReps() == true

    /** Entry heading for the count column, e.g. "Reps/side" or "Pulls". */
    @JvmStatic
    fun countHeading(id: String?): String =
        if (countsPulls(id)) "Pulls"
        else
            when (ExerciseConventions.count(id)) {
                ExerciseConventions.Count.EACH_SIDE -> "Reps/side"
                ExerciseConventions.Count.EACH_DIRECTION -> "Reps/direction"
                else -> "Reps"
            }
}
