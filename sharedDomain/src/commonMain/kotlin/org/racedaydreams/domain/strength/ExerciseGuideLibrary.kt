package org.racedaydreams.domain.strength

/**
 * One reviewed exercise guide: the written instructions and the anatomical targets drawn by the
 * shared muscle map. Content lives in one file per exercise family (`Guides*.kt`); this file only
 * builds and indexes it. See docs/EXERCISE_DEVELOPMENT_STANDARDS.md before adding or changing one.
 */
internal class GuideEntry(
    val id: String,
    val instructions: ExerciseInstructions,
    val targets: MuscleTargets,
)

/**
 * Builds one guide. Arguments follow the screen order: overview, equipment, starting position,
 * numbered steps, cues, mistakes, breathing, optional safety, then the anatomical targets.
 * [stretched] is only for regions a stretch or mobility drill lengthens, never for trained muscles.
 */
internal fun guide(
    id: String,
    overview: String,
    equipment: String,
    setup: String,
    steps: List<String>,
    cues: List<String>,
    mistakes: List<String>,
    breathing: String,
    safety: String?,
    primary: Set<MuscleRegion>,
    secondary: Set<MuscleRegion> = emptySet(),
    stretched: Set<MuscleRegion> = emptySet(),
    deep: String? = null,
): GuideEntry =
    GuideEntry(
        id,
        ExerciseInstructions(overview, equipment, setup, steps, cues, mistakes, breathing, safety),
        MuscleTargets(primary, secondary, stretched, deepNote = deep),
    )

/**
 * Breathing patterns shared by movements that genuinely breathe the same way. Each guide picks the
 * one that fits its loading; exercises with their own pattern write it out instead.
 */
internal object Breathing {
    const val BRACE =
        "Breathe in and brace before each rep, hold that brace through the hardest part, and breathe out at the top. On light sets you can simply breathe out as you rise."
    const val STEADY =
        "Breathe out as you lift or push and in as you lower. Don't hold your breath between reps."
    const val PULL = "Breathe out as you pull and in as you return."
    const val CURL = "Breathe out as you curl and in as you lower."
    const val HOLD =
        "Keep breathing slowly and evenly throughout the hold. Holding your breath raises your blood pressure and makes the hold harder to keep."
    const val BRACED_HOLD =
        "Take short, steady breaths behind a firm brace; don't hold your breath for the whole hold."
    const val CORE =
        "Breathe out as you curl, lift or resist the pull, and in as you return, keeping your trunk braced while you breathe."
    const val POWER =
        "Take a quick breath and brace before each rep, then breathe out sharply as you drive."
    const val RHYTHM =
        "Breathe in a steady rhythm with the movement. Slow down if you can't keep your breathing under control."
    const val CARRY =
        "Take short breaths behind a firm brace as you walk; don't hold your breath for the whole carry."
    const val MARCH =
        "Take short breaths behind a firm brace as you march; don't hold your breath for the whole set."
    const val MOBILITY =
        "Breathe slowly; let each breath out help you move a little further without forcing it."
}

/** Deep muscles the drawing cannot show; named in the guide's muscle details instead. */
internal object DeepMuscles {
    const val BRACHIALIS =
        "The brachialis, a deep elbow flexor under the biceps, also works; it is not drawn separately."
    const val ROTATOR_CUFF =
        "The rotator cuff muscles under the shoulder blade do much of the work; they are deep and not drawn separately."
    const val DEEP_HIP =
        "Deep hip rotators under the glutes also work; they are not drawn separately."
    const val TRANSVERSUS =
        "The deep abdominal wall (transversus abdominis) works to brace the trunk; it is not drawn separately."
    const val SERRATUS =
        "The serratus anterior on the side of the ribs helps move the shoulder blades; it is not drawn separately."
    const val SOLEUS =
        "With bent knees the soleus, the deeper calf muscle, does most of the work; the map shows the whole calf."
}

/** Index of every reviewed guide. Duplicate IDs fail fast. */
internal object ExerciseGuideLibrary {
    private val all: Map<String, GuideEntry> by lazy {
        val families =
            listOf(
                SquatGuides.entries,
                LungeGuides.entries,
                HingeGuides.entries,
                PushGuides.entries,
                PullGuides.entries,
                ArmGuides.entries,
                CoreGuides.entries,
                CarryConditioningGuides.entries,
                PowerGuides.entries,
                LowerLegGuides.entries,
                NewGuidesA.entries,
                NewGuidesB.entries,
                MobilityGuides.entries,
                MobilityCatalogue025.entries.map { it.structuredGuide },
                CatalogueAdditions025.entries.map { it.structuredGuide },
                CatalogueAdditions0311.entries.map { it.structuredGuide },
                CatalogueAdditions043.entries.map { it.structuredGuide },
                PreparationCatalogue026.entries.map { it.structuredGuide },
            )
        val out = linkedMapOf<String, GuideEntry>()
        for (entry in families.flatten()) check(out.put(entry.id, entry) == null) {
            "Duplicate guide ${entry.id}"
        }
        out
    }

    fun byId(id: String?): GuideEntry? = if (id == null) null else all[id]

    fun ids(): Set<String> = all.keys
}
