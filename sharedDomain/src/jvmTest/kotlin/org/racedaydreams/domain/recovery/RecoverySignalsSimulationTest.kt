package org.racedaydreams.domain.recovery

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.health.HealthIntelligence.Metric
import org.racedaydreams.domain.health.HealthIntelligence.Observation
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*

/**
 * 0.32 before and after: made-up athletes over four weeks, day by day, with only what each day
 * could know. "Before" is the published 0.31.1 rule (averages, one week at a time). A suggestion is
 * only ever a question; the plan is compared to prove it never changes.
 */
class RecoverySignalsSimulationTest {
    private val start =
        CalendarDates.atOffset(Instants.ofEpochSecond(1_803_859_200), Offsets.ofTotalSeconds(0))
    private val utc = Offsets.ofTotalSeconds(0)

    private class Day(
        val sleep: Double? = null,
        val rhr: Double? = null,
        val hrv: Double? = null,
        val source: String = "watch",
        val km: Double = 0.0,
        val runRpe: Double? = null,
        val legs: Boolean = false,
    )

    private class Athlete(
        val name: String,
        /**
         * From the third unusual day, the policy's own minimum. Days at which a question could be
         * reasonable; none for athletes who need none.
         */
        val reasonable: IntRange?,
        val race: Int? = null,
        val feelsGood: Boolean = false,
        val day: (Int, Random) -> Day,
    )

    /** An ordinary runner: week-shaped training and ordinary night-to-night variation. */
    private fun normal(
        d: Int,
        r: Random,
        sleep: Double = 445.0,
        rhr: Double = 50.0,
        hrv: Double = 55.0,
        load: Double = 1.0,
        rpe: Double? = null,
        legs: Boolean = false,
        source: String = "watch",
    ): Day {
        val weekday = d.mod(7)
        val km = listOf(0.0, 8.0, 6.0, 9.0, 0.0, 6.0, 16.0)[weekday] * load
        return Day(
            sleep + r.nextDouble(-45.0, 45.0),
            rhr + r.nextDouble(-2.5, 2.5),
            hrv + r.nextDouble(-9.0, 9.0),
            source,
            km,
            if (km == 0.0) null else rpe ?: if (weekday == 1 || weekday == 3) 7.0 else 4.0,
            legs && weekday in setOf(0, 3),
        )
    }

    private val athletes =
        listOf(
            Athlete("No health data", null) { d, r ->
                normal(d, r).let { Day(km = it.km, runRpe = it.runRpe) }
            },
            Athlete("Ten days of data", null) { d, r ->
                if (d >= 18) normal(d, r, sleep = 330.0, rhr = 60.0)
                else normal(d, r).let { Day(km = it.km, runRpe = it.runRpe) }
            },
            Athlete("Ordinary variation", null) { d, r -> normal(d, r) },
            Athlete("One bad night a week", null) { d, r ->
                normal(
                    d,
                    r,
                    sleep = if (d.mod(7) == 5) 220.0 else 445.0,
                    rhr = if (d.mod(7) == 5) 64.0 else 50.0,
                )
            },
            Athlete("Short sleep only", null) { d, r ->
                normal(d, r, sleep = if (d in 8..17) 340.0 else 445.0)
            },
            Athlete("Short sleep, higher resting heart rate", 10..24) { d, r ->
                normal(
                    d,
                    r,
                    sleep = if (d in 8..17) 340.0 else 445.0,
                    rhr = if (d in 8..17) 58.0 else 50.0,
                )
            },
            Athlete("Higher resting heart rate, much more running", 10..24) { d, r ->
                normal(
                    d,
                    r,
                    rhr = if (d in 8..19) 58.0 else 50.0,
                    load = if (d in 6..19) 1.6 else 1.0,
                )
            },
            Athlete("Lower variability, hard weeks", 10..26) { d, r ->
                normal(
                    d,
                    r,
                    hrv = if (d in 8..20) 34.0 else 55.0,
                    rpe = if (d in 6..20) 8.5 else null,
                )
            },
            Athlete("Signals disagree", null) { d, r ->
                normal(
                    d,
                    r,
                    hrv = if (d in 8..20) 34.0 else 55.0,
                    rhr = if (d in 8..20) 45.0 else 50.0,
                )
            },
            Athlete("Heavy strength, good readings", null) { d, r -> normal(d, r, legs = true) },
            Athlete("Taper, short nights before the race", 10..24, race = 16) { d, r ->
                normal(
                    d,
                    r,
                    sleep = if (d in 9..16) 345.0 else 445.0,
                    rhr = if (d in 9..16) 57.0 else 50.0,
                    load = if (d in 3..16) 0.5 else 1.0,
                )
            },
            Athlete("Back after two weeks off", null) { d, r ->
                if (d in 0..13) Day() else normal(d, r, load = 0.5)
            },
            Athlete("New watch reads higher", null) { d, r ->
                if (d < 8) normal(d, r)
                else normal(d, r, sleep = 380.0, rhr = 58.0, source = "new watch")
            },
            Athlete("Unreliable watch", null) { d, r ->
                val n = normal(d, r)
                when (d.mod(5)) {
                    0 -> Day(km = n.km, runRpe = n.runRpe)
                    2 -> Day(95.0, 88.0, 12.0, km = n.km, runRpe = n.runRpe)
                    else -> n
                }
            },
            Athlete("Same signals, says they feel good", null, feelsGood = true) { d, r ->
                normal(
                    d,
                    r,
                    sleep = if (d in 8..17) 340.0 else 445.0,
                    rhr = if (d in 8..17) 58.0 else 50.0,
                )
            },
        )

