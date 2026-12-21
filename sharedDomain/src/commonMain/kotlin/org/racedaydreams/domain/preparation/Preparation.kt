package org.racedaydreams.domain.preparation

import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.ExerciseMetadata

/**
 * Optional, workout-specific preparation (0.26 Part 9B).
 *
 * Preparation is **guidance, never evidence**. A plan is a pure value regenerated on demand from
 * the workout and the user's context. It is never stored, and it never becomes a working set, an
 * activity, distance, adherence or completion. The only recorded preparation activity is a warm-up
 * set the user chooses to log, which keeps the existing `SetEntry.warmUp` flag and stays excluded
 * from every strength analytic.
 *
 * The wording in plans describes preparation for the session. It never claims injury prevention,
 * physiological readiness or recovery.
 */
enum class PreparationLevel {
    SKIP,
    QUICK,
    STANDARD,
    EXTENDED,
}

/** The RAMP structure (raise, activate and mobilise, potentiate) used to order a plan. */
enum class PreparationPhase {
    /** Gentle whole-body movement to raise temperature and breathing gradually. */
    RAISE,

    /** Dynamic mobility for the joints the session uses. */
    MOBILISE,

    /** Low-dose activation of muscles the session relies on. */
    ACTIVATE,

    /** Unloaded rehearsal of the session's movement pattern. */
    REHEARSE,

    /** Lighter, progressive sets of an upcoming exercise, logged as warm-up sets if recorded. */
    WARM_UP_SETS,

    /** Short relaxed accelerations, done inside a recorded warm-up segment or before a race. */
    STRIDES,
}

/** How strongly the research supports a component (PREPARATION_RESEARCH.md). */
enum class EvidenceBasis {
    /** Systematic reviews or consistent professional guidance. */
    SUPPORTED,

    /** Common coaching practice with limited trials. */
    CONVENTION,

    /** A conservative product default chosen in the absence of specific evidence. */
    PRODUCT_DEFAULT,
}

/** Where a running preparation item takes place relative to the recorded workout. */
enum class SegmentAssociation {
    /** Before pressing Start. Never recorded, never distance. */
    BEFORE_RECORDING,

    /** At the end of the planned, recorded warm-up segment: its distance is already planned. */
    END_OF_WARM_UP_SEGMENT,

    /**
     * Before a race start. If the athlete records it, it is a separate genuine run, never linked to
     * the race (owner decision D-3).
     */
    BEFORE_RACE_SEPARATE,
}

sealed class PreparationDose {
    /** [count] repetitions, counted as [convention] (each side, each direction or standard). */
    data class Repetitions(val count: Int, val convention: ExerciseConventions.Count) :
        PreparationDose()

    data class Seconds(val seconds: Int, val eachSide: Boolean = false) : PreparationDose()

    /** A range of minutes, for an easy walk, jog or cardio raise. */
    data class Minutes(val minimum: Int, val maximum: Int) : PreparationDose()

    /** Repeated efforts such as strides: [count] × [seconds], with easy recovery between. */
    data class Efforts(val count: Int, val seconds: Int) : PreparationDose()

    /** Qualitative guidance only, when no reliable numbers are available. */
    data class Guidance(val text: String) : PreparationDose()
}

/** How a warm-up resistance is expressed, from the exercise's actual load convention. */
enum class LoadLabel {
    /** The whole loaded bar, machine stack or single implement used two-handed. */
    TOTAL,

    /** The weight of each dumbbell of a pair. */
    PER_DUMBBELL,

    /** The weight of each kettlebell of a pair. */
    PER_KETTLEBELL,

    /** One dumbbell (single-arm or single-implement work). */
    SINGLE_DUMBBELL,

    /** One kettlebell. */
    SINGLE_KETTLEBELL,

    /** No kilograms: machine, band or Q-Rope settings, bodyweight, timed or unknown. */
    NONE,
}

/** Where a numeric warm-up basis came from. */
enum class WarmUpBasis {
    /** The planned working resistance of today's workout. */
    PLANNED_WORKING_LOAD,

    /** Recent comparable working sets of the same exercise and equipment configuration. */
    RECENT_COMPARABLE_SETS,

    /** No reliable number: qualitative guidance only. */
    QUALITATIVE,
}

/**
 * One warm-up step. [kilograms] is null for qualitative steps and for "empty bar" steps when the
 * bar's weight is unknown. [percentOfWorking] is the intended fraction before rounding.
 */
data class WarmUpStep(
    val kilograms: Double?,
    val repetitions: Int,
    val percentOfWorking: Int?,
    val emptyBar: Boolean = false,
    val guidance: String? = null,
)

/** Rest guidance after a warm-up step (Part 9D, F26-10). A range, never one fixed number. */
data class RestGuidance(val minimumSeconds: Int, val maximumSeconds: Int, val reason: String) {
    init {
        require(minimumSeconds in 0..maximumSeconds)
    }

    val suggestedSeconds: Int
        get() = (minimumSeconds + maximumSeconds) / 2
}

