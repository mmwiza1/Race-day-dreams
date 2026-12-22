package org.racedaydreams.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Duration
import java.time.Instant
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.domain.strength.GymExecution
import org.racedaydreams.portability.BackupManager
import org.racedaydreams.storage.SqliteActivities
import org.racedaydreams.storage.SqliteClimbing

/**
 * Backups written by the 0.28.0-test1 source from [UpgradePathTest]'s synthetic data, kept as files
 * in this test's assets: they restore here, go round again unchanged, and are refused when altered.
 */
@RunWith(AndroidJUnit4::class)
class PublishedBackupCompatibilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before fun clear() = SqliteUserPreferencesRepository(context).clear()

    @After fun tidy() = SqliteUserPreferencesRepository(context).clear()

    private fun asset(name: String) = instrumentation.context.assets.open(name).use { it.readBytes() }

    private fun data() = JSONObject(FeatureStore(context).exportUserData().toString())

    @Test
    fun anAppBackupFrom028RestoresAndRoundTrips() {
        val manager = BackupManager(context, FeatureStore(context))
        manager.restoreFrom(ByteArrayInputStream(asset("backup-0.28.json")))
        assertRestored()
        val restored = data()
        val again = ByteArrayOutputStream().also { manager.exportTo(it) }.toByteArray()
        SqliteUserPreferencesRepository(context).clear()
        manager.restoreFrom(ByteArrayInputStream(again))
        assertRestored()
        assertEquals(restored.toString(), data().toString())
    }

    @Test
    fun aCompleteBackupFrom028RestoresAndRoundTrips() {
        CompleteBackup(context)
            .restoreFrom(ByteArrayInputStream(asset("backup-0.28-complete.zip")))
        assertRestored()
        val restored = data()
        val again = ByteArrayOutputStream().also { CompleteBackup(context).exportTo(it) }
        SqliteUserPreferencesRepository(context).clear()
        CompleteBackup(context).restoreFrom(ByteArrayInputStream(again.toByteArray()))
        assertEquals(restored.toString(), data().toString())
    }

    @Test
    fun anAlteredBackupFrom028IsRefusedAndReplacesNothing() {
        FeatureStore(context).putSetting("starting.path", "record")
        val before = data().toString()
        val text = asset("backup-0.28.json").decodeToString()
        val altered = text.replace("Upgrade Half", "Upgrade Full")
        assertNotEquals(text, altered)
        assertThrows(IOException::class.java) {
            BackupManager(context, FeatureStore(context))
                .restoreFrom(ByteArrayInputStream(altered.toByteArray()))
        }
        assertEquals(before, data().toString())
    }

    private fun assertRestored() {
        val database = AndroidSqlConnection.forApplication(context)
        val runs = FeatureStore(context).activities().associateBy { it.id() }
        assertEquals(setOf("upgrade-running", "upgrade-corrected"), runs.keys)
        assertEquals(5200.0, runs.getValue("upgrade-corrected").distanceMetres()!!, 0.0)
        assertEquals(Duration.ofSeconds(1750), runs.getValue("upgrade-corrected").movingTime())
        assertEquals(
            setOf("record-upgrade-deleted-import"),
            SqliteActivities(database, Instant::now).excludedImports("health-connect"),
        )
        assertEquals(1, SqliteClimbing(database).sessions().size)
        assertEquals("upgrade-active", CoachingStore(context).current()!!.id())
        val workout =
            SqliteGymExecutionRepository(context).load("upgrade-corrected-workout")!!.execution()
        assertEquals(listOf(8), workout.actualSets().map { it.actual().reps() })
        assertTrue(workout.events().any { it.type() == GymExecution.EventType.SET_REMOVED })
        assertNotNull(SqliteUserPreferencesRepository(context).loadDraft())
        context
            .let { ProfileDatabase.get(it).readableDatabase }
            .rawQuery("PRAGMA foreign_key_check", null)
            .use { assertEquals(0, it.count) }
    }
}
