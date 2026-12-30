package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*

/** 0.42: gym workouts from a health app, against real SQLite on JDBC and Apple. */
abstract class ImportedWorkoutsContract {
    abstract fun database(): SqlDatabase

    private val now = StoredInstant.parse("2026-12-30T21:00:00Z")
    private val state = WorkoutImportState(HealthImportOutcome.IMPORTED, now, now, "marker")
    private val bench = StrengthExercise.starters().first { it.id() == "bench-press" }

    private class Store(val db: SqlDatabase, val now: Instant) {
        val imports = SqliteImportedWorkouts(db)
        val coaching =
            SqliteCoachingRepository(db, { now }, { "id" }, PortableLegacyStrengthFingerprint)
        val context = SqliteCoachingContext(db, { now }, { "id" })
    }

    private fun using(block: Store.() -> Unit) {
        val db = database()
        try {
            open(db)
            Store(db, now).block()
        } finally {
            db.close()
        }
    }

    private fun open(db: SqlDatabase) =
        ApplicationSchema.open(db) {
            ApplicationSchema.NewInstallation("2026-12-01T00:00:00Z", "imports")
        }

    private fun at(hour: Int, minute: Int = 0) =
        StoredInstant.parse(
            "2026-12-29T${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}:00Z"
        )

    private fun watch(
        record: String,
        start: Instant = at(18),
        end: Instant = at(19),
        app: String = "com.sec.android.app.shealth",
        measures: WorkoutMeasures =
            WorkoutMeasures.of(
                3600,
                totalCalories = 412.0,
                heart = listOf(HeartSample(0, 90), HeartSample(60, 121), HeartSample(120, 0)),
            ),
    ) =
        ImportedWorkout(
            ImportedWorkouts.id("hc", record),
            "hc",
            record,
            app,
            "Watch 7",
            ImportedKind.STRENGTH,
            "STRENGTH_TRAINING",
            null,
            start,
            end,
            3600,
            measures,
        )

    private fun Store.receive(
        vararg workouts: ImportedWorkout,
        removed: Set<String> = emptySet(),
        unread: Set<WorkoutMeasures.Kind> = emptySet(),
    ) = imports.commit(WorkoutChange(workouts.map { SourceWorkout(it, unread) }, removed), state)

    private fun details(import: ImportedWorkout, kg: Double = 80.0) =
        StrengthSession(
            import.id,
            import.start,
            Offsets.ofTotalSeconds(import.offsetSeconds),
            Durations.ofSeconds(import.seconds),
            7.0,
            "Felt good",
            listOf(
                StrengthSession.ExerciseSets(
                    bench,
                    listOf(StrengthSession.SetEntry("set", 5, kg, null, false)),
                )
            ),
            emptyList(),
            listOf(RememberedExercise(bench, 3, null, 60.0, "last three sets")),
        )

    @Test
    fun anImportCountsOnceWithoutInventingAnything() = using {
        repeat(2) { receive(watch("a")) }
        val import = imports.all().single()
        assertEquals(105.5, import.measures.averageHeartRate)
        assertEquals(121.0, import.measures.highestHeartRate)
        assertEquals(412.0, import.measures.totalCalories)
        assertNull(import.measures.activeCalories, "Not given is not zero")
        val session = coaching.strength().single()
        assertEquals(import.id, session.id())
        assertTrue(session.exercises().isEmpty() && session.rpe() == null)
        assertEquals(3600, session.duration().getSeconds())
        assertEquals("marker", imports.state()!!.cursor)
        assertTrue(SqliteHealthSignals(db).states().isEmpty(), "Its marker is not a measure")
    }

