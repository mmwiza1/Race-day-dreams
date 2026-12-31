package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import kotlin.math.floor
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConfigurations
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.ExerciseMetadata.EquipmentGroup
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.RopeEquipment
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.StrengthSetFacts
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants

/**
 * Loading increments the user has told us about. Unknown increments are never claimed: the planner
 * falls back to conservative assumed steps and flags them (`incrementsAssumed`).
 */
data class LoadIncrements(
    /** The empty bar, when known. Never assumed to be 20 kg. */
    val barbellKg: Double? = null,
    /** Smallest total change on a loaded bar (two plates). */
    val barbellStepKg: Double? = null,
    val dumbbellStepKg: Double? = null,
    val kettlebellStepKg: Double? = null,
    val machineStepKg: Double? = null,
) {
    companion object {
        @JvmStatic val UNKNOWN: LoadIncrements = LoadIncrements()
    }
}

/**
 * Progressive warm-up sets for one exercise (0.26 Part 9D, decisions D-7).
 *
 * The basis is, in priority order:
 * 1. the reliable planned working load of today's slot (an accepted load reference), unless the
 *    exercise's load basis is a per-set choice, which makes a planned figure ambiguous;
 * 2. recent comparable working sets: the same exercise and equipment configuration, with a known
 *    load basis (never "as recorded" pre-0.24 sets), within 42 days;
 * 3. otherwise qualitative guidance with no kilograms.
 *
 * Effort ratings are not required (D-7). An estimated one-repetition maximum is never used.
 * Machine, band and Q-Rope settings are labels, never kilograms, so they always receive qualitative
 * guidance. Every step is lighter than the working load, never negative, and rounded down to a
 * loadable increment.
 */
object WarmUpSetPlanner {
    /** Why a numeric ramp was not given. */
    enum class Qualitative {
        SETTING,
        BODYWEIGHT,
        TIMED,
        POWER,
        UNKNOWN_CONFIGURATION,
        NO_EVIDENCE,
        LIGHT_LOAD,
    }

    /** Ramp shape by level: fractions of the working load with repetitions. */
    private class Shape(val steps: List<Pair<Int, Int>>)

    private const val HISTORY_DAYS = 42L

    /**
     * Comparable recent working load for [exercise], or null. Only sets with a known load basis
     * count, and only the most recent session with at least two such sets, whose lightest set is
     * used (conservative). Configured exercises need [configuration].
     */
    @JvmStatic
    fun recentComparable(
        exercise: StrengthExercise,
        configuration: String?,
        history: List<StrengthSession>,
        now: Instant,
    ): Pair<Double, StrengthSetFacts.LoadBasis>? {
        val configured = ExerciseConfigurations.of(exercise.id()).isNotEmpty()
        if (configuration == null && ExerciseConfigurations.mustChoose(exercise.id())) return null
        val stored = ExerciseConfigurations.stored(exercise.id(), configuration)
        val from = Instants.ofEpochSecond(now.getEpochSecond() - HISTORY_DAYS * 86400, 0)
        val sessions =
            history
                .filter { !it.startedAt().isAfter(now) && !it.startedAt().isBefore(from) }
                .sortedByDescending { it.startedAt() }
        for (session in sessions) {
            if (
                session.exercises().none { ExerciseCatalog.sameDefinition(it.exercise(), exercise) }
            )
                continue
            val facts =
                StrengthSetFacts.facts(session).filter {
                    it.working &&
                        ExerciseCatalog.sameDefinition(it.exercise, exercise) &&
                        it.set.kilograms() > 0 &&
                        it.set.reps() in 1..20 &&
                        (it.loadBasis == StrengthSetFacts.LoadBasis.TOTAL ||
                            it.loadBasis == StrengthSetFacts.LoadBasis.EACH_IMPLEMENT) &&
                        (!configured || it.configuration == stored)
                }
            if (facts.size < 2) continue
            val basis = facts.first().loadBasis
            if (facts.any { it.loadBasis != basis }) continue
            return facts.minOf { it.set.kilograms() } to basis
        }
        return null
    }

