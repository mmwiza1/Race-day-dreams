package org.racedaydreams.coach

import android.app.Activity
import android.app.Application
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneOffset
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.coach.application.AndroidSettingsPlatform
import org.racedaydreams.data.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.reminders.EveningReminders
import org.racedaydreams.storage.PortableLegacyStrengthFingerprint;
import org.racedaydreams.storage.SqliteGymExecutions

/**
 * OUT-09: "Export local backup" with years of gym history, through the code the button runs. The
 * earlier proof stopped at the storage code and missed that the button gathered the whole file in
 * memory. The workouts are invented, each with a note of 9,500 letters: 900 make about 31 MB.
 */
@RunWith(AndroidJUnit4::class)
class BackupButton043Test {
    @get:Rule val compose = createEmptyComposeRule()
    private val app: Application
        get() = ApplicationProvider.getApplicationContext()

    private val file by lazy { File(app.filesDir, "chosen-by-the-athlete.json") }
    private var scenario: ActivityScenario<CoachActivity>? = null
    private var picker: Instrumentation.ActivityMonitor? = null

    @Before fun clear() = platform().reset()

    @After
    fun close() {
        scenario?.close()
        picker?.let { InstrumentationRegistry.getInstrumentation().removeMonitor(it) }
        file.delete()
        clear()
    }

    private fun platform(open: ((Uri) -> OutputStream?)? = null): AndroidSettingsPlatform {
        val profiles = SqliteUserPreferencesRepository(app)
        val reminders = EveningReminders(app, FeatureStore(app))
        return if (open == null) AndroidSettingsPlatform(app, profiles, reminders)
        else AndroidSettingsPlatform(app, profiles, reminders, open)
    }

    private val database
        get() = AndroidSqlConnection.forApplication(app)

    /** Real finished workouts, written by the same code that records one. */
    private fun train(first: Int, count: Int) {
        val at = Instant.parse("2020-01-01T08:00:00Z")
        val gym =
            SqliteGymExecutions(
                database,
                { at.plusSeconds(90_000_000) },
                PortableLegacyStrengthFingerprint,
            )
        val bench = requireNotNull(ExerciseCatalog.definition("bench-press")).exercise()
        database.transaction {
            for (index in first until first + count) {
                fun tick(after: Long) =
                    (index * 10_000L + after).let {
                        GymExecution.Tick("boot", 1_000_000 + it, at.plusSeconds(it / 1000))
                    }
                val engine =
                    GymExecutionEngine.start(
                        "history-$index",
                        GymExecution.Origin.FREE,
                        null,
                        null,
                        ZoneOffset.UTC,
                        tick(0),
                    )
                var stored = gym.start(engine.snapshot())
                engine.addExercises(
                    listOf(GymWorkoutDefinition.Slot("bench", bench, null, null)),
                    tick(10),
                )
                stored = gym.save(engine.snapshot(), stored.revision())
                for (set in 0 until 5) engine.saveSet(
                    "bench",
                    StrengthSession.SetEntry("set-$set", 6, 50.0, 7.0, false),
                    tick(1_000L + set),
                )
                gym.finish(
                    engine.finish(tick(2_000), null, "n".repeat(9_500), true),
                    stored.revision(),
                )
            }
        }
    }

    private fun workouts() =
        database.query("SELECT id FROM strength_sessions").size

    private fun leftovers() =
        app.cacheDir.listFiles().orEmpty().filter { it.name.startsWith("backup-") }

