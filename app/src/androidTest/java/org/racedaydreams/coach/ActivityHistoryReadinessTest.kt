package org.racedaydreams.coach

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger

/** Exercise the real lazy history UI with controlled IO completion/cancellation. */
@RunWith(AndroidJUnit4::class)
class ActivityHistoryReadinessTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dateOnlyStrengthHistoryDoesNotDisplayAnInventedDuration() {
        val exercise = requireNotNull(ExerciseCatalog.definition("back-squat")).exercise()
        val actual = StrengthSession(
            "date-only",
            Instant.parse("2026-11-24T12:00:00Z"),
            ZoneOffset.UTC,
            StrengthSession.UNRECORDED_DURATION,
            null,
            "",
            listOf(StrengthSession.ExerciseSets(exercise, listOf(StrengthSession.SetEntry("set", 5, 80.0, null, false)))),
        )
        compose.setContent {
            MaterialTheme {
                ActivityHistoryScreen(
                    CoachUiState(loading = false, strengthSessions = listOf(actual)),
                    {},
                    loadSummaryPage = { _, _, _ -> emptyList() },
                )
            }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("1 exercise"))
        compose.onNodeWithText("1 exercise").assertIsDisplayed()
        compose.onNodeWithText("0 min", substring = true).assertDoesNotExist()
    }

    @Test fun cancelledOldQueryCannotMarkReplacementReadyBeforeItsNativeRowArrives() {
        val older = activity("older", "manual", 0)
        val native = activity("native", "rdd", 1)
        val state = mutableStateOf(CoachUiState(loading = false, activities = listOf(older)))
        val firstStarted = CompletableDeferred<Unit>()
        val firstCancelled = CompletableDeferred<Unit>()
        val releaseCancellation = CompletableDeferred<Unit>()
        val firstFinished = CompletableDeferred<Unit>()
        val secondStarted = CompletableDeferred<Unit>()
        val result = CompletableDeferred<List<ActivityRecord>>()
        val queries = AtomicInteger()
        var opened: String? = null
        val loader: suspend (Instant?, String?, Int) -> List<ActivityRecord> = { _, _, _ ->
            when (queries.incrementAndGet()) {
                1 -> {
                    currentCoroutineContext().job.invokeOnCompletion { firstFinished.complete(Unit) }
                    firstStarted.complete(Unit)
                    try { awaitCancellation() }
                    finally {
                        firstCancelled.complete(Unit)
                        withContext(NonCancellable) { releaseCancellation.await() }
                    }
                }
                2 -> { secondStarted.complete(Unit); result.await() }
                else -> error("Unexpected duplicate history query")
            }
        }
        try {
            compose.setContent { MaterialTheme { ActivityHistoryScreen(state.value, { opened = it }, loadSummaryPage = loader) } }
            await(firstStarted)
            compose.runOnIdle { state.value = state.value.copy(activities = listOf(native)) }
            await(firstCancelled); await(secondStarted)
            releaseCancellation.complete(Unit)
            // Completion is the actual cancelled LaunchedEffect, after its finally block.
            await(firstFinished)
            compose.onNode(hasStateDescription("Loading recorded history")).assertExists()
            compose.onNode(hasStateDescription("Recorded history ready")).assertDoesNotExist()
            compose.onNodeWithText("Source: Recorded by Race Day Dreams").assertDoesNotExist()
            result.complete(listOf(native))
            waitForReady()
            compose.onNodeWithText("Source: Recorded by Race Day Dreams").assertExists()
            val nativeCard = hasClickAction() and (hasText("Source: Recorded by Race Day Dreams") or hasAnyDescendant(hasText("Source: Recorded by Race Day Dreams")))
            compose.onNode(nativeCard).performClick()
            compose.runOnIdle { assertEquals(native.id(), opened) }
        } finally {
            releaseCancellation.complete(Unit)
            result.complete(emptyList())
        }
    }

    @Test fun failedReplacementShowsUnavailableAndRetryLoadsItsOwnPage() {
        val native = activity("retry-native", "rdd", 1)
        val queries = AtomicInteger()
        compose.setContent { MaterialTheme {
            ActivityHistoryScreen(CoachUiState(loading = false, activities = listOf(native)), {}, loadSummaryPage = { _, _, _ ->
                if (queries.incrementAndGet() == 1) throw IOException("Controlled unavailable page")
                listOf(native)
            })
        } }
        compose.waitUntil(20000) { compose.onAllNodes(hasStateDescription("History unavailable")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasStateDescription("Recorded history ready")).assertDoesNotExist()
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        waitForReady()
        compose.onNodeWithText("Source: Recorded by Race Day Dreams").assertExists()
        compose.runOnIdle { assertEquals(2, queries.get()) }
    }

    @Test fun nextPageKeepsTheSummaryCursorAndEarlierRows() {
        val records = (0..30).map { activity("page-$it", "manual", 100 - it) }
        val queries = AtomicInteger()
        var secondCursor: Pair<Instant?, String?>? = null
        var opened: String? = null
        compose.setContent { MaterialTheme {
            ActivityHistoryScreen(CoachUiState(loading = false, activities = records), { opened = it }, loadSummaryPage = { before, id, limit ->
                assertEquals(31, limit)
                when (queries.incrementAndGet()) {
                    1 -> { assertNull(before); assertNull(id); records }
                    2 -> { secondCursor = before to id; records.drop(30) }
                    else -> error("Unexpected duplicate history query")
                }
            })
        } }
        waitForReady()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Load more recorded runs"))
        compose.onNodeWithText("Load more recorded runs").performClick()
        compose.waitUntil(20000) { queries.get() == 2 && compose.onAllNodes(hasStateDescription("Recorded history ready")).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { assertEquals(records[29].start() to records[29].id(), secondCursor) }
        // The first page remains in the same list after appending the final row.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.onNodeWithText("Recorded runs · list view").assertExists()
        val recordedCard = hasClickAction() and (hasText("Recorded run") or hasAnyDescendant(hasText("Recorded run")))
        compose.onAllNodes(recordedCard)[0].performClick()
        compose.runOnIdle { assertEquals(records.first().id(), opened) }
        compose.onNodeWithText("Load more recorded runs").assertDoesNotExist()
    }

    @Test fun checkingStatusKeepsCachedHistoryUsable() = healthPresentation(false, 1f)

    @Test fun checkingStatusWorksInDarkThemeAtTwoHundredPercent() = healthPresentation(true, 2f)

    private fun healthPresentation(dark: Boolean, fontScale: Float) {
        val cached = activity("cached", "rdd", 0)
        val added = activity("added", org.racedaydreams.health.HealthConnectGateway.PROVIDER, 1)
        val state = mutableStateOf(CoachUiState(
            loading = false, activities = listOf(cached),
            healthAvailability = org.racedaydreams.health.HealthAvailability.AVAILABLE,
            healthPermissions = org.racedaydreams.health.HealthConnectGateway.BASELINE_PERMISSIONS,
            activitySync = ActivitySyncState(checking = true),
        ))
        val reads = AtomicInteger()
        var requested = false
        var opened: String? = null
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, fontScale),
            ) {
                org.racedaydreams.coach.theme.RaceDayTheme(darkTheme = dark, dynamicColour = false) {
                    androidx.compose.material3.Surface {
                        ActivityHistoryScreen(state.value, { opened = it },
                            loadSummaryPage = { _, _, _ -> reads.incrementAndGet(); state.value.activities },
                            refreshHealth = { requested = true })
                    }
                }
            }
        }
        waitForReady()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Checking for new activities"))
        compose.onNodeWithText("Checking for new activities").assertIsDisplayed()
        captureHealthState("checking", dark)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Check for new runs"))
        compose.onNodeWithText("Check for new runs").performClick()
        val source = hasText("Source: Recorded by Race Day Dreams")
        val native = hasClickAction() and (source or hasAnyDescendant(source))
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(native)
        compose.onNode(native).performClick()
        compose.runOnIdle {
            assertTrue(requested)
            assertEquals(cached.id(), opened)
            assertEquals(1, reads.get())
            state.value = state.value.copy(activities = listOf(added, cached), activitySync = ActivitySyncState(
                result = org.racedaydreams.health.HealthSyncStatus.SUCCESS,
                lastChecked = Instant.parse("2026-11-22T09:00:00Z"),
                changes = org.racedaydreams.health.RunningImportChanges(added = 1),
                bodyFailed = true,
            ))
        }
        waitForReady()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("1 new run imported"))
        compose.onNodeWithText("1 new run imported").assertIsDisplayed()
        captureHealthState("published", dark)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Body measurements could not be refreshed."))
        compose.onNodeWithText("Body measurements could not be refreshed.").assertIsDisplayed()
    }

    private fun captureHealthState(name: String, dark: Boolean) {
        val instrument = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        if (androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("healthVisualEvidence") != "true") return
        val file = java.io.File(instrument.targetContext.filesDir, "health-$name-${if (dark) "dark-200" else "light"}.png")
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun waitForReady() = compose.waitUntil(20000) {
        compose.onAllNodes(hasStateDescription("Recorded history ready")).fetchSemanticsNodes().isNotEmpty()
    }

    private fun <T> await(value: Deferred<T>): T {
        // Keep pumping Compose frames so a state change can restart LaunchedEffect.
        // Blocking the test thread first would leave the replacement uncomposed.
        compose.waitUntil(20000) { value.isCompleted }
        return runBlocking { value.await() } // Already complete; no clock-dependent wait.
    }

    private fun activity(id: String, provider: String, minute: Int): ActivityRecord {
        val start = Instant.parse("2026-01-01T12:00:00Z").plusSeconds(minute * 60L)
        return ActivityRecord(id, SourceIdentity(provider, id, null), start, start.plusSeconds(600),
            ZoneOffset.UTC, ZoneOffset.UTC, 1000.0, null, null, null, null, null, null, null,
            emptyList(), emptyList(), null, null)
    }
}
