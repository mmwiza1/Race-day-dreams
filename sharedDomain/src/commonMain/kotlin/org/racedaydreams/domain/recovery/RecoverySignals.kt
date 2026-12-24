package org.racedaydreams.domain.recovery

import kotlin.math.abs
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.health.HealthIntelligence
import org.racedaydreams.domain.health.HealthIntelligence.Metric
import org.racedaydreams.domain.health.HealthIntelligence.Observation
import org.racedaydreams.domain.health.PersonalRange
import org.racedaydreams.domain.health.RecoveryCoaching
import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.CheckIn

/**
 * 0.32: what optional health readings may add to recovery coaching.
 *
 * A pattern counts only when it lasts: the middle value of the last 7 days is outside the person's
 * own usual range, at least [LASTING_DAYS] of the [LATEST_DAYS] newest recorded days are outside it
 * too, and the newest is at most [FRESH_DAYS] days old. One odd reading, a new device, a gap or
 * missing data gives no pattern. The result can only ask how the person feels and point to lighter
 * options they may choose. Nothing here raises training, changes a plan or names a condition.
 */
object RecoverySignals {
    enum class Pattern {
        SHORT_SLEEP,
        RESTING_HR_HIGH,
        VARIABILITY_LOW,
    }

    data class Finding(
        val pattern: Pattern,
        val source: String,
        val latest: Observation,
        val recent: Double,
        val usual: Double,
        val recentDays: Int,
    ) {
        val text: String
            get() =
                when (pattern) {
                    Pattern.SHORT_SLEEP ->
                        "Sleep has been about ${duration(recent)} a night, below your usual ${duration(usual)}."
                    Pattern.RESTING_HR_HIGH ->
                        "Resting heart rate has been about ${whole(recent)} bpm, above your usual ${whole(usual)} bpm."
                    Pattern.VARIABILITY_LOW ->
                        "Heart rate variability has been about ${whole(recent)} ms, below your usual ${whole(usual)} ms."
                } + " Recorded on $recentDays of the last 7 days."
    }

    /** What the person did, from their own log. */
    data class Load(
        val highRunning: Boolean = false,
        val repeatedHardEffort: Boolean = false,
        val heavyLowerBody: Boolean = false,
    )

    data class Insight(
        val findings: List<Finding>,
        val load: List<String>,
        /** Said as information; it never counts towards a suggestion. */
        val notes: List<String>,
        val askHowTheyFeel: Boolean,
    ) {
        val observations: List<String>
            get() = findings.map { it.text } + load

        fun key(today: LocalDate): String = "signals:$today"

        /**
         * Keeping the plan counts as long as a check-in does; then lasting signals may ask again.
         */
        fun kept(notes: Set<String>, today: LocalDate): Boolean =
            (0 until CheckIn.VALID_DAYS).any { key(today.minusDays(it)) in notes }
    }

    const val LASTING_DAYS = 3
    const val LATEST_DAYS = 5
    const val FRESH_DAYS = 2L

    const val UNCERTAINTY =
        "Many ordinary things cause this, and watches make mistakes. How you feel matters more."

    fun review(
        observations: List<Observation>,
        activities: List<ActivityRecord>,
        strength: List<StrengthSession>,
        now: Instant,
        today: LocalDate,
    ): Insight {
        val load = load(activities, strength, now, today)
        val valid =
            observations.filter {
                !it.start().isAfter(now) && !it.end().isAfter(now) && !it.importedAt().isAfter(now)
            }
        val trends = HealthIntelligence.evaluate(valid, today)
        val findings = trends.mapNotNull { finding(it, valid, today) }
        val lasting = findings.map { it.latest.metric() }.toSet()
        val context =
            RecoveryCoaching.evaluate(
                trends.filter { it.metric() in lasting },
                load.highRunning,
                load.repeatedHardEffort,
                load.heavyLowerBody,
            )
        return Insight(
            findings,
            listOfNotNull(
                "You have run more than usual in the last 7 days.".takeIf { load.highRunning },
                "Several recent sessions felt hard.".takeIf { load.repeatedHardEffort },
                "You recently did demanding lower-body strength work."
                    .takeIf { load.heavyLowerBody },
            ),
            listOfNotNull(
                "Your sleep times have varied more than usual."
                    .takeIf { irregularSleep(valid, today) }
            ),
            context.reviewSuggested(),
        )
    }

