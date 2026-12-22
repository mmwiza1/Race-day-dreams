package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*

/** 0.30 races, projects and check-ins on each platform's real SQLite. */
abstract class SeasonRepositoryContract {
    abstract fun database(): SqlDatabase

    private val at = Instants.ofEpochSecond(1_795_000_000)
    private val today = CalendarDates.of(2027, 3, 1)

    private fun storage(block: (SqliteSeason, SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "season-test")
            }
            block(SqliteSeason(db), db)
        } finally {
            db.close()
        }
    }

    private fun goal(
        distance: RaceDistance,
        date: LocalDate?,
        name: String = if (date == null) "" else "Race",
    ) = RaceGoal(distance, name, date, GoalMode.FINISH, null)

    private fun profile(goal: RaceGoal) =
        UserProfile(
            goal,
            TrainingPreferences(
                TrainingStrategy.BALANCED,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY),
                3,
                DayOfWeek.SUNDAY,
                emptySet(),
                ScheduleType.FIXED,
                UnitSystem.METRIC,
            ),
            false,
        )

    private fun day(month: Int, day: Int) = CalendarDates.of(2027, month, day)

    private fun race(id: String, date: LocalDate, priority: RacePriority = RacePriority.A) =
        SeasonRace(id, goal(RaceDistance.HALF_MARATHON, date, id), priority)

    @Test
    fun racesAreAddedEditedAndRemovedWithoutTouchingOthers() = storage { season, db ->
        val profiles = SqliteAthleteProfile(db) { today }
        profiles.save(profile(goal(RaceDistance.HALF_MARATHON, day(5, 16), "Main")))
        val main = season.season().races.single()
        assertEquals(RacePriority.A, main.priority)
        season.saveRace(race("b", day(5, 9), RacePriority.B), today)
        season.saveRace(race("c", day(5, 30), RacePriority.B), today)
        // The programme still builds towards the main race.
        assertEquals("Main", profiles.load()!!.raceGoal().raceName())
        season.saveRace(race("b", day(5, 2), RacePriority.C), today)
        season.deleteRace("c", today)
        assertEquals(listOf("b", main.id), season.season().races.map { it.id })
        assertEquals(main, season.season().races.last())
        assertFailsWith<IllegalArgumentException> {
            season.saveRace(race("clash", day(5, 16)), today)
        }
        assertEquals(2, season.season().races.size)
        // Cancelling the main race moves the focus to what is left; then nothing is left.
        season.saveRace(main.copy(state = RaceState.CANCELLED), today)
        assertEquals("b", profiles.load()!!.raceGoal().raceName())
        season.deleteRace("b", today)
        assertNull(profiles.load()!!.raceGoal().raceDate())
        assertEquals(RaceDistance.HALF_MARATHON, profiles.load()!!.raceGoal().distance())
    }

    @Test
    fun goalSetupEditsItsOwnRaceAndKeepsHistory() = storage { season, db ->
        val profiles = SqliteAthleteProfile(db) { today }
        profiles.save(profile(goal(RaceDistance.TEN_K, day(4, 18), "First")))
        val id = season.season().races.single().id
        // The same setup saved again changes nothing; an edit keeps the identity.
        profiles.save(profile(goal(RaceDistance.TEN_K, day(4, 18), "First")))
        profiles.save(profile(goal(RaceDistance.TEN_K, day(4, 25), "Renamed")))
        assertEquals(id, season.season().races.single().id)
        // After the race date, a new goal is a new race and the old one stays unresolved.
        val later = SqliteAthleteProfile(db) { day(5, 1) }
        later.save(profile(goal(RaceDistance.HALF_MARATHON, day(9, 12), "Next")))
        assertEquals(listOf("Renamed", "Next"), season.season().races.map { it.title })
        assertTrue(season.season().races.first().isUnresolved(day(5, 1)))
        // Choosing no race cancels only the race being edited.
        later.save(profile(goal(RaceDistance.GENERAL_FITNESS, null)))
        assertEquals(
            listOf(RaceState.UPCOMING, RaceState.CANCELLED),
            season.season().races.map { it.state },
        )
        assertNull(later.load()!!.raceGoal().raceDate())
    }

    @Test
    fun projectsShareNoClimbAndSurviveTheirSessions() = storage { season, _ ->
        val a = ClimbingProblemRef("s1", "p1")
        val b = ClimbingProblemRef("s2", "p1")
        fun project(id: String, vararg refs: ClimbingProblemRef) =
            ClimbingProject(id, "Same name", null, "", "", at, false, refs.toList())
        season.saveProject(project("one", a, b))
        // Equal names stay separate projects; relinking moves the climb.
        season.saveProject(project("two", b))
        assertEquals(listOf(listOf(a), listOf(b)), season.projects().map { it.problems })
        season.saveClimb(PlannedClimb("plan", today, "", PlannedClimb.State.COMPLETED, "s2"))
        season.reconcileClimbing(emptyList())
        assertTrue(season.projects().all { it.problems.isEmpty() })
        assertEquals(PlannedClimb.State.PLANNED, season.climbs().single().state)
        season.deleteProject("one")
        assertEquals("two", season.projects().single().id)
    }

    @Test
    fun savingACheckInAgainKeepsItsAcceptedChanges() = storage { season, _ ->
        val check = CheckIn("c", at, today, Feeling.MILD, setOf(FeelingFactor.HEAVY_LEGS))
        season.saveCheckIn(check)
        val change =
            AcceptedAdjustment(
                "x",
                "c",
                at,
                AcceptedAdjustment.Target.RUN,
                "workout",
                today,
                AcceptedAdjustment.Option.SHORTER,
                "version",
            )
        season.saveAdjustment(change)
        season.saveCheckIn(check)
        assertEquals(listOf(change), season.adjustments())
        season.saveAdjustment(change.copy(reversed = true))
        assertTrue(season.adjustments().single().reversed)
    }

    @Test
    fun backupRoundTripsAndOlderBackupsKeepTheirOneRace() = storage { season, _ ->
        season.saveRace(
            race("done", day(2, 7)).copy(
                state = RaceState.COMPLETED,
                activityId = "rdd:1",
                effort = RaceEffort.HARD,
            ),
            today,
        )
        season.saveRace(race("next", day(5, 16), RacePriority.B), today)
        season.saveProject(
            ClimbingProject(
                "p",
                "Arete",
                ClimbingGrade(GradeSystem.FONTAINEBLEAU, "7A"),
                "Gym",
                "Note",
                at,
                true,
                listOf(ClimbingProblemRef("s", "q")),
            )
        )
        season.saveClimb(PlannedClimb("climb", day(3, 3), "With Sam"))
        season.saveCheckIn(CheckIn("c", at, today, Feeling.GOOD))
        val saved = SeasonArchiveJson.element(season.snapshot())
        season.replaceFromBackup(SeasonArchiveJson.decode(saved), null)
        assertEquals(saved, SeasonArchiveJson.element(season.snapshot()))
        // A field from a newer format is refused, not dropped.
        assertFails {
            SeasonArchiveJson.decode(JsonObject(saved + ("future" to JsonPrimitive(1))))
        }
        season.replaceFromBackup(null, profile(goal(RaceDistance.TEN_K, day(4, 18), "Only")))
        val only = season.season().races.single()
        assertEquals("Only", only.title)
        assertEquals(RacePriority.A, only.priority)
        assertEquals(RaceState.UPCOMING, only.state)
        assertTrue(season.projects().isEmpty() && season.checkIns().isEmpty())
    }
}
