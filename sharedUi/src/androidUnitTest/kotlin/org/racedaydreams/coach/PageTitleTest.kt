package org.racedaydreams.coach

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.racedaydreams.domain.health.HealthMeasure

/** NAV-02: every Android page below the tabs is named in the top bar. */
class PageTitleTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle").exists() }

    @Test
    fun everyPageBelowTheTabsHasAName() {
        val routes =
            File(root, "app/src/main/java")
                .walkTopDown()
                .filter { it.extension == "kt" }
                .flatMap {
                    Regex("""\bcomposable\(\s*(?:route = )?"([^"]+)"""")
                        .findAll(it.readText())
                        .map { found -> found.groupValues[1] }
                }
                .toSet()
        assertTrue(routes.size > 50, "The pages were not found: ${routes.size}")
        val tabs = setOf("home", "plan", "calendar", "progress", "strength?date={date}")
        // One declaration for the Progress sections, listed in ProgressNavigation.
        val unnamed = (routes - tabs - "progress/\$section").filter { pageTitle(it) == null }
        assertEquals(emptyList(), unnamed)
        assertTrue(tabs.all { pageTitle(it) == null })
        assertEquals(
            HealthMeasure.SLEEP_MINUTES.label,
            pageTitle("progress/health/{measure}", "SLEEP_MINUTES"),
        )
    }
}