    private fun at(d: Int, hour: Int) =
        Instants.ofEpochSecond((start.toEpochDay() + d) * 86_400 + hour * 3600)

    private inner class World(val athlete: Athlete, seed: Int) {
        val observations = mutableListOf<Observation>()
        val runs = mutableListOf<ActivityRecord>()
        val gym = mutableListOf<StrengthSession>()

        init {
            val random = Random(seed)
            for (d in -34..27) {
                // "Back after a break" and "ten days" athletes describe days before the window too.
                val day = athlete.day(d, random)
                fun add(metric: Metric, value: Double?, from: Int) {
                    if (value != null)
                        observations.add(
                            Observation(
                                "$metric-$d",
                                metric,
                                start.plusDays(d.toLong()),
                                at(d - 1, 23),
                                at(d, 6),
                                value,
                                day.source,
                                at(d, 6),
                            )
                        )
                }
                add(Metric.SLEEP_MINUTES, day.sleep, 23)
                add(Metric.RESTING_HR, day.rhr, 6)
                add(Metric.HRV_RMSSD, day.hrv, 6)
                if (day.km > 0)
                    runs.add(
                        ActivityRecord(
                            "run-$d",
                            SourceIdentity("manual", "run-$d", null),
                            at(d, 18),
                            at(d, 18).let {
                                Instants.ofEpochSecond(
                                    it.getEpochSecond() + (day.km * 360).toLong()
                                )
                            },
                            utc,
                            utc,
                            day.km * 1000,
                            null,
                            null,
                            null,
                            null,
                            null,
                            day.runRpe,
                            null,
                            emptyList(),
                            emptyList(),
                            null,
                            null,
                        )
                    )
                if (day.legs)
                    gym.add(
                        StrengthSession(
                            "gym-$d",
                            at(d, 12),
                            utc,
                            Durations.ofMinutes(50),
                            8.0,
                            "",
                            listOf(
                                StrengthSession.ExerciseSets(
                                    ExerciseCatalog.exercises().first { it.id() == "back-squat" },
                                    List(5) {
                                        StrengthSession.SetEntry("s$d-$it", 5, 100.0, 8.0, false)
                                    },
                                )
                            ),
                        )
                    )
            }
        }

        private fun planned(d: Int): List<PlannedWorkout> =
            (0..1).mapNotNull { ahead ->
                val day = d + ahead
                val category =
                    when {
                        day == athlete.race -> WorkoutCategory.RACE
                        day.mod(7) == 1 -> WorkoutCategory.INTERVALS
                        day.mod(7) == 3 -> WorkoutCategory.TEMPO_THRESHOLD_RUN
                        day.mod(7) == 6 -> WorkoutCategory.LONG_RUN
                        day.mod(7) in setOf(2, 5) -> WorkoutCategory.EASY_RUN
                        else -> return@mapNotNull null
                    }
                PlannedWorkout(
                    "w$day",
                    start.plusDays(day.toLong()),
                    category,
                    10.0,
                    null,
                    emptyList(),
                    "x",
                )
            }

        /** What Home would do each morning at seven. */
        fun after(): List<Int> {
            val asked = mutableListOf<Int>()
            var answered: CheckIn? = null
            for (d in 0..27) {
                val today = start.plusDays(d.toLong())
                val now = at(d, 7)
                val insight =
                    RecoverySignals.review(
                        observations.filter { !it.end().isAfter(now) },
                        runs.filter { !it.end().isAfter(now) },
                        gym.filter { !it.startedAt().isAfter(now) },
                        now,
                        today,
                    )
                val plan = planned(d)
                val copy = plan.toList()
                val sessions = plan.map { HybridCoordination.run(it) }
                val preview = CheckInGuidance.preview(sessions, today)
                assertTrue(preview.none { it.session.race }, "A race is never offered")
                assertEquals(copy, plan)
                if (!insight.askHowTheyFeel || preview.isEmpty()) continue
                if (answered != null && CheckInGuidance.current(listOf(answered), today) != null)
                    continue
                asked.add(d)
                if (athlete.feelsGood) {
                    answered = CheckIn("c$d", now, today, Feeling.GOOD)
                    val said = CheckInGuidance.review(answered, sessions, today, lasting = true)
                    assertTrue(said.proposals.isEmpty(), "Feeling good is respected")
                }
                for (text in insight.observations) assertFalse(
                    Regex("ill|overtrain|diagnos|readiness|%|score", RegexOption.IGNORE_CASE)
                        .containsMatchIn(text.replace("still", "")),
                    text,
                )
            }
            return asked
        }

        fun before(): List<Int> =
            (0..27).filter { d ->
                val today = start.plusDays(d.toLong())
                val known = observations.filter { !it.end().isAfter(at(d, 7)) }
                val load =
                    RecoverySignals.load(
                        runs.filter { !it.end().isAfter(at(d, 7)) },
                        gym.filter { !it.startedAt().isAfter(at(d, 7)) },
                        at(d, 7),
                        today,
                    )
                val sleep = legacy(known, Metric.SLEEP_MINUTES, today) < 0
                val rhr = legacy(known, Metric.RESTING_HR, today) > 0
                val hrv = legacy(known, Metric.HRV_RMSSD, today) < 0
                planned(d).any { it.category() != WorkoutCategory.RACE } &&
                    (sleep && rhr && load.highRunning ||
                        hrv && load.repeatedHardEffort ||
                        sleep && load.repeatedHardEffort && load.heavyLowerBody)
            }
    }

