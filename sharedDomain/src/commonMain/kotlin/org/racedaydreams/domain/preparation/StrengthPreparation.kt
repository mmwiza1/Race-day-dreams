package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.EquipmentGroup
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadata.Suitability
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymExecutionSet
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.ProgrammeTime
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.support.RunningRoutines
import org.racedaydreams.domain.time.Instant

/** Everything the strength preparation policy reads. Nothing here is written back. */
data class StrengthPreparationContext(
    val slots: List<GymWorkoutDefinition.Slot>,
    /** The requested session length for generated sessions; null for saved workouts. */
    val sessionMinutes: Int?,
    val experience: GymProgramme.Experience,
    val history: List<StrengthSession>,
    val now: Instant,
    /** Equipment the user has. Null when unknown: only equipment-free preparation is chosen. */
    val availableEquipment: Set<Equipment>? = null,
    /** Sets already recorded in this workout, so preparation is not repeated after work. */
    val todaySets: List<GymExecutionSet> = emptyList(),
    /** Slot ID → chosen equipment configuration, for configured exercises. */
    val configurations: Map<String, String> = emptyMap(),
    val unit: MassUnit = MassUnit.KG,
    val increments: LoadIncrements = LoadIncrements.UNKNOWN,
)

/**
 * Strength preparation policy (0.26 Part 9D). RAMP order: raise, mobilise, activate or rehearse,
 * then warm-up sets for the first demanding exercise of each movement pattern. Not every session
 * gets every component, and short or low-intensity sessions get very little.
 *
 * Time: Quick and Standard always fit within the time generated sessions already reserve
 * ([ProgrammeTime]: a general warm-up plus 90 seconds per main loaded lift). When they would not,
 * the general block shrinks first, because exercise-specific sets are the most useful part for
 * strength (PREPARATION_RESEARCH.md S6). Working exercises are never removed. Extended may exceed
 * the reservation, and the extra time is reported in `additionalSeconds`.
 */
object StrengthPreparation {
    /** Quick uses at most this percentage of the time a session reserves for preparation. */
    const val QUICK_SHARE = 60

    private val lowerAreas =
        setOf(
            BodyArea.QUADS,
            BodyArea.HAMSTRINGS,
            BodyArea.GLUTES,
            BodyArea.CALVES,
            BodyArea.LOWER_LEG,
            BodyArea.HIP_ADDUCTORS,
            BodyArea.HIP_FLEXORS,
        )
    private val upperAreas =
        setOf(
            BodyArea.CHEST,
            BodyArea.UPPER_BACK,
            BodyArea.LATS,
            BodyArea.SHOULDERS,
            BodyArea.BICEPS,
            BodyArea.TRICEPS,
            BodyArea.FOREARMS,
        )
    private val mobilityRoles =
        setOf(Role.DYNAMIC_MOBILITY, Role.STATIC_STRETCH, Role.ACTIVATION, Role.BALANCE)

    enum class Focus {
        LOWER,
        UPPER,
        FULL,
        /** Arms, core or other accessory-only sessions. */
        LIGHT,
        MOBILITY,
    }

    private class SlotInfo(val slot: GymWorkoutDefinition.Slot) {
        val id: String = slot.exercise().id()
        val metadata = ExerciseMetadataCatalog.find(id)
        val mobility = metadata != null && metadata.primaryRole() in mobilityRoles
        val accessory = ProgrammeTime.accessory(id)
        val loaded = slot.exercise().measurement().usesLoad()
        val primary: Set<BodyArea> = metadata?.primaryAreas().orEmpty()
        val areas: Set<BodyArea> = primary + metadata?.secondaryAreas().orEmpty()
    }

    @JvmStatic
    fun focus(slots: List<GymWorkoutDefinition.Slot>): Focus {
        val infos = slots.map { SlotInfo(it) }
        if (infos.isEmpty() || infos.all { it.mobility }) return Focus.MOBILITY
        val main = infos.filter { !it.mobility && !it.accessory }
        if (main.isEmpty()) return Focus.LIGHT
        val lower = main.any { it.primary.any { a -> a in lowerAreas } }
        val upper = main.any { it.primary.any { a -> a in upperAreas } }
        return when {
            lower && upper -> Focus.FULL
            lower -> Focus.LOWER
            upper -> Focus.UPPER
            else -> Focus.LIGHT
        }
    }

