package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.LocalDate

/**
 * Performance history of one exercise, adapted to how it is logged (0.25 Part 8F.4).
 *
 * Built from the shared [StrengthAnalyticsEngine.Snapshot], so its records and volume are the
 * figures every other screen shows. A history is split into **variants** that are never compared
 * with each other: equipment configurations ([ExerciseConfigurations]), and for exercises without
 * configurations the load meaning (each weight, whole load, or "as recorded" before 0.24). A set
 * without a recorded configuration stays in its own "not recorded" variant and is never assigned to
 * a named configuration.
 *
 * What is shown depends on the [Profile]: load and repetitions for weighted lifts, repetitions for
 * bodyweight work, time for holds, distance for carries, labels for machine and band settings
 * (never kilograms) and a plain session history for mobility, which has no strength records.
 */
object ExerciseAnalytics {
    enum class Profile {
        LOAD,
        ADDED_LOAD,
        BODYWEIGHT,
        TIMED,
        DISTANCE,
        MOBILITY,
    }

    data class Variant(
        val id: String,
        val label: String,
        val configuration: String?,
        /** True for sets whose load meaning is unknown (mostly before 0.24). */
        val asRecorded: Boolean,
        val workingSets: Int,
    )

    /** One workout's sets of the exercise in the selected variant. */
    data class Session(
        val workoutId: String,
        val date: LocalDate,
        val workingSets: Int,
        val dropStages: Int,
        /** Repetitions as entered over working sets (per side when logged per side). */
        val repetitions: Int,
        /** Heaviest load of a full working set, kg as entered; null when none was loaded. */
        val topLoadKg: Double?,
        val topLoadReps: Int?,
        /** Best Epley estimate of an eligible working set; null when no set qualifies. */
        val estimateKg: Double?,
        /** Most repetitions in one working set. */
        val bestReps: Int?,
        val longestSeconds: Long?,
        val longestMetres: Double?,
        /** Comparable external load moved; null when the load meaning is unknown or not loaded. */
        val volumeKg: Double?,
        val settings: List<String>,
        val sets: List<StrengthSession.SetEntry>,
    )

    data class RepRecord(
        val repetitions: Int,
        val loadKg: Double,
        val date: LocalDate?,
        val workoutId: String?,
    )

    class Model(
        val exerciseId: String,
        val name: String,
        val profile: Profile,
        /** How sets are counted and loaded, in plain words. */
        val conventions: List<String>,
        val variants: List<Variant>,
        val selected: Variant?,
        /** Current best of each headline record in the variant (actual performances only). */
        val best: List<StrengthRecords.Point>,
        /** Best estimated one-repetition maximum; always labelled as an estimate. */
        val bestEstimate: StrengthRecords.Point?,
        /** Heaviest load for each repetition count actually performed. */
        val repRecords: List<RepRecord>,
        /** New PBs in the variant, oldest first. */
        val improvements: List<StrengthAchievements.Achievement>,
        /** Workouts in the variant, oldest first. */
        val sessions: List<Session>,
        /** Workouts that included the exercise (all variants). */
        val workouts: Int,
        val workoutsLast12Weeks: Int,
        val firstDate: LocalDate?,
        val lastDate: LocalDate?,
        val volumeKg: StrengthAnalyticsEngine.Metric<Double>,
        val relative: StrengthAnalyticsEngine.Metric<Double>,
        val settingLabels: List<String>,
        val limitations: List<String>,
    ) {
        fun hasHistory(): Boolean = workouts > 0
    }

    private const val NOT_RECORDED = "not-recorded"

    /** 0.41: each kind of help is its own view, never mixed with the exercise without help. */
    private const val HELP = "help "

    private fun variantOf(fact: StrengthSetFacts.SetFact): Triple<String, String?, Boolean> {
        val id = fact.exercise.id()
        if (ExerciseConfigurations.of(id).isNotEmpty()) {
            val found = ExerciseConfigurations.find(id, fact.configuration)
            return Triple(
                found?.id ?: NOT_RECORDED,
                ExerciseConfigurations.stored(id, found?.id),
                false,
            )
        }
        fact.set.measures()?.assistance?.let {
            return Triple(HELP + it.identity().words(), null, false)
        }
        return when (fact.loadBasis) {
            StrengthSetFacts.LoadBasis.AS_RECORDED -> Triple("as-recorded", null, true)
            StrengthSetFacts.LoadBasis.EACH_IMPLEMENT -> Triple("each", null, false)
            else -> Triple("whole", null, false)
        }
    }

    private fun label(exerciseId: String, variant: String): String =
        when (variant) {
            NOT_RECORDED -> "Configuration not recorded"
            "as-recorded" -> "Before 0.24 (as recorded)"
            "each" ->
                if (StrengthSetFacts.implementsPerRepetition(exerciseId, null) == 2) "Each weight"
                else "One weight"
            "whole" ->
                if (ExerciseMeasurements.canBeAssisted(exerciseId)) "Without help" else "Whole load"
            else ->
                if (variant.startsWith(HELP))
                    variant.removePrefix(HELP).replaceFirstChar { it.uppercase() }
                else ExerciseConfigurations.find(exerciseId, variant)?.label ?: variant
        }