    private fun settingBased(id: String): Boolean {
        if (RopeEquipment.isSpecialistExercise(id)) return true
        val alternatives =
            ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives() ?: return false
        return alternatives.isNotEmpty() &&
            alternatives.all { set ->
                // A band around the knees does not make the kettlebell a band exercise.
                Equipment.KETTLEBELLS !in set &&
                    set.any {
                        it.group() == EquipmentGroup.RESISTANCE_BANDS ||
                            it == Equipment.Q_ROPE ||
                            it == Equipment.ENDLESS_ROPE_MACHINE
                    }
            }
    }

    /** True when [id] can receive numeric warm-up sets at all. */
    @JvmStatic
    fun numericCandidate(id: String): Boolean {
        val definition = ExerciseCatalog.definition(id) ?: return false
        val exercise = definition.exercise()
        val metadata = ExerciseMetadataCatalog.find(id) ?: return false
        return exercise.measurement() == StrengthExercise.MeasurementProfile.LOAD_REPS &&
            Role.POWER !in metadata.roles() &&
            !settingBased(id) &&
            ExerciseCatalog.countsTowardsStrengthAnalytics(id)
    }

    private fun qualitativeReason(exercise: StrengthExercise): Qualitative {
        val id = exercise.id()
        val metadata = ExerciseMetadataCatalog.find(id)
        return when {
            metadata != null && Role.POWER in metadata.roles() -> Qualitative.POWER
            settingBased(id) -> Qualitative.SETTING
            !exercise.measurement().usesReps() -> Qualitative.TIMED
            !exercise.measurement().usesLoad() -> Qualitative.BODYWEIGHT
            else -> Qualitative.NO_EVIDENCE
        }
    }

    private fun guidanceFor(reason: Qualitative, id: String, brief: Boolean): String =
        when (reason) {
            Qualitative.SETTING ->
                if (RopeEquipment.isSpecialistExercise(id))
                    "One or two easy sets at a lighter Q-Rope setting, 8–10 smooth pulls, before your working setting."
                else
                    "One or two easy sets with a lighter band or machine setting, 8–10 controlled repetitions."
            Qualitative.BODYWEIGHT ->
                if (id.contains("assisted"))
                    "One easy set with more assistance than your working sets."
                else "One easy set of an easier version or a partial range, well short of effort."
            Qualitative.TIMED ->
                "One short, comfortable hold of about a third of your planned time."
            Qualitative.POWER ->
                "A few lower-effort rehearsal repetitions, building to your working speed."
            Qualitative.UNKNOWN_CONFIGURATION ->
                "Practise with a lighter load in the equipment set-up you plan to use today."
            Qualitative.NO_EVIDENCE,
            Qualitative.LIGHT_LOAD ->
                if (brief) "One lighter rehearsal set of about 3–5 easy repetitions."
                else
                    "One or two lighter practice sets before your working sets, building gradually. No weights are suggested without a reliable working load."
        }

    private fun label(
        id: String,
        basis: StrengthSetFacts.LoadBasis,
        available: Set<Equipment>?,
    ): LoadLabel {
        if (basis == StrengthSetFacts.LoadBasis.TOTAL) return LoadLabel.TOTAL
        val single = StrengthSetFacts.implementsPerRepetition(id, null) == 1
        val alternatives = ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives().orEmpty()
        val bells =
            alternatives.any { Equipment.KETTLEBELLS in it } &&
                (alternatives.none { Equipment.DUMBBELLS in it } ||
                    available != null &&
                        Equipment.DUMBBELLS !in available &&
                        Equipment.KETTLEBELLS in available)
        return when {
            bells && single -> LoadLabel.SINGLE_KETTLEBELL
            bells -> LoadLabel.PER_KETTLEBELL
            single -> LoadLabel.SINGLE_DUMBBELL
            else -> LoadLabel.PER_DUMBBELL
        }
    }

