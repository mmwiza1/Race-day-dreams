package org.racedaydreams.domain.coaching

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*

/** 0.30 (PA26-030): returning after 7–13 days, from running that was actually recorded. */
class ShortBreakReturnTest {
    // A Monday; three completed weeks before the last recorded run.
    private val monday = CalendarDates.of(2027, 3, 1)
    private val days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)

    private fun version(race: LocalDate = monday.plusWeeks(14).minusDays(1)): PlanVersion {
        val start = monday.minusWeeks(5)
        val profile =
            CoachingFixtures.profile(
                RaceDistance.HALF_MARATHON,
                race,
                CoachingFixtures.prefs(days, long = DayOfWeek.SUNDAY),
            )
        val plan =
            CoachingFixtures.generate(
                profile,
                CoachingFixtures.manual(start, 30.0, 3.0, 12.0),
                start,
            )
        return PlanVersion(
            "v",
            plan.id(),
            1,
            CoachingFixtures.instant(start),
            "Initial",
            profile,
            "",
            plan,
        )
    }

    /** Every planned run up to and including [last] recorded as planned. */
    private fun recorded(v: PlanVersion, last: LocalDate) =
        v.plan()
            .workouts()
            .filter { it.date().toEpochDay() <= last.toEpochDay() }
            .map { CoachingFixtures.run(it.date(), it.distanceKm()) }

    private fun review(
        v: PlanVersion,
        runs: List<ActivityRecord>,
        today: LocalDate,
        history: List<PlanVersion> = listOf(v),
        interruption: WeeklyCoaching.Interruption? = null,
    ) =
        WeeklyCoaching.review(
            v,
            history,
            runs,
            emptyList(),
            emptyList(),
            emptyList(),
            today,
            interruption,
        )

    private fun WeeklyCoaching.Review.repeat() =
        choices().firstOrNull { it.label() == WeeklyCoaching.REPEAT_LABEL }

    private fun weekKm(plan: TrainingPlan, from: LocalDate) =
        plan
            .workouts()
            .filter { it.date().toEpochDay() in from.toEpochDay() until from.toEpochDay() + 7 }
            .sumOf { it.distanceKm() ?: 0.0 }

    @Test
    fun sevenTenAndThirteenDaysOfferAReturnFromCompletedTraining() {
        val v = version()
        val lastRun = monday.minusDays(8) // Sunday, a completed week
        val completed = weekKm(v.plan(), monday.minusWeeks(2))
        for ((gap, share) in listOf(8L to 1.0, 10L to .85, 13L to .85)) {
            val today = lastRun.plusDays(gap)
            val review = review(v, recorded(v, lastRun), today)
            val choice = assertNotNull(review.repeat(), "no offer after $gap days")
            assertTrue(review.choices().none { it.label() == WeeklyCoaching.RETURN_LABEL })
            val changed = WeeklyCoaching.apply(v, review, choice, emptySet())
            // Nothing in the past or already done moves, and no run is added.
            assertEquals(v.plan().workouts().size, changed.workouts().size)
            for ((a, b) in v.plan().workouts().zip(changed.workouts())) if (
                a.date().toEpochDay() < today.toEpochDay()
            )
                assertEquals(a, b)
            assertTrue(choice.replacements().all { it.date().toEpochDay() >= today.toEpochDay() })
            if (today == monday) assertTrue(weekKm(changed, monday) <= completed * share + .3)
            assertTrue(weekKm(changed, monday) <= weekKm(v.plan(), monday))
        }
    }

    @Test
    fun exactlySevenDaysIsAShortBreakAndSixIsNot() {
        val v = version()
        val last = monday.minusDays(5) // Wednesday
        val runs =
            recorded(v, monday.minusDays(6)) +
                CoachingFixtures.run(last, 8.0, id = "health-connect:extra")
        assertNull(review(v, runs, last.plusDays(4)).repeat())
        assertNotNull(
                ShortBreakReturn.assess(
                    v,
                    v.plan().workouts(),
                    recorded(v, monday.minusDays(8)),
                    listOf(v),
                    null,
                    monday.minusDays(1),
                )
            )
            .also { assertEquals(7L, it.gapDays) }
    }

    @Test
    fun fourteenDaysKeepsTheExistingReturnBridge() {
        val v = version()
        val last = monday.minusDays(8)
        val review = review(v, recorded(v, last), last.plusDays(14))
        assertNull(review.repeat())
        assertTrue(review.choices().any { it.label() == WeeklyCoaching.RETURN_LABEL })
    }

    @Test
    fun aMostlyMissedWeekRepeatsButUnplannedTrainingDoesNot() {
        val v = version()
        val before = recorded(v, monday.minusDays(8))
        // One short run in the week.
        val partial = before + CoachingFixtures.run(monday.minusDays(4), 4.0)
        assertNotNull(review(v, partial, monday).repeat())
        // The planned sessions were missed but the running was done on other days.
        val unplanned =
            before +
                CoachingFixtures.run(monday.minusDays(7), 10.0) +
                CoachingFixtures.run(monday.minusDays(5), 10.0) +
                CoachingFixtures.run(monday.minusDays(2), 12.0)
        assertNull(review(v, unplanned, monday).repeat())
    }

    @Test
    fun reportedIllnessReturnsAtAnEasierWeek() {
        val v = version()
        val last = monday.minusDays(8)
        val review =
            review(
                v,
                recorded(v, last),
                monday,
                interruption = WeeklyCoaching.Interruption(monday.minusDays(7), monday, "Illness"),
            )
        val choice = assertNotNull(review.repeat())
        assertTrue(
            choice.replacements().none {
                it.date().toEpochDay() < monday.toEpochDay() + 7 &&
                    AdaptiveCoaching.isQuality(it.category())
            }
        )
        assertTrue(review.recommendation()!!.contains("health professional"))
    }

    @Test
    fun someoneStillUnwellIsOfferedNoReturnHoweverManyDaysPass() {
        val v = version()
        val last = monday.minusDays(8)
        fun answer(date: LocalDate, feeling: Feeling, at: Int = 0) =
            CheckIn("c$date$at", CoachingFixtures.instant(date, 8 + at), date, feeling)
        val ill = answer(last.plusDays(1), Feeling.UNWELL)
        for (days in listOf(8L, 10L, 13L, 20L)) {
            val today = last.plusDays(days)
            val review = review(v, recorded(v, last), today)
            assertTrue(review.choices().size > 1, "nothing to withhold after $days days")
            assertTrue(CheckInGuidance.stillUnwell(listOf(ill), today, null, last))
            val held = WeeklyCoaching.whileUnwell(review)
            assertEquals(listOf("keep"), held.choices().map { it.id() })
            assertNotEquals(review.id(), held.id())
            assertFalse(held.recommendation()!!.contains("85%"))
        }
        val today = last.plusDays(10)
        // Only the runner says it has passed: a new answer, a reported return or a later run.
        assertFalse(
            CheckInGuidance.stillUnwell(listOf(ill, answer(today, Feeling.GOOD)), today, null, last)
        )
        assertFalse(CheckInGuidance.stillUnwell(listOf(ill), today, today, last))
        assertFalse(CheckInGuidance.stillUnwell(listOf(ill), today, null, today))
        // A return planned before falling ill, or a run on a day they feel ill, does not.
        assertTrue(CheckInGuidance.stillUnwell(listOf(ill), today, last, last))
        assertTrue(
            CheckInGuidance.stillUnwell(listOf(answer(today, Feeling.PAIN)), today, today, today)
        )
        assertFalse(
            CheckInGuidance.stillUnwell(listOf(answer(today, Feeling.MILD)), today, null, last)
        )
    }

    @Test
    fun aRaceNearbyOrAnEarlierOfferExplainsTheQuietSpell() {
        val last = monday.minusDays(8)
        val soon = version(monday.plusDays(6))
        assertNull(review(soon, recorded(soon, last), monday).repeat())
        val v = version()
        val runs = recorded(v, last)
        val first = review(v, runs, monday)
        val choice = assertNotNull(first.repeat())
        val accepted =
            PlanVersion(
                "v2",
                v.planId(),
                2,
                CoachingFixtures.instant(monday),
                "Weekly review: ${choice.label()}",
                v.goalSnapshot(),
                "",
                WeeklyCoaching.apply(v, first, choice, emptySet()),
            )
        assertNull(
            review(accepted, runs, monday.plusDays(2), listOf(v, accepted)).repeat(),
            "the same break is offered twice",
        )
    }

    @Test
    fun noRecordedRunningIsUnknownRatherThanABreak() {
        val v = version()
        assertNull(review(v, emptyList(), monday).repeat())
    }
}
