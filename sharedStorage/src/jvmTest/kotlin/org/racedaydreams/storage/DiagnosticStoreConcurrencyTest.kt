package org.racedaydreams.storage

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.*
import org.racedaydreams.domain.diagnostics.*

/** Real threads and a real file: many callers, one ordered and complete history. */
class DiagnosticStoreConcurrencyTest {
    @Test
    fun concurrentCallersLoseNothingAndKeepEachCallersOrder() {
        val path = java.io.File.createTempFile("diagnostics", ".jsonl")
        val executor = Executors.newSingleThreadScheduledExecutor()
        val queue =
            object : DiagnosticQueue {
                override fun post(action: () -> Unit) = executor.execute(action)

                override fun postDelayed(delayMillis: Long, action: () -> Unit) {
                    executor.schedule(action, delayMillis, TimeUnit.MILLISECONDS)
                }

                override fun <T : Any> await(timeoutMillis: Long, action: () -> T): T? =
                    executor.submit<T> { action() }.get(timeoutMillis, TimeUnit.MILLISECONDS)
            }
        val file =
            object : DiagnosticFile {
                override fun read() = path.readText()

                override fun write(text: String) = path.writeText(text)

                override fun delete() {
                    path.delete()
                }

                override fun size() = path.length()
            }
        try {
            val store = DiagnosticStore(file, queue, System::currentTimeMillis)
            store.start()
            val go = CountDownLatch(1)
            val callers =
                (0 until 8).map { caller ->
                    thread {
                        go.await()
                        repeat(50) {
                            store.record(
                                DiagnosticEvent(
                                    System.currentTimeMillis(),
                                    "strength",
                                    "op-$caller-$it",
                                    if (it % 10 == 0) DiagnosticOutcome.FAILED
                                    else DiagnosticOutcome.COMPLETED,
                                )
                            )
                        }
                    }
                }
            go.countDown()
            callers.forEach { it.join() }
            store.flushNow(5_000)
            val saved = path.readLines().map { DiagnosticEventJson.decode(it).operation }
            assertEquals(400, saved.size)
            for (caller in 0 until 8) assertEquals(
                (0 until 50).map { "op-$caller-$it" },
                saved.filter { it.startsWith("op-$caller-") },
            )
        } finally {
            executor.shutdownNow()
            path.delete()
        }
    }
}