    /**
     * 0.28 PA26-027: the smallest realistic load change for [id], shared with progression advice so
     * a suggestion never asks for a weight the equipment cannot make. [total] is true when the
     * recorded load is a whole bar or machine stack rather than one hand-held implement.
     */
    @JvmStatic
    fun progressionStepKg(
        id: String,
        total: Boolean,
        increments: LoadIncrements = LoadIncrements.UNKNOWN,
    ): Double {
        val label =
            if (total) LoadLabel.TOTAL
            else label(id, StrengthSetFacts.LoadBasis.EACH_IMPLEMENT, null)
        return step(id, label, MassUnit.KG, increments).first
    }

    /** Loading step in kilograms for the label, plus whether it is assumed. */
    private fun step(
        id: String,
        label: LoadLabel,
        unit: MassUnit,
        increments: LoadIncrements,
    ): Pair<Double, Boolean> {
        val machine =
            ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives()?.all { set ->
                set.any {
                    it.group() == EquipmentGroup.MACHINES || it.group() == EquipmentGroup.CABLES
                }
            } == true
        val known =
            when (label) {
                LoadLabel.PER_DUMBBELL,
                LoadLabel.SINGLE_DUMBBELL -> increments.dumbbellStepKg
                LoadLabel.PER_KETTLEBELL,
                LoadLabel.SINGLE_KETTLEBELL -> increments.kettlebellStepKg
                LoadLabel.TOTAL ->
                    if (machine) increments.machineStepKg else increments.barbellStepKg
                LoadLabel.NONE -> null
            }
        if (known != null && known > 0) return known to false
        val assumed =
            when (label) {
                LoadLabel.PER_DUMBBELL,
                LoadLabel.SINGLE_DUMBBELL -> if (unit == MassUnit.LB) unit.toKilograms(5.0) else 2.0
                LoadLabel.PER_KETTLEBELL,
                LoadLabel.SINGLE_KETTLEBELL -> 4.0
                else ->
                    if (machine) if (unit == MassUnit.LB) unit.toKilograms(10.0) else 5.0
                    else if (unit == MassUnit.LB) unit.toKilograms(5.0) else 2.5
            }
        return assumed to true
    }

    private fun shape(
        level: PreparationLevel,
        heavy: Boolean,
        experience: GymProgramme.Experience,
        handHeld: Boolean,
    ): Shape {
        val beginner = experience == GymProgramme.Experience.BEGINNER
        val low = if (beginner) 6 else 5
        val mid = if (beginner) 4 else 3
        if (handHeld)
            return when (level) {
                PreparationLevel.QUICK -> Shape(listOf(60 to mid))
                PreparationLevel.EXTENDED -> Shape(listOf(40 to 8, 60 to 5, 80 to 2))
                else -> Shape(listOf(50 to low + 2, 75 to mid))
            }
        return when (level) {
            PreparationLevel.QUICK ->
                Shape(if (heavy) listOf(50 to low, 75 to 2) else listOf(55 to low))
            PreparationLevel.EXTENDED ->
                Shape(
                    listOf(40 to 8, 55 to low, 70 to mid) +
                        if (heavy) listOf(85 to 1) else emptyList()
                )
            else ->
                Shape(listOf(45 to low, 65 to mid) + if (heavy) listOf(80 to 2) else emptyList())
        }
    }

    /**
     * Rest after warm-up step [index] (F26-10): short after light steps, longer before the first
     * working set, never longer than the planned working rest and shorter when time is tight.
     */
    @JvmStatic
    fun rest(
        percent: Int?,
        last: Boolean,
        heavy: Boolean,
        workingRestSeconds: Int?,
        timeTight: Boolean,
    ): RestGuidance {
        var guidance =
            when {
                last && heavy -> RestGuidance(90, 150, "Rest well before your first working set.")
                last -> RestGuidance(60, 90, "Settle before your first working set.")
                percent != null && percent >= 70 ->
                    RestGuidance(45, 75, "A short rest; this step is moderately heavy.")
                else -> RestGuidance(30, 45, "A brief pause to change the load.")
            }
        if (
            workingRestSeconds != null &&
                workingRestSeconds > 0 &&
                guidance.maximumSeconds > workingRestSeconds
        )
            guidance =
                RestGuidance(
                    minOf(guidance.minimumSeconds, workingRestSeconds),
                    workingRestSeconds,
                    guidance.reason,
                )
        if (timeTight && !last)
            guidance =
                RestGuidance(guidance.minimumSeconds, guidance.minimumSeconds, guidance.reason)
        return guidance
    }

