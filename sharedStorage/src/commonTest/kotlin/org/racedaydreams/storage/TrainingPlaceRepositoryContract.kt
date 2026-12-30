package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.DayOfWeek

/** 0.41: places and the new timer choices on each platform's real SQLite. */
abstract class TrainingPlaceRepositoryContract {
    abstract fun database(): SqlDatabase

    private fun storage(block: (SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation("2027-01-02T09:00:00Z", "place-test")
            }
            block(db)
        } finally {
            db.close()
        }
    }

    private fun place(id: String, name: String, vararg equipment: Equipment) =
        TrainingPlace(id, name, TrainingPlace.Kind.HOME, equipment.toSet())

    private val home = place("home", "Home", Equipment.KETTLEBELLS, Equipment.DUMBBELLS)
    private val park = place("park", "Green \"park\"")

    @Test
    fun ownExerciseNamesAreKeptAndTravelInABackup() = storage { db ->
        val choices = SqliteStrengthChoices(db)
        assertTrue(choices.names().isEmpty())
        choices.saveNames("row", listOf("Coach's row", "Ålesund \"row\""))
        choices.saveNames("plank", listOf("Board"))
        choices.saveNames("plank", listOf("The board"))
        choices.save(SqliteStrengthChoices.Choice("row", true, false))
        val names =
            mapOf("row" to listOf("Coach's row", "Ålesund \"row\""), "plank" to listOf("The board"))
        assertEquals(names, SqliteStrengthChoices(db).names())
        val section = ExerciseNamesJson.element(names)
        choices.saveNames("row", emptyList())
        assertEquals(setOf("plank"), choices.names().keys)
        choices.replaceNamesFromBackup(ExerciseNamesJson.decode(section))
        assertEquals(names, choices.names())
        choices.replaceNamesFromBackup(ExerciseNamesJson.decode(null))
        assertTrue(choices.names().isEmpty())
        assertFails {
            ExerciseNamesJson.element(mapOf("row" to listOf("Coach's row", "coachs rows")))
        }
        assertFails { ExerciseNamesJson.element(mapOf("row" to listOf("x".repeat(61)))) }
    }

    @Test
    fun placesAreSavedChangedRemovedAndNamedOnce() = storage { db ->
        val places = SqliteTrainingPlaces(db)
        assertTrue(places.all().isEmpty())
        places.save(home)
        places.save(park)
        assertEquals(listOf(park, home), places.all())
        val more = home.copy(equipment = home.equipment + Equipment.BENCH)
        places.save(more)
        assertEquals(listOf(park, more), SqliteTrainingPlaces(db).all())
        assertFails { places.save(place("other", "HOME")) }
        assertEquals(listOf(park, more), places.all())
        places.delete("park")
        assertEquals(listOf(more), places.all())
    }

    @Test
    fun placesTravelInABackupAndAnOlderBackupHasNone() = storage { db ->
        val places = SqliteTrainingPlaces(db)
        val section = TrainingWeekJson.element(listOf(home, park))
        assertEquals(listOf(home, park), TrainingWeekJson.decodePlaces(section))
        places.save(place("old", "Old"))
        places.replaceFromBackup(TrainingWeekJson.decodePlaces(section))
        assertEquals(listOf(park, home), places.all())
        places.replaceFromBackup(TrainingWeekJson.decodePlaces(null))
        assertTrue(places.all().isEmpty())
        assertFails {
            TrainingWeekJson.decodePlaces(JsonObject(section + ("extra" to JsonPrimitive(1))))
        }
    }

    @Test
    fun aTimerRowWrittenBefore041IsARestAndItsPreferencesKeepTheirMeaning() {
        val db = database()
        try {
            db.execute("PRAGMA foreign_keys=ON")
            db.transaction {
                for (v in 1..26) SchemaStatements.versions[v - 1].forEach { db.execute(it) }
                db.execute("PRAGMA user_version=26")
                db.execute("INSERT INTO gym_rest_preferences VALUES(1,75,1,1,0,1)")
                db.execute(
                    "INSERT INTO strength_executions(id,revision,origin,state,started_at,title,recorded_elapsed,active_millis,set_count,event_count,header) VALUES('workout',1,'CUSTOM','ACTIVE','2026-11-16T09:00:00Z','Kept',0,0,0,1,'{}')"
                )
                db.execute(
                    "INSERT INTO gym_rest_timers VALUES('workout','first','RUNNING','boot',1000,60000,90000)"
                )
            }
            repeat(2) { ApplicationSchema.open(db) { error("Not a new installation") } }
            val tools = SqliteGymTools(db)
            assertEquals(GymRestTimer.Preferences(75, true, true, false, true), tools.preferences())
            val timer = tools.timer("workout")!!
            assertEquals(GymRestTimer.Purpose.REST, timer.purpose())
            assertNull(timer.slotId())
            assertEquals(60000, timer.remainingMillis())
            assertTrue(SqliteTrainingPlaces(db).all().isEmpty())
            val stored = GymToolsPayloadJson.element(tools.snapshot()).toString()
            for (key in
                listOf("startsItself", "readySeconds", "ownRest", "purpose", "slot")) assertFalse(
                "\"$key\"" in stored,
                key,
            )

            val chosen = GymRestTimer.Preferences(60, true, true, true, true, true, 10, true)
            tools.preferences(chosen)
            tools.change("workout") {
                GymRestTimer.start(
                    "workout",
                    "hold",
                    40,
                    GymRestTimer.Clock("boot", 5000),
                    GymRestTimer.Purpose.EXERCISE,
                    "plank",
                )
            }
            assertEquals(chosen, tools.preferences())
            val saved = SqliteGymTools(db).timer("workout")!!
            assertEquals(GymRestTimer.Purpose.EXERCISE, saved.purpose())
            assertEquals("plank", saved.slotId())
            val section = GymToolsPayloadJson.element(tools.snapshot())
            assertEquals(
                section,
                GymToolsPayloadJson.element(GymToolsPayloadJson.decode(section, setOf("workout"))),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun aWeekRulesAndHelpAreReadBackAndAreAbsentWhenNotUsed() {
        val week =
            TrainingWeek(
                mapOf(
                    DayOfWeek.MONDAY to
                        TrainingDay(minutes = 15, spare = setOf(BodyArea.CHEST)).at(home),
                    DayOfWeek.FRIDAY to TrainingDay(format = WorkoutFormat.AMRAP),
                ),
                setOf(BodyArea.GLUTES),
                emptySet(),
                setOf(WorkoutFormat.EMOM),
            )
        val written = TrainingWeekJson.week(week)
        assertEquals(week, TrainingWeekJson.week(written))
        assertFails { TrainingWeekJson.week(JsonObject(written + ("later" to JsonNull))) }

        val exercise = ExerciseCatalog.definition("bench-press")!!.exercise()
        fun slot(target: GymWorkoutDefinition.Target, rule: GymWorkoutDefinition.SlotRule?) =
            GymWorkoutDefinition.Slot("s", exercise, target, null, rule)
        val plain = GymWorkoutDefinition.Target(3, 8, 10, null, null, null, 60, null)
        val timed =
            GymWorkoutDefinition.Target(
                2,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                mostInSeconds = 40,
            )
        val slots =
            listOf(
                slot(plain.copy(withinSeconds = 300), GymWorkoutDefinition.SlotRule(3)),
                slot(timed, GymWorkoutDefinition.SlotRule(optional = true, oneOf = "pull")),
            )
        assertEquals(slots, FrozenGymWorkoutJson.readSlots(FrozenGymWorkoutJson.slots(slots)))
        val row = FrozenGymWorkoutJson.slots(listOf(slot(plain, null))).single().jsonObject
        assertEquals(setOf("id", "exercise", "target", "supersetGroup"), row.keys)
        assertFalse("InSeconds" in row.toString() || "withinSeconds" in row.toString())
    }
}
