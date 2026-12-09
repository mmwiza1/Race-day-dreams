package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * 0.24 Part 7B.1: hidden legacy duplicates and the Thruster display-name correction must not change
 * what is already stored. Sessions and programmes saved before the catalogue change keep their
 * exact snapshots through save, read, backup and restore, and programmes that reference them remain
 * executable.
 */
abstract class CatalogueContinuityRepositoryContract {
    abstract fun database(): SqlDatabase

    private val at = GymEngineArchiveFixtures.at
    private val start = LegacyGymArchiveFixtures.start
    private val thruster =
        StrengthExercise(
            "thruster",
            "Thruster",
            StrengthExercise.Region.FULL,
            StrengthExercise.Mode.WEIGHTED,
            false,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
        )

    private fun catalogue(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun storage(block: (SqlDatabase, SqlDatabase) -> Unit) {
        val source = database()
        val target = database()
        try {
            for (db in listOf(source, target)) ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "catalogue-continuity")
            }
            block(source, target)
        } finally {
            source.close()
            target.close()
        }
    }

    private fun repository(db: SqlDatabase): SqliteCoachingRepository {
        var ids = 0
        return SqliteCoachingRepository(
            db,
            { at },
            { "version-${++ids}" },
            PortableLegacyStrengthFingerprint,
        )
    }

    private fun sets(id: String, reps: Int, kg: Double) =
        listOf(
            StrengthSession.SetEntry("$id-1", reps, kg, 8.0, false),
            StrengthSession.SetEntry("$id-2", reps, kg, 8.5, false),
        )

    /** One pair-of-dumbbells entry, one unilateral entry and the legacy IDs, as recorded. */
    private fun session(): StrengthSession =
        StrengthSession(
            "pre-0-24",
            StoredInstant.parse("2026-11-05T09:00:00Z"),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(60),
            7.0,
            "Before the catalogue correction",
            listOf(
                StrengthSession.ExerciseSets(catalogue("lunge"), sets("lunge", 10, 40.0)),
                StrengthSession.ExerciseSets(catalogue("row"), sets("row", 8, 80.0)),
                StrengthSession.ExerciseSets(catalogue("calf-raise"), sets("calf", 12, 60.0)),
                StrengthSession.ExerciseSets(thruster, sets("thruster", 10, 12.5)),
                StrengthSession.ExerciseSets(
                    catalogue("incline-dumbbell-press"),
                    sets("incline", 10, 20.0),
                ),
                StrengthSession.ExerciseSets(catalogue("split-squat"), sets("split", 8, 16.0)),
            ),
        )

    private fun target() =
        GymWorkoutDefinition.Target(
            3,
            8,
            10,
            null,
            null,
            GymWorkoutDefinition.EffortRange(GymWorkoutDefinition.EffortScale.RIR, 1.0, 3.0),
            120,
            20.0,
        )

    private fun programme(revision: Int, parent: Int?): StrengthProgramme {
        val slots =
            listOf(
                GymWorkoutDefinition.Slot("thruster", thruster, target(), null),
                GymWorkoutDefinition.Slot("row", catalogue("row"), target(), null),
                GymWorkoutDefinition.Slot("lunge", catalogue("lunge"), target(), null),
            )
        val workouts =
            List(2) { i ->
                val id = "workout-$i"
                StrengthProgramme.Workout(
                    id,
                    start.plusWeeks(i.toLong()),
                    StrengthWorkoutBudget.workoutMinutes(slots),
                    GymWorkoutDefinition(id, 1, at, "Full", slots),
                    null,
                )
            }
        return StrengthProgramme(
            "legacy-programme",
            revision,
            parent ?: 0,
            at,
            "Pre-0.24 programme",
            StrengthProgramme.Origin.CUSTOM,
            null,
            StrengthProgramme.Settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(DayOfWeek.TUESDAY),
                1,
                60,
                ExerciseMetadata.Equipment.entries.toSet(),
            ),
            listOf(
                StrengthProgramme.Block(
                    "block",
                    StrengthProgramme.Phase.DEVELOPMENT,
                    "Development",
                    start,
                    2,
                    workouts,
                    "Kept",
                )
            ),
            start,
            "Accepted",
            emptyList(),
        )
    }

    @Test
    fun storedSessionsKeepEveryRecordedSnapshotAndValueThroughBackupAndRestore() =
        storage { source, target ->
            val actual = session()
            repository(source).saveStrength(actual)
            assertEquals(listOf(actual), repository(source).strength())
            val snapshot = SqliteApplicationBackup(source).snapshot()
            SqliteCoreBackupRestore(target).populate(snapshot.core)
            SqliteArchiveBackupRestore(target).populate(snapshot)
            val restored = repository(target).strength().single()
            assertEquals(actual, restored)
            // Names, identities and recorded values are exactly as stored: nothing doubled,
            // halved or renamed by the conventions or the display-name correction.
            assertEquals("Thruster", restored.exercises()[3].exercise().name())
            assertEquals(
                listOf(40.0, 80.0, 60.0, 12.5, 20.0, 16.0),
                restored.exercises().map { it.sets().first().kilograms() },
            )
            assertEquals(
                listOf(10, 8, 12, 10, 10, 8),
                restored.exercises().map { it.sets().first().reps() },
            )
        }

    @Test
    fun hiddenLegacyIdsStayInTheLoggingDefinitionsAndResolve() = storage { db, _ ->
        val ids = repository(db).exercises().map { it.id() }.toSet()
        for (id in listOf("lunge", "forward-lunge", "dumbbell-lunge", "row", "calf-raise")) {
            assertTrue(id in ids, id)
            assertNotNull(ExerciseCatalog.definition(id), id)
        }
        // A user-saved logging name is kept over the corrected catalogue name.
        repository(db).saveExercise(thruster)
        assertEquals(thruster, repository(db).exercises().first { it.id() == "thruster" })
    }

    @Test
    fun programmesReferencingLegacyIdsAndPriorNamesActivateReviseAndRestore() =
        storage { source, target ->
            val repo = SqliteStrengthProgramming(source, { at }, { start })
            val accepted = repo.activate(programme(1, null), null, "accept", emptyList())
            assertNotNull(accepted.after())
            repo.activate(programme(2, 1), accepted.after(), "revise", emptyList())
            assertEquals(
                listOf(thruster, catalogue("row"), catalogue("lunge")),
                repo
                    .programme("legacy-programme", 2)!!
                    .blocks()
                    .single()
                    .workouts()
                    .first()
                    .definition()
                    .slots()
                    .map { it.exercise() },
            )
            val snapshot = SqliteApplicationBackup(source).snapshot()
            SqliteCoreBackupRestore(target).populate(snapshot.core)
            SqliteArchiveBackupRestore(target).populate(snapshot)
            SqliteStrengthProgramming(
                    target,
                    { error("Restoring must not use today's clock") },
                    { error("Restoring must not require future dates") },
                )
                .populateArchive(snapshot)
            assertEquals(
                StrengthProgrammingArchiveJson.element(snapshot.programming!!),
                StrengthProgrammingArchiveJson.element(
                    SqliteApplicationBackup(target).snapshot().programming!!
                ),
            )
        }
}
