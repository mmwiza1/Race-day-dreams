package org.racedaydreams.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.DayOfWeek
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.application.*
import org.racedaydreams.domain.*
import org.racedaydreams.storage.*

/**
 * UX26-034: the goal draft iOS uses, on a database file that is closed and reopened after every
 * change, as ending the app does.
 */
@RunWith(AndroidJUnit4::class)
class GoalDraftCoordinatorTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var scope: CoroutineScope
    private lateinit var operations: CoachOperationRunner
    private lateinit var profiles: SqliteAthleteProfile
    private lateinit var drafts: GoalDraftCoordinator

    private val goal =
        UserProfile(
            RaceGoal(RaceDistance.TEN_K, "", null, GoalMode.FINISH, null),
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
                2,
                null,
                emptySet(),
                ScheduleType.FLEXIBLE,
                UnitSystem.METRIC,
            ),
            false,
        )

    @Before
    fun create() {
        remove()
        open()
    }

    @After
    fun delete() {
        scope.cancel()
        remove()
    }

    private fun remove() {
        ProfileDatabase.get(context).close()
        context.deleteDatabase(ProfileDatabase.NAME)
    }

    private fun open() {
        val database = AndroidSqlTestConnection(ProfileDatabase.get(context).writableDatabase)
        profiles = SqliteAthleteProfile(database)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        operations =
            CoachOperationRunner(
                scope,
                {
                    CoachUiState(
                        loading = false,
                        profile = profiles.load(),
                        draft = profiles.loadDraft(),
                    )
                },
                Dispatchers.Unconfined,
            )
        drafts =
            GoalDraftCoordinator(
                scope,
                operations,
                ProfileOperations(profiles, SqliteSettings(database)),
            )
        operations.refresh()
    }

    /** Nothing in memory survives: a new connection, session scope and coordinator. */
    private fun endAndReopenTheApp() {
        scope.cancel()
        ProfileDatabase.get(context).close()
        open()
    }

    @Test
    fun everyChangeIsStillThereAfterTheAppEnds() {
        for (answer in listOf("one", "two", "three")) {
            drafts.changed("""{"answer":"$answer"}""")
            endAndReopenTheApp()
            assertEquals("""{"answer":"$answer"}""", operations.current.draft)
        }
    }

    @Test
    fun savingTheGoalRemovesTheDraft() {
        drafts.changed("""{"answer":"kept"}""")
        var saved = 0
        drafts.save(goal, false) { saved++ }
        endAndReopenTheApp()
        assertEquals(1, saved)
        assertEquals(goal, operations.current.profile)
        assertNull(operations.current.draft)
    }

    @Test
    fun aSecondTapOrLateChangeWhileSavingIsIgnored() {
        drafts.changed("""{"answer":"first"}""")
        var saved = 0
        val release = CompletableDeferred<Unit>()
        // Another command is still running, so the save has to wait for it.
        operations.submit { release.await() }
        drafts.save(goal, false) { saved++ }
        drafts.save(goal, false) { saved++ }
        drafts.changed("""{"answer":"late"}""")
        release.complete(Unit)
        endAndReopenTheApp()
        assertEquals(1, saved)
        assertNull(operations.current.draft)
    }

    @Test
    fun aRefusedSaveKeepsTheAnswersAndTheSavedGoal() {
        drafts.changed("""{"answer":"kept"}""")
        val unsupported =
            UserProfile(
                goal.raceGoal(),
                TrainingPreferences(
                    TrainingStrategy.PERFORMANCE,
                    setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
                    2,
                    null,
                    emptySet(),
                    ScheduleType.FLEXIBLE,
                    UnitSystem.METRIC,
                ),
                false,
            )
        drafts.save(unsupported, false) { fail("An unsupported goal was saved.") }
        assertNotNull(operations.current.error)
        endAndReopenTheApp()
        assertEquals("""{"answer":"kept"}""", operations.current.draft)
        assertNull(operations.current.profile)
    }

    @Test
    fun discardedAnswersStayDiscarded() {
        drafts.changed("""{"answer":"gone"}""")
        drafts.discard()
        assertNull(operations.current.draft)
        endAndReopenTheApp()
        assertNull(operations.current.draft)
    }
}
