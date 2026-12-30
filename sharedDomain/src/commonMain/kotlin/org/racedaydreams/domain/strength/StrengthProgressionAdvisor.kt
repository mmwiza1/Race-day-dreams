package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import kotlin.math.floor
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.*

/** Evidence-backed suggestions, never an automatic load increment or plan mutation. */
object StrengthProgressionAdvisor {
    enum class Action {
        GATHER_EVIDENCE,
        HOLD,
        CONSIDER_INCREASE,
        REDUCE_OR_SIMPLIFY,
    }

    // The original public record does not validate or defensively copy raw constructor inputs.
    data class Advice(
        private val action: Action?,
        private val reason: String?,
        private val previousKilograms: Double?,
        private val suggestedKilograms: Double?,
        private val options: List<String>?,
    ) {
        fun action(): Action? = action

        fun reason(): String? = reason

        fun previousKilograms(): Double? = previousKilograms

        fun suggestedKilograms(): Double? = suggestedKilograms

        fun options(): List<String>? = options

        override fun toString(): String =
            "Advice[action=$action, reason=$reason, previousKilograms=$previousKilograms, suggestedKilograms=$suggestedKilograms, options=$options]"
    }

    /**
     * 0.33: [guide] is what an active goal adds. It can make a step up wait, never create a load.
     */
    @JvmStatic
    fun review(
        prescription: GymProgramme.Prescription,
        recorded: List<StrengthSession>,
        asOf: Instant,
        guide: StrengthGoalCoaching.Guide?,
    ): Advice {
        val history = ConditioningAnalytics.strengthOnly(recorded)
        if (guide == null) return review(prescription, history, asOf)
        val seconds = prescription.seconds()
        val counts =
            seconds?.let { it..it } ?: prescription.minimumReps()..prescription.maximumReps()
        val evidence =
            if (counts.first <= 0) null
            else
                guide.evidence(
                    prescription.exerciseId(),
                    counts,
                    prescription.maximumRpe(),
                    seconds != null,
                    history,
                )
        val result = review(prescription, evidence?.sessions ?: history, asOf)
        if (evidence?.unclear == true && result.action() == Action.REDUCE_OR_SIMPLIFY)
            return advice(Action.HOLD, UNCLEAR, result.previousKilograms(), null)
        val hold = guide.hold
        return if (hold == null || result.action() != Action.CONSIDER_INCREASE) result
        else
            advice(
                Action.HOLD,
                "$hold Your recent sets would otherwise support a step up, so keep the current load for now.",
                result.previousKilograms(),
                null,
            )
    }

    @JvmStatic
    fun review(
        prescription: GymProgramme.Prescription,
        recorded: List<StrengthSession>,
        asOf: Instant,
    ): Advice {
        val history = ConditioningAnalytics.strengthOnly(recorded)
        val earliest =
            Instants.ofEpochSecond(
                asOf.getEpochSecond() - 28L * 24 * 60 * 60,
                asOf.getNano().toLong(),
            )
        val recent =
            history.filter { !it.startedAt().isBefore(earliest) && !it.startedAt().isAfter(asOf) }
        val anyWorkingEvidence =
            history.any { s ->
                s.exercises().any { e ->
                    e.exercise().id() == prescription.exerciseId() &&
                        e.sets().any { comparable(e.exercise(), it) }
                }
            }
        val result = review(prescription, recent)
        if (result.action() == Action.GATHER_EVIDENCE && anyWorkingEvidence)
            return advice(
                Action.HOLD,
                "Recent comparable strength evidence is needed before increasing the load. Older or future-dated sessions do not count as recent evidence.",
                null,
                null,
            )
        return result
    }

