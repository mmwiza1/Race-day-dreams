package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.support.RunningRoutines

/**
 * The words the shared preparation UI shows (0.26 Part 9E). Kept in the domain so Android and iOS
 * render identical text and accessibility descriptions, and so the wording is tested. Status is
 * always written out, never shown by colour alone.
 */
object PreparationText {
    /**
     * The existing routine offered after a finished strength workout (D-6). It is optional, adds no
     * training totals and carries no recovery claim.
     */
    const val MOBILITY_ROUTINE = "mobility-five"

    @JvmStatic
    fun level(level: PreparationLevel): String =
        when (level) {
            PreparationLevel.SKIP -> "Skip"
            PreparationLevel.QUICK -> "Quick"
            PreparationLevel.STANDARD -> "Standard"
            PreparationLevel.EXTENDED -> "Extended"
        }

    @JvmStatic
    fun minutes(seconds: Int): String =
        if (seconds <= 0) "0 min" else "${maxOf(1, (seconds + 30) / 60)} min"

    /** A level chip label, with any time beyond the session's reservation written out. */
    @JvmStatic
    fun levelChip(plan: PreparationPlan): String =
        when {
            plan.level == PreparationLevel.SKIP -> "Skip"
            plan.additionalSeconds > 0 ->
                "${level(plan.level)} · ${minutes(plan.estimatedSeconds)} (+${minutes(plan.additionalSeconds)})"
            else -> "${level(plan.level)} · ${minutes(plan.estimatedSeconds)}"
        }

    /** Shown when the coach deliberately offers one short warm-up (F26-25). */
    const val GENTLE = "Kept gentle while you build up."

    @JvmStatic
    fun gentleChip(plan: PreparationPlan): String =
        "Short warm-up · ${minutes(plan.estimatedSeconds)}"

    @JvmStatic
    fun status(status: PreparationStatus, done: Int, total: Int): String =
        when (status) {
            PreparationStatus.NOT_STARTED -> "Not started"
            PreparationStatus.PARTIALLY_COMPLETED -> "$done of $total done"
            PreparationStatus.COMPLETED -> "Done"
            PreparationStatus.SKIPPED -> "Skipped"
        }

    /** Items counted as done, with warm-up sets counted only from recorded warm-up sets. */
    @JvmStatic
    fun done(
        plan: PreparationPlan,
        progress: PreparationProgress,
        recordedWarmUpExercises: Set<String>,
    ): Int =
        plan.items.count { item ->
            val sets = item.warmUpSets
            if (sets != null) sets.exerciseId in recordedWarmUpExercises
            else item.id in progress.completedItems
        }

    /** The collapsed header, such as "Optional preparation · Standard · 6 min · 2 of 5 done". */
    @JvmStatic
    fun summary(
        plan: PreparationPlan,
        progress: PreparationProgress,
        recordedWarmUpExercises: Set<String>,
        /** True when every level is the same gentle warm-up, so no level name is shown. */
        oneChoice: Boolean = false,
    ): String {
        val status = progress.status(plan, recordedWarmUpExercises)
        if (status == PreparationStatus.SKIPPED) return "Optional preparation · Skipped"
        val done = done(plan, progress, recordedWarmUpExercises)
        val name =
            if (oneChoice) gentleChip(plan)
            else "${level(plan.level)} · ${minutes(plan.estimatedSeconds)}"
        return "Optional preparation · $name · " + status(status, done, plan.items.size)
    }

    /** The title to show, after any user replacement of a catalogue exercise. */
    @JvmStatic
    fun title(item: PreparationItem, progress: PreparationProgress): String =
        progress.replacements[item.id]?.let { ExerciseCatalog.definition(it)?.exercise()?.name() }
            ?: item.title

    /** The catalogue exercise whose guide the item opens, after any replacement. */
    @JvmStatic
    fun guideId(item: PreparationItem, progress: PreparationProgress): String? =
        progress.replacements[item.id]
            ?: item.catalogueId
            ?: item.movementId?.let(RunningPreparation::catalogueIdFor)

    /** The next alternative for "Swap", cycling back to the original suggestion. */
    @JvmStatic
    fun nextAlternative(item: PreparationItem, progress: PreparationProgress): String? {
        val original = item.catalogueId ?: return null
        val cycle = listOf(original) + item.alternatives.filter { it != original }
        if (cycle.size < 2) return null
        val current = progress.replacements[item.id] ?: original
        return cycle[(cycle.indexOf(current).coerceAtLeast(0) + 1) % cycle.size]
    }

    /** True when the dose can be adjusted with − and + (repetitions or seconds). */
    @JvmStatic
    fun adjustable(dose: PreparationDose): Boolean =
        dose is PreparationDose.Repetitions || dose is PreparationDose.Seconds

