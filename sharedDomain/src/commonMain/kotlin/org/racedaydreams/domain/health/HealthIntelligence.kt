package org.racedaydreams.domain.health

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.coachingReadOnlyList
import org.racedaydreams.domain.time.*

/** Original source-specific personal context, never a medical or readiness score. */
object HealthIntelligence {
    enum class Metric {
        SLEEP_MINUTES,
        RESTING_HR,
        HRV_RMSSD,
        STEPS,
        /** Apple's method (0.32): never compared or combined with [HRV_RMSSD]. */
        HRV_SDNN;

        val variability: Boolean
            get() = this == HRV_RMSSD || this == HRV_SDNN
    }

    data class Observation(
        private val id: String?,
        private val metric: Metric?,
        private val date: LocalDate?,
        private val start: Instant?,
        private val end: Instant?,
        private val value: Double,
        private val source: String?,
        private val importedAt: Instant?,
    ) {
        init {
            if (
                id == null ||
                    metric == null ||
                    date == null ||
                    start == null ||
                    end == null ||
                    importedAt == null
            )
                throw NullPointerException()
            require(
                id.trim { it <= ' ' }.isNotEmpty() &&
                    source != null &&
                    source.trim { it <= ' ' }.isNotEmpty() &&
                    !end.isBefore(start) &&
                    value.isFinite() &&
                    value >= 0
            ) {
                "Invalid health observation"
            }
            require(!((metric == Metric.RESTING_HR || metric.variability) && value == 0.0)) {
                "Missing is not zero"
            }
        }

        fun id(): String = id!!

        fun metric(): Metric = metric!!

        fun date(): LocalDate = date!!

        fun start(): Instant = start!!

        fun end(): Instant = end!!

        fun value(): Double = value

        fun source(): String = source!!

        fun importedAt(): Instant = importedAt!!

        override fun toString(): String =
            "Observation[id=$id, metric=$metric, date=$date, start=$start, end=$end, value=$value, source=$source, importedAt=$importedAt]"
    }

    data class Trend(
        private val metric: Metric?,
        private val source: String?,
        private val recent: Double?,
        private val baseline: Double?,
        private val recentDays: Int,
        private val referenceDays: Int,
        private val interpretation: String?,
        private val limitation: String?,
    ) {
        fun metric(): Metric? = metric

        fun source(): String? = source

        fun recent(): Double? = recent

        fun baseline(): Double? = baseline

        fun recentDays(): Int = recentDays

        fun referenceDays(): Int = referenceDays

        fun interpretation(): String? = interpretation

        fun limitation(): String? = limitation

        override fun toString(): String =
            "Trend[metric=$metric, source=$source, recent=$recent, baseline=$baseline, recentDays=$recentDays, referenceDays=$referenceDays, interpretation=$interpretation, limitation=$limitation]"
    }

    /**
     * Latest source wins; the reference excludes the last 7 days and sources are never combined.
     */
    @JvmStatic
    fun evaluate(input: List<Observation>, today: LocalDate): List<Trend> {
        val out = mutableListOf<Trend>()
        for (metric in Metric.entries) {
            val rows =
                input
                    .filter {
                        it.metric() == metric &&
                            it.date().toEpochDay() <= today.toEpochDay() &&
                            it.date().toEpochDay() >= today.minusDays(34).toEpochDay()
                    }
                    .sortedWith(
                        compareByDescending<Observation> { it.start() }.thenBy { it.source() }
                    )
            if (rows.isEmpty()) {
                out.add(
                    Trend(
                        metric,
                        "Unavailable",
                        null,
                        null,
                        0,
                        0,
                        "Insufficient evidence",
                        "Optional data is missing.",
                    )
                )
                continue
            }
            // The newest source only: after a change of device, coaching waits for a new baseline.
            val source = rows.first().source()
            val recent = mutableListOf<Double>()
            val base = mutableListOf<Double>()
            for (row in days(rows, metric, source, today)) if (
                row.date().toEpochDay() >= today.minusDays(6).toEpochDay()
            )
                recent.add(row.value())
            else base.add(row.value())
            val r = PersonalRange.median(recent)
            val b = PersonalRange.median(base)
            val range = PersonalRange.of(base, noise(metric))
            val state =
                if (range == null || r == null || recent.size < PersonalRange.MINIMUM_RECENT)
                    "Insufficient evidence"
                else
                    when (range.standing(r)) {
                        PersonalRange.Standing.ABOVE -> "Above recent personal baseline"
                        PersonalRange.Standing.BELOW -> "Below recent personal baseline"
                        else -> "Within recent personal range"
                    }
            out.add(
                Trend(
                    metric,
                    source,
                    r,
                    b,
                    recent.size,
                    base.size,
                    state,
                    "Middle value of the last 7 days / preceding 28 days; at least 4 and 14 measured days required. Source changes are not combined. Supporting context, not diagnosis.",
                )
            )
        }
        return coachingReadOnlyList(out)
    }

    /** Differences smaller than this share of the usual value are ordinary variation. */
    internal fun noise(metric: Metric): Double =
        PersonalRange.noise(
            when (metric) {
                Metric.SLEEP_MINUTES -> HealthMeasure.SLEEP_MINUTES
                Metric.RESTING_HR -> HealthMeasure.RESTING_HR
                Metric.HRV_RMSSD -> HealthMeasure.HRV_RMSSD
                Metric.HRV_SDNN -> HealthMeasure.HRV_SDNN
                Metric.STEPS -> HealthMeasure.STEPS
            }
        )

    /** One value a day from one source in the last 35 days, oldest first; a night, not a nap. */
    internal fun days(
        input: List<Observation>,
        metric: Metric,
        source: String,
        today: LocalDate,
    ): List<Observation> {
        val days = mutableMapOf<LocalDate, Observation>()
        input
            .filter {
                it.metric() == metric &&
                    it.source() == source &&
                    it.date().toEpochDay() in today.minusDays(34).toEpochDay()..today.toEpochDay()
            }
            .sortedByDescending { it.start() }
            .forEach { row ->
                val old = days[row.date()]
                if (old == null || metric == Metric.SLEEP_MINUTES && row.value() > old.value())
                    days[row.date()] = row
            }
        return days.values.sortedBy { it.date().toEpochDay() }
    }
}
