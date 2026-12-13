package org.racedaydreams.domain.coaching025

import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.racedaydreams.domain.coaching025.Fixtures025.exercise
import org.racedaydreams.domain.coaching025.Fixtures025.session
import org.racedaydreams.domain.coaching025.Fixtures025.set
import org.racedaydreams.domain.coaching025.Fixtures025.sets
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.ExerciseAnalytics
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.StrengthAchievements
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession

/** 0.25 Part 8G.1: personal-best consistency (F25-31). */
class Hardening8GTest {
    private val total = ExerciseConventions.Load.TOTAL
    private val each = ExerciseConventions.Load.EACH_IMPLEMENT
    private val today: LocalDate = start.plusWeeks(3).plusDays(2)
    private val asOf: Instant = today.atTime(23, 0).toInstant(utc)

    private fun bench(id: String, day: LocalDate, vararg kg: Double) =
        session(
            id,
            day,
            null,
            exercise("bench-press") to kg.mapIndexed { i, w -> set("$id-$i", 5, w, load = total) },
        )

    /** The badge per workout, the report's per-workout count and Today all agree. */
    @Test
    fun workoutBadgesAgreeWithTodayStrengthAndProgress() {
        val first = bench("first", start, 70.0, 75.0)
        val better = bench("better", start.plusWeeks(1), 80.0)
        val same = bench("same", start.plusWeeks(2), 80.0)
        val best = bench("best", today, 82.5)
        val all = listOf(first, better, same, best)
        val badges = StrengthAchievements.byWorkout(all)
        // The first workout is a starting record; equalling a best is not a PB.
        assertNull(badges["first"])
        assertEquals(1, badges["better"])
        assertNull(badges["same"])
        assertEquals(1, badges["best"])
        val snapshot = StrengthAnalyticsEngine.snapshot(all, asOf)
        val report = StrengthReport.build(snapshot, today, StrengthReport.Range.ALL)
        for (workout in report.recent) assertEquals(
            badges[workout.workoutId] ?: 0,
            workout.newRecords,
            workout.workoutId,
        )
        assertEquals(badges.values.sum(), report.achievements.size)
        val todaySummary = StrengthTodaySummary.from(null, all, emptyList(), today, asOf)
        assertEquals(
            StrengthAchievements.exercises(
                report.achievements.filter { it.date()!! >= today.minusDays(28) }
            ),
            todaySummary.recentPbExercises(),
        )
        val page =
            ExerciseAnalytics.build(snapshot, "bench-press", exercise("bench-press"), null, today)
        assertEquals(2, page.improvements.size)
    }

    /**
     * An older workout is judged only against workouts before it, so a later, heavier workout or a
     * deletion never removes or adds an earlier badge, and inserting a historical workout before it
     * can.
     */
    @Test
    fun badgesFollowInsertionEditAndDeletionChronologically() {
        val a = bench("a", start, 60.0)
        val b = bench("b", start.plusWeeks(1), 65.0)
        val c = bench("c", start.plusWeeks(2), 100.0)
        assertEquals(mapOf("b" to 1, "c" to 1), StrengthAchievements.byWorkout(listOf(a, b, c)))
        // Delete the heavy later workout: b keeps its badge.
        assertEquals(mapOf("b" to 1), StrengthAchievements.byWorkout(listOf(a, b)))
        // Insert an older, heavier historical workout: b is no longer an improvement.
        val older = bench("older", start.minusWeeks(4), 70.0)
        assertEquals(mapOf("c" to 1), StrengthAchievements.byWorkout(listOf(older, a, b, c)))
        // Edit b to beat the inserted workout: its badge returns.
        val edited = bench("b", start.plusWeeks(1), 72.5)
        assertEquals(
            mapOf("b" to 1, "c" to 1),
            StrengthAchievements.byWorkout(listOf(older, a, edited, c)),
        )
    }

    /** Histories never compete, mobility never counts, settings are not kilograms. */
    @Test
    fun badgesKeepHistoriesApartAndExcludeMobilityAndSettings() {
        val barbell = session("bb", start, null, sets("split-squat", 3, 8, 60.0, load = total))
        val dumbbells =
            session("db", start.plusWeeks(1), null, sets("split-squat", 3, 8, 27.0, load = each))
        val heavierDb =
            session("db2", start.plusWeeks(2), null, sets("split-squat", 3, 8, 28.0, load = each))
        val stretch1 = session("m1", start, null, Fixtures025.timed("pigeon-stretch", 1, 30))
        val stretch2 =
            session("m2", start.plusWeeks(1), null, Fixtures025.timed("pigeon-stretch", 1, 90))
        val machine =
            session(
                "mc",
                start.plusWeeks(2),
                null,
                exercise("seated-cable-row") to listOf(set("s", 10, 0.0, setting = "stack 9")),
            )
        val badges =
            StrengthAchievements.byWorkout(
                listOf(barbell, dumbbells, heavierDb, stretch1, stretch2, machine)
            )
        assertEquals(mapOf("db2" to 1), badges)
    }

    /** A drop stage can be a record only on its own comparable history. */
    @Test
    fun dropStagesDoNotMergeLoads() {
        val base = bench("base", start, 80.0)
        val drop =
            session(
                "drop",
                start.plusWeeks(1),
                null,
                exercise("bench-press") to
                    listOf(
                        set("d1", 5, 80.0, load = total),
                        set("d2", 8, 60.0, load = total, drop = true),
                    ),
            )
        assertEquals(emptyMap(), StrengthAchievements.byWorkout(listOf(base, drop)))
        val points = StrengthRecords.progression(listOf(base, drop), asOf)
        // The 60 kg × 8 stage is its own exact-repetition record, never 80 kg × 13.
        assertEquals(
            listOf(5, 8),
            points
                .filter { it.key()!!.kind() == StrengthRecords.Kind.EXACT_REPETITIONS_LOAD }
                .map { it.key()!!.repetitions() },
        )
        assertEquals(StrengthSession::class, drop::class)
    }
}