    /** 0.31.1: plain averages of the last 7 days and the 28 before, newest source. */
    private fun legacy(all: List<Observation>, metric: Metric, today: LocalDate): Int {
        val rows =
            all.filter {
                it.metric() == metric && it.date().toEpochDay() >= today.toEpochDay() - 34
            }
        val source = rows.maxByOrNull { it.start() }?.source() ?: return 0
        val (recent, base) =
            rows
                .filter { it.source() == source }
                .partition { it.date().toEpochDay() >= today.toEpochDay() - 6 }
        if (recent.size < 4 || base.size < 14) return 0
        val r = recent.map { it.value() }.average()
        val b = base.map { it.value() }.average()
        val threshold =
            max(
                base.map { abs(it.value() - b) }.average() * 1.5,
                b * if (metric == Metric.HRV_RMSSD) .15 else .08,
            )
        return if (abs(r - b) <= threshold) 0 else if (r > b) 1 else -1
    }

    @Test
    fun questionsAreProportionateAndNothingChangesByItself() {
        val seeds = 1..200
        println(
            "SIMULATION | athlete | 0.31.1 days | 0.32 days | 0.32 athletes asked | first day |"
        )
        for (athlete in athletes) {
            val worlds = seeds.map { World(athlete, it) }
            val before = worlds.map { it.before() }
            val after = worlds.map { it.after() }
            val asked = after.count { it.isNotEmpty() }
            fun mean(days: List<List<Int>>) =
                kotlin.math.round(days.sumOf { it.size } * 10.0 / days.size) / 10
            println(
                "SIMULATION | ${athlete.name} | ${mean(before)} | ${mean(after)} | $asked of ${seeds.count()} | ${after.mapNotNull { it.firstOrNull() }.sorted().let { if (it.isEmpty()) "-" else it[it.size / 2].toString() }} |"
            )
            if (athlete.feelsGood) assertTrue(after.all { it.size <= 5 }, athlete.name)
            // Chance alone may ask at most one athlete in a hundred over four weeks.
            else if (athlete.reasonable == null)
                assertTrue(asked <= seeds.count() / 100, "${athlete.name} $asked")
            else {
                assertEquals(seeds.count(), asked, athlete.name)
                assertTrue(
                    after.flatten().all { it in athlete.reasonable },
                    "${athlete.name} $after",
                )
            }
        }
    }
}