    @JvmStatic
    fun review(prescription: GymProgramme.Prescription, history: List<StrengthSession>): Advice {
        val sessions =
            ConditioningAnalytics.strengthOnly(history)
                .sortedWith(
                    compareByDescending<StrengthSession> { it.startedAt() }.thenBy { it.id() }
                )
        val observations = mutableListOf<List<StrengthSession.SetEntry>>()
        var configuration: Any? = null
        for (session in sessions) {
            val sets = mutableListOf<StrengthSession.SetEntry>()
            for (block in session.exercises()) if (
                block.exercise().id() == prescription.exerciseId()
            )
                for (set in block.sets()) if (
                    comparable(block.exercise(), set) &&
                        (observations.isEmpty() && sets.isEmpty() ||
                            setup(set) == configuration)
                ) {
                    if (observations.isEmpty() && sets.isEmpty())
                        configuration = setup(set)
                    sets.add(set)
                }
            if (sets.isNotEmpty()) {
                observations.add(sets)
                if (observations.size == UNRECORDED_EFFORT_SESSIONS) break
            }
        }
        if (observations.isEmpty())
            return advice(
                Action.GATHER_EVIDENCE,
                "Record working sets first. No load has been inferred.",
                null,
                null,
            )
        val latest = observations[0]
        val load = latest[0].kilograms()
        if (latest.size < prescription.sets())
            return advice(
                Action.HOLD,
                "The latest session had fewer working sets than prescribed. Hold the load and review how the session felt.",
                load,
                null,
            )
        if (
            latest.any { s ->
                s.coachingRpe()?.let { it > prescription.maximumRpe() + .5 } == true ||
                    s.reps() > 0 && s.reps() < prescription.minimumReps()
            }
        )
            return advice(
                Action.REDUCE_OR_SIMPLIFY,
                "Recent working sets were harder or shorter than the intended range. Consider less load or fewer sets.",
                load,
                null,
            )
        if (observations.size < 2)
            return advice(
                Action.HOLD,
                "One completed session is useful evidence; repeat before considering progression.",
                load,
                null,
            )
        if (prescription.minimumReps() == 0)
            return advice(
                Action.HOLD,
                "Timed and distance work progresses by a few seconds or metres at a time, once every set is completed at the intended effort; keep the current prescription until then.",
                load,
                null,
            )
        fun topOfRange(sets: List<StrengthSession.SetEntry>, effortRequired: Boolean): Boolean =
            sets.size >= prescription.sets() &&
                sets.all { s ->
                    s.reps() >= prescription.maximumReps() &&
                        s.kilograms() == load &&
                        (s.coachingRpe()?.let { it <= prescription.maximumRpe() }
                            ?: !effortRequired)
                }
        val withEffort =
            observations.size >= RECORDED_EFFORT_SESSIONS &&
                observations.take(RECORDED_EFFORT_SESSIONS).all {
                    topOfRange(it, effortRequired = true)
                }
        // F25-23: without recorded effort, ask for more evidence (three sessions, not two) and
        // say plainly that the suggestion rests on repetitions and load only.
        val withoutEffort =
            !withEffort &&
                observations.size == UNRECORDED_EFFORT_SESSIONS &&
                observations.all { topOfRange(it, effortRequired = false) }
        if (withEffort || withoutEffort) {
            val basis =
                if (withEffort)
                    "Two recorded sessions reached the top of the rep range at the intended effort and the same load."
                else
                    "Effort was not recorded. Three sessions in a row reached the top of the rep range at the same load, so this rests on repetitions and load only. Keep the load if those sets felt hard."
            // CONSIDER_INCREASE always means an optional load increase; repetition or variation
            // progression keeps the load, so it is HOLD with the next step in its reason.
            if (load <= 0 && Bands.resists(prescription.exerciseId()))
                return advice(
                    Action.HOLD,
                    "$basis ${Bands.harder(prescription.exerciseId(), latest[0].setting())} This is an option, not a requirement.",
                    load,
                    null,
                )
            if (load <= 0)
                return advice(
                    Action.HOLD,
                    "$basis Without external load, progress with a slightly harder variation, a slower lowering phase or one or two more repetitions per set. This is an option, not a requirement.",
                    load,
                    null,
                )
            // 0.28 PA26-027: the next load is the equipment's real step, not a percentage that
            // rounds back to the same weight. When that step is a large jump for a light load
            // (for example 2 kg to 4 kg), repetitions are built first instead.
            val total =
                latest[0].loadBasis() == ExerciseConventions.Load.TOTAL ||
                    latest[0].loadBasis() == null &&
                        ExerciseMetadataCatalog.find(prescription.exerciseId())
                            ?.equipment()
                            ?.alternatives()
                            ?.none {
                                ExerciseMetadata.Equipment.DUMBBELLS in it ||
                                    ExerciseMetadata.Equipment.KETTLEBELLS in it
                            } != false
            val step =
                org.racedaydreams.domain.preparation.WarmUpSetPlanner.progressionStepKg(
                    prescription.exerciseId(),
                    total,
                )
            val next = floor((load + step) * 2 + .5).toLong() / 2.0
            if (next > 1500)
                return advice(
                    Action.HOLD,
                    "Keep the current load; it is already at the logging limit.",
                    load,
                    null,
                )
            // 0.28 owner review: the repetition buffer is a step, not a dead end. Once the same
            // qualifying sessions also reached the extra repetitions on every set, a controlled
            // trial of the next weight at the bottom of the range is offered.
            val bufferReps = prescription.maximumReps() + REPETITION_BUFFER
            val bufferEarned =
                step / load > MAX_RELATIVE_STEP &&
                    (if (withEffort) observations.take(RECORDED_EFFORT_SESSIONS) else observations)
                        .all { sets -> sets.all { it.reps() >= bufferReps } }
            if (bufferEarned)
                return advice(
                    Action.CONSIDER_INCREASE,
                    "$basis Every set also reached $bufferReps repetitions, so a trial of the next available weight, ${format(next)} kg, is reasonable: aim for ${prescription.minimumReps()} repetitions per set. If the first set is harder than RPE ${prescription.maximumRpe()}, go back to ${format(load)} kg. It is an option, not a requirement.",
                    load,
                    next,
                )
            if (step / load > MAX_RELATIVE_STEP)
                return advice(
                    Action.HOLD,
                    "$basis The next available weight, about ${format(next)} kg, is a large jump from ${format(load)} kg, so build repetitions first: aim for ${prescription.maximumReps() + REPETITION_BUFFER} repetitions on every set, or add one set, before moving up.",
                    load,
                    null,
                )
            return advice(
                Action.CONSIDER_INCREASE,
                "$basis The next realistic step is ${format(next)} kg (about ${format(step)} kg more for this equipment). It is an option, not a requirement.",
                load,
                next,
            )
        }
        val recordedEffort = latest.all { it.coachingRpe() != null }
        return advice(
            Action.HOLD,
            if (recordedEffort)
                "Effort was recorded. Keep ${if (load > 0) "${format(load)} kg" else "this variation"} until every set reaches ${prescription.maximumReps()} repetitions at RPE ${prescription.maximumRpe()} or easier in ${RECORDED_EFFORT_SESSIONS} sessions."
            else
                "Current evidence supports repeating the load; missing effort is not assumed to be easy. Recording effort lets progression be considered after two sessions instead of three.",
            load,
            null,
        )
    }