data class WarmUpSets(
    val exerciseId: String,
    /** The workout slot the sets prepare, when the workout has slots. */
    val slotId: String?,
    val basis: WarmUpBasis,
    /** The working load the steps were derived from, in kilograms; null when qualitative. */
    val workingKilograms: Double?,
    val loadLabel: LoadLabel,
    val steps: List<WarmUpStep>,
    /** Rest after each step; the last entry is the rest before the first working set. */
    val rest: List<RestGuidance>,
    /** True when plate, dumbbell or kettlebell increments are assumed rather than known. */
    val incrementsAssumed: Boolean,
    /** True for a single brief rehearsal set before a later exercise of a warmed pattern. */
    val brief: Boolean,
    val explanation: String,
) {
    init {
        require(rest.size == steps.size)
        require(basis != WarmUpBasis.QUALITATIVE || steps.all { it.kilograms == null })
        require(loadLabel != LoadLabel.NONE || steps.all { it.kilograms == null })
        workingKilograms?.let { working ->
            require(steps.all { (it.kilograms ?: 0.0) in 0.0..working })
        }
    }
}

/**
 * One preparation item. [id] is stable across regeneration of the same workout, so progress kept
 * against it survives an app restart. An item references a catalogue exercise ([catalogueId], with
 * its full guide, illustration and muscle map), a short running-routine movement ([movementId]),
 * warm-up sets, or plain guidance.
 */
data class PreparationItem(
    val id: String,
    val phase: PreparationPhase,
    val title: String,
    val purpose: String,
    val dose: PreparationDose,
    val estimatedSeconds: Int,
    val catalogueId: String? = null,
    val movementId: String? = null,
    val warmUpSets: WarmUpSets? = null,
    val association: SegmentAssociation? = null,
    val equipment: Set<ExerciseMetadata.Equipment> = emptySet(),
    /** Other suitable catalogue exercises for the same purpose, for user replacement. */
    val alternatives: List<String> = emptyList(),
    val evidence: EvidenceBasis = EvidenceBasis.CONVENTION,
) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(estimatedSeconds >= 0)
        require((phase == PreparationPhase.WARM_UP_SETS) == (warmUpSets != null))
    }
}

enum class PreparationDiscipline {
    RUNNING,
    STRENGTH,
}

data class PreparationPlan(
    val discipline: PreparationDiscipline,
    val level: PreparationLevel,
    val purpose: String,
    val items: List<PreparationItem>,
    /** Time already set aside for preparation by the workout or its established routine. */
    val reservedSeconds: Int,
    /** Time beyond [reservedSeconds]; shown explicitly, never added silently. */
    val additionalSeconds: Int,
    /** Contextual notes, such as segment and distance accounting or recent-load cautions. */
    val notes: List<String>,
    /** Existing supporting-routine ID used for running completion records; never a new ID. */
    val routineId: String? = null,
) {
    init {
        require(items.map { it.id }.toSet().size == items.size) { "Item IDs must be unique." }
        require(level != PreparationLevel.SKIP || items.isEmpty())
        require(reservedSeconds >= 0 && additionalSeconds >= 0)
    }

    val estimatedSeconds: Int
        get() = items.sumOf { it.estimatedSeconds }

    /** Minutes rounded to the nearest whole minute for display, at least one when not empty. */
    val estimatedMinutes: Int
        get() = if (items.isEmpty()) 0 else maxOf(1, (estimatedSeconds + 30) / 60)
}

/**
 * Every level computed together, so switching level is instant. [levels] lists the levels offered
 * for this workout, in display order; a marathon, for example, offers no Extended preparation.
 */
data class PreparationOptions(val plans: Map<PreparationLevel, PreparationPlan>) {
    init {
        require(PreparationLevel.SKIP in plans)
    }

    val levels: List<PreparationLevel>
        get() = PreparationLevel.entries.filter { it in plans }

    fun plan(level: PreparationLevel): PreparationPlan =
        plans[level] ?: plans[PreparationLevel.STANDARD] ?: plans.getValue(PreparationLevel.SKIP)

    /**
     * UX26-016: the levels worth choosing between, each with the levels it stands for. Levels that
     * suggest exactly the same thing are one choice; so are all of them when every level takes the
     * same time to the minute shown, as when the coach keeps a warm-up gentle (F26-25).
     */
    fun choices(): Map<PreparationLevel, List<PreparationLevel>> {
        val offered = levels.filter { it != PreparationLevel.SKIP }
        val times =
            offered.map {
                PreparationText.minutes(plan(it).estimatedSeconds) to plan(it).additionalSeconds
            }
        val groups =
            if (times.distinct().size == 1) listOf(offered)
            else offered.groupBy { plan(it).items to plan(it).additionalSeconds }.values
        return groups.associateBy { group ->
            group.firstOrNull { it == PreparationLevel.STANDARD } ?: group.first()
        }
    }

    /** True when several levels were offered and all of them are one gentle choice. */
    fun sameForEveryLevel(): Boolean = levels.size > 2 && choices().size == 1
}