    /** The time generated sessions already set aside for preparation. */
    @JvmStatic
    fun reservedSeconds(slots: List<GymWorkoutDefinition.Slot>, minutes: Int?): Int =
        ProgrammeTime.warmUpSeconds(minutes ?: 45) +
            90 *
                slots.count {
                    it.exercise().measurement().usesLoad() &&
                        !ProgrammeTime.accessory(it.exercise().id())
                }

    @JvmStatic
    fun options(context: StrengthPreparationContext): PreparationOptions {
        val plans = LinkedHashMap<PreparationLevel, PreparationPlan>()
        for (level in PreparationLevel.entries) plans[level] = plan(context, level)
        return PreparationOptions(plans)
    }

    private fun mobilityItem(
        entry: PreparationSuitability.Entry,
        phase: PreparationPhase,
        alternatives: List<String>,
        purpose: String,
    ): PreparationItem {
        val convention = ExerciseConventions.count(entry.id) ?: ExerciseConventions.Count.STANDARD
        val timed = !entry.exercise.measurement().usesReps()
        val dose =
            if (timed)
                PreparationDose.Seconds(20, convention == ExerciseConventions.Count.EACH_SIDE)
            else
                PreparationDose.Repetitions(
                    if (phase == PreparationPhase.ACTIVATE) 8 else 6,
                    convention,
                )
        val doubled = convention != ExerciseConventions.Count.STANDARD
        val seconds = if (phase == PreparationPhase.ACTIVATE) 45 else if (doubled) 45 else 30
        return PreparationItem(
            id = phase.name.lowercase() + ":" + entry.id,
            phase = phase,
            title = entry.exercise.name(),
            purpose = purpose,
            dose = dose,
            estimatedSeconds = seconds,
            catalogueId = entry.id,
            equipment = entry.metadata.equipment().alternatives().firstOrNull().orEmpty(),
            alternatives = alternatives,
            evidence =
                if (phase == PreparationPhase.MOBILISE) EvidenceBasis.SUPPORTED
                else EvidenceBasis.CONVENTION,
        )
    }

    private fun choose(
        use: PreparationSuitability.Use,
        areaGroups: List<Set<BodyArea>>,
        count: Int,
        experience: GymProgramme.Experience,
        equipment: Set<Equipment>,
    ): List<Pair<PreparationSuitability.Entry, List<String>>> {
        if (count <= 0) return emptyList()
        val lists =
            areaGroups.map { areas ->
                PreparationSuitability.candidates(use, areas, experience, equipment).filterNot {
                    PreparationSuitability.isRunningDrill(it.id)
                }
            }
        val chosen = ArrayList<PreparationSuitability.Entry>()
        var round = 0
        while (chosen.size < count && round < 10) {
            var added = false
            for (list in lists) {
                if (chosen.size >= count) break
                val next = list.firstOrNull { it !in chosen } ?: continue
                chosen.add(next)
                added = true
            }
            if (!added) break
            round++
        }
        val pool = lists.flatten().distinct()
        return chosen.map { entry ->
            entry to
                pool
                    .filter { it !in chosen && it.id != entry.id }
                    .filter { candidate -> candidate.areas.any { it in entry.areas } }
                    .take(3)
                    .map { it.id }
        }
    }