    /** 0.33: a goal's lighter-count day and a miss look the same without recorded effort. */
    internal const val UNCLEAR =
        "Your latest workout had fewer repetitions and no effort was recorded, so keep the weight. Recording effort shows whether it was a planned shorter set or a hard one."

    /** Above this share of the current load, the next weight is too big a jump (0.28 PA26-027). */
    private const val MAX_RELATIVE_STEP = 0.15

    /** Repetitions beyond the range that earn a trial of a large equipment step. */
    const val REPETITION_BUFFER = 2

    private fun format(kg: Double): String =
        if (kg == floor(kg)) kg.toLong().toString() else kg.toString()

    /**
     * 0.25 Part 8G (F25-23): the one evidence rule shared by programme prescriptions and saved
     * workout targets. A working set counts when it is not a warm-up, not a drop-set stage (a
     * deliberately lighter continuation), has no band or machine setting label (whose kilograms
     * mean nothing) and belongs to an exercise that counts towards strength analytics. Evidence is
     * also kept to one equipment configuration, the latest one recorded.
     */
    @JvmStatic
    fun evidence(exercise: StrengthExercise, set: StrengthSession.SetEntry): Boolean =
        !set.warmUp() &&
            !set.dropSet() &&
            set.setting() == null &&
            // 0.41: a helped set says nothing about the exercise without help.
            set.measures()?.assistance == null &&
            ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())

    /**
     * 0.41: a set with a named band is evidence for that band only. The name is never a weight, and
     * records still leave it out.
     */
    internal fun comparable(exercise: StrengthExercise, set: StrengthSession.SetEntry): Boolean =
        evidence(exercise, set) ||
            Bands.resists(exercise.id()) &&
                Bands.name(set) != null &&
                !set.warmUp() &&
                !set.dropSet() &&
                set.measures()?.assistance == null &&
                ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())

    /** Sets are compared only when they used the same equipment and the same band. */
    internal fun setup(set: StrengthSession.SetEntry): Any = set.configuration() to Bands.name(set)

    /** Sessions needed when effort was recorded; one session never establishes progression. */
    const val RECORDED_EFFORT_SESSIONS = 2

    /** Sessions needed when effort was not recorded: missing effort is never read as easy. */
    const val UNRECORDED_EFFORT_SESSIONS = 3

    private fun advice(action: Action, reason: String, prior: Double?, suggested: Double?): Advice =
        Advice(
            action,
            reason,
            prior,
            suggested,
            if (action == Action.CONSIDER_INCREASE)
                Immutable.list("Keep current load", "Try a small increase")
            else Immutable.list("Keep current prescription", "Use a lighter or simpler option"),
        )
}
