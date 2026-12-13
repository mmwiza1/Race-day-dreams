package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.*

/** Recorded evidence only. Primary set shares are taxonomy, not measured biological stimulus. */
object StrengthVolume {
    data class ExerciseWeek(
        private val exercise: StrengthExercise?,
        private val workouts: Int,
        private val workingSets: Int,
        private val repetitions: Long,
        private val seconds: Long,
        private val metres: Double,
        private val loadRepetitions: Double?,
        private val dropStages: Int = 0,
        private val comparableExternalLoadKg: Double? = null,
        private val asRecordedLoadRepetitions: Double? = null,
    ) {
        fun exercise(): StrengthExercise? = exercise

        /** Drop-set stages recorded after a working set; not counted in [workingSets]. */
        fun dropStages(): Int = dropStages

        /**
         * External load moved, in kilograms, for sets whose load convention is known: the weight of
         * every implement used at once multiplied by completed repetitions (both sides counted for
         * per-side sets). Null when no set has a known convention. Drop stages are included because
         * they are completed work; warm-ups are not.
         */
        fun comparableExternalLoadKg(): Double? = comparableExternalLoadKg

        /**
         * Recorded weight × repetitions for sets whose load convention is unknown (mostly workouts
         * saved before 0.24). Kept separate because the recorded weight may mean one dumbbell or
         * the pair.
         */
        fun asRecordedLoadRepetitions(): Double? = asRecordedLoadRepetitions

        fun workouts(): Int = workouts

        fun workingSets(): Int = workingSets

        fun repetitions(): Long = repetitions

        fun seconds(): Long = seconds

        fun metres(): Double = metres

        fun loadRepetitions(): Double? = loadRepetitions

        override fun toString(): String =
            "ExerciseWeek[exercise=$exercise, workouts=$workouts, workingSets=$workingSets, repetitions=$repetitions, seconds=$seconds, metres=$metres, loadRepetitions=$loadRepetitions, dropStages=$dropStages, comparableExternalLoadKg=$comparableExternalLoadKg, asRecordedLoadRepetitions=$asRecordedLoadRepetitions]"
    }

    data class Week(
        private val monday: LocalDate?,
        private val workouts: Int,
        private val workingSets: Int,
        private val unclassifiedSets: Int,
        private var primarySetShares: Map<ExerciseMetadata.BodyArea, Double?>?,
        private var secondaryExposures: Map<ExerciseMetadata.BodyArea, Int?>?,
        private var exercises: List<ExerciseWeek>?,
        private var directRegionSets: Map<MuscleRegion, Int> = emptyMap(),
        private var indirectRegionSets: Map<MuscleRegion, Int> = emptyMap(),
        private var directAreaSets: Map<ExerciseMetadata.BodyArea, Int> = emptyMap(),
        private val dropStages: Int = 0,
    ) {
        init {
            primarySetShares = enumMapSnapshot(primarySetShares ?: throw NullPointerException())
            secondaryExposures = enumMapSnapshot(secondaryExposures ?: throw NullPointerException())
            exercises = Immutable.copyList(exercises ?: throw NullPointerException())
            directRegionSets = enumMapSnapshot(directRegionSets)
            indirectRegionSets = enumMapSnapshot(indirectRegionSets)
            directAreaSets = enumMapSnapshot(directAreaSets)
        }

        /**
         * 0.25 decision 3.5: each working set counts in full for every muscle region it trains
         * directly. These counts overlap, so they must never be added together to get total sets;
         * [workingSets] is the total.
         */
        fun directRegionSets(): Map<MuscleRegion, Int> = directRegionSets

        /**
         * Working sets in which a region was involved indirectly. Not equivalent to direct sets.
         */
        fun indirectRegionSets(): Map<MuscleRegion, Int> = indirectRegionSets

        /**
         * Full direct set counts grouped by the coaching body areas of the directly trained
         * regions.
         */
        fun directAreaSets(): Map<ExerciseMetadata.BodyArea, Int> = directAreaSets

        /** Drop-set stages this week. Completed work, but not extra working sets. */
        fun dropStages(): Int = dropStages

        fun monday(): LocalDate? = monday

        fun workouts(): Int = workouts

        fun workingSets(): Int = workingSets

        fun unclassifiedSets(): Int = unclassifiedSets

        fun primarySetShares(): Map<ExerciseMetadata.BodyArea, Double?> = primarySetShares!!

        fun secondaryExposures(): Map<ExerciseMetadata.BodyArea, Int?> = secondaryExposures!!

        fun exercises(): List<ExerciseWeek> = exercises!!

        override fun toString(): String =
            "Week[monday=$monday, workouts=$workouts, workingSets=$workingSets, unclassifiedSets=$unclassifiedSets, primarySetShares=$primarySetShares, secondaryExposures=$secondaryExposures, exercises=$exercises]"
    }