    @JvmStatic
    fun plan(context: StrengthPreparationContext, level: PreparationLevel): PreparationPlan {
        val infos = context.slots.map { SlotInfo(it) }
        val focus = focus(context.slots)
        val reserved = reservedSeconds(context.slots, context.sessionMinutes)
        val notes = ArrayList<String>()
        notes.add(
            "Optional general exercise guidance, not a medical assessment. Skip or change anything."
        )
        if (level == PreparationLevel.SKIP) {
            notes.add("You can still log a warm-up set at any time with the Warm-up set option.")
            return PreparationPlan(
                PreparationDiscipline.STRENGTH,
                level,
                "No preparation selected.",
                emptyList(),
                reserved,
                0,
                notes,
            )
        }
        val equipment = context.availableEquipment.orEmpty()
        val timeTight = (context.sessionMinutes ?: 45) <= 20
        // 0.28 F26-27: elbow-flexor and -extensor work is prepared through the joints it crosses
        // (shoulders and forearms), so an arms-only session still finds preparation movements.
        val sessionAreas =
            infos
                .filter { !it.mobility }
                .flatMap { it.primary }
                .toSet()
                .let { areas ->
                    if (areas.any { it == BodyArea.BICEPS || it == BodyArea.TRICEPS })
                        areas + BodyArea.SHOULDERS + BodyArea.FOREARMS
                    else areas
                }

        // Warm-up sets: pattern by pattern.
        val ramps = ArrayList<PreparationItem>()
        val warmed = HashMap<Role, Pair<String, Double?>>()
        val warmedRegions = HashSet<String>()
        val doneToday =
            context.todaySets.filter { !it.actual().warmUp() }.map { it.exercise().id() }.toSet()
        val workedRoles =
            context.todaySets
                .filter { !it.actual().warmUp() }
                .mapNotNull { ExerciseMetadataCatalog.find(it.exercise().id())?.primaryRole() }
                .toSet()
        for (info in infos) {
            val metadata = info.metadata ?: continue
            if (info.mobility || info.accessory) continue
            if (info.id in doneToday) continue
            val pattern = metadata.primaryRole()
            val equipmentClass = equipmentClass(info.id)
            val previous = warmed[pattern]
            val region = if (info.primary.any { it in lowerAreas }) "lower" else "upper"
            val brief =
                if (pattern in workedRoles) true
                // A different pattern in a body region already ramped (squat, then hinge) needs
                // only a brief rehearsal: the region is already warm.
                else if (previous == null) region in warmedRegions
                else {
                    if (level == PreparationLevel.QUICK) continue
                    val heavier =
                        info.slot.target()?.referenceLoadKg()?.let { load ->
                            previous.second?.let { load > it * 1.15 }
                        } == true
                    val needed =
                        previous.first != equipmentClass ||
                            metadata.suitability() == Suitability.TECHNICAL ||
                            heavier
                    if (!needed) {
                        notes.add(
                            "${info.slot.exercise().name()} follows a movement you have already prepared; begin its first set with control."
                        )
                        continue
                    }
                    true
                }
            val sets =
                WarmUpSetPlanner.plan(
                    info.slot,
                    context.history,
                    context.now,
                    level,
                    context.experience,
                    brief,
                    context.configurations[info.slot.id()],
                    context.unit,
                    context.increments,
                    context.availableEquipment,
                    timeTight,
                )
            warmed[pattern] = equipmentClass to sets.workingKilograms
            warmedRegions.add(region)
            ramps.add(
                PreparationItem(
                    id = "sets:" + info.slot.id(),
                    phase = PreparationPhase.WARM_UP_SETS,
                    title = info.slot.exercise().name(),
                    purpose =
                        if (brief) "A brief rehearsal before a demanding exercise."
                        else "Build up gradually to your working sets.",
                    dose =
                        if (sets.basis == WarmUpBasis.QUALITATIVE)
                            PreparationDose.Guidance(sets.steps.first().guidance!!)
                        else PreparationDose.Guidance(lighterSets(sets.steps.size)),
                    estimatedSeconds = WarmUpSetPlanner.seconds(sets),
                    catalogueId = info.id,
                    warmUpSets = sets,
                    evidence = EvidenceBasis.SUPPORTED,
                )
            )
        }

        // General block sizes by level and focus.
        val light = focus == Focus.LIGHT
        val mobilityFocus = focus == Focus.MOBILITY
        var raiseSeconds =
            when {
                mobilityFocus -> 0
                level == PreparationLevel.QUICK -> if (light) 0 else 60
                level == PreparationLevel.STANDARD -> if (light) 60 else 120
                else -> 180
            }
        if (timeTight && level == PreparationLevel.QUICK && ramps.isNotEmpty()) raiseSeconds = 0
        val mobiliseCount =
            when {
                mobilityFocus -> 0
                level == PreparationLevel.QUICK -> if (light) 1 else 2
                level == PreparationLevel.STANDARD -> if (light) 2 else 3
                else -> 4
            }
        val activateCount =
            when {
                mobilityFocus || light -> 0
                level == PreparationLevel.STANDARD -> 1
                level == PreparationLevel.EXTENDED -> 2
                else -> 0
            }
        val groups =
            when (focus) {
                Focus.FULL ->
                    listOf(
                        sessionAreas.filter { it in lowerAreas }.toSet(),
                        sessionAreas.filter { it !in lowerAreas }.toSet(),
                    )
                else -> listOf(sessionAreas)
            }

        val general = ArrayList<PreparationItem>()
        if (raiseSeconds > 0) general.add(raiseItem(equipment, raiseSeconds, context, level))
        for ((entry, alternatives) in
            choose(
                PreparationSuitability.Use.DYNAMIC_MOBILITY,
                groups,
                mobiliseCount,
                context.experience,
                equipment,
            )) general.add(
            mobilityItem(
                entry,
                PreparationPhase.MOBILISE,
                alternatives,
                "Move the joints this session uses through a comfortable range.",
            )
        )
        for ((entry, alternatives) in
            choose(
                PreparationSuitability.Use.ACTIVATION,
                groups,
                activateCount,
                context.experience,
                equipment,
            )) general.add(
            mobilityItem(
                entry,
                PreparationPhase.ACTIVATE,
                alternatives,
                "One easy set to wake up muscles you will rely on; stop well short of effort.",
            )
        )
        // Bodyweight sessions without numeric warm-up sets rehearse the pattern instead.
        val numericRamps = ramps.any { it.warmUpSets!!.basis != WarmUpBasis.QUALITATIVE }
        if (
            !numericRamps &&
                !light &&
                !mobilityFocus &&
                level != PreparationLevel.QUICK &&
                sessionAreas.any { it in lowerAreas }
        )
            choose(
                    PreparationSuitability.Use.REHEARSAL,
                    listOf(sessionAreas.filter { it in lowerAreas }.toSet()),
                    1,
                    context.experience,
                    equipment,
                )
                .forEach { (entry, alternatives) ->
                    general.add(
                        mobilityItem(
                            entry,
                            PreparationPhase.REHEARSE,
                            alternatives,
                            "Rehearse the session's movement pattern without load.",
                        )
                    )
                }
        // Q-Rope rows and presses are low-demand, so they get no warm-up sets (settings are labels,
        // never kilograms). One brief qualitative rehearsal on an easy setting is offered instead.
        if (level != PreparationLevel.QUICK && !mobilityFocus) {
            val ramped = ramps.mapNotNull { it.warmUpSets?.slotId }.toSet()
            infos
                .firstOrNull {
                    !it.mobility && it.slot.id() !in ramped && it.id !in doneToday && qRope(it.id)
                }
                ?.let { info ->
                    general.add(
                        PreparationItem(
                            id = "rehearse:" + info.slot.id(),
                            phase = PreparationPhase.REHEARSE,
                            title = info.slot.exercise().name(),
                            purpose = "A brief rehearsal on an easy setting before your first set.",
                            dose =
                                PreparationDose.Guidance(
                                    "Start on an easy setting for a few smooth repetitions, then choose your working setting."
                                ),
                            estimatedSeconds = 30,
                            catalogueId = info.id,
                            equipment = setOf(Equipment.Q_ROPE),
                        )
                    )
                }
        }
        if (mobilityFocus)
            notes.add("This session is gentle mobility; begin its first movements slowly.")

        var items = general + ramps
        // Quick is the shorter choice (F26-24): at most 60 % of the reservation, so it never ends
        // up as long as Standard with more general items.
        val sessionBudget = budgetSeconds(context.sessionMinutes, level, focus, ramps, reserved)
        val budget =
            if (level == PreparationLevel.QUICK) minOf(sessionBudget, reserved * QUICK_SHARE / 100)
            else sessionBudget
        if (level != PreparationLevel.EXTENDED) items = fit(items, budget)
        if (sessionBudget < reserved && level != PreparationLevel.EXTENDED)
            notes.add(
                "Short session: preparation is kept brief so most of your time goes to the workout."
            )
        if (ramps.isNotEmpty())
            notes.add(
                "Log warm-up sets with the Warm-up set option. They never count as working sets, records or volume."
            )
        val total = items.sumOf { it.estimatedSeconds }
        val purpose =
            when (focus) {
                Focus.LOWER ->
                    "Prepare your hips, knees and ankles, then build up to your main lifts."
                Focus.UPPER ->
                    "Prepare your shoulders and upper back, then build up to your main lifts."
                Focus.FULL -> "Prepare the whole body, then build up to your main lifts."
                Focus.LIGHT -> "A short, light preparation for a lower-intensity session."
                Focus.MOBILITY -> "Ease into a gentle session."
            }
        return PreparationPlan(
            PreparationDiscipline.STRENGTH,
            level,
            purpose,
            items,
            reserved,
            if (level == PreparationLevel.EXTENDED) maxOf(0, total - reserved) else 0,
            notes,
        )
    }

