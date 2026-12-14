package org.racedaydreams.domain.coaching025

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.StrengthCoachingNotes
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.StrengthReport.Range
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.ExerciseAnalytics
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.HistoricalStrengthRecord
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.StrengthAchievements
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthProgression
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession

/**
 * 0.25 Parts 8F.2–8F.4: the Strength dashboard, Progress Strength view and per-exercise analytics
 * read one snapshot. Each test names the requirement it protects.
 */
class Analytics8FTest {
    private val each = ExerciseConventions.Load.EACH_IMPLEMENT
    private val total = ExerciseConventions.Load.TOTAL

    // Monday 2027-01-04 is week 1. "Today" is Wednesday of week 4.
    private val today: LocalDate = start.plusWeeks(3).plusDays(2)
    private val asOf: Instant = today.atTime(23, 0).toInstant(utc)

    private fun snapshot(vararg sessions: StrengthSession) =
        StrengthAnalyticsEngine.snapshot(sessions.toList(), asOf)

    private fun bench(id: String, day: LocalDate, kg: Double, sets: Int = 3) =
        session(id, day, null, sets("bench-press", sets, 5, kg, load = total))

    @Test
    fun periodBoundariesFollowCalendarWeeksAndRecordedDates() {
        val before = bench("before", start.minusDays(1), 60.0)
        val first = bench("first", start, 70.0)
        val last = bench("last", today, 75.0)
        val report = StrengthReport.build(snapshot(before, first, last), today, Range.FOUR_WEEKS)
        assertEquals(start, report.start)
        assertEquals(today, report.end)
        assertEquals(2, report.workouts)
        assertEquals(6, report.workingSets)
        assertEquals(4, report.weeks)
        assertEquals(StrengthReport.Interval.WEEK, report.interval)
        assertEquals(4, report.buckets.size)
        assertEquals(listOf(1, 0, 0, 1), report.buckets.map { it.workouts })
        // History reaches only one day into the earlier period: not comparable.
        assertNull(report.previousWorkingSets)
        assertFalse(report.comparable())
        val week = StrengthReport.build(snapshot(before, first, last), today, Range.WEEK)
        assertEquals(StrengthReport.Interval.DAY, week.interval)
        assertEquals(3, week.buckets.size)
        assertEquals(1, week.workouts)
        assertEquals(0, week.previousWorkingSets)
    }

    @Test
    fun longPeriodsAggregateByMonthOrQuarter() {
        val old = bench("old", start.minusYears(3), 50.0)
        val recent = bench("recent", today, 80.0)
        val all = StrengthReport.build(snapshot(old, recent), today, Range.ALL)
        assertEquals(StrengthReport.Interval.QUARTER, all.interval)
        assertNull(all.previousStart)
        assertEquals(2, all.buckets.sumOf { it.workouts })
        val year = StrengthReport.build(snapshot(old, recent), today, Range.ONE_YEAR)
        assertEquals(StrengthReport.Interval.MONTH, year.interval)
        assertTrue(year.buckets.size in 12..13)
        assertEquals(year.start, year.buckets.first().start)
        assertEquals(today, year.buckets.last().end)
    }

    @Test
    fun pbCountsAgreeBetweenTodayDashboardAndProgress() {
        // Two better sets in the very first workout are a starting record, not a PB.
        val firstEver =
            session(
                "a",
                start.plusWeeks(1),
                null,
                exercise("bench-press") to
                    listOf(set("a1", 5, 70.0, load = total), set("a2", 5, 75.0, load = total)),
            )
        val better =
            session(
                "b",
                today,
                null,
                exercise("bench-press") to
                    listOf(set("b1", 5, 77.5, load = total), set("b2", 5, 80.0, load = total)),
            )
        val all = listOf(firstEver, better)
        val report = StrengthReport.build(snapshot(firstEver, better), today, Range.FOUR_WEEKS)
        assertEquals(1, report.achievements.size)
        assertEquals(80.0, report.achievements.single().point.value())
        assertEquals(75.0, report.achievements.single().previous)
        assertEquals(
            report.achievements.size,
            DashboardAnalytics.strength(all, today, asOf, DashboardAnalytics.Period.FOUR_WEEKS)
                .recordImprovements,
        )
        val todaySummary = StrengthTodaySummary.from(null, all, emptyList(), today, asOf)
        assertEquals(
            StrengthAchievements.exercises(report.achievements),
            todaySummary.recentPbExercises(),
        )
        assertEquals(1, report.recent.first().newRecords)
        assertEquals(listOf("bench-press"), report.improved.map { it.exerciseId })
    }

