package org.racedaydreams.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** 0.31: a late background read during a test reset waits and then opens a complete database. */
@RunWith(AndroidJUnit4::class)
class TestDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @After fun cleanup() = TestDatabase.reset(context)

    @Test
    fun aLateReaderCannotReopenTheDatabaseBetweenCloseAndDelete() {
        TestDatabase.reset(context)
        ProfileDatabase.get(context)
            .writableDatabase
            .execSQL("INSERT INTO settings(setting_key,setting_value) VALUES('reset-probe','old')")
        val result = AtomicReference<Result<Int>>()
        lateinit var reader: Thread
        TestDatabase.reset(context) {
            reader =
                thread(name = "late-reader") {
                    result.set(
                        runCatching {
                            ProfileDatabase.get(context)
                                .readableDatabase
                                .rawQuery("SELECT 1 FROM settings WHERE setting_key='reset-probe'", null)
                                .use { it.count }
                        }
                    )
                }
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            while (reader.state != Thread.State.BLOCKED && result.get() == null) {
                assertTrue("The reader never started", System.nanoTime() < deadline)
                Thread.yield()
            }
            assertNull("The reader must wait for the whole reset", result.get())
        }
        reader.join(TimeUnit.SECONDS.toMillis(30))
        assertEquals(0, result.get().getOrThrow())
        assertEquals(
            ProfileDatabase.get(context).readableDatabase.version,
            org.racedaydreams.storage.ApplicationSchema.VERSION,
        )
    }
}