    private fun raiseItem(
        equipment: Set<Equipment>,
        seconds: Int,
        context: StrengthPreparationContext,
        level: PreparationLevel,
    ): PreparationItem {
        val minutes = maxOf(1, seconds / 60)
        val machine =
            when {
                Equipment.ROWER in equipment -> Equipment.ROWER to "rowing-machine"
                Equipment.AIR_BIKE in equipment -> Equipment.AIR_BIKE to "air-bike"
                Equipment.STATIONARY_BIKE in equipment ->
                    Equipment.STATIONARY_BIKE to "stationary-bike"
                else -> null
            }
        if (machine != null) {
            val (gear, catalogueId) = machine
            return PreparationItem(
                id = "raise:$catalogueId",
                phase = PreparationPhase.RAISE,
                title = ExerciseCatalog.definition(catalogueId)!!.exercise().name(),
                purpose = "Raise your temperature and breathing gradually at an easy pace.",
                dose = PreparationDose.Minutes(minutes, minutes + 1),
                estimatedSeconds = seconds,
                catalogueId = catalogueId,
                equipment = setOf(gear),
                evidence = EvidenceBasis.SUPPORTED,
            )
        }
        val march = RunningRoutines.MOVEMENTS.first { it.id() == "march" }
        val brisk =
            level == PreparationLevel.EXTENDED &&
                context.experience != GymProgramme.Experience.BEGINNER
        return if (brisk)
            PreparationItem(
                id = "raise:high-knees",
                phase = PreparationPhase.RAISE,
                title = ExerciseCatalog.definition("high-knees")!!.exercise().name(),
                purpose = "Raise your temperature and breathing gradually; build the pace slowly.",
                dose = PreparationDose.Seconds(seconds),
                estimatedSeconds = seconds,
                catalogueId = "high-knees",
                alternatives = listOf("jumping-jack"),
                evidence = EvidenceBasis.SUPPORTED,
            )
        else
            PreparationItem(
                id = "raise:march",
                phase = PreparationPhase.RAISE,
                title = march.title()!!,
                purpose =
                    "Raise your temperature and breathing gradually. Any easy cardio machine you have works too.",
                dose = PreparationDose.Minutes(minutes, minutes + 1),
                estimatedSeconds = seconds,
                movementId = "march",
                catalogueId = RunningPreparation.catalogueIdFor("march"),
                alternatives = listOf("step-jack"),
                evidence = EvidenceBasis.SUPPORTED,
            )
    }

