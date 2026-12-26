package org.racedaydreams.storage

import java.io.File
import kotlin.random.Random
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * Audit only (post-0.35 product audit). Invented athletes, written through the app's own
 * repositories and exported by its own backup writer, so the published app can restore them in
 * Settings. Set AUDIT_SEED_DIR to a folder to run it; otherwise it does nothing.
 */
class AuditSeed035Test {
    private val now = StoredInstant.parse("2026-12-26T06:00:00Z")
    private val today = CalendarDates.of(2026, 12, 26)
    private val utc = ZoneOffset.UTC

    private fun at(day: LocalDate, hour: Double) =
        Instants.ofEpochSecond(day.toEpochDay() * 86400 + (hour * 3600).toLong())

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun half(day: Int, priority: RacePriority) =
        SeasonRace(
            "half-$day",
            RaceGoal(
                RaceDistance.HALF_MARATHON,
                "Example half $day May",
                CalendarDates.of(2027, 5, day),
                GoalMode.FINISH,
                null,
            ),
            priority,
        )

    internal fun fill(db: SqlDatabase, weeks: Int) {
        ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(now.toString(), "audit") }
        val r = Random(35)
        val activities = SqliteActivities(db) { now }
        var n = 0
        val coaching =
            SqliteCoachingRepository(db, { now }, { "a-${n++}" }, PortableLegacyStrengthFingerprint)
        db.transaction {
            val climbing = SqliteClimbing(db)
            val body = SqliteBodyMeasurements(db, { now }, { "b-${n++}" })
            for (w in weeks downTo 1) {
                val monday = CalendarDates.of(2026, 12, 21).minusDays(7L * (w - 1))
                val progress = 1.0 - w.toDouble() / weeks
                listOf(1 to 7.0, 3 to 8.0, 5 to 5.0, 6 to 12.0 + 3 * progress).forEachIndexed {
                    i,
                    (d, km) ->
                    val day = monday.plusDays(d.toLong())
                    if (day.toEpochDay() >= today.toEpochDay()) return@forEachIndexed
                    val metres = km * 1000 * (.95 + r.nextDouble() * .1)
                    val pace = (if (i == 1) 315 else 360) - 15 * progress + r.nextDouble() * 10
                    val seconds = (metres / 1000 * pace).toLong()
                    val step = 30
                    val samples =
                        (0..seconds step step.toLong()).map {
                            DistanceSample(
                                Durations.ofSeconds(it),
                                metres * it / seconds,
                                138.0 + (if (i == 1) 18 else 0) + 8.0 * it / seconds,
                                168.0,
                                30.0 + (it % 600) / 60.0,
                                false,
                            )
                        }
                    activities.upsertManualActivity(
                        ActivityRecord(
                            "run-$w-$i",
                            SourceIdentity("manual", "run-$w-$i", null),
                            at(day, 7.0),
                            at(day, 7.0).plusSeconds(seconds),
                            utc,
                            utc,
                            metres,
                            Durations.ofSeconds(seconds),
                            142.0,
                            171.0,
                            60.0,
                            168.0,
                            if (i == 1) 7.0 else 4.0,
                            null,
                            if (w <= 26) samples else emptyList(),
                            emptyList(),
                            null,
                            null,
                        )
                    )
                }
                val squat = 60.0 + 27.0 * progress
                val plans =
                    listOf(
                        0 to
                            listOf(
                                "back-squat" to squat,
                                "bench-press" to 50 + 12 * progress,
                                "seated-cable-row" to 45.0,
                            ),
                        2 to
                            listOf(
                                "romanian-deadlift" to 60 + 20 * progress,
                                "overhead-press" to 30 + 6 * progress,
                                "lat-pulldown" to 45 + 8 * progress,
                            ),
                        4 to
                            listOf(
                                "back-squat" to squat * .9,
                                "dumbbell-row" to 22.0,
                                "push-up" to 0.0,
                            ),
                    )
                for ((d, moves) in plans) {
                    val day = monday.plusDays(d.toLong())
                    coaching.saveStrength(
                        StrengthSession(
                            "gym-$w-$d",
                            at(day, 18.0),
                            utc,
                            Durations.ofMinutes(55),
                            7.0,
                            null,
                            moves.map { (id, kg) ->
                                val load = Math.round(kg / 2.5) * 2.5
                                StrengthSession.ExerciseSets(
                                    exercise(id),
                                    (1..3).map {
                                        StrengthSession.SetEntry(
                                            "s-$w-$d-$id-$it",
                                            10,
                                            load,
                                            null,
                                            false,
                                            null,
                                            null,
                                            2.0,
                                        )
                                    },
                                )
                            },
                        )
                    )
                }
                if (w % 2 == 0)
                    climbing.saveNew(
                        ClimbingSession(
                            "climb-$w",
                            at(monday.plusDays(4), 12.0),
                            utc,
                            5400,
                            "Example wall",
                            "",
                            (1..8).map {
                                val sent = it % 3 != 0
                                ClimbingProblem(
                                    "p-$w-$it",
                                    ClimbingGrade(GradeSystem.V_SCALE, "V${(it % 5) + 1}"),
                                    if (it == 1) 1 else 1 + it % 4 + 1,
                                    if (it == 1) ClimbOutcome.FLASH
                                    else if (sent) ClimbOutcome.SEND else ClimbOutcome.NOT_SENT,
                                )
                            },
                        )
                    )
                body.saveWeight(
                    BodyWeight(
                        "w-$w",
                        82 - 2 * progress,
                        at(monday, 7.0),
                        utc,
                        "manual",
                        "w-$w",
                        null,
                    )
                )
            }
            SqliteAthleteProfile(db)
                .save(
                    UserProfile(
                        half(9, RacePriority.B).goal,
                        TrainingPreferences(
                            TrainingStrategy.BALANCED,
                            setOf(
                                DayOfWeek.TUESDAY,
                                DayOfWeek.THURSDAY,
                                DayOfWeek.SATURDAY,
                                DayOfWeek.SUNDAY,
                            ),
                            4,
                            DayOfWeek.SUNDAY,
                            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                            ScheduleType.FLEXIBLE,
                            UnitSystem.METRIC,
                        ),
                        false,
                    )
                )
        }
        val season = SqliteSeason(db)
        // Dates and priorities are invented for the audit.
        // The profile's own race is already in the season; only its priority changes.
        season.season().races.single().let {
            season.saveRace(it.copy(priority = RacePriority.B), today)
        }
        listOf(half(16, RacePriority.A), half(30, RacePriority.B)).forEach {
            season.saveRace(it, today)
        }
        season.saveRace(
            SeasonRace(
                "hyrox",
                RaceGoal(
                    RaceDistance.HYROX,
                    "Example HYROX",
                    CalendarDates.of(2027, 6, 26),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.B,
                hyrox =
                    HyroxRace.starting(HyroxDivision.MEN)
                        .copy(experience = HyroxExperience.FIRST, gymDays = 3),
            ),
            today,
        )
        SqliteStrengthGoals(db)
            .save(
                StrengthGoal(
                    "goal",
                    StrengthGoalKind.LOAD_AND_REPETITIONS,
                    StrengthGoalTarget.Performance(
                        "back-squat",
                        100.0,
                        ExerciseConventions.Load.TOTAL,
                        10,
                    ),
                    StrengthGoal.Priority.PRIMARY,
                    now,
                    utc,
                ),
                now,
            )
        SqliteSettings(db).putSetting("primary.focus", PrimaryFocus.HYBRID.storageValue())
    }

