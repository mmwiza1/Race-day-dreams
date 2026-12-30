package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise

/** Presentation only: no progression calculations, inferred actuals or RPE-to-RIR conversions. */
object StrengthPrescriptionText {
    @JvmStatic
    fun instructions(slot: GymWorkoutDefinition.Slot): List<String> {
        val target =
            slot.target()
                ?: return Immutable.list(
                    "Choose your own task for this exercise. It has no set or effort target."
                )
        val lines = mutableListOf<String>()
        val task =
            if (target.ladder().isNotEmpty()) "a ladder: ${ladder(target)} repetitions"
            else if (target.calories() != null) "${target.calories()} machine calories"
            else if (target.mostInSeconds() != null)
                "as many good repetitions as possible in ${duration(target.mostInSeconds()!!.toLong())}"
            else if (target.minimumReps() != null)
                range(target.minimumReps()!!.toDouble(), target.maximumReps()!!.toDouble()) +
                    (if (target.maximumReps() == 1) " repetition" else " repetitions")
            else if (target.seconds() != null) duration(target.seconds()!!)
            else number(target.metres()!!) + " metres" + distanceQualifier(slot.exercise().id())
        lines.add(
            "Complete ${target.sets()}${if(target.sets()==1) " set of " else " sets of "}$task."
        )
        target.withinSeconds()?.let {
            lines.add(
                "Finish within ${duration(it.toLong())}, as quickly as good form allows. Stop at the time if any is left."
            )
        }
        target.restSeconds()?.let {
            lines.add(
                if (it == 0) "No rest is set between sets."
                else "Rest for ${duration(it.toLong())} between sets."
            )
        }
        target.effort()?.let { effort ->
            if (effort.scale() == GymWorkoutDefinition.EffortScale.RIR)
                lines.add(
                    "Finish each set with ${range(effort.minimum(),effort.maximum())} repetitions left before failure."
                )
            else {
                val low = effortWord(effort.minimum())
                val high = effortWord(effort.maximum())
                lines.add(
                    "Aim for ${if(low==high) low else "$low to $high"} perceived effort. Use how hard the set feels to guide your effort."
                )
            }
        }
        if (
            slot.exercise().mode() == StrengthExercise.Mode.BODYWEIGHT &&
                slot.exercise().id() != "rowing-machine"
        )
            lines.add("Use your body weight, without added weight.")
        return Immutable.copyList(lines)
    }

    /**
     * The short supporting facts shown beside a sets × reps badge ("Rest 1 min 30 s", "Moderate to
     * hard effort", "Body weight"). The full sentences from [instructions] stay available behind
     * the card's training details; this only shortens what is always visible.
     */
    @JvmStatic
    fun supportingFacts(slot: GymWorkoutDefinition.Slot): List<String> {
        val target = slot.target() ?: return Immutable.list()
        val facts = mutableListOf<String>()
        target.restSeconds()?.let {
            facts.add(if (it == 0) "No rest" else "Rest ${shortDuration(it.toLong())}")
        }
        target.effort()?.let { effort ->
            facts.add(
                if (effort.scale() == GymWorkoutDefinition.EffortScale.RIR)
                    "${range(effort.minimum(), effort.maximum())} reps in reserve"
                else {
                    val low = effortWord(effort.minimum())
                    val high = effortWord(effort.maximum())
                    (if (low == high) low else "$low to $high").replaceFirstChar {
                        it.uppercase()
                    } + " effort"
                }
            )
        }
        if (
            slot.exercise().mode() == StrengthExercise.Mode.BODYWEIGHT &&
                slot.exercise().id() != "rowing-machine"
        )
            facts.add("Body weight")
        return Immutable.copyList(facts)
    }

    private fun shortDuration(seconds: Long): String {
        val minutes = seconds / 60
        val remainder = seconds % 60
        return when {
            minutes == 0L -> "$remainder s"
            remainder == 0L -> "$minutes min"
            else -> "$minutes min $remainder s"
        }
    }

    @JvmStatic
    fun effortDetails(effort: GymWorkoutDefinition.EffortRange?): String {
        if (effort == null) return "No effort target is specified."
        return if (effort.scale() == GymWorkoutDefinition.EffortScale.RPE)
            "RPE (rating of perceived effort): ${range(effort.minimum(),effort.maximum())} out of 10. This describes how hard the set feels."
        else
            "RIR (repetitions in reserve): ${range(effort.minimum(),effort.maximum())} repetitions left before failure. This counts repetitions, not perceived effort."
    }

