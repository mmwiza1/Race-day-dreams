package org.racedaydreams.domain.preparation026

import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.coaching025.Fixtures025
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.strength.*

/**
 * 0.26 Parts 9E–9F: integration rules behind the production screens — progress lifecycle, short
 * session budgets, Q-Rope rehearsal, rest classification, running context signals and wording.
 */
class PreparationIntegration026Test {
    private val now: Instant = Instant.parse("2027-02-01T18:00:00Z")

    private class MemorySettings : SettingsRepository {
        val values = HashMap<String, String>()

        override fun getSetting(key: String): String? = values[key]

        override fun putSetting(key: String, value: String) {
            values[key] = value
        }

        override fun removeSetting(key: String) {
            values.remove(key)
        }
    }

    private fun slot(id: String, load: Double? = null, slotId: String = id) =
        GymWorkoutDefinition.Slot(
            slotId,
            Fixtures025.exercise(id),
            GymWorkoutDefinition.Target(3, 5, 8, null, null, null, 120, load),
            null,
        )

    private fun generated(minutes: Int, focus: GymNowWorkouts.Focus) =
        GymNowWorkouts.generate(
                "now",
                now,
                GymNowWorkouts.Request(
                    minutes,
                    setOf("full gym"),
                    focus,
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Effort.RPE,
                ),
            )
            .definition()
            .slots()

    private fun run(id: String, start: Instant, planned: String? = null) =
        ActivityRecord(
            id,
            SourceIdentity("native", id, null),
            start,
            start.plusSeconds(1_800),
            null,
            null,
            5_000.0,
            null,
            null,
            null,
            null,
            null,
            null,
            "",
            emptyList(),
            emptyList(),
            planned,
            null,
        )

    // ----- Progress lifecycle (9E) -----

    @Test
    fun progressKeepsAdjustmentsAndSessionLengthAndRejectsBadValues() {
        val progress =
            PreparationProgress(PreparationDiscipline.STRENGTH, "w;1=x", sessionMinutes = 20)
                .complete("pulse")
                .adjust("hip-airplane", 6)
                .adjust("plank", 9_999)
        assertEquals(600, progress.adjustments["plank"], "adjustments are bounded")
        val text = PreparationProgressCodec.encode(progress)
        assertEquals(progress, PreparationProgressCodec.decode(text))
        val tampered = text.replace("m=20", "m=999").replace("hip-airplane:6", "hip-airplane:0")
        val decoded = assertNotNull(PreparationProgressCodec.decode(tampered))
        assertNull(decoded.sessionMinutes, "out-of-range session length is ignored")
        assertNull(decoded.adjustments["hip-airplane"], "out-of-range adjustment is ignored")
        assertEquals(setOf("pulse"), decoded.completedItems)
        val skipped = progress.skip()
        assertTrue(skipped.resume().completedItems.contains("pulse"), "resume keeps ticks")
        assertFalse(skipped.resume().skipped)
    }

    @Test
    fun cleanupKeepsOnlyResumableWorkoutsAndNeverAppliesStaleProgress() {
        val settings = MemorySettings()
        val stored = PreparationProgress(PreparationDiscipline.RUNNING, "plan-a").complete("jog")
        PreparationProgressStore.write(settings, stored)
        assertEquals(
            PreparationProgress(PreparationDiscipline.RUNNING, "plan-b"),
            PreparationProgressStore.read(settings, PreparationDiscipline.RUNNING, "plan-b"),
            "another workout never sees this progress",
        )
        assertFalse(
            PreparationProgressStore.clearUnless(
                settings,
                PreparationDiscipline.RUNNING,
                setOf("plan-a"),
            )
        )
        assertEquals(
            stored,
            PreparationProgressStore.read(settings, PreparationDiscipline.RUNNING, "plan-a"),
        )
        assertTrue(
            PreparationProgressStore.clearUnless(
                settings,
                PreparationDiscipline.RUNNING,
                setOf("plan-b"),
            )
        )
        assertTrue(settings.values.isEmpty(), "completed or past workout's progress is removed")
        settings.putSetting(PreparationProgressStore.key(PreparationDiscipline.STRENGTH), "garbage")
        assertTrue(
            PreparationProgressStore.clearUnless(
                settings,
                PreparationDiscipline.STRENGTH,
                setOf("anything"),
            ),
            "corrupt records are removed",
        )
        assertFalse(
            PreparationProgressStore.clearUnless(settings, PreparationDiscipline.STRENGTH, setOf())
        )
    }

