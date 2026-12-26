package org.racedaydreams.coach.application

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** Session ownership rules of the process-scoped runtime, without a database. */
class IosAppRuntimeTest {
    private class Session(val number: Int)

    private val opens = mutableListOf<CompletableDeferred<Session>>()
    private val closedSessions = mutableListOf<Session>()

    private val runtime =
        IosAppRuntime(
            openSession = { CompletableDeferred<Session>().also { opens += it }.await() },
            closeSession = { closedSessions += it },
            scope = CoroutineScope(Dispatchers.Unconfined),
            mainThread = { true },
        )

    @Test
    fun startOpensExactlyOneSessionHoweverOftenItIsCalled() {
        runtime.start()
        runtime.start()
        runtime.retry() // Ignored: nothing failed.
        assertEquals(1, opens.size)
        assertIs<IosAppRuntime.State.Opening>(runtime.state.value)
        assertNull(runtime.session)
        val session = Session(1)
        opens.single().complete(session)
        assertEquals(IosAppRuntime.State.Ready(session, 1), runtime.state.value)
        assertSame(session, runtime.session)
        runtime.start()
        assertEquals(1, opens.size)
        assertEquals(1, runtime.opened)
        assertEquals(0, runtime.closed)
    }

    @Test
    fun aFailedStartCanBeRetried() {
        runtime.start()
        opens.single().completeExceptionally(IllegalStateException("Disk unavailable."))
        assertEquals(IosAppRuntime.State.Failed("Disk unavailable."), runtime.state.value)
        runtime.retry()
        assertEquals(2, opens.size)
        opens.last().complete(Session(1))
        assertIs<IosAppRuntime.State.Ready<Session>>(runtime.state.value)
        assertEquals(1, runtime.opened)
    }

    @Test
    fun restoreClosesTheOldSessionBeforeOpeningItsReplacement() {
        runtime.start()
        val first = Session(1)
        opens.single().complete(first)
        var replaced = 0
        var restoredInto: Session? = null
        val started =
            runtime.restore(
                restoreInto = { restoredInto = it },
                onError = { error("unexpected $it") },
                onReplaced = { replaced++ },
            )
        assertTrue(started)
        assertSame(first, restoredInto)
        assertEquals(listOf(first), closedSessions)
        // Screens see no session between the close and the reopen.
        assertIs<IosAppRuntime.State.Opening>(runtime.state.value)
        assertEquals(0, replaced)
        val second = Session(2)
        opens.last().complete(second)
        assertEquals(IosAppRuntime.State.Ready(second, 2), runtime.state.value)
        assertEquals(1, replaced)
        assertEquals(2, runtime.opened)
        assertEquals(1, runtime.closed)
    }

    @Test
    fun aFailedRestoreKeepsTheOpenSessionAndResetsNothing() {
        runtime.start()
        val first = Session(1)
        opens.single().complete(first)
        var message: String? = null
        var replaced = 0
        runtime.restore(
            restoreInto = { throw IllegalArgumentException("Not a Race Day Dreams backup.") },
            onError = { message = it },
            onReplaced = { replaced++ },
        )
        assertEquals("Not a Race Day Dreams backup.", message)
        assertEquals(IosAppRuntime.State.Ready(first, 1), runtime.state.value)
        assertTrue(closedSessions.isEmpty())
        assertEquals(0, replaced)
        assertEquals(1, opens.size)
    }

    @Test
    fun restoreIsRefusedWithoutAnOpenSession() {
        runtime.start()
        val started = runtime.restore({ error("must not run") }, { error("must not run") }, {})
        assertEquals(false, started)
        assertIs<IosAppRuntime.State.Opening>(runtime.state.value)
    }

    @Test
    fun deletingClosesTheSessionErasesAndOpensANewOne() {
        runtime.start()
        val first = Session(1)
        opens.single().complete(first)
        var closedBeforeErase = false
        val results = mutableListOf<Exception?>()
        assertTrue(
            runtime.delete({ closedBeforeErase = closedSessions == listOf(first) }) {
                results += it
            }
        )
        assertTrue(closedBeforeErase)
        assertTrue(results.isEmpty(), "The result waits for the new session")
        val second = Session(2)
        opens.last().complete(second)
        assertEquals(IosAppRuntime.State.Ready(second, 2), runtime.state.value)
        assertEquals(listOf<Exception?>(null), results)
    }

    @Test
    fun aFailedDeletionStillReopensAndSaysSo() {
        runtime.start()
        assertEquals(false, runtime.delete({ error("must not run") }) { error("must not run") })
        opens.single().complete(Session(1))
        var problem: Exception? = null
        runtime.delete({ throw IllegalStateException("The file is in use.") }) { problem = it }
        opens.last().complete(Session(2))
        assertEquals("The file is in use.", problem?.message)
        assertIs<IosAppRuntime.State.Ready<Session>>(runtime.state.value)
    }
}
