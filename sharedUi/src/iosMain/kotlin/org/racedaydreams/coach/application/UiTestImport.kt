package org.racedaydreams.coach.application

import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqliteImportedWorkouts
import platform.Foundation.NSProcessInfo

/**
 * UI tests only, in their own database: with `RDD_UI_TEST_IMPORT`, one invented workout as Apple
 * Health would describe it. A simulator cannot grant Apple Health access by itself, and without a
 * workout there is no imported page to look at.
 */
internal fun importForUiTest(database: SqlDatabase, now: Instant) {
    if (NSProcessInfo.processInfo.environment["RDD_UI_TEST_IMPORT"] == null) return
    val start = Instants.ofEpochSecond(now.getEpochSecond() - 7_200, 0)
    val workout =
        ImportedWorkout(
            ImportedWorkouts.id("healthkit", "ui-test"),
            "healthkit",
            "ui-test",
            "com.example.watch",
            "Example Watch",
            ImportedKind.CIRCUIT,
            "11",
            null,
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + 3_300, 0),
            0,
            WorkoutMeasures(
                activeSeconds = 3_000,
                activeCalories = 310.0,
                totalCalories = 405.0,
                averageHeartRate = 128.0,
                highestHeartRate = 163.0,
                heart = (0..110).map { HeartSample(it * 30, 105 + (it * 7) % 55) },
                parts = listOf(SourcePart("Squat", 60, 300, 12), SourcePart("Rest", 301, 420)),
            ),
        )
    SqliteImportedWorkouts(database)
        .commit(
            WorkoutChange(listOf(SourceWorkout(workout))),
            WorkoutImportState(HealthImportOutcome.IMPORTED, now, now, imported = 1),
        )
}