    @JvmStatic
    fun attribution(): String =
        "One recorded working set is shared equally between its documented primary areas. Secondary involvement is shown separately as exposure, not added full sets. These are broad exercise classifications, not exact muscle stimulus or training stress. Warm-ups and drop-set stages are not counted as extra working sets. Unknown or changed exercise metadata remains unclassified."

    /**
     * How the direct and indirect region counts are made (0.25 decision 3.5), for the redesigned
     * dashboards.
     */
    @JvmStatic
    fun regionAttribution(): String =
        "Each working set counts once for every muscle it trains directly, so one set of a squat counts for the glutes and the quadriceps. Muscle counts overlap and are not added together; your total is the number of working sets. Muscles that only assist are shown separately and are not treated as directly trained. Stretches and mobility work are not counted. These are exercise classifications, not measured muscle activity."

    @JvmStatic
    fun weekly(
        sessions: List<StrengthSession>,
        firstWeek: LocalDate?,
        weeks: Int,
        asOf: Instant?,
    ): List<Week> {
        if (firstWeek == null) throw NullPointerException()
        if (asOf == null) throw NullPointerException()
        require(weeks in 1..2600) { "Choose 1–2600 weeks." }
        val first = firstWeek.minusDays((firstWeek.getDayOfWeek().getValue() - 1).toLong())
        val buckets = List(weeks) { mutableListOf<StrengthSession>() }
        val seen = mutableMapOf<String, StrengthSession>()
        for (session in sessions) {
            val previous = seen[session.id()]
            if (previous != null) {
                require(previous == session) { "Conflicting actual workout evidence." }
                continue
            }
            seen[session.id()] = session
            if (session.startedAt().isAfter(asOf)) continue
            val date = CalendarDates.atOffset(session.startedAt(), session.offset())
            val days = date.toEpochDay() - first.toEpochDay()
            if (days >= 0 && days < weeks * 7L) buckets[(days / 7).toInt()].add(session)
        }
        return Immutable.copyList(
            (0 until weeks).map { summarise(first.plusWeeks(it.toLong()), buckets[it]) }
        )
    }