    @Test
    fun liveRunningKeysAreUpcomingUnlinkedWorkoutsAndTodaysRunNow() {
        val today = LocalDate.of(2027, 2, 1)
        fun workout(id: String, date: LocalDate) =
            PlannedWorkout(
                id,
                date,
                WorkoutCategory.EASY_RUN,
                5.0,
                null,
                listOf(
                    WorkoutSegment(WorkoutSegment.Kind.RUN, 5.0, null, null, null, null, null, null)
                ),
                null,
            )
        val keys =
            RunningPreparationSignals.liveKeys(
                listOf(
                    workout("past", today.minusDays(1)),
                    workout("today", today),
                    workout("done", today),
                    workout("later", today.plusDays(2)),
                ),
                listOf(run("r", now, planned = "done")),
                today,
            )
        assertEquals(setOf("today", "later", "run-now:2027-02-01"), keys)
    }

    // ----- Short sessions and the 20/30/45/75 duration table (9E) -----

    @Test
    fun shortSessionsKeepPreparationProportionate() {
        val rows = ArrayList<String>()
        for (minutes in listOf(20, 30, 45, 75)) for (focus in GymNowWorkouts.Focus.entries) {
            val slots = generated(minutes, focus)
            val ctx =
                StrengthPreparationContext(
                    slots,
                    minutes,
                    GymProgramme.Experience.INTERMEDIATE,
                    emptyList(),
                    now,
                    GymNowWorkouts.capabilities(setOf("full gym")),
                )
            val options = StrengthPreparation.options(ctx)
            val quick = options.plans.getValue(PreparationLevel.QUICK).estimatedSeconds
            val standard = options.plans.getValue(PreparationLevel.STANDARD).estimatedSeconds
            val extended = options.plans[PreparationLevel.EXTENDED]?.estimatedSeconds
            val session = minutes * 60
            val share = standard * 100.0 / session
            rows +=
                "%d\t%s\t%d\t%d\t%s\t%.0f%%"
                    .format(minutes, focus, quick, standard, extended ?: "-", share)
            assertTrue(quick < standard, "Quick is shorter than Standard: $minutes $focus")
            if (minutes <= 30) {
                assertTrue(standard <= session * 0.30 + 1, "$minutes $focus $standard")
                assertTrue(quick <= session * 0.20 + 1, "$minutes $focus $quick")
            }
            if (minutes == 20)
                assertTrue(standard < 7 * 60, "20 min: not the 7-minute (35%) default")
        }
        println("PREP_DURATION minutes\tfocus\tquick_s\tstandard_s\textended_s\tstandard_share")
        rows.forEach { println("PREP_DURATION $it") }
    }

    @Test
    fun savedWorkoutsWithoutASessionLengthKeepTheFullReservation() {
        assertEquals(
            300,
            StrengthPreparation.budgetSeconds(
                null,
                PreparationLevel.STANDARD,
                StrengthPreparation.Focus.FULL,
                emptyList(),
                300,
            ),
        )
        assertEquals(
            300,
            StrengthPreparation.budgetSeconds(
                20,
                PreparationLevel.EXTENDED,
                StrengthPreparation.Focus.FULL,
                emptyList(),
                300,
            ),
            "Extended may take longer; it says so",
        )
        assertEquals(
            180,
            StrengthPreparation.budgetSeconds(
                20,
                PreparationLevel.STANDARD,
                StrengthPreparation.Focus.LIGHT,
                emptyList(),
                600,
            ),
        )
    }

    // ----- Q-Rope (9E) -----

    @Test
    fun qRopeGetsAShortQualitativeRehearsalWithoutKilograms() {
        val ctx =
            StrengthPreparationContext(
                listOf(slot("q-rope-tall-kneeling-pull")),
                30,
                GymProgramme.Experience.INTERMEDIATE,
                emptyList(),
                now,
                null,
            )
        val standard = StrengthPreparation.plan(ctx, PreparationLevel.STANDARD)
        val rehearsal = standard.items.single { it.id == "rehearse:q-rope-tall-kneeling-pull" }
        assertEquals(30, rehearsal.estimatedSeconds)
        assertNull(rehearsal.warmUpSets, "no numeric warm-up sets")
        assertFalse(PreparationText.dose(rehearsal.dose).contains("kg"))
        assertTrue(standard.items.none { it.warmUpSets?.basis == WarmUpBasis.PLANNED_WORKING_LOAD })
        val quick = StrengthPreparation.plan(ctx, PreparationLevel.QUICK)
        assertTrue(quick.items.none { it.id.startsWith("rehearse:") })
    }