    /** True for exercises that can only be done on a Q-Rope (resistance is a setting). */
    private fun qRope(id: String): Boolean {
        val alternatives = ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives().orEmpty()
        return alternatives.isNotEmpty() && alternatives.all { Equipment.Q_ROPE in it }
    }

    /**
     * The time Quick and Standard may use. Generated sessions of 30 minutes or less keep
     * preparation proportionate (Part 9E): a share of the session that is larger for demanding
     * barbell work and smaller for light or bodyweight sessions, and never more than the time the
     * session already set aside. Working exercises are never removed to make room.
     */
    @JvmStatic
    fun budgetSeconds(
        minutes: Int?,
        level: PreparationLevel,
        focus: Focus,
        ramps: List<PreparationItem>,
        reserved: Int,
    ): Int {
        if (minutes == null || minutes > 30 || level == PreparationLevel.EXTENDED) return reserved
        val demanding =
            focus != Focus.LIGHT &&
                focus != Focus.MOBILITY &&
                ramps.any {
                    val sets = it.warmUpSets!!
                    !sets.brief &&
                        sets.basis != WarmUpBasis.QUALITATIVE &&
                        ProgrammeTime.barbell(sets.exerciseId)
                }
        val share =
            when {
                focus == Focus.LIGHT || focus == Focus.MOBILITY ->
                    if (level == PreparationLevel.QUICK) 0.10 else 0.15
                demanding -> if (level == PreparationLevel.QUICK) 0.20 else 0.30
                else -> if (level == PreparationLevel.QUICK) 0.12 else 0.20
            }
        return minOf(reserved, (minutes * 60 * share).toInt())
    }