    @Test
    fun writeBackups() {
        val dir = System.getenv("AUDIT_SEED_DIR") ?: return
        for ((name, weeks) in listOf("hybrid-26-weeks" to 26, "hybrid-5-years" to 260)) {
            val db = JdbcDatabase("jdbc:sqlite::memory:")
            try {
                fill(db, weeks)
                val file = SqliteCompleteBackup(db).export(dir, now)
                try {
                    val source = file.seal()
                    File(dir, "$name.zip").outputStream().use { out ->
                        var from = 0L
                        while (from < source.size) {
                            val size = minOf(8192L, source.size - from).toInt()
                            out.write(source.read(from, size))
                            from += size
                        }
                    }
                } finally {
                    file.close()
                }
            } finally {
                db.close()
            }
        }
    }

    /**
     * 20I: the same athlete as a database file for the iPhone simulator, with shoes and health
     * readings.
     */
    @Test
    fun writeDatabases() {
        val dir = System.getenv("AUDIT_SEED_DIR") ?: return
        val r = Random(20)
        for ((name, weeks) in listOf("hybrid" to 26, "years" to 260)) {
            val file = File(dir, "$name.sqlite").apply { delete() }
            val db = JdbcDatabase("jdbc:sqlite:${file.path}")
            try {
                fill(db, weeks)
                val shoes = SqliteShoes(db)
                shoes.saveShoe(
                    Shoe("shoe-1", "Example", "Daily", today.minusDays(200), 0.0, false, null, true)
                )
                shoes.saveShoe(
                    Shoe(
                        "shoe-2",
                        "Example",
                        "Race",
                        today.minusDays(60),
                        40000.0,
                        false,
                        null,
                        false,
                    )
                )
                val health = SqliteHealthSignals(db)
                val usual =
                    mapOf(
                        HealthMeasure.SLEEP_MINUTES to 440.0,
                        HealthMeasure.RESTING_HR to 52.0,
                        HealthMeasure.HRV_SDNN to 62.0,
                        HealthMeasure.VO2_MAX to 48.0,
                        HealthMeasure.STEPS to 9000.0,
                    )
                for ((measure, centre) in usual) {
                    val readings =
                        (0L..89L).map { ago ->
                            val day = today.minusDays(ago)
                            // Three short nights just before today, so recovery wording has a
                            // reason.
                            val value =
                                if (measure == HealthMeasure.SLEEP_MINUTES && ago in 0..2) 300.0
                                else centre * (.94 + r.nextDouble() * .12)
                            val end = at(day, if (measure == HealthMeasure.STEPS) 5.9 else 5.5)
                            HealthReading(
                                "${measure.prefix}:audit-$ago",
                                measure,
                                day,
                                if (measure == HealthMeasure.SLEEP_MINUTES)
                                    end.plusSeconds(-(value * 60).toLong())
                                else end,
                                end,
                                value,
                                "Example watch",
                                now,
                            )
                        }
                    health.commit(
                        HealthSignalChange(measure, readings),
                        HealthImportState(
                            measure,
                            HealthImportOutcome.entries.first(),
                            now,
                            now,
                            null,
                            today.minusDays(89),
                            readings.size,
                        ),
                    )
                }
            } finally {
                db.close()
            }
        }
    }
}