    // ----- Rest classification (9E, F26-10) -----

    @Test
    fun restFollowsTheSavedWarmUpFlagAndLeavesWorkingRestUnchanged() {
        val guidance =
            WarmUpSetPlanner.plan(
                slot("back-squat", load = 100.0),
                emptyList(),
                now,
                PreparationLevel.STANDARD,
                GymProgramme.Experience.INTERMEDIATE,
            )
        assertTrue(guidance.rest.isNotEmpty())
        assertEquals(150, WarmUpRest.afterLastSet(emptyList(), 150, guidance))
        assertEquals(
            guidance.rest[0].suggestedSeconds,
            WarmUpRest.afterLastSet(listOf(true), 150, guidance),
        )
        assertEquals(
            guidance.rest.last().suggestedSeconds,
            WarmUpRest.afterLastSet(List(9) { true }, 150, guidance),
            "more warm-ups than suggested use the last guidance",
        )
        assertEquals(150, WarmUpRest.afterLastSet(listOf(true, false), 150, guidance))
        guidance.rest.forEach { assertTrue(it.suggestedSeconds < 150) }
    }

    // ----- Running context signals (9E) -----

    @Test
    fun runnerStatusComesOnlyFromRecordedRuns() {
        assertEquals(RunnerStatus.BEGINNER, RunningPreparationSignals.runner(emptyList(), now))
        assertEquals(
            RunnerStatus.ESTABLISHED,
            RunningPreparationSignals.runner(listOf(run("a", now.minusSeconds(3 * 86_400))), now),
        )
        assertEquals(
            RunnerStatus.RETURNING,
            RunningPreparationSignals.runner(listOf(run("a", now.minusSeconds(40 * 86_400))), now),
        )
    }

    @Test
    fun recentLegTrainingUsesTheExistingRecoveryExposure() {
        fun heavy(day: LocalDate) =
            Fixtures025.session("s$day", day, null, Fixtures025.sets("back-squat", 6, 5, 100.0))
        assertTrue(
            RunningPreparationSignals.recentDemandingLowerBody(
                listOf(heavy(LocalDate.of(2027, 1, 31))),
                now,
            )
        )
        assertFalse(
            RunningPreparationSignals.recentDemandingLowerBody(
                listOf(heavy(LocalDate.of(2027, 1, 29))),
                now,
            ),
            "older than 48 hours",
        )
        val arms =
            Fixtures025.session(
                "arms",
                LocalDate.of(2027, 1, 31),
                null,
                Fixtures025.sets("dumbbell-bench-press", 6, 8, 30.0),
            )
        assertFalse(RunningPreparationSignals.recentDemandingLowerBody(listOf(arms), now))
    }

    @Test
    fun runNowUsesEasyRunPreparationWithNoMileage() {
        val base = RunningPreparationSignals.unplanned()
        val ctx =
            RunningPreparationSignals.context(base, emptyList(), emptyList(), now, indoor = true)
        assertEquals(RunnerStatus.BEGINNER, ctx.runner)
        val plan = RunningPreparation.plan(ctx, PreparationLevel.STANDARD)
        assertTrue(plan.items.none { it.movementId == "stride" }, "cautious runner: no strides")
        assertTrue(plan.estimatedSeconds <= plan.reservedSeconds, "fits the existing routine time")
    }

    // ----- Wording (9E) -----

    @Test
    fun summaryShowsOptionalModeTimeAndProgress() {
        val ctx =
            StrengthPreparationContext(
                listOf(slot("back-squat", load = 100.0)),
                45,
                GymProgramme.Experience.INTERMEDIATE,
                emptyList(),
                now,
                GymNowWorkouts.capabilities(setOf("full gym")),
            )
        val plan = StrengthPreparation.plan(ctx, PreparationLevel.STANDARD)
        val progress =
            PreparationProgress(PreparationDiscipline.STRENGTH, "w").complete(plan.items.first().id)
        val text = PreparationText.summary(plan, progress, emptySet())
        assertTrue(text.startsWith("Optional preparation · Standard ·"), text)
        assertTrue(text.contains("1 of ${plan.items.size} done"), text)
        assertTrue(PreparationText.summary(plan, progress.skip(), emptySet()).endsWith("Skipped"))
        assertEquals(
            "8 reps each side",
            PreparationText.dose(
                PreparationDose.Repetitions(8, ExerciseConventions.Count.EACH_SIDE)
            ),
        )
    }
}