    /**
     * Plans warm-up sets for [slot]. [brief] asks for a single rehearsal set (a later exercise of a
     * pattern that has already been warmed up). [configuration] is the equipment configuration the
     * user chose for a configured exercise, if any.
     */
    @JvmStatic
    fun plan(
        slot: GymWorkoutDefinition.Slot,
        history: List<StrengthSession>,
        now: Instant,
        level: PreparationLevel,
        experience: GymProgramme.Experience,
        brief: Boolean = false,
        configuration: String? = null,
        unit: MassUnit = MassUnit.KG,
        increments: LoadIncrements = LoadIncrements.UNKNOWN,
        availableEquipment: Set<Equipment>? = null,
        timeTight: Boolean = false,
    ): WarmUpSets {
        val exercise = slot.exercise()
        val id = exercise.id()
        val target = slot.target()
        val workingRest = target?.restSeconds()
        fun qualitative(reason: Qualitative): WarmUpSets =
            WarmUpSets(
                id,
                slot.id(),
                WarmUpBasis.QUALITATIVE,
                null,
                LoadLabel.NONE,
                listOf(WarmUpStep(null, 0, null, guidance = guidanceFor(reason, id, brief))),
                listOf(rest(null, true, false, workingRest, timeTight)),
                false,
                brief,
                when (reason) {
                    Qualitative.SETTING ->
                        "Settings are labels, not kilograms, so no percentages are given."
                    Qualitative.UNKNOWN_CONFIGURATION ->
                        "Your equipment set-up for today is not known, so no weights are given."
                    Qualitative.LIGHT_LOAD ->
                        "Your working load is already light; a heavier-looking number would not help."
                    Qualitative.NO_EVIDENCE ->
                        "No reliable planned or recent comparable working load, so no weights are invented."
                    else -> "Practise the movement before working sets."
                },
            )
        if (!numericCandidate(id)) return qualitative(qualitativeReason(exercise))
        val configured =
            ExerciseConfigurations.mustChoose(id) ||
                ExerciseConfigurations.stored(id, configuration) != null
        if (configured && configuration == null)
            return qualitative(Qualitative.UNKNOWN_CONFIGURATION)
        val catalogueLoad = ExerciseConventions.load(id)
        val planned =
            target?.referenceLoadKg()?.takeIf {
                it > 0 && !configured && !SetDetailsPolicy.loadBasisChoice(id)
            }
        val (working, basisKind, loadBasis) =
            if (planned != null)
                Triple(
                    planned,
                    WarmUpBasis.PLANNED_WORKING_LOAD,
                    if (catalogueLoad == ExerciseConventions.Load.EACH_IMPLEMENT)
                        StrengthSetFacts.LoadBasis.EACH_IMPLEMENT
                    else StrengthSetFacts.LoadBasis.TOTAL,
                )
            else {
                val recent =
                    recentComparable(exercise, configuration, history, now)
                        ?: return qualitative(Qualitative.NO_EVIDENCE)
                Triple(recent.first, WarmUpBasis.RECENT_COMPARABLE_SETS, recent.second)
            }
        val label =
            ExerciseConfigurations.find(id, configuration)?.let {
                if (it.load == ExerciseConventions.Load.TOTAL) LoadLabel.TOTAL
                else label(id, StrengthSetFacts.LoadBasis.EACH_IMPLEMENT, availableEquipment)
            } ?: label(id, loadBasis, availableEquipment)
        val handHeld = label != LoadLabel.TOTAL
        val minimum = if (handHeld) 6.0 else 15.0
        if (working < minimum) return qualitative(Qualitative.LIGHT_LOAD)
        val barbell = !handHeld && barbellExercise(id)
        val heavy =
            (handHeld && working >= 24) ||
                (!handHeld && (working >= 80 || (target?.maximumReps() ?: 99) <= 5))
        val (stepKg, assumed) = step(id, label, unit, increments)
        val raw =
            if (brief) listOf(if (heavy) 70 to 3 else 60 to 3)
            else shape(level, heavy, experience, handHeld).steps
        val steps = ArrayList<WarmUpStep>()
        for ((percent, reps) in raw) {
            val exact = working * percent / 100.0
            val rounded = roundDown(exact, stepKg, unit)
            val bar = increments.barbellKg
            val step =
                when {
                    barbell && bar != null && rounded <= bar -> WarmUpStep(bar, reps, percent)
                    barbell && bar == null && rounded < 20.0 ->
                        WarmUpStep(null, reps, percent, emptyBar = true, guidance = "Empty bar")
                    rounded <= 0 -> null
                    else -> WarmUpStep(rounded, reps, percent)
                }
            if (step == null) continue
            if (step.kilograms != null && step.kilograms >= working) continue
            if (steps.any { it.kilograms == step.kilograms && it.emptyBar == step.emptyBar })
                continue
            steps.add(step)
        }
        if (steps.isEmpty()) return qualitative(Qualitative.LIGHT_LOAD)
        val rests =
            steps.mapIndexed { i, s ->
                rest(s.percentOfWorking, i == steps.lastIndex, heavy, workingRest, timeTight)
            }
        val source =
            if (basisKind == WarmUpBasis.PLANNED_WORKING_LOAD) "your planned working load"
            else "your recent comparable working sets"
        return WarmUpSets(
            id,
            slot.id(),
            basisKind,
            working,
            label,
            steps,
            rests,
            assumed,
            brief,
            "Lighter, optional examples based on $source. Adjust to the equipment you have." +
                if (assumed)
                    " Rounded down to common increments; use the nearest lighter weight available."
                else "",
        )
    }