    @Test
    fun aSourceUpdateKeepsEverythingTheAthleteAdded() = using {
        receive(watch("a"))
        val id = imports.all().single().id
        val saved = details(imports.all().single())
        coaching.saveStrength(saved)
        context.linkStrength(id, StoredDate.parse("2026-12-29"))
        val answers = ImportedAnswers(ImportedKind.CIRCUIT, WorkoutFocus.UPPER, "place", "Home gym")
        imports.answer(id, answers)
        receive(
            watch("a", end = at(19, 10), measures = WorkoutMeasures.NONE).copy(title = "Evening"),
            unread = setOf(WorkoutMeasures.Kind.HEART_RATE),
        )
        val after = imports.all().single()
        assertEquals("Evening", after.title)
        assertEquals(answers, after.answers)
        assertEquals(121.0, after.measures.highestHeartRate, "An unread measurement stays")
        assertNull(after.measures.totalCalories, "One the source no longer has goes")
        val session = coaching.strength().single()
        assertEquals(70 * 60, session.duration().getSeconds(), "Its own times follow the source")
        assertEquals(saved.exercises(), session.exercises())
        assertEquals(saved.remembered(), session.remembered())
        assertEquals("Felt good", session.notes())
        assertEquals(StoredDate.parse("2026-12-29"), context.strengthLinks()[id])
    }

    @Test
    fun timesTheAthleteCorrectedAreNotOverwritten() = using {
        receive(watch("a"))
        val import = imports.all().single()
        val corrected =
            details(import.copy(start = at(18, 5), end = at(18, 55), measures = import.measures))
        coaching.saveStrength(corrected)
        receive(watch("a", end = at(19, 30)))
        assertEquals(corrected, coaching.strength().single())
    }

    @Test
    fun aDeletedSourceTakesOnlyWhatNothingWasAddedTo() = using {
        receive(watch("a"), watch("b", at(8), at(9)))
        val kept = imports.all().first { it.recordId == "a" }
        coaching.saveStrength(details(kept))
        receive(removed = setOf("a", "b", "unknown"))
        assertEquals(listOf(kept.id), imports.all().map { it.id })
        assertTrue(imports.all().single().goneAtSource)
        assertEquals(1, coaching.strength().size)
        // The same recording written again under another name is not a second workout.
        receive(watch("a2"))
        val back = imports.all().single()
        assertEquals(kept.id, back.id)
        assertEquals("a2", back.recordId)
        assertFalse(back.goneAtSource)
    }

    @Test
    fun aSourceThatRewritesARecordKeepsItsDetails() = using {
        receive(watch("old"))
        coaching.saveStrength(details(imports.all().single()))
        receive(watch("new", end = at(19, 5)), removed = setOf("old"))
        assertEquals("new", imports.all().single().recordId)
        assertEquals(1, coaching.strength().single().exercises().size)
    }

    @Test
    fun overlappingTrainingWaitsForAnAnswer() = using {
        coaching.saveStrength(details(watch("a")).let { native(it, "native") })
        receive(watch("a", at(18, 5), at(19, 5)))
        val import = imports.all().single()
        val twin = WorkoutTwin(WorkoutTwin.Kind.STRENGTH, "native")
        fun questions() = imports.reading(coaching.strength(), imports.all()).questions
        assertEquals(listOf(TwinQuestion(import.id, twin)), questions())
        assertEquals(listOf("native"), coaching.strength().map { it.id() })
        imports.answer(import.id, ImportedAnswers(sameAs = twin))
        assertTrue(questions().isEmpty())
        assertEquals(1, coaching.strength().size)
        imports.answer(import.id, ImportedAnswers(separateFrom = setOf(twin)))
        assertTrue(questions().isEmpty())
        assertEquals(2, coaching.strength().size)
        // An answer about a workout that was deleted no longer hides the import.
        imports.answer(import.id, ImportedAnswers(sameAs = twin))
        coaching.deleteStrength("native")
        assertEquals(listOf(import.id), coaching.strength().map { it.id() })
    }

    private fun native(from: StrengthSession, id: String) =
        StrengthSession(
            id,
            from.startedAt(),
            from.offset(),
            from.duration(),
            null,
            "",
            from.exercises(),
        )

    @Test
    fun twoAppsWithTheSameTrainingCountOnceAndTheDetailedOneStays() = using {
        receive(watch("samsung"), watch("garmin", at(18, 2), at(19, 4), "com.garmin"))
        assertEquals(1, coaching.strength().size)
        val garmin = imports.all().first { it.recordId == "garmin" }
        val samsung = imports.all().first { it.recordId == "samsung" }
        imports.answer(garmin.id, ImportedAnswers(removed = true))
        coaching.saveStrength(details(samsung))
        assertEquals(listOf(samsung.id), coaching.strength().map { it.id() })
        receive(garmin)
        assertTrue(imports.all().first { it.id == garmin.id }.answers.removed, "Stays removed")
    }