    private fun matches(key: StrengthRecords.Key, variant: Variant): Boolean {
        if (
            variant.configuration != null ||
                variant.id == NOT_RECORDED ||
                ExerciseConfigurations.of(key.exerciseId()).any { it.id == variant.id }
        )
            return key.configuration() == variant.configuration
        val help = key.assistance()?.let { HELP + it.words() }
        if (help != null || variant.id.startsWith(HELP)) return help == variant.id
        return when (variant.id) {
            "as-recorded" -> key.loadBasis() == StrengthSetFacts.LoadBasis.AS_RECORDED
            "each" -> key.loadBasis() == StrengthSetFacts.LoadBasis.EACH_IMPLEMENT
            else -> key.loadBasis() == null
        }
    }

    private fun profile(exercise: StrengthExercise): Profile {
        val measurement = exercise.measurement()
        return when {
            !ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id()) -> Profile.MOBILITY
            measurement.usesDistance() -> Profile.DISTANCE
            measurement.usesDuration() -> Profile.TIMED
            exercise.mode() == StrengthExercise.Mode.BODYWEIGHT ||
                measurement == StrengthExercise.MeasurementProfile.REPS_ONLY -> Profile.BODYWEIGHT
            exercise.mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT -> Profile.ADDED_LOAD
            else -> Profile.LOAD
        }
    }

    private fun conventions(exercise: StrengthExercise, variant: Variant?): List<String> {
        val id = exercise.id()
        val out = mutableListOf<String>()
        when (ExerciseConventions.count(id)) {
            ExerciseConventions.Count.EACH_SIDE ->
                out += "Repetitions are entered for each side; both sides count as completed work."
            ExerciseConventions.Count.EACH_DIRECTION ->
                out += "Repetitions are entered for each direction."
            else -> {}
        }
        if (exercise.measurement().usesLoad()) {
            val configuration =
                variant?.let { shown ->
                    ExerciseConfigurations.of(id).firstOrNull { it.id == shown.id }
                }
            out +=
                when {
                    variant?.asRecorded == true ->
                        "These sets were saved before 0.24 without saying whether the weight was one implement or the total, so they are shown as entered and kept out of comparable volume."
                    configuration?.load == ExerciseConventions.Load.TOTAL ->
                        "Weight is the total load."
                    configuration != null && configuration.implements == 2 ->
                        "Weight is entered per implement; two are lifted each repetition."
                    configuration != null -> "Weight is the single implement you hold."
                    variant?.id == "each" ->
                        if (StrengthSetFacts.implementsPerRepetition(id, null) == 2)
                            "Weight is entered per dumbbell or kettlebell; volume counts both."
                        else "Weight is the single dumbbell or kettlebell used each repetition."
                    variant?.id == NOT_RECORDED ->
                        "The equipment configuration was not recorded, so these sets are not compared with a named configuration."
                    else -> "Weight is the whole external load."
                }
        }
        if (exercise.mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT)
            out += "Weight is added load only; body weight is not included."
        return out
    }

    @JvmStatic
    fun build(
        snapshot: StrengthAnalyticsEngine.Snapshot,
        exerciseId: String,
        exercise: StrengthExercise,
        variantId: String?,
        today: LocalDate,
    ): Model {
        val ids = ExerciseCatalog.historyIdsOf(exerciseId)
        val facts = snapshot.facts.filter { it.exercise.id() in ids && !it.set.warmUp() }
        val profile = profile(exercise)
        val grouped = linkedMapOf<String, MutableList<StrengthSetFacts.SetFact>>()
        val configurations = mutableMapOf<String, String?>()
        val recorded = mutableMapOf<String, Boolean>()
        for (fact in facts) {
            val (id, configuration, asRecorded) =
                if (profile == Profile.MOBILITY) Triple("all", null, false) else variantOf(fact)
            grouped.getOrPut(id) { mutableListOf() } += fact
            configurations[id] = configuration
            recorded[id] = asRecorded
        }
        val order = ExerciseConfigurations.of(exerciseId).map { it.id }
        val variants =
            grouped
                .map { (id, rows) ->
                    Variant(
                        id,
                        if (profile == Profile.MOBILITY) "All sessions" else label(exerciseId, id),
                        configurations[id],
                        recorded[id] == true,
                        rows.count { it.working },
                    )
                }
                .sortedWith(
                    compareBy<Variant> { it.asRecorded || it.id == NOT_RECORDED }
                        .thenBy { it.id.startsWith(HELP) }
                        .thenBy {
                            order.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i }
                        }
                        .thenByDescending { it.workingSets }
                )
        val selected =
            variants.firstOrNull { it.id == variantId }
                ?: variants.firstOrNull { !it.asRecorded && it.id != NOT_RECORDED }
                ?: variants.firstOrNull()
        val rows = selected?.let { grouped.getValue(it.id) }.orEmpty()

        val points =
            if (profile == Profile.MOBILITY || selected == null) emptyList()
            else
                ids.flatMap { snapshot.history(it) }
                    // Legacy twin records join the visible exercise's record identity.
                    .map { it.copy(key = it.key()?.copy(exerciseId = exerciseId)) }
                    .filter { point -> point.key()?.let { matches(it, selected) } == true }
        val best =
            StrengthRecords.best(points).filter {
                StrengthRecords.headline(it.key()?.kind()) && !it.estimated()
            }
        val bestEstimate =
            StrengthRecords.best(points.filter { it.estimated() }).maxByOrNull { it.value() }
        val repRecords =
            StrengthRecords.best(
                    points.filter {
                        it.key()?.kind() == StrengthRecords.Kind.EXACT_REPETITIONS_LOAD
                    }
                )
                .map {
                    RepRecord(it.key()!!.repetitions()!!, it.value(), it.date(), it.workoutId())
                }
                .groupBy { it.repetitions }
                .map { (_, list) -> list.maxBy { it.loadKg } }
                .sortedBy { it.repetitions }

        val sessions =
            rows
                .groupBy { it.session.id() }
                .map { (workoutId, sets) ->
                    // An effort in a circuit or interval is still this exercise's performance.
                    val working =
                        sets.filter {
                            it.working ||
                                it.conditioning && it.recordEligible && it.set.countsAsWorkingSet()
                        }
                    val loaded = working.filter { it.set.kilograms() > 0.0 }
                    val top =
                        loaded.maxWithOrNull(
                            compareBy<StrengthSetFacts.SetFact> { it.set.kilograms() }
                                .thenBy { it.set.reps() }
                        )
                    val estimate =
                        if (selected?.asRecorded == true) null
                        else
                            working
                                .filter { it.recordEligible }
                                .mapNotNull {
                                    StrengthRecordPolicy.estimatedOneRepMax(it.exercise, it.set)
                                }
                                .maxOrNull()
                    val known =
                        sets.filter {
                            it.externalLoadKg != null &&
                                it.loadBasis != StrengthSetFacts.LoadBasis.AS_RECORDED
                        }
                    Session(
                        workoutId,
                        snapshot.dateOf(workoutId)!!,
                        working.size,
                        sets.count { it.dropStage },
                        working.sumOf { it.set.reps() },
                        top?.set?.kilograms(),
                        top?.set?.reps(),
                        estimate,
                        working.maxOfOrNull { it.set.reps() }?.takeIf { it > 0 },
                        working.mapNotNull { it.set.durationSeconds() }.maxOrNull(),
                        working.mapNotNull { it.set.distanceMetres() }.maxOrNull(),
                        known.takeIf { it.isNotEmpty() }?.sumOf { it.externalLoadKg!! },
                        sets.mapNotNull { it.set.setting() }.distinct(),
                        sets.map { it.set },
                    )
                }
                .sortedBy { it.date.toEpochDay() }

        val allWorkouts = facts.map { it.session.id() }.distinct()
        val recentStart = today.minusDays(83)
        val dates = allWorkouts.mapNotNull { snapshot.dateOf(it) }
        val knownVolume = sessions.mapNotNull { it.volumeKg }
        val limitations = buildList {
            if (profile == Profile.MOBILITY)
                add(
                    "Stretching and mobility have no strength records or volume. A longer hold is not necessarily better mobility."
                )
            if (facts.any { it.set.setting() != null } && exercise.measurement().usesLoad().not())
                add(
                    "Machine and band settings are labels for your own equipment. They are not kilograms and are not compared across machines."
                )
            if (exercise.measurement().usesLoad() && facts.any { it.set.setting() != null })
                add("Settings are shown as labels; only entered kilograms count as load.")
            if (selected?.asRecorded == true)
                add("Sets saved before 0.24 are shown as entered and have no estimates.")
            if (profile == Profile.LOAD && bestEstimate == null && sessions.isNotEmpty())
                add(
                    "No estimated maximum: estimates need an eligible exercise and a working set of 2–10 repetitions with a known load."
                )
        }

        return Model(
            exerciseId,
            exercise.name(),
            profile,
            conventions(exercise, selected),
            variants,
            selected,
            best,
            bestEstimate,
            repRecords,
            StrengthAchievements.all(points),
            sessions,
            allWorkouts.size,
            dates.count { it.toEpochDay() >= recentStart.toEpochDay() },
            dates.minByOrNull { it.toEpochDay() },
            dates.maxByOrNull { it.toEpochDay() },
            if (knownVolume.isEmpty())
                StrengthAnalyticsEngine.Metric.unavailable(
                    if (profile == Profile.LOAD || profile == Profile.ADDED_LOAD)
                        "No weighted sets with a known load meaning."
                    else "Not a weighted exercise; volume is not calculated."
                )
            else StrengthAnalyticsEngine.Metric.of(knownVolume.sum()),
            if (profile == Profile.LOAD && selected?.id == "whole")
                snapshot.bodyweightRelative(exerciseId)
            else
                StrengthAnalyticsEngine.Metric.unavailable(
                    "Relative strength uses whole-load lifts only."
                ),
            facts.mapNotNull { it.set.setting() }.distinct(),
            limitations,
        )
    }
}