    private fun equipmentClass(id: String): String {
        val alternatives = ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives().orEmpty()
        val first = alternatives.firstOrNull().orEmpty()
        return when {
            first.any { it.group() == EquipmentGroup.BARBELL } -> "barbell"
            first.any { it == Equipment.SMITH_MACHINE } -> "smith"
            first.any { it == Equipment.DUMBBELLS || it == Equipment.KETTLEBELLS } -> "hand"
            first.any {
                it.group() == EquipmentGroup.MACHINES || it.group() == EquipmentGroup.CABLES
            } -> "machine"
            else -> "bodyweight"
        }
    }

    /**
     * Shrinks Quick or Standard to the reservation without touching working exercises: activation
     * first, then extra mobility, the raise, brief rehearsal sets and finally the heaviest warm-up
     * step of each exercise (always keeping the light first step).
     */
    private fun fit(items: List<PreparationItem>, reserved: Int): List<PreparationItem> {
        var list = items.toMutableList()
        fun total() = list.sumOf { it.estimatedSeconds }
        val removalOrder =
            listOf<(PreparationItem) -> Boolean>(
                { it.phase == PreparationPhase.ACTIVATE },
                { it.phase == PreparationPhase.REHEARSE },
            )
        for (rule in removalOrder) while (total() > reserved) {
            val index = list.indexOfLast(rule)
            if (index < 0) break
            list.removeAt(index)
        }
        while (total() > reserved && list.count { it.phase == PreparationPhase.MOBILISE } > 1) list
            .removeAt(list.indexOfLast { it.phase == PreparationPhase.MOBILISE })
        if (total() > reserved) list.removeAll { it.phase == PreparationPhase.RAISE }
        while (total() > reserved) {
            val index = list.indexOfLast { it.warmUpSets?.brief == true }
            if (index < 0) break
            list.removeAt(index)
        }
        while (total() > reserved) {
            val index =
                list.indexOfFirst {
                    val sets = it.warmUpSets
                    sets != null && sets.steps.size > 1
                }
            if (index < 0) break
            val item = list[index]
            val sets = item.warmUpSets!!
            // Keep the light first step: drop the optional heaviest step when there are three or
            // more, otherwise the middle (last) step, so the build-up never starts heavy.
            val drop = sets.steps.size - 1
            val rest = sets.rest.filterIndexed { i, _ -> i != drop }.toMutableList()
            // The new last step takes the longer rest before working sets.
            rest[rest.size - 1] = sets.rest.last()
            val trimmed =
                sets.copy(steps = sets.steps.filterIndexed { i, _ -> i != drop }, rest = rest)
            list[index] =
                item.copy(
                    warmUpSets = trimmed,
                    estimatedSeconds = WarmUpSetPlanner.seconds(trimmed),
                    dose = PreparationDose.Guidance(lighterSets(trimmed.steps.size)),
                )
        }
        if (total() > reserved) list.removeAll { it.phase == PreparationPhase.MOBILISE }
        return list
    }

    private fun lighterSets(count: Int): String =
        if (count == 1) "1 lighter set" else "$count lighter sets"
}