    @Test
    fun nothingImportedIsOfferedToTheHealthAppAgain() = using {
        receive(watch("a"), watch("b", at(8), at(9)))
        coaching.saveStrength(details(imports.all().first { it.recordId == "a" }))
        assertEquals(2, coaching.strength().size)
        assertTrue(SqliteHealthExports(db) { now }.workouts().isEmpty())
    }

    @Test
    fun aBackupHoldsTheWorkoutAndEveryEntryButNoReadings() = using {
        receive(watch("a"), watch("b", at(8), at(9)))
        val (bare, detailed) = imports.all().sortedBy { it.start }
        coaching.saveStrength(details(detailed))
        context.linkStrength(bare.id, StoredDate.parse("2026-12-29"))
        imports.answer(bare.id, ImportedAnswers(focus = WorkoutFocus.LOWER, placeName = "Gym"))
        val bytes = SqliteApplicationBackup(db).encode(now)
        val text = bytes.decodeToString()
        for (reading in listOf("412", "121", "105.5", "totalCalories", "highestHeart")) assertFalse(
            reading in text,
            reading,
        )
        val other = database()
        try {
            open(other)
            Store(other, now).run {
                receive(watch("only-here", at(6), at(7)))
                SqliteApplicationBackupRestore(other) { "epoch" }.replace(bytes)
                assertNull(imports.state(), "Everything is read again")
                assertEquals(listOf(detailed, bare).map { it.id }, imports.all().map { it.id })
                assertEquals(2, coaching.strength().size)
                assertEquals(
                    listOf(details(detailed).remembered()),
                    coaching.strength().map { it.remembered() }.filter { it.isNotEmpty() },
                )
                assertEquals(WorkoutFocus.LOWER, imports.all().last().answers.focus)
                assertTrue(imports.all().all { it.measures.empty })
                // The same phone names the record as before, a new one does not.
                receive(watch("a"), watch("elsewhere", at(8), at(9)))
                assertEquals(2, imports.all().size)
                assertTrue(imports.all().none { it.measures.empty })
            }
        } finally {
            other.close()
        }
    }

    @Test
    fun forgettingKeepsWhatWasEntered() = using {
        receive(watch("a"), watch("b", at(8), at(9)))
        coaching.saveStrength(details(imports.all().first { it.recordId == "a" }))
        imports.forget()
        assertEquals(listOf("a"), imports.all().map { it.recordId })
        assertNull(imports.state())
    }

    @Test
    fun savingDetailsTwiceGivesOneWorkoutAndRemovingThemKeepsTheImport() = using {
        receive(watch("a"))
        val import = imports.all().single()
        coaching.saveStrength(details(import, 60.0))
        coaching.saveStrength(details(import, 80.0))
        val session = coaching.strength().single()
        assertEquals(80.0, session.exercises().single().sets().single().kilograms())
        assertEquals(1, session.remembered().size)
        // What is only remembered is never a set: one working set, not four.
        assertEquals(1, WorkoutAnalysis.muscles(session).sumOf { it.sets }.toInt())
        coaching.deleteStrength(import.id)
        assertTrue(coaching.strength().single().exercises().isEmpty())
    }

    @Test
    fun aWorkoutTheHealthAppAlreadyHasIsNotWrittenThere() = using {
        receive(watch("a"))
        val import = imports.all().single()
        coaching.saveStrength(native(details(import), "mine"))
        val exports = SqliteHealthExports(db) { now }
        assertTrue(exports.workouts().any { it.id.contains("mine") })
        imports.answer(
            import.id,
            ImportedAnswers(sameAs = WorkoutTwin(WorkoutTwin.Kind.STRENGTH, "mine")),
        )
        assertTrue(exports.workouts().isEmpty())
    }

    @Test
    fun detailsSavedAfterTheSourceIsGoneAreKeptOnce() = using {
        receive(watch("a"))
        val typed = details(imports.all().single())
        receive(removed = setOf("a"))
        assertTrue(imports.all().isEmpty())
        repeat(2) { coaching.saveStrength(typed) }
        val kept = coaching.strength().single()
        assertFalse(ImportedWorkouts.owns(kept.id()!!))
        assertEquals(typed.exercises(), kept.exercises())
    }
}
