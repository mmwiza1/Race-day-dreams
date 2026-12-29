package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.presentation.DeletionText
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*

/** 0.35.1: what Android and iPhone now share. */
class Parity0351Test {
    private val utc = Offsets.ofTotalSeconds(0)
    private val day = 86_400L
    private val base = 1_803_895_200L

    private fun at(days: Long, hours: Long = 0) =
        Instants.ofEpochSecond(base + days * day + hours * 3600)

    private fun run(id: String, start: Instant) =
        ActivityRecord(
            id,
            SourceIdentity("manual", id, null),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + 1800),
            Offsets.ofTotalSeconds(3600),
            Offsets.ofTotalSeconds(3600),
            5000.0,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
        )

    private fun gym(id: String, start: Instant) =
        StrengthSession(
            id,
            start,
            utc,
            Durations.ofMinutes(40),
            null,
            "",
            listOf(
                StrengthSession.ExerciseSets(
                    requireNotNull(ExerciseCatalog.definition("back-squat")).exercise(),
                    listOf(StrengthSession.SetEntry("$id-set", 5, 80.0, 7.0, false)),
                )
            ),
        )

    private fun climb(id: String, start: Instant) =
        ClimbingSession(id, start, utc, 3600, "", "", emptyList())

    @Test
    fun settingsHasTheTenCategoriesInOrder() {
        assertEquals(
            listOf(
                "Training",
                "Health and connected data",
                "Reminders",
                "Appearance",
                "Widgets",
                "Training words",
                "Exercise Library",
                "Data and storage",
                "Privacy, safety and licences",
                "App updates",
            ),
            SettingsCategory.entries.map { it.title },
        )
        assertEquals(10, SettingsCategory.entries.map { it.tag }.toSet().size)
        assertEquals(10, SettingsCategory.entries.map { it.glyph }.toSet().size)
        assertEquals(
            listOf(
                SettingsCategory.WIDGETS,
                SettingsCategory.TRAINING_WORDS,
                SettingsCategory.EXERCISES,
            ),
            SettingsCategory.entries.filter { it.opensPage },
        )
    }

    @Test
    fun everyFinishedWorkoutStandsInOneListByDate() {
        val list =
            RecordedWorkout.merge(
                listOf(run("new", at(3)), run("old", at(0, 2))),
                listOf(gym("lift", at(0, 4)), gym("oldest", at(-9))),
                listOf(climb("wall", at(1))),
            )
        assertEquals(
            listOf("new", "climb:wall", "strength:lift", "old", "strength:oldest"),
            list.values.flatten().map { it.key },
        )
        assertEquals(4, list.size)
    }

    @Test
    fun earlierWorkoutsWaitForTheRunsStillToLoad() {
        fun keys(since: Instant?, waiting: Boolean = false) =
            RecordedWorkout.merge(
                    listOf(run("new", at(3))),
                    listOf(gym("later", at(5)), gym("earlier", at(1))),
                    emptyList(),
                    since,
                    waiting,
                )
                .values
                .flatten()
                .map { it.key }
        assertEquals(listOf("strength:later", "new"), keys(at(3)))
        assertEquals(listOf("strength:later", "new", "strength:earlier"), keys(null))
        assertEquals(emptyList(), keys(null, waiting = true))
    }

    @Test
    fun remindersAcceptRealTimesOnly() {
        val all = ReminderSettings.Mode.ALL
        val chosen =
            assertNotNull(reminderChoice(all, "19:30", "22:00" to "07:00", "Europe/London"))
        assertEquals(19 * 3600L + 1800, chosen.eveningNanoOfDay / 1_000_000_000)
        assertNotNull(chosen.quietHours)
        assertNull(assertNotNull(reminderChoice(all, "19:30", null, "Europe/London")).quietHours)
        assertNull(reminderChoice(all, "7pm", null, "Europe/London"))
        assertNull(reminderChoice(all, "25:00", null, "Europe/London"))
        assertNull(reminderChoice(all, "19:30", "22:00" to "", "Europe/London"))
    }

    @Test
    fun deletingNamesTheHealthAppThatIsLeftAlone() {
        val android = DeletionText.kept(DeletionText.Platform.ANDROID).joinToString()
        val iphone = DeletionText.kept(DeletionText.Platform.IPHONE).joinToString()
        assertTrue("Health Connect" in android && "Samsung Health" in android)
        assertTrue("Apple Health" in iphone && "Health Connect" !in iphone)
        assertTrue(DeletionText.DONE.restored && !DeletionText.FAILED.restored)
    }
}