    /** Weight reference text; loads are stored in kg and shown in [unit] (audit B-05). */
    @JvmStatic
    @JvmOverloads
    fun weight(
        slot: GymWorkoutDefinition.Slot,
        proposed: GymWorkoutDefinition.Target?,
        unit: MassUnit = MassUnit.KG,
    ): List<String> {
        if (
            !slot.exercise().measurement().usesLoad() ||
                slot.exercise().mode() == StrengthExercise.Mode.BODYWEIGHT
        )
            return Immutable.list("This exercise uses no added weight.")
        val lines = mutableListOf<String>()
        val current = slot.target()?.referenceLoadKg()
        val next = proposed?.referenceLoadKg()
        val label =
            if (slot.exercise().mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT)
                "added-weight reference"
            else "weight reference"
        lines.add(
            if (current == null) "Your current target has no $label."
            else "Your current $label is ${mass(current, unit)}."
        )
        if (next != null && current != null && number(next) == number(current))
            lines.add("Your $label is unchanged in this suggestion.")
        else if (next != null)
            lines.add(
                "The suggested new $label is ${mass(next, unit)}." +
                    if (current != null)
                        " That is ${difference(next, current, unit)} ${if(next>=current) "more" else "less"} than your current reference."
                    else ""
            )
        lines.add(
            "A reference is optional, not a weight you must lift or a recorded result. Choose a manageable weight and record what you actually do."
        )
        return Immutable.copyList(lines)
    }

    /** Display comparison only, never a recommendation or an inference from logged weights. */
    data class TargetComparison(
        private val key: String?,
        private val label: String?,
        private val currentValue: String?,
        private val proposedValue: String?,
        private val changed: Boolean,
    ) {
        fun key(): String? = key

        fun label(): String? = label

        fun currentValue(): String? = currentValue

        fun proposedValue(): String? = proposedValue

        fun changed(): Boolean = changed

        override fun toString(): String =
            "TargetComparison[key=$key, label=$label, currentValue=$currentValue, proposedValue=$proposedValue, changed=$changed]"
    }

    @JvmStatic
    @JvmOverloads
    fun comparisons(
        slot: GymWorkoutDefinition.Slot,
        proposed: GymWorkoutDefinition.Target?,
        unit: MassUnit = MassUnit.KG,
    ): List<TargetComparison> {
        val current = slot.target()
        val next = proposed ?: current
        if (current == null && next == null) return Immutable.list()
        val rows = mutableListOf<TargetComparison>()
        row(
            rows,
            "sets",
            "Sets",
            current?.sets()?.let { number(it.toDouble()) },
            next?.sets()?.let { number(it.toDouble()) },
        )
        if (current?.mostInSeconds() != null || next?.mostInSeconds() != null)
            row(
                rows,
                "most-in-time",
                "Most repetitions in",
                current?.mostInSeconds()?.let { duration(it.toLong()) },
                next?.mostInSeconds()?.let { duration(it.toLong()) },
            )
        if (current?.withinSeconds() != null || next?.withinSeconds() != null)
            row(
                rows,
                "within",
                "Finish within",
                current?.withinSeconds()?.let { duration(it.toLong()) },
                next?.withinSeconds()?.let { duration(it.toLong()) },
            )
        if (current?.minimumReps() != null || next?.minimumReps() != null)
            row(rows, "repetitions", "Repetitions", reps(current), reps(next))
        if (current?.seconds() != null || next?.seconds() != null)
            row(
                rows,
                "duration",
                "Time per set",
                current?.seconds()?.let { duration(it) },
                next?.seconds()?.let { duration(it) },
            )
        if (current?.metres() != null || next?.metres() != null)
            row(
                rows,
                "distance",
                "Distance per set",
                current?.metres()?.let {
                    "${number(it)} metres" + distanceQualifier(slot.exercise().id())
                },
                next?.metres()?.let {
                    "${number(it)} metres" + distanceQualifier(slot.exercise().id())
                },
            )
        row(
            rows,
            "effort",
            "Effort",
            compactEffort(current?.effort()),
            compactEffort(next?.effort()),
        )
        row(
            rows,
            "rest",
            "Rest",
            current?.restSeconds()?.let { duration(it.toLong()) },
            next?.restSeconds()?.let { duration(it.toLong()) },
        )
        if (current?.referenceLoadKg() != null || next?.referenceLoadKg() != null)
            row(
                rows,
                "weight-reference",
                if (slot.exercise().mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT)
                    "Added weight reference"
                else "Weight reference",
                current?.referenceLoadKg()?.let { mass(it, unit) },
                next?.referenceLoadKg()?.let { mass(it, unit) },
            )
        return Immutable.copyList(rows)
    }