    /** 900 workouts with the real button, and back again; then 1,800 and 3,600. */
    @Test
    fun yearsOfTrainingAreBackedUpByTheButtonAndRestored() {
        FeatureStore(app).settingsRepository().putSetting("starting.path", "record")
        train(0, 900)
        pressExport()
        compose.waitUntil(180_000) {
            compose
                .onAllNodesWithText("Backup saved to the file", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        scenario!!.close()
        assertTrue("${file.length()}", file.length() > 28_000_000)
        assertEquals(emptyList<File>(), leftovers())
        clear()
        assertEquals(0, workouts())
        platform().restoreBackup(Uri.fromFile(file))
        assertEquals(900, workouts())

        // The longer histories take minutes and use the same shared code on every version.
        if (android.os.Build.VERSION.SDK_INT != 35) return

        train(900, 900)
        platform().exportBackup(Uri.fromFile(file))
        assertTrue("${file.length()}", file.length() > 56_000_000)
        report("1800")

        train(1_800, 1_800)
        // Checking the finished file still needs memory that grows with the history. If this
        // device cannot give it, the athlete must be told and nothing may change.
        try {
            platform().exportBackup(Uri.fromFile(file))
            assertTrue("${file.length()}", file.length() > 112_000_000)
            report("3600")
        } catch (refused: IllegalArgumentException) {
            assertTrue(refused.message, refused.message!!.contains("enough free memory"))
            report("3600 refused for memory")
        }
        assertEquals(3_600, workouts())
        assertEquals(emptyList<File>(), leftovers())
    }

    private fun report(what: String) {
        android.util.Log.i(
            "GymBackupFixture",
            "OUT-09 $what: ${file.length()} bytes, heap limit ${Runtime.getRuntime().maxMemory()}",
        )
    }

    @Test
    fun aFullOrClosedPlaceIsExplainedAndTheTrainingIsKept() {
        train(0, 3)
        fun refusal(platform: AndroidSettingsPlatform, uri: Uri) =
            assertThrows(IllegalArgumentException::class.java) { platform.exportBackup(uri) }
                .message
                .orEmpty()

        // The place takes a few blocks and is then full, or goes away while it is written.
        var taken = 0
        val full =
            object : OutputStream() {
                override fun write(byte: Int) = write(ByteArray(1), 0, 1)

                override fun write(bytes: ByteArray, from: Int, length: Int) {
                    taken += length
                    if (taken > 16_000) throw IOException("No space left on device")
                    file.appendBytes(bytes.copyOfRange(from, from + length))
                }
            }
        val said = refusal(platform { full }, Uri.fromFile(file))
        assertTrue(said, said.contains("could not be saved completely"))
        // What was left there is an incomplete backup. It is refused and replaces nothing.
        assertThrows(IllegalArgumentException::class.java) {
            platform().restoreBackup(Uri.fromFile(file))
        }
        assertEquals(3, workouts())

        val gone = Uri.fromFile(File(app.cacheDir, "no-such-folder/backup.json"))
        val closed = refusal(platform(), gone)
        assertTrue(closed, closed.contains("could not be opened"))
        assertTrue(refusal(platform { null }, gone).contains("could not be opened"))
        assertEquals(3, workouts())
        assertEquals(emptyList<File>(), leftovers())

        // Afterwards the same place works, and an older file there is replaced completely.
        file.writeText("x".repeat(500_000))
        platform().exportBackup(Uri.fromFile(file))
        assertTrue(file.length() < 500_000)
        clear()
        platform().restoreBackup(Uri.fromFile(file))
        assertEquals(3, workouts())
    }

    private fun pressExport() {
        picker =
            object : Instrumentation.ActivityMonitor() {
                    override fun onStartActivity(intent: Intent) =
                        if (intent.action == Intent.ACTION_CREATE_DOCUMENT)
                            Instrumentation.ActivityResult(
                                Activity.RESULT_OK,
                                Intent().setData(Uri.fromFile(file)),
                            )
                        else null
                }
                .also(InstrumentationRegistry.getInstrumentation()::addMonitor)
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        for (name in listOf("Settings", "Data and storage", "Export local backup")) {
            compose.waitUntil(60_000) {
                compose
                    .onAllNodes(hasText(name) and hasClickAction() and isEnabled())
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            val node = compose.onNode(hasText(name) and hasClickAction())
            if (name != "Settings") node.performScrollTo()
            node.performClick()
        }
    }
}
