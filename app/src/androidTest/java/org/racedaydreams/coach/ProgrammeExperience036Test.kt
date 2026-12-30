package org.racedaydreams.coach

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.*
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.strength.*
import org.racedaydreams.coach.theme.*
import org.racedaydreams.data.AndroidSqlConnection
import org.racedaydreams.data.createAndroidSchemaFixture
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/**
 * 0.36 22E: choosing how to train and creating a programme, on the real screens with real storage.
 * The workouts are invented examples. Pictures go to the app's files for review.
 */
@RunWith(AndroidJUnit4::class)
class ProgrammeExperience036Test {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    // A Monday, so the first planned workout can be today.
    private val today = LocalDate.of(2026, 12, 21)
    private var seconds = 0L
    private val ids = AtomicInteger()
    private val raw = SQLiteDatabase.create(null).also(::createAndroidSchemaFixture)
    private val db = AndroidSqlConnection { raw }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val gym = SqliteGymExecutions(db, ::now, PortableLegacyStrengthFingerprint)
    private val programmes = SqliteStrengthProgramming(db, ::now) { today }
    private val coaching =
        SqliteCoachingRepository(db, ::now, ::id, PortableLegacyStrengthFingerprint)

    private var page by mutableStateOf("hub")
    private var dark by mutableStateOf(false)
    private var scale by mutableStateOf(1f)
    private var zoom by mutableStateOf(1f)

    private fun now(): Instant = today.atTime(9, 0).toInstant(ZoneOffset.UTC).plusSeconds(seconds)

    private fun id() = "id-${ids.incrementAndGet()}"

    private val model by lazy {
        SharedGymNowCoordinator(
            db,
            gym,
            SqliteGymAssociations(db, ::now),
            programmes,
            coaching,
            { _, _ -> null },
            gym::favourites,
            gym::recentActual,
            gym::finishedActualIds,
            object : GymNowRetainedState {
                val values = mutableMapOf<String, Any?>()

                override fun get(key: String): Any? = values[key]

                override fun set(key: String, value: Any?) {
                    values[key] = value
                }

                override fun remove(key: String) {
                    values.remove(key)
                }

                override fun strings(key: String): List<String>? =
                    (values[key] as? List<*>)?.map { it as String }
            },
            scope,
            { GymExecution.Tick("process", seconds * 1000, now()) },
            { GymRestTimer.Clock("boot", seconds * 1000) },
            { _, _ -> },
            ::now,
            { ZoneOffset.UTC },
            ::id,
        )
    }
    private var draft: String? = null
    private val planner by lazy {
        SharedStrengthGenerationCoordinator(
            db,
            SqliteConcreteStrengthProgrammes(db, ::now) { today },
            programmes,
            coaching,
            gym,
            gym::recentActual,
            scope,
            { draft },
            { draft = it },
            ::now,
            { today },
            ::id,
        )
    }

    @After
    fun close() {
        compose.runOnIdle { scope.cancel() }
        compose.waitForIdle()
        raw.close()
    }

    private fun settle() {
        compose.waitUntil(60_000) {
            !model.state.value.busy &&
                !model.state.value.loading &&
                !planner.state.value.busy &&
                !planner.state.value.loading
        }
        compose.waitForIdle()
    }

    private fun act(action: () -> Unit) {
        compose.runOnIdle(action)
        settle()
        assertNull(model.state.value.error, model.state.value.error)
        assertNull(planner.state.value.error, planner.state.value.error)
    }

    private fun click(text: String) {
        compose
            .onAllNodes(hasText(text) and hasClickAction())
            .onFirst()
            .performScrollTo()
            .performClick()
        settle()
    }

