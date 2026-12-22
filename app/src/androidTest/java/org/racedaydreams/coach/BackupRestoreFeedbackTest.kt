package org.racedaydreams.coach

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.data.*
import org.racedaydreams.domain.climbing.ClimbingDraft
import org.racedaydreams.portability.BackupManager
import org.racedaydreams.reminders.EveningReminders
import org.racedaydreams.storage.SqliteClimbing

/**
 * UX26-022: what a person sees after choosing a backup, through the real Settings screen, restore
 * path and database. Only the system file picker is replaced: it returns the prepared file.
 */
@RunWith(AndroidJUnit4::class)
class BackupRestoreFeedbackTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var scenario: ActivityScenario<CoachActivity>? = null
    private var picker: Instrumentation.ActivityMonitor? = null
    private val file by lazy { File(context.cacheDir, "restore-feedback-backup") }

    @Before fun clear() = reset()

    @After
    fun close() {
        scenario?.close()
        picker?.let(instrumentation::removeMonitor)
        file.delete()
        reset()
    }

    private fun reset() {
        EveningReminders(context, FeatureStore(context)).cancelAllScheduled()
        SqliteUserPreferencesRepository(context).clear()
    }

    @Test
    fun aSuccessfulRestoreSaysWhatIsHereAndStaysUntilDismissedWithoutRestoringAgain() {
        setting("starting.path", "record")
        setting("mass.unit", "from-backup")
        file.outputStream().use { CompleteBackup(context).exportTo(it) }
        reset()
        setting("starting.path", "record")
        setting("mass.unit", "made-after-the-backup")

        chooseBackup()
        awaitText("Backup restored")
        text("This device now has 0 runs, 0 strength workouts and 0 bouldering sessions")
            .assertIsDisplayed()
        assertEquals("from-backup", setting("mass.unit"))

        // A change made after the restore would be lost if closing the result restored again.
        setting("mass.unit", "changed-after-the-restore")
        Thread.sleep(6_000)
        instrumentation.uiAutomation
            .executeShellCommand("input tap 5 ${context.resources.displayMetrics.heightPixels / 8}")
            .close()
        Thread.sleep(1_500)
        compose.onNodeWithText("Backup restored").assertIsDisplayed()
        scenario!!.recreate()
        awaitText("Backup restored")
        dismiss("Backup restored")
        assertEquals("changed-after-the-restore", setting("mass.unit"))
        assertEquals(1, count)
    }

    @Test
    fun aChangedAppBackupIsExplainedAndReplacesNothing() {
        setting("starting.path", "record")
        file.outputStream().use { BackupManager(context, FeatureStore(context)).exportTo(it) }
        // Still well-formed JSON with a valid value, so only the integrity value can catch it.
        val original = file.readText()
        val changed = original.replaceFirst("\"record\"", "\"hybrid\"")
        assertNotEquals(original, changed)
        file.writeText(changed)
        refusedWith("changed or damaged since it was created")
    }

    @Test
    fun aDamagedCompleteBackupIsExplainedAndReplacesNothing() {
        setting("starting.path", "record")
        // Rewritten with one altered document, so the ZIP itself reads correctly.
        val exported =
            java.io.ByteArrayOutputStream().also { CompleteBackup(context).exportTo(it) }
        java.util.zip.ZipOutputStream(file.outputStream()).use { out ->
            java.util.zip.ZipInputStream(exported.toByteArray().inputStream()).use { source ->
                while (true) {
                    val entry = source.nextEntry ?: break
                    var bytes = source.readBytes()
                    if (entry.name == "app.json") bytes += ' '.code.toByte()
                    out.putNextEntry(java.util.zip.ZipEntry(entry.name))
                    out.write(bytes)
                    out.closeEntry()
                }
            }
        }
        refusedWith("does not match its integrity check")
    }

    @Test
    fun aFileThatIsNotABackupIsExplainedAndReplacesNothing() {
        setting("starting.path", "record")
        file.writeText("not a backup")
        refusedWith("backup")
    }

    private fun refusedWith(reason: String) {
        save(climb("kept"))
        val before = snapshot()
        chooseBackup()
        awaitText("Backup not restored")
        text(reason).assertIsDisplayed()
        text("Nothing was replaced. Your existing data is still on this device.")
            .assertIsDisplayed()
        // The generic storage message suggests deleting local data, which is wrong here.
        compose
            .onAllNodes(hasText("local-data reset", substring = true) and hasAnyAncestor(isDialog()))
            .assertCountEquals(0)
        dismiss("Backup not restored")
        // Nor may the app offer to delete the untouched data once the result is closed.
        compose.onNodeWithText("Delete local data").assertDoesNotExist()
        assertEquals(before, snapshot())
        assertEquals("kept", climbs().draft()?.id)
        assertEquals(1, count)
    }

    private fun chooseBackup() {
        picker =
            object : Instrumentation.ActivityMonitor() {
                    override fun onStartActivity(intent: Intent) =
                        if (intent.action == Intent.ACTION_OPEN_DOCUMENT) {
                            count++
                            Instrumentation.ActivityResult(
                                Activity.RESULT_OK,
                                Intent().setData(Uri.fromFile(file)),
                            )
                        } else null
                }
                .also(instrumentation::addMonitor)
        scenario = ActivityScenario.launch(CoachActivity::class.java)
        awaitText("Settings")
        compose.onNodeWithText("Settings").performClick()
        awaitText("Data and storage")
        compose.onNodeWithText("Data and storage").performScrollTo().performClick()
        awaitText("Choose backup to restore")
        compose.onNodeWithText("Choose backup to restore").performScrollTo().performClick()
        awaitText("Replace local app data from this backup?")
        compose.onNode(hasText("Validate and replace") and hasClickAction() and hasAnyAncestor(isDialog()))
            .performClick()
    }

    /** Times the file picker was opened. */
    private var count = 0

    private fun dismiss(title: String) {
        compose.onNodeWithText("OK").performClick()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()
        }
        Thread.sleep(1_500)
        compose.onNodeWithText(title).assertDoesNotExist()
    }

    private fun text(part: String) =
        compose.onNode(hasText(part, substring = true) and hasAnyAncestor(isDialog()))

    private fun awaitText(value: String) =
        compose.waitUntil(40_000) {
            compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()
        }

    /** Everything a backup holds, except the alarm timetable the app rewrites at every start. */
    private fun snapshot(): String {
        val data = JSONObject(FeatureStore(context).backupRepository().exportUserData().toString())
        data.optJSONObject("settings")?.remove("reminders.scheduled.v1")
        return data.toString()
    }

    private fun setting(key: String, value: String) =
        FeatureStore(context).settingsRepository().putSetting(key, value)

    private fun setting(key: String) =
        FeatureStore(context).settingsRepository().getSetting(key)

    private fun climbs() =
        SqliteClimbing(
            AndroidSqlConnection.forApplication(
                context.applicationContext as android.app.Application
            )
        )

    private fun save(draft: ClimbingDraft) = climbs().saveDraft(draft)

    private fun climb(id: String) =
        ClimbingDraft(id, Instant.now(), ZoneOffset.UTC, null, "", "", emptyList())
}
