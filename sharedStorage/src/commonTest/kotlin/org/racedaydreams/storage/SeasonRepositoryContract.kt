package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.hyrox.*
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

    private val details =
        HyroxRace(
            HyroxDivision.MEN_PRO,
            "2026-27",
            HyroxExperience.SOME,
            3,
            45,
            HyroxStation.entries.toSet() - HyroxStation.SLED_PULL,
            mapOf(HyroxStation.ROW to StationConfidence.RACE_READY),
            true,
            "Away the last week of April",
        )

    @Test
    fun aHyroxRaceKeepsItsDetailsThroughEditsResultsAndBackup() = storage { season, db ->
        val profiles = SqliteAthleteProfile(db) { today }
        profiles.save(profile(goal(RaceDistance.TEN_K, day(4, 18), "Run")))
        val upcoming =
            SeasonRace(
                "hyrox",
                RaceGoal(
                    RaceDistance.HYROX,
                    "City",
                    day(6, 5),
                    GoalMode.TARGET_TIME,
                    Durations.ofSeconds(5400),
                ),
                RacePriority.B,
                hyrox = details,
            )
        season.saveRace(upcoming, today)
        assertEquals(upcoming, season.season().races.last())
        // Completed with half of its splits: what is missing stays missing.
        val done =
            upcoming.copy(
                state = RaceState.COMPLETED,
                effort = RaceEffort.HARD,
                hyrox =
                    details.copy(
                        result =
                            HyroxResult(
                                5521,
                                mapOf(1 to 300, 8 to 390),
                                mapOf(HyroxStation.WALL_BALL to 401),
                                480,
                                15,
                                notes = "Lane 4",
                            )
                    ),
            )
        season.saveRace(done, today)
        val saved = SeasonArchiveJson.decode(SeasonArchiveJson.element(season.snapshot()))
        assertEquals(done, saved.races.last())
        assertNull(saved.races.last().hyrox!!.result!!.runSeconds[2])
        season.replaceFromBackup(saved, null)
        assertEquals(done, season.season().races.last())
    }

    @Test
    fun goalSetupNeverLosesOrInventsHyroxDetails() = storage { season, db ->
        val profiles = SqliteAthleteProfile(db) { today }
        profiles.save(profile(goal(RaceDistance.GENERAL_FITNESS, null)))
        val race = SeasonRace("h", goal(RaceDistance.HYROX, day(6, 5)), hyrox = details)
        season.saveRace(race, today)
        // It becomes the goal, and saving that same setup again leaves the race as it was.
        assertEquals(RaceDistance.HYROX, profiles.load()!!.raceGoal().distance())
        profiles.save(profiles.load()!!)
        assertEquals(race, season.season().races.single())
        // Changed to a running race: the HYROX part goes with it.
        profiles.save(profile(goal(RaceDistance.TEN_K, day(6, 5))))
        assertNull(season.season().races.single().hyrox)
    }

    @Test
    fun aRulebookThisVersionDoesNotKnowIsRefused() {
        val stored = HyroxRaceJson.element(details)
        assertEquals(details, HyroxRaceJson.decode(stored))
        for (bad in
            listOf(
                stored + ("standard" to JsonPrimitive("2031-32")),
                stored + ("division" to JsonPrimitive("RELAY")),
                stored + ("extra" to JsonPrimitive(1)),
                stored - "experience",
            )) assertFails { HyroxRaceJson.decode(JsonObject(bad)) }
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
    fun theSingleGoalAlwaysFollowsTheSeasonAndNeverBringsARaceBack() = storage { season, db ->
        fun on(date: LocalDate) = SqliteAthleteProfile(db) { date }
        on(today).save(profile(goal(RaceDistance.TEN_K, day(4, 18), "Spring")))
        val spring = season.season().races.single()
        season.saveRace(race("autumn", day(9, 12)), today)
        assertEquals("Spring", on(day(4, 18)).load()!!.raceGoal().raceName())
        // Nothing was saved when the date passed, and the next race is still the goal.
        assertEquals("autumn", on(day(4, 19)).load()!!.raceGoal().raceName())
        // Editing the goal shown then changes that race, not the one that has passed.
        on(day(4, 19)).save(profile(goal(RaceDistance.HALF_MARATHON, day(9, 19), "Autumn moved")))
        assertEquals(listOf(spring.id, "autumn"), season.season().races.map { it.id })
        assertEquals(day(9, 19), season.season().races.last().date)
        // Completed on its own day: not today's goal any more, before or after a restart.
        season.saveRace(spring.copy(state = RaceState.COMPLETED), day(4, 18))
        season.saveRace(season.season().races.last().copy(state = RaceState.CANCELLED), day(4, 18))
        val left = on(day(4, 18)).load()!!
        assertNull(left.raceGoal().raceDate())
        // Saving other answers with that goal adds no race and revives none.
        on(day(4, 18)).save(left)
        assertEquals(
            listOf(RaceState.COMPLETED, RaceState.CANCELLED),
            season.season().races.map { it.state },
        )
        // A stale stored row, as an interrupted or older write could leave, decides nothing.
        db.execute("UPDATE race_goal SET distance='HALF_MARATHON',race_date='2027-09-19'")
        assertNull(on(day(4, 20)).load()!!.raceGoal().raceDate())
        val restored = season.snapshot()
        season.replaceFromBackup(restored, null)
        assertNull(on(day(4, 20)).load()!!.raceGoal().raceDate())
        assertEquals(restored.races, season.season().races)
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
        for (status in AcceptedAdjustment.Status.entries) {
            season.saveAdjustment(change.copy(status = status))
            val copy = SeasonArchiveJson.decode(SeasonArchiveJson.element(season.snapshot()))
            assertEquals(status, copy.adjustments.single().status)
        }
    }

    @Test
    fun backupRoundTripsAndOlderBackupsKeepTheirOneRace() = storage { season, _ ->
        season.saveRace(
            race("done", day(2, 7))
                .copy(state = RaceState.COMPLETED, activityId = "rdd:1", effort = RaceEffort.HARD),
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
        assertFails { SeasonArchiveJson.decode(JsonObject(saved + ("future" to JsonPrimitive(1)))) }
        season.replaceFromBackup(null, profile(goal(RaceDistance.TEN_K, day(4, 18), "Only")))
        val only = season.season().races.single()
        assertEquals("Only", only.title)
        assertEquals(RacePriority.A, only.priority)
        assertEquals(RaceState.UPCOMING, only.state)
        assertTrue(season.projects().isEmpty() && season.checkIns().isEmpty())
    }
}