    /** Lasting, fresh, unfavourable differences only; the favourable direction is ignored. */
    fun findings(observations: List<Observation>, today: LocalDate): List<Finding> =
        HealthIntelligence.evaluate(observations, today).mapNotNull {
            finding(it, observations, today)
        }

    private fun finding(
        trend: HealthIntelligence.Trend,
        observations: List<Observation>,
        today: LocalDate,
    ): Finding? {
        val metric = trend.metric() ?: return null
        if (!RecoveryCoaching.adversePersonalTrend(trend)) return null
        val days =
            HealthIntelligence.days(observations, metric, requireNotNull(trend.source()), today)
        val range =
            PersonalRange.of(
                days
                    .filter { it.date().toEpochDay() < today.minusDays(6).toEpochDay() }
                    .map { it.value() },
                HealthIntelligence.noise(metric),
            ) ?: return null
        val latest = days.lastOrNull() ?: return null
        if (today.toEpochDay() - latest.date().toEpochDay() > FRESH_DAYS) return null
        val high = metric == Metric.RESTING_HR
        val outside =
            days.takeLast(LATEST_DAYS).count {
                it.date().toEpochDay() >= today.minusDays(6).toEpochDay() &&
                    if (high) it.value() > range.high else it.value() < range.low
            }
        if (outside < LASTING_DAYS) return null
        return Finding(
            when {
                high -> Pattern.RESTING_HR_HIGH
                metric == Metric.SLEEP_MINUTES -> Pattern.SHORT_SLEEP
                else -> Pattern.VARIABILITY_LOW
            },
            requireNotNull(trend.source()),
            latest,
            requireNotNull(trend.recent()),
            range.centre,
            trend.recentDays(),
        )
    }

    /** The middle of each night against the person's own nights; travel and shifts cause this. */
    private fun irregularSleep(observations: List<Observation>, today: LocalDate): Boolean {
        val source =
            HealthIntelligence.evaluate(observations, today)
                .first { it.metric() == Metric.SLEEP_MINUTES }
                .source() ?: return false
        val (recent, before) =
            HealthIntelligence.days(observations, Metric.SLEEP_MINUTES, source, today).partition {
                it.date().toEpochDay() >= today.minusDays(6).toEpochDay()
            }
        if (recent.size < LATEST_DAYS || before.size < PersonalRange.MINIMUM_REFERENCE) return false
        fun spread(nights: List<Observation>): Double {
            val middles =
                nights.map {
                    (it.start().getEpochSecond() + it.end().getEpochSecond()) / 120.0 -
                        it.date().toEpochDay() * 1440.0
                }
            val centre = requireNotNull(PersonalRange.median(middles))
            return requireNotNull(PersonalRange.median(middles.map { abs(it - centre) }))
        }
        val now = spread(recent)
        return now >= 60 && now >= 2 * spread(before)
    }

    /** Recorded training only: a gap in the log is unknown, never "rested". */
    fun load(
        activities: List<ActivityRecord>,
        strength: List<StrengthSession>,
        now: Instant,
        today: LocalDate,
    ): Load {
        val from = today.minusDays(6).toEpochDay()
        val before = from - 28
        val recent =
            activities.filter {
                ActivityDates.localDate(it).toEpochDay() in from..today.toEpochDay()
            }
        val base =
            activities.filter { ActivityDates.localDate(it).toEpochDay() in before until from }
        val measured = (recent + base).all { it.distanceMetres() != null }
        return Load(
            base.size >= 6 &&
                measured &&
                recent.sumOf { it.distanceMetres() ?: 0.0 } >
                    base.sumOf { it.distanceMetres() ?: 0.0 } / 4 * 1.25,
            recent.count { (it.rpe() ?: 0.0) >= 8 } >= 3,
            strength.any {
                now.getEpochSecond() - it.startedAt().getEpochSecond() in 0..36 * 3600L &&
                    StrengthAnalytics.context(it).lowerBody() == StrengthAnalytics.Involvement.HIGH
            },
        )
    }

    private fun whole(value: Double) = kotlin.math.round(value).toLong().toString()

    private fun duration(minutes: Double): String {
        val total = kotlin.math.round(minutes).toLong()
        return "${total / 60} h ${total % 60} min"
    }
}
