package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.coaching.WorkoutCategories
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.support.RunningRoutines

enum class RunnerStatus {
    BEGINNER,
    RETURNING,
    ESTABLISHED,
}

/**
 * The optional execution context for running preparation (0.26 Part 9C). Every field except
 * [category] is optional, so callers that know little still get a sensible plan. Nothing here
 * changes the planned workout.
 */
data class RunningPreparationContext(
    val category: WorkoutCategory,
    val segments: List<WorkoutSegment> = emptyList(),
    val distanceKm: Double? = null,
    val durationMinutes: Int? = null,
    /** Race distance for RACE sessions; otherwise null. */
    val raceDistanceKm: Double? = null,
    val runner: RunnerStatus = RunnerStatus.ESTABLISHED,
    /** A demanding lower-body strength session in the last 48 hours. */
    val recentDemandingLowerBody: Boolean = false,
    /** Treadmill or indoor: no travelling drills, strides become belt pick-ups. */
    val indoor: Boolean = false,
    /** Hill repeats (there is no dedicated category, so callers set it explicitly). */
    val hills: Boolean = false,
    /** Taper week: preparation is kept short and familiar. */
    val taper: Boolean = false,
) {
    val hasWarmUpSegment: Boolean
        get() = segments.any { it.kind() == WorkoutSegment.Kind.WARM_UP }

    companion object {
        @JvmStatic
        fun of(workout: PlannedWorkout, raceDistanceKm: Double? = null): RunningPreparationContext =
            RunningPreparationContext(
                category = workout.category(),
                segments = workout.segments(),
                distanceKm = workout.distanceKm(),
                durationMinutes = workout.duration()?.let { (it.toMillis() / 60_000).toInt() },
                raceDistanceKm =
                    raceDistanceKm
                        ?: if (workout.category() == WorkoutCategory.RACE) workout.distanceKm()
                        else null,
            )
    }
}

/**
 * Running preparation policy (0.26 Part 9C). Built on the existing [RunningRoutines]: Standard is
 * the routine the app already suggests, so the time already presented to runners does not grow.
 *
 * Mileage rules (F26-05, D-3):
 * - Preparation items carry no distance. Only recorded running activity counts as mileage.
 * - When the planned workout has a WARM_UP segment, that segment is the easy running; no extra jog
 *   is added, and strides belong at the end of it ([SegmentAssociation.END_OF_WARM_UP_SEGMENT]).
 * - A race warm-up jog is marked [SegmentAssociation.BEFORE_RACE_SEPARATE]: if the runner records
 *   it, it is its own unlinked activity, counted once as real mileage and never completing the
 *   race.
 */
object RunningPreparation {
    private val catalogueIds =
        mapOf(
            "march" to "a-march",
            "ankle" to "half-kneeling-ankle-rock",
            "circles" to "ankle-circles",
            "swing" to "forward-leg-swing",
            "lunge" to "bodyweight-walking-lunge",
            "bridge" to "glute-bridge",
            "hip" to "half-kneeling-hip-flexor-stretch",
            "glute" to "seated-figure-four-stretch",
            "calf-stretch" to "straight-knee-calf-stretch",
            "quad" to "standing-quad-stretch",
        )

    @JvmStatic fun catalogueIdFor(movementId: String): String? = catalogueIds[movementId]

    private fun quality(context: RunningPreparationContext): Boolean =
        context.hills || WorkoutCategories.isQuality(context.category)

    private fun raceKm(context: RunningPreparationContext): Double =
        context.raceDistanceKm ?: context.distanceKm ?: 0.0

    private fun marathon(context: RunningPreparationContext): Boolean =
        context.category == WorkoutCategory.RACE && raceKm(context) >= 40

    /** The existing routine this plan is built on, unchanged. */
    @JvmStatic
    fun routineId(context: RunningPreparationContext): String =
        if (context.hills && context.category != WorkoutCategory.RACE) "warm-quality"
        else RunningRoutines.warmup(context.category, raceKm(context))