    private fun install() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density * zoom, scale)) {
                RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    DisciplineAppearance(emptyMap(), ColourDiscipline.STRENGTH) {
                        Surface(
                            Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            when (page) {
                                "hub" -> {
                                    val seen by model.state.collectAsState()
                                    SharedGymNowScreen(
                                        model,
                                        { page = "workout" },
                                        { page = "builder" },
                                        {},
                                        seen,
                                        today,
                                        ::shortDate,
                                        { shortDate(it.atZone(ZoneOffset.UTC).toLocalDate()) },
                                        { gymTargetDescription(it) },
                                        backHandler = { _, _ -> },
                                        appBarBack = true,
                                        exerciseThumbnail = { ExerciseLibraryThumbnail(it) },
                                    )
                                }
                                "programme" -> {
                                    val seen by planner.state.collectAsState()
                                    SharedStrengthGenerationScreen(
                                        planner,
                                        seen,
                                        programmePresentation(),
                                        { today },
                                        ::id,
                                        {},
                                        {},
                                        { page = "hub" },
                                        buildOwn = {},
                                    )
                                }
                                "weeks" -> {
                                    val seen by planner.state.collectAsState()
                                    SharedStrengthGenerationScreen(
                                        planner,
                                        seen,
                                        programmePresentation(),
                                        { today },
                                        ::id,
                                        {},
                                        { page = "hub" },
                                        { page = "hub" },
                                        differentWeeks = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // Together, because settling waits for both and each is loading until it is first asked.
        act {
            model.refresh()
            planner.reload()
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val folder = File(context.filesDir, "programme-0.36").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            compose
                // The last root is an open dialog, or the page when there is none.
                .onAllNodes(isRoot())
                .onLast()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** Light, dark, 200% text and a 320 dp wide phone, each from the same place. */
    private fun everyLook(name: String, node: () -> SemanticsNodeInteraction) {
        fun look(suffix: String) {
            node().performScrollTo().assertIsDisplayed()
            capture("$name-$suffix")
        }
        look("light")
        dark = true
        look("dark")
        scale = 2f
        look("large-dark")
        dark = false
        scale = 1f
        zoom = context.resources.configuration.screenWidthDp / 320f
        look("small")
        zoom = 1f
    }

    private fun record() {
        act {
            model.suggestions.generate(
                GymNowWorkouts.Request(
                    45,
                    setOf("dumbbells", "bench"),
                    GymNowWorkouts.Focus.UPPER,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Effort.RPE,
                )
            )
        }
        act { model.suggestions.startGenerated {} }
        act { model.updateForm { it.copy(kilograms = "12", repetitions = "10") } }
        act { model.saveSet() }
        seconds += 2700
        act { model.finish(true) }
    }

    @Test
    fun knownFactsStartTheFormAndTheProgrammeThenLeadsGymNow() {
        install()
        // Nothing planned: a suggested workout leads and no planned workout is offered.
        compose.onNodeWithText("Train your way").assertExists()
        compose.onNodeWithText("Start planned workout").assertDoesNotExist()
        everyLook("01-gym-now") { compose.onNodeWithText("Generate a workout") }
        click("Generate a workout")
        compose.onNodeWithTag("suggested-setup").assertDoesNotExist()
        click("Back to Gym now")
        repeat(3) { record() }

        click("Generate a workout")
        compose.onNodeWithTag("suggested-setup").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("45 min").assertIsSelected()
        everyLook("02-generate") { compose.onNodeWithTag("suggested-setup") }
        click("Review suggested workout")
        assertNotNull(model.state.value.generated)
        everyLook("03-suggestion") { compose.onNodeWithText("Edit workout choices") }
        click("Back to Gym now")

        page = "programme"
        act { planner.reload() }
        everyLook("04-create") { compose.onNodeWithText("Plan it for me") }
        click("Plan it for me")
        compose.onNodeWithTag("suggested-setup").performScrollTo().assertIsDisplayed()
        everyLook("05-choices") { compose.onNodeWithTag("suggested-setup") }
        compose.onNodeWithText("Show programme preview").performScrollTo()
        capture("06-choices-end")
        click("Show programme preview")
        everyLook("07-preview") { compose.onNodeWithText("At a glance") }
        val made = planner.state.value.draft!!.programme()
        assertTrue(ExerciseMetadata.Equipment.DUMBBELLS in made.settings().equipment())
        assertNull(programmes.currentReference())
        click("Start this programme")
        capture("08-start")
        // In a dialog, which does not scroll.
        compose.onNodeWithText("Start programme").performClick()
        settle()
        assertNotNull(programmes.currentReference())

        // The planned workout for today now leads, and the suggestion stays one tap away.
        page = "hub"
        act { model.refresh() }
        compose.onNodeWithText("Start planned workout").performScrollTo().assertIsDisplayed()
        if (made.workouts().any { it.date() == today })
            everyLook("09-gym-now-planned") {
                compose.onNodeWithText("Start today's planned workout")
            }
        compose.onNodeWithText("Generate a workout").performScrollTo().assertIsDisplayed()

        // 0.41: from the programme's page, a few different weeks are asked for at once.
        page = "weeks"
        act { planner.reload() }
        compose.onNodeWithTag("temporary-weeks").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        settle()
        assertEquals("hub", page)
    }
}