    @JvmStatic
    fun adjustStep(dose: PreparationDose): Int = if (dose is PreparationDose.Seconds) 5 else 1

    @JvmStatic
    fun doseValue(dose: PreparationDose, adjusted: Int?): Int? =
        when (dose) {
            is PreparationDose.Repetitions -> adjusted ?: dose.count
            is PreparationDose.Seconds -> adjusted ?: dose.seconds
            else -> null
        }

    @JvmStatic
    fun dose(dose: PreparationDose, adjusted: Int? = null): String =
        when (dose) {
            is PreparationDose.Repetitions -> {
                val count = adjusted ?: dose.count
                when (dose.convention) {
                    ExerciseConventions.Count.EACH_SIDE -> "$count reps each side"
                    ExerciseConventions.Count.EACH_DIRECTION -> "$count reps each direction"
                    ExerciseConventions.Count.STANDARD -> "$count reps"
                }
            }
            is PreparationDose.Seconds -> {
                val seconds = adjusted ?: dose.seconds
                if (dose.eachSide) "$seconds sec each side" else "$seconds sec"
            }
            is PreparationDose.Minutes ->
                if (dose.minimum == dose.maximum) "${dose.minimum} min"
                else "${dose.minimum}–${dose.maximum} min"
            is PreparationDose.Efforts -> "${dose.count} × ${dose.seconds} sec, easy between"
            is PreparationDose.Guidance -> dose.text
        }

    @JvmStatic
    fun loadLabel(label: LoadLabel): String =
        when (label) {
            LoadLabel.TOTAL -> "total load"
            LoadLabel.PER_DUMBBELL -> "per dumbbell"
            LoadLabel.PER_KETTLEBELL -> "per kettlebell"
            LoadLabel.SINGLE_DUMBBELL -> "one dumbbell"
            LoadLabel.SINGLE_KETTLEBELL -> "one kettlebell"
            LoadLabel.NONE -> "no weight suggested"
        }

    @JvmStatic
    fun basis(sets: WarmUpSets): String =
        when (sets.basis) {
            WarmUpBasis.PLANNED_WORKING_LOAD -> "Based on today's planned working load."
            WarmUpBasis.RECENT_COMPARABLE_SETS ->
                "Based on your recent working sets of this exercise and equipment."
            WarmUpBasis.QUALITATIVE ->
                "No reliable working load, so no weights are suggested. Choose a comfortable lighter load."
        }

    /** One warm-up step, such as "52.5 kg total load × 5" or "Empty bar × 8". */
    @JvmStatic
    fun step(sets: WarmUpSets, step: WarmUpStep, unit: MassUnit): String {
        step.guidance?.let {
            return it
        }
        val kilograms = step.kilograms
        val load =
            when {
                kilograms != null ->
                    "${MassText.label(kilograms, unit)} ${loadLabel(sets.loadLabel)}"
                step.emptyBar -> "Empty bar"
                else -> "A light load"
            }
        return "$load × ${step.repetitions}"
    }

    @JvmStatic
    fun rest(rest: RestGuidance): String =
        "Rest ${rest.minimumSeconds}–${rest.maximumSeconds} sec. ${rest.reason}"

    @JvmStatic
    fun assumedIncrements(sets: WarmUpSets): String? =
        if (sets.incrementsAssumed && sets.steps.any { it.kilograms != null })
            "Rounded with typical plate or dumbbell steps, which may not match your equipment. Change any load to suit what you have."
        else null

    @JvmStatic
    fun association(association: SegmentAssociation?): String? =
        when (association) {
            SegmentAssociation.BEFORE_RECORDING -> null
            SegmentAssociation.END_OF_WARM_UP_SEGMENT ->
                "Do these at the end of the run's own warm-up segment."
            SegmentAssociation.BEFORE_RACE_SEPARATE ->
                "Before the start. If you record it, it is saved as its own run, not as part of the race."
            null -> null
        }

    /** A screen-reader description of one checklist item, including its state. */
    @JvmStatic
    fun itemDescription(
        item: PreparationItem,
        progress: PreparationProgress,
        recordedWarmUpExercises: Set<String>,
    ): String {
        val sets = item.warmUpSets
        val state =
            if (sets != null)
                if (sets.exerciseId in recordedWarmUpExercises) "warm-up set recorded"
                else "no warm-up set recorded yet"
            else if (item.id in progress.completedItems) "done" else "not done"
        return "${title(item, progress)}, ${dose(item.dose, progress.adjustments[item.id])}, $state"
    }

    /** The movement title for a running-routine movement ID, for guide links. */
    @JvmStatic
    fun movementTitle(movementId: String): String? =
        RunningRoutines.MOVEMENTS.firstOrNull { it.id() == movementId }?.title()
}
