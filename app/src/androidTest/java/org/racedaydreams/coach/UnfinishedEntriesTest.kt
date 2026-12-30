package org.racedaydreams.coach

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.*
import org.racedaydreams.coach.theme.RaceDayTheme
import org.racedaydreams.data.LocalDataDeletion
import org.racedaydreams.data.TypedDraftStore
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/**
 * C1-31 and C1-38: what is typed and not saved is still there after the app is swiped away. The
 * phone's own private storage is used. Each [reopen] builds the page from nothing with a new reader
 * of that storage and none of Android's saved instance state, which is what a swipe leaves.
 */
@RunWith(AndroidJUnit4::class)
class UnfinishedEntriesTest {
    @get:Rule val compose = createComposeRule()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val opening = mutableIntStateOf(0)
    private var saved: StrengthSession? = null
    private var ids = 0
    private var left = 0
    private var plannedDay: String? = null

    @Before
    @After
    fun empty() {
        preferences().edit().clear().commit()
    }

    private fun preferences() = app.getSharedPreferences(TypedDraftStore.NAME, 0)

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) =
        compose.setContent {
            RaceDayTheme(darkTheme = false, dynamicColour = false) {
                key(opening.intValue) {
                    CompositionLocalProvider(LocalTypedDrafts provides TypedDraftStore(app)) {
                        CoachPage { content() }
                    }
                }
            }
        }

    private fun reopen() {
        compose.runOnIdle { opening.intValue += 1 }
        compose.waitForIdle()
    }

    private fun showWorkout() = show {
        val draft = HistoricalLogDraft(requireNotNull(LocalTypedDrafts.current), null, plannedDay)
        SharedHistoricalStrengthForm(
            CoachUiState(exercises = ExerciseCatalog.exercises()),
            null,
            LocalDate.parse("2026-12-18"),
            { "id-${ids++}" },
            { Instant.parse("2026-12-20T18:00:00Z") },
            exercisePicker = { _, _, _, _ -> },
            setUnit = {},
            save = {
                saved = it
                draft.clear()
            },
            draft = draft,
            onLeave = { left++ },
            backHandler = { enabled, ask ->
                if (enabled)
                    androidx.compose.material3.TextButton(ask) {
                        androidx.compose.material3.Text("Test back")
                    }
            },
        )
    }

    private fun enter(label: String, value: String) {
        compose
            .onNode(hasSetTextAction() and hasText(label, substring = true))
            .performScrollTo()
            .performTextReplacement(value)
        closeSoftKeyboard()
        compose.waitForIdle()
    }

    private fun press(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun answer(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun addSet() {
        enter("Weight", "40")
        enter("Reps", "5")
        press("Add set")
    }

    @Test
    fun aPastWorkoutSurvivesTheAppBeingClosedAndIsSavedOnce() {
        showWorkout()
        addSet()
        enter("Reps", "7")
        assertNull("a draft is never training", saved)
        reopen()
        compose.onNodeWithText(NOTICE).assertExists()
        compose.onNodeWithContentDescription("Set 1 options").assertExists()
        compose.onNode(hasSetTextAction() and hasText("7")).assertExists()
        press("Add set")
        press("Save exercise")
        press("Finish workout")
        compose.waitUntil(20_000) { saved != null }
        assertEquals(listOf(5, 7), saved!!.exercises().single().sets().map { it.reps() })
        reopen()
        compose.onNodeWithText(NOTICE).assertDoesNotExist()
        compose.onNodeWithContentDescription("Set 1 options").assertDoesNotExist()
    }

    @Test
    fun goingBackKeepsOrDiscardsAsChosen() {
        showWorkout()
        addSet()
        press("Test back")
        answer("Keep for later")
        assertEquals(1, left)
        reopen()
        compose.onNodeWithContentDescription("Set 1 options").assertExists()
        press("Test back")
        answer("Discard draft")
        assertEquals(2, left)
        reopen()
        compose.onNodeWithContentDescription("Set 1 options").assertDoesNotExist()
        assertTrue(preferences().all.isEmpty())
    }

    @Test
    fun aPlannedDayNeverOpensWithAnotherDaysEntries() {
        showWorkout()
        addSet()
        plannedDay = "2026-12-19"
        reopen()
        compose.onNodeWithContentDescription("Set 1 options").assertDoesNotExist()
        plannedDay = null
        reopen()
        compose.onNodeWithContentDescription("Set 1 options").assertExists()
    }

    @Test
    fun aFormKeepsItsWordsUntilTheyAreDiscardedOrSaved() {
        lateinit var draft: TypedDraft
        show {
            draft = rememberTypedDraft("test")
            val name = draft.text("name")
            val done = draft.flag("done")
            TypedDraftNotice(draft)
            CoachTextInput("Name", name.value, { name.value = it })
            androidx.compose.material3.Text(if (done.value) "Is done" else "Is open")
        }
        enter("Name", "Sunday")
        compose.runOnIdle { assertFalse(draft.restored) }
        reopen()
        compose.onNodeWithText(NOTICE).assertExists()
        compose.onNodeWithText("Sunday").assertExists()
        press("Discard unsaved entries")
        compose.onNodeWithText("Sunday").assertDoesNotExist()
        compose.onNodeWithText(NOTICE).assertDoesNotExist()
        assertTrue(preferences().all.isEmpty())
        enter("Name", "Monday")
        compose.runOnIdle { draft.clear() }
        reopen()
        compose.onNodeWithText("Monday").assertDoesNotExist()
        enter("Name", "Tuesday")
        enter("Name", "")
        assertTrue("an untouched form leaves nothing", preferences().all.isEmpty())
    }

    @Test
    fun everyKindOfValueComesBackFromANewReader() {
        val store = TypedDraftStore(app)
        store["text"] = "[\"not a list\"]"
        store["number"] = 7
        store["list"] = listOf("a", "", "ü \"q\"")
        val next = TypedDraftStore(app)
        assertEquals("[\"not a list\"]", next["text"])
        assertNull(next.strings("text"))
        assertEquals(7, next["number"])
        assertEquals(listOf("a", "", "ü \"q\""), next.strings("list"))
        next["number"] = null
        next.remove("list")
        assertEquals(setOf("text"), preferences().all.keys)
    }

    @Test
    fun deletingAllDataAlsoRemovesUnfinishedEntries() {
        TypedDraftStore(app)["draft.test.name"] = "Sunday"
        LocalDataDeletion.erase(app) {}
        assertTrue(preferences().all.isEmpty())
    }

    @Test
    fun aFullPhoneIsNoticedAndNothingIsLeftBehind() {
        assertTrue(RoomToOpen.available(app.cacheDir))
        assertTrue("nearly full, yet the file fits", RoomToOpen.available(app.cacheDir, 1))
        assertFalse(java.io.File(app.cacheDir, "room-to-open").exists())
        assertFalse("a refused write", RoomToOpen.available(java.io.File(app.cacheDir, "none"), 1))
    }

    @Test
    fun theFullPhonePageSaysTheTrainingIsSafeAndOffersAnotherTry() {
        var again = 0
        // The page scrolls by itself, so it is not put inside another scrolling page.
        compose.setContent {
            RaceDayTheme(darkTheme = false, dynamicColour = false) { FullPhonePage { again++ } }
        }
        compose.onNodeWithText("Your training is safe", substring = true).assertExists()
        press("Try again")
        assertEquals(1, again)
    }

    private companion object {
        const val NOTICE = "Your unsaved entries were restored."
    }
}