    @JvmStatic
    fun reservedSeconds(context: RunningPreparationContext): Int =
        RunningRoutines.get(routineId(context)).minutes() * 60

    @JvmStatic
    fun offeredLevels(context: RunningPreparationContext): List<PreparationLevel> =
        if (marathon(context) || context.taper)
            listOf(PreparationLevel.SKIP, PreparationLevel.QUICK, PreparationLevel.STANDARD)
        else PreparationLevel.entries

    @JvmStatic
    fun options(context: RunningPreparationContext): PreparationOptions =
        PreparationOptions(offeredLevels(context).associateWith { plan(context, it) })

    private fun movement(id: String) = RunningRoutines.MOVEMENTS.first { it.id() == id }

    private fun doseSeconds(id: String): Int =
        when (id) {
            "march" -> 30
            "stride" -> 90
            "swing",
            "ankle",
            "lunge",
            "circles" -> 45
            else -> 40
        }

    private fun item(
        id: String,
        phase: PreparationPhase,
        purpose: String,
        association: SegmentAssociation? = SegmentAssociation.BEFORE_RECORDING,
        dose: PreparationDose? = null,
        seconds: Int? = null,
        title: String? = null,
        alternatives: List<String> = emptyList(),
    ): PreparationItem {
        val m = movement(id)
        return PreparationItem(
            id = "run:$id",
            phase = phase,
            title = title ?: m.title()!!,
            purpose = purpose,
            dose = dose ?: PreparationDose.Guidance(m.dose()!!),
            estimatedSeconds = seconds ?: doseSeconds(id),
            catalogueId = catalogueIds[id],
            movementId = id,
            association = association,
            alternatives = alternatives,
            evidence =
                when (phase) {
                    PreparationPhase.RAISE,
                    PreparationPhase.MOBILISE -> EvidenceBasis.SUPPORTED
                    else -> EvidenceBasis.CONVENTION
                },
        )
    }