    private fun barbellExercise(id: String): Boolean =
        ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives()?.all { set ->
            set.any { it.group() == EquipmentGroup.BARBELL || it == Equipment.SMITH_MACHINE }
        } == true

    /** Rounds [kilograms] down to a multiple of [stepKg] in the user's [unit]. */
    @JvmStatic
    fun roundDown(kilograms: Double, stepKg: Double, unit: MassUnit): Double {
        if (kilograms <= 0 || stepKg <= 0) return 0.0
        val step = unit.fromKilograms(stepKg)
        val inUnit = unit.fromKilograms(kilograms)
        val rounded = floor(inUnit / step + 1e-9) * step
        return if (rounded <= 0) 0.0 else unit.toKilograms(rounded)
    }

    /** Time to perform the warm-up sets and their rests, for budgeting. */
    @JvmStatic
    fun seconds(sets: WarmUpSets): Int {
        val eachSide =
            ExerciseConventions.count(sets.exerciseId) == ExerciseConventions.Count.EACH_SIDE
        return sets.steps.indices.sumOf { i ->
            val reps = sets.steps[i].repetitions.takeIf { it > 0 } ?: 6
            val work = (reps * 3 + 15) * if (eachSide) 2 else 1
            work + sets.rest[i].minimumSeconds
        }
    }
}

/**
 * Rest after the most recent saved set of one exercise (0.26 Part 9E, F26-10). The classification
 * follows the saved warm-up flag, never screen position: after a warm-up set the preparation rest
 * guidance applies, otherwise the unchanged working-set rest. Nothing here starts a timer.
 */
object WarmUpRest {
    /**
     * [warmUpFlags] are the slot's saved sets in order (true = warm-up). [working] is the existing
     * working-set suggestion, returned unchanged unless the last saved set is a warm-up.
     */
    @JvmStatic
    fun afterLastSet(warmUpFlags: List<Boolean>, working: Int, guidance: WarmUpSets): Int {
        if (warmUpFlags.lastOrNull() != true || guidance.rest.isEmpty()) return working
        val index = (warmUpFlags.count { it } - 1).coerceIn(0, guidance.rest.lastIndex)
        return guidance.rest[index].suggestedSeconds
    }
}