    @Test
    fun comparableVolumeExcludesAsRecordedLoadsAndMobility() {
        val known =
            session("k", today, null, sets("dumbbell-bench-press", 1, 10, 27.0, load = each))
        val legacy =
            session("l", today.minusDays(1), null, sets("dumbbell-bench-press", 1, 10, 27.0))
        val stretch =
            session("m", today.minusDays(2), null, Fixtures025.timed("pigeon-stretch", 2, 60))
        val report = StrengthReport.build(snapshot(known, legacy, stretch), today, Range.WEEK)
        assertEquals(540.0, report.volumeKg.value)
        assertEquals(270.0, report.asRecordedVolumeKg.value)
        assertEquals(2, report.workingSets)
        // A mobility-only workout is not a strength workout.
        assertEquals(2, report.workouts)
    }

    @Test
    fun directAndIndirectExposureStaySeparateAndAreNeverATotal() {
        val squat = session("s", today, null, sets("back-squat", 3, 5, 100.0, load = total))
        val report = StrengthReport.build(snapshot(squat), today, Range.WEEK)
        val glutes = report.regions.first { it.region == MuscleRegion.GLUTE_MAX }
        val quads = report.regions.first { it.region == MuscleRegion.QUADRICEPS }
        assertEquals(3, glutes.directSets)
        assertEquals(3, quads.directSets)
        assertEquals(1, quads.directWorkouts)
        assertTrue(report.trained().sumOf { it.directSets } > report.workingSets)
        assertTrue(report.regions.none { it.directSets > 0 && it.indirectSets > 0 })
        assertTrue(MuscleRegion.PECTORALS in report.untrained())
    }

    @Test
    fun unrecordedDurationIsMissingNotZero() {
        val timed = bench("t", today, 80.0)
        val untimed =
            bench("u", today.minusDays(1), 80.0).let {
                StrengthSession(
                    it.id(),
                    it.startedAt(),
                    it.offset(),
                    StrengthSession.UNRECORDED_DURATION,
                    null,
                    null,
                    it.exercises(),
                )
            }
        val snap = snapshot(timed, untimed)
        assertNull(snap.workouts.first { it.workoutId == "u" }.durationMinutes)
        val report = StrengthReport.build(snap, today, Range.WEEK)
        assertEquals(1, report.workoutsWithDuration)
        assertEquals(60L, report.medianMinutes)
        assertEquals(1, report.buckets.sumOf { it.workoutsWithoutDuration })
        assertNull(report.recent.first { it.workoutId == "u" }.durationMinutes)
    }

    @Test
    fun editsAndDeletionsChangeTheReport() {
        val a = bench("a", start.plusWeeks(2), 80.0)
        val b = bench("b", today, 90.0)
        assertEquals(
            1,
            StrengthReport.build(snapshot(a, b), today, Range.FOUR_WEEKS).achievements.size,
        )
        assertEquals(
            0,
            StrengthReport.build(snapshot(a), today, Range.FOUR_WEEKS).achievements.size,
        )
        val edited = bench("b", today, 70.0)
        val report = StrengthReport.build(snapshot(a, edited), today, Range.FOUR_WEEKS)
        assertEquals(0, report.achievements.size)
        assertEquals(80.0 * 15 + 70.0 * 15, report.volumeKg.value)
    }