    @JvmStatic
    fun plan(context: RunningPreparationContext, requested: PreparationLevel): PreparationPlan {
        val routine = routineId(context)
        val reserved = reservedSeconds(context)
        val notes = ArrayList<String>()
        notes.add(
            "Optional general exercise guidance, not a medical assessment or a guarantee against injury."
        )
        if (requested == PreparationLevel.SKIP) {
            if (context.hasWarmUpSegment)
                notes.add("Your workout's own warm-up segment is unchanged.")
            return PreparationPlan(
                PreparationDiscipline.RUNNING,
                requested,
                "No preparation selected.",
                emptyList(),
                reserved,
                0,
                notes,
                routine,
            )
        }
        val offered = offeredLevels(context)
        val level = if (requested in offered) requested else offered.last()
        // Beginners and returning runners get one level lighter, never more.
        val cautious = context.runner != RunnerStatus.ESTABLISHED
        val content =
            if (cautious)
                when (level) {
                    PreparationLevel.EXTENDED -> PreparationLevel.STANDARD
                    PreparationLevel.STANDARD -> PreparationLevel.QUICK
                    else -> level
                }
            else level
        if (cautious)
            notes.add(
                "Kept gentle while you build up: comfortable movement only, and no fast strides."
            )

        val quality = quality(context)
        val easy =
            !quality &&
                context.category != WorkoutCategory.RACE &&
                context.category != WorkoutCategory.CUSTOM_RUN
        val race = context.category == WorkoutCategory.RACE
        val items = ArrayList<PreparationItem>()

        // Raise: the easy jog, unless the workout already contains warm-up running.
        val jogMinutes =
            when {
                race && marathon(context) -> 0
                race ->
                    if (content == PreparationLevel.QUICK) 5
                    else if (raceKm(context) >= 20) 5 else 8
                quality -> if (content == PreparationLevel.QUICK) 3 else 5
                content == PreparationLevel.QUICK -> 2
                else -> 2
            }
        if (context.hasWarmUpSegment) {
            notes.add(
                "Your workout begins with its own warm-up segment, which is the easy running. No extra jog is added, so no running is counted twice."
            )
        } else if (marathon(context)) {
            items.add(
                item(
                    "walk",
                    PreparationPhase.RAISE,
                    "An easy walk to loosen up while conserving energy for the distance.",
                    SegmentAssociation.BEFORE_RACE_SEPARATE,
                    PreparationDose.Minutes(3, 5),
                    180,
                )
            )
        } else if (jogMinutes > 0) {
            items.add(
                item(
                    "jog",
                    PreparationPhase.RAISE,
                    if (race)
                        "Easy running before the start. If you record it, keep it as a separate activity: it counts as running but not as your race."
                    else "Start comfortably and let your breathing settle.",
                    if (race) SegmentAssociation.BEFORE_RACE_SEPARATE
                    else SegmentAssociation.BEFORE_RECORDING,
                    PreparationDose.Minutes(jogMinutes, jogMinutes + 2),
                    jogMinutes * 60,
                    title = if (context.indoor) "Easy treadmill walk or jog" else null,
                )
            )
        }

        // Mobilise and activate: routine movements, adjusted.
        val base = RunningRoutines.get(routine).movements()!!.mapNotNull { it.id() }
        val mobility = base.filter { it != "jog" && it != "walk" && it != "stride" }.toMutableList()
        when (content) {
            PreparationLevel.QUICK ->
                // Quick before easy, recovery and long runs is the jog alone: the run itself is
                // the preparation. Other sessions keep one movement.
                if (easy && !context.hasWarmUpSegment) mobility.clear()
                else mobility.retainAll(listOf(mobility.firstOrNull()))
            PreparationLevel.EXTENDED ->
                listOf("swing", "circles", "lunge").forEach {
                    if (it !in mobility) mobility.add(it)
                }
            else -> {}
        }
        if (context.recentDemandingLowerBody) {
            if ("ankle" !in mobility) mobility.add("ankle")
            if (content != PreparationLevel.QUICK && "swing" !in mobility) mobility.add("swing")
            notes.add("You trained legs hard recently: start this run gently and build gradually.")
        }
        if (context.indoor && "lunge" in mobility) {
            mobility.remove("lunge")
            if ("swing" !in mobility) mobility.add("swing")
        }
        if (mobility.isEmpty() && !(easy && content == PreparationLevel.QUICK))
            mobility.add("ankle")
        // Replace an existing Extended slot, so a drill adds neither time nor mileage.
        val travellingDrill =
            if (
                !context.indoor &&
                    !cautious &&
                    !race &&
                    !context.taper &&
                    !context.recentDemandingLowerBody &&
                    content == PreparationLevel.EXTENDED
            ) {
                when {
                    quality -> "a-skip"
                    context.category == WorkoutCategory.EASY_RUN -> "ankling"
                    else -> null
                }
            } else null
        for (id in mobility.distinct()) {
            if (id == "lunge" && travellingDrill != null) {
                val exercise = ExerciseCatalog.definition(travellingDrill)!!.exercise()
                items.add(
                    PreparationItem(
                        id = "run:$travellingDrill",
                        phase = PreparationPhase.ACTIVATE,
                        title = exercise.name(),
                        purpose = "Use a clear, level lane, or march in place if space is limited.",
                        dose =
                            PreparationDose.Guidance("5–10 m easy, if familiar and space permits"),
                        estimatedSeconds = doseSeconds("lunge"),
                        catalogueId = travellingDrill,
                        association = SegmentAssociation.BEFORE_RECORDING,
                        evidence = EvidenceBasis.CONVENTION,
                    )
                )
                continue
            }
            val phase =
                if (id == "march" || id == "calf") PreparationPhase.ACTIVATE
                else PreparationPhase.MOBILISE
            items.add(
                item(
                    id,
                    phase,
                    if (phase == PreparationPhase.ACTIVATE)
                        "Rehearse a light, springy running rhythm."
                    else "Move the hips and ankles through a comfortable range.",
                    if (race) SegmentAssociation.BEFORE_RACE_SEPARATE
                    else SegmentAssociation.BEFORE_RECORDING,
                )
            )
        }

        // Strides: quality sessions and shorter races, never for cautious runners or marathons.
        val stridesWanted =
            !cautious &&
                !marathon(context) &&
                content != PreparationLevel.QUICK &&
                (quality ||
                    (race && raceKm(context) < 20) ||
                    (content == PreparationLevel.EXTENDED &&
                        !race &&
                        !context.taper &&
                        context.category != WorkoutCategory.RECOVERY_RUN &&
                        context.category != WorkoutCategory.LONG_RUN))
        if (stridesWanted) {
            val association =
                when {
                    race -> SegmentAssociation.BEFORE_RACE_SEPARATE
                    context.hasWarmUpSegment -> SegmentAssociation.END_OF_WARM_UP_SEGMENT
                    else -> SegmentAssociation.BEFORE_RECORDING
                }
            items.add(
                item(
                    "stride",
                    PreparationPhase.STRIDES,
                    if (context.indoor)
                        "A few short belt pick-ups: raise the speed briefly, then ease back."
                    else "Smooth, relaxed accelerations; not sprints.",
                    association,
                    PreparationDose.Efforts(if (context.taper) 2 else 3, 15),
                    if (context.taper) 60 else 90,
                    title = if (context.indoor) "Treadmill pick-ups" else null,
                )
            )
            if (association == SegmentAssociation.END_OF_WARM_UP_SEGMENT)
                notes.add("Do the strides at the end of your warm-up segment, within its time.")
        }
        if (context.taper) notes.add("Taper week: keep preparation short and familiar.")

        var list: List<PreparationItem> = items
        if (level != PreparationLevel.EXTENDED) {
            // Quick and Standard never exceed the routine time already shown to runners.
            val mutable = list.toMutableList()
            while (mutable.sumOf { it.estimatedSeconds } > reserved) {
                val index =
                    mutable.indexOfLast {
                        it.phase == PreparationPhase.MOBILISE ||
                            it.phase == PreparationPhase.ACTIVATE
                    }
                if (
                    index <= 0 ||
                        mutable.count {
                            it.phase == PreparationPhase.MOBILISE ||
                                it.phase == PreparationPhase.ACTIVATE
                        } <= 1
                )
                    break
                mutable.removeAt(index)
            }
            if (mutable.sumOf { it.estimatedSeconds } > reserved) {
                val jog = mutable.indexOfFirst { it.movementId == "jog" }
                if (jog >= 0) {
                    val over = mutable.sumOf { it.estimatedSeconds } - reserved
                    val seconds = maxOf(120, mutable[jog].estimatedSeconds - over)
                    val minutes = seconds / 60
                    mutable[jog] =
                        mutable[jog].copy(
                            estimatedSeconds = minutes * 60,
                            dose = PreparationDose.Minutes(minutes, minutes + 2),
                        )
                }
            }
            list = mutable
        }
        val total = list.sumOf { it.estimatedSeconds }
        val purpose =
            when {
                race && marathon(context) ->
                    "Brief preparation that conserves energy for the marathon."
                race -> "Prepare to run at race effort from the start."
                quality -> "Prepare gradually for faster running."
                context.category == WorkoutCategory.LONG_RUN ->
                    "Ease into a long run without spending energy."
                else -> "Ease into comfortable running."
            }
        return PreparationPlan(
            PreparationDiscipline.RUNNING,
            level,
            purpose,
            list,
            reserved,
            if (level == PreparationLevel.EXTENDED) maxOf(0, total - reserved) else 0,
            notes,
            routine,
        )
    }
}
