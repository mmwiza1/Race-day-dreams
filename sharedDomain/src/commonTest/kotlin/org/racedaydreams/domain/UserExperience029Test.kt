package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.coaching.PlanFeasibility
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.*
import org.racedaydreams.domain.time.*

class UserExperience029Test {
    @Test
    fun beginnersSeeOneGentleWarmUpAndEstablishedRunnersKeepTheirChoice() {
        fun options(runner: RunnerStatus, category: WorkoutCategory = WorkoutCategory.EASY_RUN) =
            RunningPreparation.options(
                RunningPreparationContext(
                    category,
                    listOf(
                        WorkoutSegment(
                            WorkoutSegment.Kind.WARM_UP,
                            null,
                            Durations.ofMinutes(5),
                            null,
                            null,
                            null,
                            null,
                            "Warm up",
                        )
                    ),
                    runner = runner,
                )
            )
        assertTrue(options(RunnerStatus.BEGINNER).sameForEveryLevel())
        // Without a warm-up segment, Quick and Standard are the same jog but Extended adds to it.
        val unplanned =
            RunningPreparation.options(
                RunningPreparationContext(WorkoutCategory.EASY_RUN, runner = RunnerStatus.BEGINNER)
            )
        assertEquals(
            listOf(PreparationLevel.STANDARD, PreparationLevel.EXTENDED),
            unplanned.choices().keys.toList(),
        )
        assertFalse(options(RunnerStatus.ESTABLISHED).sameForEveryLevel())
        assertFalse(
            options(RunnerStatus.ESTABLISHED, WorkoutCategory.INTERVALS).sameForEveryLevel()
        )
    }

    @Test
    fun weeklyReviewNamesAnAdjustmentOnlyWhenOneIsSuggested() {
        val noticed =
            WeeklyReviewData(emptyList(), listOf("Effort is rising"), "No adjustment", true)
        assertEquals("Worth a look", noticed.headline(3))
        assertEquals("No adjustment required", noticed.recommendationTitle())
        val change = WeeklyReviewData(emptyList(), listOf("Effort is rising"), "Hold volume", false)
        assertEquals("An adjustment is suggested", change.headline(3))
        assertEquals("Review completed", change.headline(3, decided = true))
        val quiet = WeeklyReviewData(emptyList(), emptyList(), "No adjustment", true)
        assertEquals("Still learning your training", quiet.headline(1))
        assertEquals("Training is on track", quiet.headline(3))
    }

    @Test
    fun aFeasibilityAcknowledgementLapsesWhenTheGoalOrVerdictChanges() {
        fun goal(day: Int) =
            RaceGoal(
                RaceDistance.MARATHON,
                "Private race",
                CalendarDates.of(2027, 1, day),
                GoalMode.FINISH,
                null,
            )
        fun verdict(level: PlanFeasibility.Level) =
            PlanFeasibility.Assessment(level, "h", emptyList(), emptyList())
        val limited = verdict(PlanFeasibility.Level.NOT_SUPPORTED)
        val key = PlanFeasibility.noticeKey(goal(10), limited)
        assertEquals(key, PlanFeasibility.noticeKey(goal(10), limited))
        assertNotEquals(key, PlanFeasibility.noticeKey(goal(11), limited))
        assertNotEquals(
            key,
            PlanFeasibility.noticeKey(goal(10), verdict(PlanFeasibility.Level.SUPPORTED)),
        )
        assertFalse("Private" in key)
    }

    @Test
    fun restoreMessagesGiveCountsOrSayNothingChanged() {
        assertTrue(
            "1 run, 2 strength workouts and 0 bouldering sessions" in
                BackupText.restored(BackupText.Counts(1, 2, 0)).detail
        )
        for (reason in
            listOf(
                "Backup checksum mismatch",
                "This backup version is not supported by this app.",
                "Unsupported/incomplete backup",
                "Finish or recover the current run before restore",
                "This backup contains invalid data. Your existing data was not replaced.",
                null,
            )) {
            val failed = BackupText.restoreFailed(reason)
            assertFalse(failed.restored)
            assertTrue(failed.detail.endsWith(BackupText.UNCHANGED), failed.detail)
        }
        assertTrue("integrity" in BackupText.restoreFailed("Backup checksum mismatch").detail)
        // Android's reader already says that nothing changed; it is said once.
        assertEquals(
            "This backup is damaged. ${BackupText.UNCHANGED}",
            BackupText.restoreFailed("This backup is damaged. Your existing data was not changed.")
                .detail,
        )
        assertTrue(
            "Update the app" in
                BackupText.restoreFailed("This backup version is not supported by this app.").detail
        )
    }

    @Test
    fun unfinishedWorkSaysWhatIsKept() {
        val at = Instants.ofEpochSecond(1_795_000_000)
        val gym = UnfinishedWork(UnfinishedWork.Kind.STRENGTH, at, 1500, "Upper", 1)
        assertEquals("Unfinished workout", gym.heading())
        assertEquals("Upper · Started 3 Dec · 1 set saved · 25 min kept", gym.detail("3 Dec"))
        val live = UnfinishedWork(UnfinishedWork.Kind.RUN, at, 1500, live = true)
        assertEquals("Run in progress" to "Return to run", live.heading() to live.action())
    }
}