    @Test
    fun exerciseAnalyticsKeepConfigurationsAndUnknownConfigurationsApart() {
        val march = exercise("overhead-march")
        fun marched(id: String, day: LocalDate, config: String?, kg: Double) =
            session(
                id,
                day,
                null,
                march to
                    listOf(
                        set(
                                "$id-1",
                                10,
                                kg,
                                load = each,
                                count = ExerciseConventions.Count.EACH_SIDE,
                            )
                            .let { if (config == null) it else it.withConfiguration(config) }
                    ),
            )
        val snap =
            snapshot(
                marched("one", start, "single-dumbbell", 16.0),
                marched("two", start.plusDays(7), "single-dumbbell", 18.0),
                marched("three", start.plusDays(8), "double-kettlebell", 12.0),
                marched("four", start.plusDays(9), null, 30.0),
            )
        val model = ExerciseAnalytics.build(snap, "overhead-march", march, null, today)
        assertEquals(
            setOf("single-dumbbell", "double-kettlebell", "not-recorded"),
            model.variants.map { it.id }.toSet(),
        )
        assertEquals("single-dumbbell", model.selected!!.id)
        assertEquals(2, model.sessions.size)
        assertEquals(18.0, model.best.first().value())
        assertEquals(1, model.improvements.size)
        // Overhead March has no estimated maximum and no comparable weighted volume.
        assertNull(model.bestEstimate)
        val unknown = ExerciseAnalytics.build(snap, "overhead-march", march, "not-recorded", today)
        assertEquals("Configuration not recorded", unknown.selected!!.label)
        assertEquals(listOf("four"), unknown.sessions.map { it.workoutId })
        assertTrue(unknown.improvements.isEmpty())
    }

    @Test
    fun exerciseAnalyticsSeparateEachWeightFromAsRecordedSets() {
        val press = exercise("dumbbell-bench-press")
        val legacy = session("l", start, null, sets("dumbbell-bench-press", 2, 8, 30.0))
        val known =
            session(
                "k",
                start.plusDays(7),
                null,
                sets("dumbbell-bench-press", 2, 8, 24.0, load = each),
            )
        val model = ExerciseAnalytics.build(snapshot(legacy, known), press.id(), press, null, today)
        assertEquals("each", model.selected!!.id)
        assertEquals("Each weight", model.selected!!.label)
        assertEquals(24.0 * 2 * 8 * 2, model.volumeKg.value)
        // Estimates follow the catalogue flag; they are never invented for ineligible exercises.
        assertEquals(press.estimateOneRepMax(), model.bestEstimate != null)
        assertEquals(listOf(8), model.repRecords.map { it.repetitions })
        val recorded =
            ExerciseAnalytics.build(
                snapshot(legacy, known),
                press.id(),
                press,
                "as-recorded",
                today,
            )
        assertTrue(recorded.selected!!.asRecorded)
        assertNull(recorded.sessions.single().estimateKg)
        assertNull(recorded.sessions.single().volumeKg)
    }

    @Test
    fun machineSettingsAreLabelsAndMobilityHasNoRecords() {
        val pulldown = exercise("lat-pulldown")
        val settings =
            session(
                "p",
                today,
                null,
                pulldown to
                    listOf(
                        set("p1", 10, 0.0, setting = "Pin 7"),
                        set("p2", 10, 0.0, setting = "Pin 8"),
                    ),
            )
        val model =
            ExerciseAnalytics.build(snapshot(settings), pulldown.id(), pulldown, null, today)
        assertTrue(model.best.isEmpty())
        assertEquals(listOf("Pin 7", "Pin 8"), model.settingLabels)
        assertEquals(
            StrengthAnalyticsEngine.Availability.UNAVAILABLE,
            model.volumeKg.availability(),
        )
        val catCow = exercise("pigeon-stretch")
        val mobility = session("m", today, null, Fixtures025.timed("pigeon-stretch", 2, 60))
        val stretch =
            ExerciseAnalytics.build(snapshot(mobility), "pigeon-stretch", catCow, null, today)
        assertEquals(ExerciseAnalytics.Profile.MOBILITY, stretch.profile)
        assertTrue(stretch.best.isEmpty() && stretch.improvements.isEmpty())
        assertEquals(1, stretch.sessions.size)
        assertTrue(stretch.limitations.any { it.contains("not necessarily better mobility") })
    }