    private fun summarise(monday: LocalDate, sessions: List<StrengthSession>): Week {
        val primary = mutableMapOf<ExerciseMetadata.BodyArea, Double>()
        val secondary = mutableMapOf<ExerciseMetadata.BodyArea, Int>()
        val directRegions = mutableMapOf<MuscleRegion, Int>()
        val indirectRegions = mutableMapOf<MuscleRegion, Int>()
        val directAreas = mutableMapOf<ExerciseMetadata.BodyArea, Int>()
        val exercises = linkedMapOf<StrengthExercise, Totals>()
        var working = 0
        var unknown = 0
        var stages = 0
        for (session in sessions) for (fact in StrengthSetFacts.facts(session)) {
            // Mobility and stretch sets are history, not strength volume (0.24 Part 7C).
            if (!fact.strength || fact.set.warmUp()) continue
            val exercise = fact.exercise
            val set = fact.set
            val totals = exercises.getOrPut(exercise) { Totals() }
            totals.sessions.add(session.id())
            totals.reps += set.reps()
            set.durationSeconds()?.let { totals.seconds += it }
            set.distanceMetres()?.let { totals.metres += it }
            val loadReps =
                exercise.mode() == StrengthExercise.Mode.WEIGHTED &&
                    exercise.measurement() == StrengthExercise.MeasurementProfile.LOAD_REPS
            if (loadReps) {
                totals.hasLoadReps = true
                totals.loadReps += set.kilograms() * set.reps()
                when {
                    fact.externalLoadKg != null &&
                        fact.loadBasis != StrengthSetFacts.LoadBasis.AS_RECORDED -> {
                        totals.hasComparable = true
                        totals.comparable += fact.externalLoadKg
                    }
                    fact.loadBasis == StrengthSetFacts.LoadBasis.AS_RECORDED -> {
                        totals.hasAsRecorded = true
                        totals.asRecorded += set.kilograms() * set.reps()
                    }
                }
            }
            if (fact.dropStage) {
                stages++
                totals.stages++
                continue
            }
            working++
            totals.sets++
            val canonical = ExerciseCatalog.definition(exercise.id())
            val metadata =
                if (canonical != null && ExerciseCatalog.recognises(exercise))
                    ExerciseMetadataCatalog.find(exercise.id())
                else null
            if (metadata == null || metadata.primaryAreas().isEmpty()) {
                unknown++
                continue
            }
            val share = 1.0 / metadata.primaryAreas().size
            for (area in metadata.primaryAreas()) primary[area] = (primary[area] ?: 0.0) + share
            for (area in metadata.secondaryAreas()) secondary[area] = (secondary[area] ?: 0) + 1
            val stimulus = TrainingClassification.find(exercise.id()) ?: continue
            for (region in stimulus.direct()) directRegions[region] =
                (directRegions[region] ?: 0) + 1
            for (region in stimulus.indirect() - stimulus.direct()) indirectRegions[region] =
                (indirectRegions[region] ?: 0) + 1
            for (area in stimulus.direct().mapNotNull { it.broadArea() }.toSet()) directAreas[
                area] = (directAreas[area] ?: 0) + 1
        }
        val rows =
            exercises
                .filter { it.value.sets > 0 || it.value.stages > 0 }
                .map { (exercise, totals) ->
                    ExerciseWeek(
                        exercise,
                        totals.sessions.size,
                        totals.sets,
                        totals.reps,
                        totals.seconds,
                        totals.metres,
                        if (totals.hasLoadReps) totals.loadReps else null,
                        totals.stages,
                        if (totals.hasComparable) totals.comparable else null,
                        if (totals.hasAsRecorded) totals.asRecorded else null,
                    )
                }
                .sortedWith(
                    compareBy<ExerciseWeek> { it.exercise()!!.name() }
                        .thenBy { it.exercise()!!.id() }
                )
        return Week(
            monday,
            sessions.size,
            working,
            unknown,
            primary,
            secondary,
            rows,
            directRegions,
            indirectRegions,
            directAreas,
            stages,
        )
    }

    private class Totals {
        var sets = 0
        var reps = 0L
        var seconds = 0L
        var metres = 0.0
        var loadReps = 0.0
        var hasLoadReps = false
        var stages = 0
        var comparable = 0.0
        var hasComparable = false
        var asRecorded = 0.0
        var hasAsRecorded = false
        val sessions = mutableSetOf<String>()
    }

    private fun <E : Enum<E>, V> enumMapSnapshot(values: Map<E, V>): Map<E, V> {
        for (key in values.keys) if (key == null) throw NullPointerException()
        return Immutable.copyMapRetainingNullValues(
            values.entries.sortedBy { it.key.ordinal }.associate { it.key to it.value }
        )
    }
}