    private fun row(
        rows: MutableList<TargetComparison>,
        key: String,
        label: String,
        current: String?,
        next: String?,
    ) {
        val before = current ?: "Not set"
        val after = next ?: "Not set"
        rows.add(TargetComparison(key, label, before, after, before != after))
    }

    /** Kilograms keep their exact decimal text; other units are rounded to 0.01. */
    private fun mass(kilograms: Double, unit: MassUnit): String =
        if (unit == MassUnit.KG) "${number(kilograms)} kg" else MassText.label(kilograms, unit)

    private fun difference(next: Double, current: Double, unit: MassUnit): String =
        if (unit == MassUnit.KG) "${prescriptionDifference(next, current)} kg"
        else MassText.label(kotlin.math.abs(next - current), unit)

    private fun reps(target: GymWorkoutDefinition.Target?): String? =
        target?.minimumReps()?.let { range(it.toDouble(), target.maximumReps()!!.toDouble()) }

    /** One short line for the exercise in focus, such as "Target 3 × 6–8 reps · RIR 2–3". */
    private fun distanceQualifier(exerciseId: String?): String =
        if (SetDetailsPolicy.distancePerDirection(exerciseId)) " per direction" else ""

    @JvmStatic
    @JvmOverloads
    fun compactTarget(target: GymWorkoutDefinition.Target, exerciseId: String? = null): String {
        val effort = compactEffort(target.effort())?.let { " · $it" } ?: ""
        if (target.ladder().isNotEmpty()) return "Target ladder ${ladder(target)} reps$effort"
        return "Target ${target.sets()} × ${task(target, exerciseId)}$effort"
    }

    /** 0.34: one effort of [target], without a number of sets: "10 reps", "30 seconds". */
    @JvmStatic
    @JvmOverloads
    fun task(target: GymWorkoutDefinition.Target, exerciseId: String? = null): String =
        when {
            target.ladder().isNotEmpty() -> "ladder of ${ladder(target)} reps"
            target.mostInSeconds() != null ->
                "most reps in ${duration(target.mostInSeconds()!!.toLong())}"
            target.minimumReps() != null -> "${reps(target)} reps"
            target.seconds() != null -> duration(target.seconds()!!)
            target.calories() != null -> "${target.calories()} calories"
            else -> number(target.metres()!!) + " m" + distanceQualifier(exerciseId)
        } + target.withinSeconds()?.let { " within ${duration(it.toLong())}" }.orEmpty()

    /** "10, 8, 6, 8, 10". */
    @JvmStatic
    fun ladder(target: GymWorkoutDefinition.Target): String =
        target.ladder().joinToString(", ") { it.repetitions.toString() }

    @JvmStatic
    fun compactEffort(effort: GymWorkoutDefinition.EffortRange?): String? =
        effort?.let {
            if (it.scale() == GymWorkoutDefinition.EffortScale.RPE)
                "RPE ${range(it.minimum(),it.maximum())}/10"
            else "RIR ${range(it.minimum(),it.maximum())}"
        }

    @JvmStatic
    fun duration(seconds: Long): String {
        val minutes = seconds / 60
        val remainder = seconds % 60
        val m = "$minutes${if(minutes==1L) " minute" else " minutes"}"
        val s = "$remainder${if(remainder==1L) " second" else " seconds"}"
        return if (minutes == 0L) s else if (remainder == 0L) m else "$m and $s"
    }

    @JvmStatic
    fun effortDescription(value: Double): String =
        if (value.isFinite() && value >= 1 && value <= 10) effortWord(value)
        else "no effort target available"

    private fun effortWord(value: Double): String =
        when {
            value <= 2 -> "very light"
            value <= 4 -> "light"
            value <= 6 -> "moderate"
            value <= 7 -> "challenging"
            value <= 8 -> "hard"
            value < 10 -> "very hard"
            else -> "maximum"
        }

    private fun range(minimum: Double, maximum: Double): String =
        number(minimum) + if (minimum == maximum) "" else "–${number(maximum)}"

    @JvmStatic fun number(value: Double): String = prescriptionNumber(value)
}

/** Platform decimal text only; never used to derive a target, working load or actual result. */
internal expect fun prescriptionNumber(value: Double): String

internal expect fun prescriptionDifference(next: Double, current: Double): String