    @Test
    fun validDropStagesHoldRecordsButAreNotExtraWorkingSets() {
        val curl = exercise("dumbbell-curl")
        val day =
            session(
                "d",
                today,
                null,
                curl to
                    listOf(
                        set("d1", 10, 14.0, load = each),
                        set("d2", 8, 10.0, load = each, drop = true),
                    ),
            )
        val model = ExerciseAnalytics.build(snapshot(day), curl.id(), curl, null, today)
        val session = model.sessions.single()
        assertEquals(1, session.workingSets)
        assertEquals(1, session.dropStages)
        // Both stages' work counts: 14 × 2 × 10 + 10 × 2 × 8.
        assertEquals(280.0 + 160.0, session.volumeKg)
        // The drop stage holds its own 8-repetition record; repetitions are never combined.
        assertEquals(listOf(8, 10), model.repRecords.map { it.repetitions })
        assertEquals(10.0, model.repRecords.first().loadKg)
    }

    @Test
    fun manualHistoricalRecordsStayInTheRecordTimeline() {
        val bench = exercise("bench-press")
        val manual =
            HistoricalStrengthRecord(
                "manual-1",
                bench,
                100.0,
                3,
                start.minusYears(1),
                HistoricalStrengthRecord.DatePrecision.APPROXIMATE,
                "Gym log",
            )
        val timeline = StrengthProgression.timeline(listOf(bench("a", today, 80.0)), listOf(manual))
        assertTrue(timeline.any { it.sessionId() == null && it.id() == "manual-1" })
        assertTrue(timeline.any { it.sessionId() == "a" })
    }

    @Test
    fun coachingNotesDescribeRecordedTrainingWithoutRecoveryClaims() {
        val heavy =
            session(
                "h",
                today.minusDays(1),
                null,
                sets("back-squat", 4, 5, 120.0, load = total),
                sets("deadlift", 3, 5, 140.0, load = total),
            )
        val run =
            PlannedWorkout(
                "run",
                today.plusDays(1),
                WorkoutCategory.INTERVALS,
                8.0,
                Duration.ofMinutes(50),
                emptyList(),
                "Hard",
            )
        val notes = StrengthCoachingNotes.notes(snapshot(heavy), today, listOf(run), hybrid = true)
        assertTrue(notes.observations.any { it.id == "recent-lower" })
        assertTrue(notes.observations.any { it.id == "hard-run" })
        assertEquals("Upper body", notes.suggestedFocus)
        val text = notes.observations.joinToString(" ") { it.title + " " + it.detail }.lowercase()
        assertFalse("recovered" in text || "%" in text || "readiness" in text)
        // A gym-only user never sees running observations.
        assertTrue(
            StrengthCoachingNotes.notes(snapshot(heavy), today, listOf(run), hybrid = false)
                .observations
                .none { it.id == "hard-run" }
        )
        val empty = StrengthCoachingNotes.notes(snapshot(), today, emptyList(), hybrid = false)
        assertTrue(empty.limited)
        assertTrue(empty.observations.isEmpty())
    }

    @Test
    fun missingMovementPatternsAreNamedOnceEnoughIsRecorded() {
        val days = (0..2).map { today.minusDays(it.toLong() * 3) }
        val pushOnly =
            days.mapIndexed { i, day ->
                session(
                    "p$i",
                    day,
                    null,
                    sets("bench-press", 3, 5, 80.0, load = total),
                    sets("back-squat", 3, 5, 100.0, load = total),
                )
            }
        val notes =
            StrengthCoachingNotes.notes(
                StrengthAnalyticsEngine.snapshot(pushOnly, asOf),
                today,
                emptyList(),
                hybrid = false,
            )
        val missing = notes.observations.first { it.id == "missing-pattern" }
        assertTrue(missing.title.contains("hinge"))
        assertTrue(notes.observations.any { it.id == "repeated" })
        val next = StrengthCoachingNotes.nextSession(null, null, emptySet(), today)
        assertNull(next)
    }

    @Test
    fun recordPointsStayKeyedByHistory() {
        // The report's achievements are exactly StrengthRecords' improvements in the window.
        val a = bench("a", start.plusWeeks(1), 80.0)
        val b = bench("b", today, 85.0)
        val points = StrengthRecords.progression(listOf(a, b), asOf)
        val report = StrengthReport.build(snapshot(a, b), today, Range.FOUR_WEEKS)
        assertEquals(
            StrengthRecords.improvements(points)
                .filter { StrengthRecords.headline(it.key()!!.kind()) }
                .map { it.key() to it.workoutId() }
                .distinct()
                .size,
            report.achievements.size,
        )
    }
}
