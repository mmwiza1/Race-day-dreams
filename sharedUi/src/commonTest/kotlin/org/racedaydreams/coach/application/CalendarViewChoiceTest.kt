package org.racedaydreams.coach.application

import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.CoachUiState

/** With years of training a refresh takes a while. Changing the calendar view must not wait. */
class CalendarViewChoiceTest {
    private var stored = "Week"
    private val gates = ArrayDeque<CompletableDeferred<Unit>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val runner =
        CoachOperationRunner(
            scope,
            {
                val view = stored
                CompletableDeferred<Unit>().also { gates.addLast(it) }.await()
                CoachUiState(loading = false, calendarView = view)
            },
            Dispatchers.Unconfined,
        )

    private fun finishRead() = gates.removeFirst().complete(Unit)

    @AfterTest fun stop() = scope.cancel()

    @Test
    fun theViewChangesAtOnceAndAnEarlierReadCannotUndoIt() {
        runner.refresh()
        runner.chooseCalendarView("List") { stored = "List" }
        assertEquals("List", runner.current.calendarView)
        finishRead()
        assertEquals("List", runner.current.calendarView)
        assertEquals("List", stored)
        assertTrue(gates.isEmpty(), "Choosing a view must not read everything again")
        // Later reads follow what is stored again.
        stored = "Month"
        runner.refresh()
        finishRead()
        assertEquals("Month", runner.current.calendarView)
    }

    @Test
    fun aViewThatCannotBeSavedDoesNotStick() {
        runner.chooseCalendarView("List") { throw IllegalStateException("closed") }
        assertNotNull(runner.current.error)
        runner.refresh()
        finishRead()
        assertEquals("Week", runner.current.calendarView)
    }
}
